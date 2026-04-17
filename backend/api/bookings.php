<?php
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/helpers.php';

$conn = db();
$method = method();

switch ($method) {
    case 'GET':
        handle_list($conn);
        break;
    case 'POST':
        handle_create($conn);
        break;
    case 'PUT':
        handle_update_status($conn);
        break;
    case 'DELETE':
        handle_cancel($conn);
        break;
    default:
        respond(false, 'Method not allowed', [], 405);
}

function handle_list(mysqli $conn): void {
    $userId = isset($_GET['user_id']) ? (int)$_GET['user_id'] : 0;
    $all = isset($_GET['all']) && $_GET['all'] == '1';

    $sql = 'SELECT b.*, u.full_name AS user_name, u.email AS user_email, l.name AS location_name, l.address AS location_address FROM bookings b
            JOIN users u ON b.user_id = u.id
            JOIN storage_locations l ON b.location_id = l.id';
    $types = '';
    $params = [];
    if (!$all && $userId > 0) {
        $sql .= ' WHERE b.user_id = ?';
        $types = 'i';
        $params[] = $userId;
    }
    $sql .= ' ORDER BY b.created_at DESC, b.id DESC';

    $stmt = $conn->prepare($sql);
    if ($types !== '') $stmt->bind_param($types, ...$params);
    $stmt->execute();
    $res = $stmt->get_result();
    $bookings = [];
    while ($row = $res->fetch_assoc()) {
        $bookings[] = row_to_booking($row);
    }
    $stmt->close();
    respond(true, 'OK', ['bookings' => $bookings]);
}

function handle_create(mysqli $conn): void {
    $data = json_input();
    require_fields($data, ['user_id', 'location_id', 'start_date', 'end_date', 'vehicle_plate', 'vehicle_type']);

    $userId = (int)$data['user_id'];
    $locationId = (int)$data['location_id'];
    $startDate = (int)$data['start_date']; // epoch millis
    $endDate = (int)$data['end_date'];
    $vehiclePlate = trim((string)$data['vehicle_plate']);
    $vehicleType = trim((string)$data['vehicle_type']);

    if ($startDate <= 0 || $endDate <= 0 || $endDate < $startDate) {
        respond(false, 'Invalid date range', [], 400);
    }

    // Transaction: ensure available_slots > 0, decrement, and insert booking
    $conn->begin_transaction();
    try {
        $stmt = $conn->prepare('SELECT available_slots, price_per_day FROM storage_locations WHERE id = ? FOR UPDATE');
        $stmt->bind_param('i', $locationId);
        $stmt->execute();
        $loc = $stmt->get_result()->fetch_assoc();
        $stmt->close();
        if (!$loc) throw new Exception('Location not found');
        if ((int)$loc['available_slots'] <= 0) throw new Exception('No available slot for this location');

        // Compute duration in days (ceil, minimum 1)
        $msPerDay = 86400000;
        $durationMs = $endDate - $startDate;
        $days = (int)ceil($durationMs / $msPerDay);
        if ($days < 1) $days = 1;
        $totalPrice = $days * (float)$loc['price_per_day'];

        $status = 'pending';
        $stmt = $conn->prepare('INSERT INTO bookings (user_id, location_id, start_date, end_date, vehicle_plate, vehicle_type, total_price, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?)');
        $stmt->bind_param('iiiissds', $userId, $locationId, $startDate, $endDate, $vehiclePlate, $vehicleType, $totalPrice, $status);
        if (!$stmt->execute()) throw new Exception('Failed to insert booking: ' . $stmt->error);
        $bookingId = $stmt->insert_id;
        $stmt->close();

        $stmt = $conn->prepare('UPDATE storage_locations SET available_slots = available_slots - 1 WHERE id = ?');
        $stmt->bind_param('i', $locationId);
        if (!$stmt->execute()) throw new Exception('Failed to update slots: ' . $stmt->error);
        $stmt->close();

        $conn->commit();
        respond(true, 'Booking created', [
            'booking_id'  => $bookingId,
            'total_price' => $totalPrice,
            'days'        => $days,
        ], 201);
    } catch (Throwable $e) {
        $conn->rollback();
        respond(false, $e->getMessage(), [], 400);
    }
}

