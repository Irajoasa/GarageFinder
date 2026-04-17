<?php
require_once __DIR__ . '/helpers.php';

if (method() !== 'POST') {
    respond(false, 'Method not allowed', [], 405);
}

if (!isset($_FILES['image']) || $_FILES['image']['error'] !== UPLOAD_ERR_OK) {
    respond(false, 'No image uploaded', [], 400);
}

$file = $_FILES['image'];
$allowed = ['image/jpeg' => 'jpg', 'image/png' => 'png', 'image/webp' => 'webp'];
$mime = mime_content_type($file['tmp_name']);
if (!isset($allowed[$mime])) {
    respond(false, 'Unsupported image type', [], 400);
}
if ($file['size'] > 5 * 1024 * 1024) {
    respond(false, 'Image too large (max 5MB)', [], 400);
}

$uploadsDir = realpath(__DIR__ . '/..') . '/uploads';
if (!is_dir($uploadsDir)) {
    mkdir($uploadsDir, 0775, true);
}

$ext = $allowed[$mime];
$filename = 'loc_' . time() . '_' . bin2hex(random_bytes(4)) . '.' . $ext;
$target = $uploadsDir . '/' . $filename;

if (!move_uploaded_file($file['tmp_name'], $target)) {
    respond(false, 'Failed to save image', [], 500);
}

// Return a path relative to backend root; the Android app will join it with the base URL.
respond(true, 'Uploaded', ['image_uri' => 'uploads/' . $filename]);
