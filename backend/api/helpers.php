<?php
// Small helpers for JSON input/output and validation.

header('Content-Type: application/json; charset=utf-8');
header('Access-Control-Allow-Origin: *');
header('Access-Control-Allow-Methods: GET, POST, PUT, DELETE, OPTIONS');
header('Access-Control-Allow-Headers: Content-Type, Authorization');

if ($_SERVER['REQUEST_METHOD'] === 'OPTIONS') {
    http_response_code(204);
    exit;
}

function json_input(): array {
    $raw = file_get_contents('php://input');
    if ($raw === false || $raw === '') {
        return $_POST ?? [];
    }
    $data = json_decode($raw, true);
    return is_array($data) ? $data : [];
}

function respond(bool $success, string $message, array $extra = [], int $statusCode = 200): void {
    http_response_code($statusCode);
    echo json_encode(array_merge([
        'success' => $success,
        'message' => $message,
    ], $extra));
    exit;
}

function require_fields(array $data, array $fields): void {
    foreach ($fields as $f) {
        if (!isset($data[$f]) || (is_string($data[$f]) && trim($data[$f]) === '')) {
            respond(false, "Field '$f' is required", [], 400);
        }
    }
}

function method(): string {
    $m = strtoupper($_SERVER['REQUEST_METHOD'] ?? 'GET');
    // Allow method override via _method field (for environments that block PUT/DELETE)
    $override = $_POST['_method'] ?? ($_GET['_method'] ?? null);
    if ($override) $m = strtoupper($override);
    return $m;
}
