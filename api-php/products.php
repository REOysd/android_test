<?php
declare(strict_types=1);

require __DIR__ . "/_response.php";
require __DIR__ . "/_db.php";

try {
    $conn = connect_db();
    $categoryId = isset($_GET["categoryId"]) ? trim((string)$_GET["categoryId"]) : "";

    // 在庫条件は常に適用
    $where = ["Stock > 0"];
    $params = [];
    $types = "";

    // カテゴリーIDが指定されている場合は追加
    if ($categoryId !== "" && $categoryId !== null) {
        $where[] = "CategoryID = ?";
        $params[] = (int)$categoryId;
        $types .= "i";
    }

    $sql = "SELECT GoodsID AS id, GoodsName AS name, PRICE AS unitPrice, Stock AS stock
            FROM Goods
            WHERE " . implode(" AND ", $where) . "
            ORDER BY GoodsName";

    if (count($params) === 0) {
        $res = mysqli_query($conn, $sql);
        if (!$res) {
            throw new RuntimeException(mysqli_error($conn));
        }
    } else {
        $stmt = mysqli_prepare($conn, $sql);
        if (!$stmt) {
            throw new RuntimeException(mysqli_error($conn));
        }
        mysqli_stmt_bind_param($stmt, $types, ...$params);
        if (!mysqli_stmt_execute($stmt)) {
            throw new RuntimeException(mysqli_stmt_error($stmt));
        }
        $res = mysqli_stmt_get_result($stmt);
        if (!$res) {
            throw new RuntimeException(mysqli_stmt_error($stmt));
        }
    }

    $rows = [];
    while ($row = mysqli_fetch_assoc($res)) {
        $rows[] = [
            "id" => (int)$row["id"],
            "name" => $row["name"],
            "unitPrice" => (int)$row["unitPrice"],
            "stock" => (int)$row["stock"],
        ];
    }
    mysqli_free_result($res);
    mysqli_close($conn);
    send_json($rows);
} catch (Throwable $e) {
    send_error($e->getMessage(), 500);
}