function handle_update_status(mysqli $conn): void {
    $data = json_input();
    $id = isset($data['id']) ? (int)$data['id'] : (isset($_GET['id']) ? (int)$_GET['id'] : 0);
    $status = isset($data['status']) ? (string)$data['status'] : '';
    $allowed = ['pending', 'confirmed', 'completed', 'cancelled'];
    if ($id <= 0 || !in_array($status, $allowed, true)) {
        respond(false, 'id and valid status required', [], 400);
    }

    $conn->begin_transaction();
    try {
        $stmt = $conn->prepare('SELECT status, location_id FROM bookings WHERE id = ? FOR UPDATE');
        $stmt->bind_param('i', $id);
        $stmt->execute();
        $row = $stmt->get_result()->fetch_assoc();
        $stmt->close();
        if (!$row) throw new Exception('Booking not found');

        $prev = $row['status'];
        $locationId = (int)$row['location_id'];

        $stmt = $conn->prepare('UPDATE bookings SET status = ? WHERE id = ?');
        $stmt->bind_param('si', $status, $id);
        if (!$stmt->execute()) throw new Exception('Update failed: ' . $stmt->error);
        $stmt->close();

        // Return slot to pool if transitioning to cancelled from a non-cancelled state
        if ($status === 'cancelled' && $prev !== 'cancelled') {
            $stmt = $conn->prepare('UPDATE storage_locations SET available_slots = LEAST(available_slots + 1, total_slots) WHERE id = ?');
            $stmt->bind_param('i', $locationId);
            $stmt->execute();
            $stmt->close();
        }

        $conn->commit();
        respond(true, 'Status updated');
    } catch (Throwable $e) {
        $conn->rollback();
        respond(false, $e->getMessage(), [], 400);
    }
}

function handle_cancel(mysqli $conn): void {
    $id = isset($_GET['id']) ? (int)$_GET['id'] : 0;
    $userId = isset($_GET['user_id']) ? (int)$_GET['user_id'] : 0;
    if ($id <= 0) respond(false, 'id is required', [], 400);

    $conn->begin_transaction();
    try {
        $stmt = $conn->prepare('SELECT status, location_id, user_id FROM bookings WHERE id = ? FOR UPDATE');
        $stmt->bind_param('i', $id);
        $stmt->execute();
        $row = $stmt->get_result()->fetch_assoc();
        $stmt->close();
        if (!$row) throw new Exception('Booking not found');
        if ($userId > 0 && (int)$row['user_id'] !== $userId) throw new Exception('Not allowed to cancel this booking');
        if ($row['status'] !== 'pending') throw new Exception('Only pending bookings can be cancelled');

        $status = 'cancelled';
        $stmt = $conn->prepare('UPDATE bookings SET status = ? WHERE id = ?');
        $stmt->bind_param('si', $status, $id);
        $stmt->execute();
        $stmt->close();

        $locationId = (int)$row['location_id'];
        $stmt = $conn->prepare('UPDATE storage_locations SET available_slots = LEAST(available_slots + 1, total_slots) WHERE id = ?');
        $stmt->bind_param('i', $locationId);
        $stmt->execute();
        $stmt->close();

        $conn->commit();
        respond(true, 'Booking cancelled');
    } catch (Throwable $e) {
        $conn->rollback();
        respond(false, $e->getMessage(), [], 400);
    }
}

function row_to_booking(array $row): array {
    return [
        'id'               => (int)$row['id'],
        'user_id'          => (int)$row['user_id'],
        'location_id'      => (int)$row['location_id'],
        'start_date'       => (int)$row['start_date'],
        'end_date'         => (int)$row['end_date'],
        'vehicle_plate'    => $row['vehicle_plate'],
        'vehicle_type'     => $row['vehicle_type'],
        'total_price'      => (float)$row['total_price'],
        'status'           => $row['status'],
        'user_name'        => $row['user_name'] ?? '',
        'user_email'       => $row['user_email'] ?? '',
        'location_name'    => $row['location_name'] ?? '',
        'location_address' => $row['location_address'] ?? '',
    ];
}
