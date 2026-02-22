<?php
declare(strict_types=1);

require __DIR__ . "/_response.php";
require __DIR__ . "/_db.php";

try {
    $conn = connect_db();
    $sql = "SELECT CategoryID AS id, CategoryName AS name
            FROM GoodsCategory
            ORDER BY CategoryID";
    $res = mysqli_query($conn, $sql);
    if (!$res) {
        throw new RuntimeException(mysqli_error($conn));
    }
    $rows = [];
    while ($row = mysqli_fetch_assoc($res)) {
        $rows[] = [
            "id" => (int)$row["id"],
            "name" => $row["name"],
        ];
    }
    mysqli_free_result($res);
    mysqli_close($conn);
    send_json($rows);
} catch (Throwable $e) {
    send_error($e->getMessage(), 500);
}
