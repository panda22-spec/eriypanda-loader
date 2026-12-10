<?php
// Contoh endpoint verify untuk Panda Admin.
// Pasang sebagai verify.php di root host, bersama keys.example.json -> keys.json.
header('Content-Type: application/json; charset=utf-8');

function fail(string $message, string $status = 'invalid'): void {
    echo json_encode(['status' => $status, 'message' => $message]);
    exit;
}

$key = trim($_GET['key'] ?? '');
if ($key === '') fail('Key kosong');

$store = __DIR__ . '/keys.json';
if (!is_file($store)) fail('Layanan kunci belum siap', 'error');

$rows = json_decode(file_get_contents($store), true);
if (!is_array($rows)) fail('Layanan kunci belum siap', 'error');

$row = null;
foreach ($rows as $code => $data) {
    if (is_string($code) && hash_equals($code, $key)) {
        $row = $data;
        break;
    }
}
if ($row === null) fail('Kunci tidak ditemukan');

if (array_key_exists('active', $row) && $row['active'] === false) {
    fail('Kunci sedang nonaktif', 'inactive');
}

$expiryText = trim((string)($row['expiry'] ?? ''));
if ($expiryText !== '') {
    $expiry = strtotime($expiryText);
    if ($expiry !== false && $expiry < time()) {
        fail('Kunci sudah kedaluwarsa.', 'expired');
    }
}

$boundDevice = trim((string)($row['device'] ?? ''));
$sentDevice = trim((string)($_GET['device'] ?? ''));
if ($boundDevice !== '' && $sentDevice !== '' && $boundDevice !== $sentDevice) {
    fail('Kunci terikat perangkat lain.', 'device');
}

echo json_encode([
    'status' => 'valid',
    'message' => 'OK',
    'name' => $row['name'] ?? '',
    'expiry' => $expiryText,
    'device' => $boundDevice,
    'active' => true,
]);
