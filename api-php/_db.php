<?php
declare(strict_types=1);

require_once __DIR__ . "/db_config.php";

function connect_db(): mysqli
{
    mysqli_report(MYSQLI_REPORT_OFF);
    $conn = @mysqli_connect(DB_HOST, DB_USER, DB_PASS, DB_NAME, DB_PORT);
    if (!$conn) {
        throw new RuntimeException(
            mysqli_connect_error() . " (host=" . DB_HOST . " port=" . DB_PORT . ")"
        );
    }
    mysqli_set_charset($conn, 'utf8mb4');
    return $conn;
}
