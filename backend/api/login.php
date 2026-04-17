<?php
require_once __DIR__ . '/db.php';
require_once __DIR__ . '/helpers.php';

if (method() !== 'POST') {
    respond(false, 'Method not allowed', [], 405);
}

$data = json_input();
require_fields($data, ['email', 'password']);

$email = trim((string)$data['email']);
$password = (string)$data['password'];

$conn = db();
$stmt = $conn->prepare('SELECT id, email, password, full_name, phone, role FROM users WHERE email = ?');
$stmt->bind_param('s', $email);
$stmt->execute();
$res = $stmt->get_result();
$row = $res->fetch_assoc();
$stmt->close();

if (!$row) {
    respond(false, 'Invalid email or password', [], 401);
}
if (!password_verify($password, $row['password'])) {
    respond(false, 'Invalid email or password', [], 401);
}

respond(true, 'Login successful', [
    'user' => [
        'id' => (int)$row['id'],
        'email' => $row['email'],
        'full_name' => $row['full_name'],
        'phone' => $row['phone'],
        'role' => $row['role'],
    ],
]);
