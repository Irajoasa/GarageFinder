<?php
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/helpers.php';

if (method() !== 'POST') {
    respond(false, 'Method not allowed', [], 405);
}

$data = json_input();
require_fields($data, ['email', 'password', 'full_name', 'phone']);

$email = trim((string)$data['email']);
$password = (string)$data['password'];
$fullName = trim((string)$data['full_name']);
$phone = trim((string)$data['phone']);

if (!filter_var($email, FILTER_VALIDATE_EMAIL)) {
    respond(false, 'Invalid email format', [], 400);
}
if (strlen($password) < 6) {
    respond(false, 'Password must be at least 6 characters', [], 400);
}
if (!preg_match('/^[0-9+\-\s()]{6,20}$/', $phone)) {
    respond(false, 'Invalid phone number', [], 400);
}

$conn = db();
$stmt = $conn->prepare('SELECT id FROM users WHERE email = ?');
$stmt->bind_param('s', $email);
$stmt->execute();
$stmt->store_result();
if ($stmt->num_rows > 0) {
    $stmt->close();
    respond(false, 'Email is already registered', [], 409);
}
$stmt->close();

$hash = password_hash($password, PASSWORD_BCRYPT);
$role = 'customer';

$stmt = $conn->prepare('INSERT INTO users (email, password, full_name, phone, role) VALUES (?, ?, ?, ?, ?)');
$stmt->bind_param('sssss', $email, $hash, $fullName, $phone, $role);
if (!$stmt->execute()) {
    $err = $stmt->error;
    $stmt->close();
    respond(false, 'Failed to register: ' . $err, [], 500);
}
$newId = $stmt->insert_id;
$stmt->close();

respond(true, 'Registration successful', [
    'user' => [
        'id' => $newId,
        'email' => $email,
        'full_name' => $fullName,
        'phone' => $phone,
        'role' => $role,
    ],
], 201);
