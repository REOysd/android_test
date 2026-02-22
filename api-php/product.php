<?php
declare(strict_types=1);

require __DIR__ . "/_response.php";
require __DIR__ . "/_db.php";

try {
    $goodsId = isset($_GET["goodsId"]) ? (int)$_GET["goodsId"] : 0;
    if ($goodsId <= 0) {
        send_error("goodsId is required", 400);
    }

    $conn = connect_db();
    $sql = "SELECT g.GoodsID AS id,
                   g.GoodsName AS name,
                   g.PRICE AS unitPrice,
                   g.CostPrice AS costPrice,
                   g.Stock AS stock,
                   g.ImageName AS imageName,
                   c.CategoryID AS categoryId,
                   c.CategoryName AS categoryName,
                   m.MakerID AS makerId,
                   m.MakerName AS makerName,
                   m.MakerURL AS makerUrl
            FROM Goods g
            LEFT JOIN GoodsCategory c ON g.CategoryID = c.CategoryID
            LEFT JOIN Maker m ON g.MakerID = m.MakerID
            WHERE g.GoodsID = ?
            LIMIT 1";
    $stmt = mysqli_prepare($conn, $sql);
    if (!$stmt) {
        throw new RuntimeException(mysqli_error($conn));
    }
    mysqli_stmt_bind_param($stmt, "i", $goodsId);
    if (!mysqli_stmt_execute($stmt)) {
        throw new RuntimeException(mysqli_stmt_error($stmt));
    }
    $res = mysqli_stmt_get_result($stmt);
    if (!$res) {
        throw new RuntimeException(mysqli_stmt_error($stmt));
    }
    $row = mysqli_fetch_assoc($res);
    mysqli_free_result($res);
    mysqli_close($conn);

    if (!$row) {
        send_error("not found", 404);
    }

    $payload = [
        "id" => (int)$row["id"],
        "name" => $row["name"],
        "unitPrice" => (int)$row["unitPrice"],
        "costPrice" => (int)$row["costPrice"],
        "stock" => (int)$row["stock"],
        "imageName" => $row["imageName"],
        "category" => [
            "id" => $row["categoryId"] !== null ? (int)$row["categoryId"] : null,
            "name" => $row["categoryName"],
        ],
        "maker" => [
            "id" => $row["makerId"] !== null ? (int)$row["makerId"] : null,
            "name" => $row["makerName"],
            "url" => $row["makerUrl"],
        ],
    ];

    send_json($payload);
} catch (Throwable $e) {
    send_error($e->getMessage(), 500);
}
