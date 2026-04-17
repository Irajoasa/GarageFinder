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
        handle_update($conn);
        break;
    case 'DELETE':
        handle_delete($conn);
        break;
    default:
        respond(false, 'Method not allowed', [], 405);
}

function handle_list(mysqli $conn): void {
    $id = isset($_GET['id']) ? (int)$_GET['id'] : 0;
    if ($id > 0) {
        $stmt = $conn->prepare('SELECT * FROM storage_locations WHERE id = ?');
        $stmt->bind_param('i', $id);
        $stmt->execute();
        $row = $stmt->get_result()->fetch_assoc();
        $stmt->close();
        if (!$row) respond(false, 'Location not found', [], 404);
        respond(true, 'OK', ['location' => row_to_location($row)]);
    }

    $search = trim((string)($_GET['search'] ?? ''));
    $minPrice = isset($_GET['min_price']) ? (float)$_GET['min_price'] : null;
    $maxPrice = isset($_GET['max_price']) ? (float)$_GET['max_price'] : null;

    $sql = 'SELECT * FROM storage_locations WHERE 1=1';
    $types = '';
    $params = [];
    if ($search !== '') {
        $sql .= ' AND name LIKE ?';
        $types .= 's';
        $params[] = '%' . $search . '%';
    }
    if ($minPrice !== null) {
        $sql .= ' AND price_per_day >= ?';
        $types .= 'd';
        $params[] = $minPrice;
    }
    if ($maxPrice !== null) {
        $sql .= ' AND price_per_day <= ?';
        $types .= 'd';
        $params[] = $maxPrice;
    }
    $sql .= ' ORDER BY id DESC';

    $stmt = $conn->prepare($sql);
    if ($types !== '') {
        $stmt->bind_param($types, ...$params);
    }
    $stmt->execute();
    $res = $stmt->get_result();
    $locations = [];
    while ($row = $res->fetch_assoc()) {
        $locations[] = row_to_location($row);
    }
    $stmt->close();

    respond(true, 'OK', ['locations' => $locations]);
}

function handle_create(mysqli $conn): void {
    $data = json_input();
    require_fields($data, ['name', 'address', 'total_slots', 'price_per_day']);

    $name = trim((string)$data['name']);
    $address = trim((string)$data['address']);
    $totalSlots = (int)$data['total_slots'];
    $availableSlots = isset($data['available_slots']) ? (int)$data['available_slots'] : $totalSlots;
    $pricePerDay = (float)$data['price_per_day'];
    $description = isset($data['description']) ? (string)$data['description'] : '';
    $imageUri = isset($data['image_uri']) ? (string)$data['image_uri'] : '';

    if ($totalSlots < 0 || $pricePerDay < 0) {
        respond(false, 'Slots and price must be non-negative', [], 400);
    }
    if ($availableSlots < 0 || $availableSlots > $totalSlots) {
        respond(false, 'Available slots must be between 0 and total slots', [], 400);
    }

    $stmt = $conn->prepare('INSERT INTO storage_locations (name, address, total_slots, available_slots, price_per_day, description, image_uri) VALUES (?, ?, ?, ?, ?, ?, ?)');
    $stmt->bind_param('ssiidss', $name, $address, $totalSlots, $availableSlots, $pricePerDay, $description, $imageUri);
    if (!$stmt->execute()) {
        $err = $stmt->error;
        $stmt->close();
        respond(false, 'Failed to create location: ' . $err, [], 500);
    }
    $newId = $stmt->insert_id;
    $stmt->close();
    respond(true, 'Location created', ['id' => $newId], 201);
}

function handle_update(mysqli $conn): void {
    $data = json_input();
    $id = isset($data['id']) ? (int)$data['id'] : (isset($_GET['id']) ? (int)$_GET['id'] : 0);
    if ($id <= 0) respond(false, 'id is required', [], 400);

    require_fields($data, ['name', 'address', 'total_slots', 'price_per_day']);
    $name = trim((string)$data['name']);
    $address = trim((string)$data['address']);
    $totalSlots = (int)$data['total_slots'];
    $pricePerDay = (float)$data['price_per_day'];
    $description = isset($data['description']) ? (string)$data['description'] : '';
    $imageUri = isset($data['image_uri']) ? (string)$data['image_uri'] : '';

    // Fetch existing to adjust available_slots safely
    $stmt = $conn->prepare('SELECT total_slots, available_slots FROM storage_locations WHERE id = ?');
    $stmt->bind_param('i', $id);
    $stmt->execute();
    $existing = $stmt->get_result()->fetch_assoc();
    $stmt->close();
    if (!$existing) respond(false, 'Location not found', [], 404);

    $diff = $totalSlots - (int)$existing['total_slots'];
    $newAvail = (int)$existing['available_slots'] + $diff;
    if (isset($data['available_slots'])) {
        $newAvail = (int)$data['available_slots'];
    }
    if ($newAvail < 0) $newAvail = 0;
    if ($newAvail > $totalSlots) $newAvail = $totalSlots;

    $stmt = $conn->prepare('UPDATE storage_locations SET name=?, address=?, total_slots=?, available_slots=?, price_per_day=?, description=?, image_uri=? WHERE id=?');
    $stmt->bind_param('ssiidssi', $name, $address, $totalSlots, $newAvail, $pricePerDay, $description, $imageUri, $id);
    if (!$stmt->execute()) {
        $err = $stmt->error;
        $stmt->close();
        respond(false, 'Failed to update: ' . $err, [], 500);
    }
    $stmt->close();
    respond(true, 'Location updated');
}

function handle_delete(mysqli $conn): void {
    $id = isset($_GET['id']) ? (int)$_GET['id'] : 0;
    if ($id <= 0) {
        $data = json_input();
        $id = isset($data['id']) ? (int)$data['id'] : 0;
    }
    if ($id <= 0) respond(false, 'id is required', [], 400);
    $stmt = $conn->prepare('DELETE FROM storage_locations WHERE id = ?');
    $stmt->bind_param('i', $id);
    if (!$stmt->execute()) {
        $err = $stmt->error;
        $stmt->close();
        respond(false, 'Failed to delete: ' . $err, [], 500);
    }
    $stmt->close();
    respond(true, 'Location deleted');
}

function row_to_location(array $row): array {
    return [
        'id'              => (int)$row['id'],
        'name'            => $row['name'],
        'address'         => $row['address'],
        'total_slots'     => (int)$row['total_slots'],
        'available_slots' => (int)$row['available_slots'],
        'price_per_day'   => (float)$row['price_per_day'],
        'description'     => $row['description'] ?? '',
        'image_uri'       => $row['image_uri'] ?? '',
    ];
}
