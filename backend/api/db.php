<?php
// Database connection helper.
// Edit these values to match your XAMPP / MySQL setup.

define('DB_HOST', '127.0.0.1');
define('DB_PORT', 3306);
define('DB_NAME', 'garagefinder');
define('DB_USER', 'root');
define('DB_PASS', '');

function db(): mysqli {
    static $conn = null;
    if ($conn === null) {
        $conn = @new mysqli(DB_HOST, DB_USER, DB_PASS, DB_NAME, DB_PORT);
        if ($conn->connect_error) {
            http_response_code(500);
            header('Content-Type: application/json');
            echo json_encode([
                'success' => false,
                'message' => 'Database connection failed: ' . $conn->connect_error,
            ]);
            exit;
        }
        $conn->set_charset('utf8mb4');
    }
    return $conn;
}
