<?php
declare(strict_types=1);

require __DIR__ . "/_response.php";
require __DIR__ . "/_db.php";

function read_json_body(): array
{
    $raw = file_get_contents("php://input");
    if ($raw === false || trim($raw) === "") {
        return [];
    }
    $data = json_decode($raw, true);
    return is_array($data) ? $data : [];
}

try {
    $body = read_json_body();
    $goodsId = isset($body["goodsId"]) ? (int)$body["goodsId"] : (isset($_POST["goodsId"]) ? (int)$_POST["goodsId"] : 0);
    $stock = isset($body["stock"]) ? (int)$body["stock"] : (isset($_POST["stock"]) ? (int)$_POST["stock"] : -1);

    if ($goodsId <= 0) {
        send_error("goodsId is required", 400);
    }
    if ($stock < 0) {
        send_error("stock must be >= 0", 400);
    }

    $conn = connect_db();
    $stmt = mysqli_prepare($conn, "UPDATE Goods SET Stock = ? WHERE GoodsID = ?");
    if (!$stmt) {
        throw new RuntimeException(mysqli_error($conn));
    }
    mysqli_stmt_bind_param($stmt, "ii", $stock, $goodsId);
    if (!mysqli_stmt_execute($stmt)) {
        throw new RuntimeException(mysqli_stmt_error($stmt));
    }
    $affected = mysqli_stmt_affected_rows($stmt);
    mysqli_stmt_close($stmt);

    $res = mysqli_query($conn, "SELECT GoodsID AS id, Stock AS stock FROM Goods WHERE GoodsID = " . (int)$goodsId . " LIMIT 1");
    if (!$res) {
        throw new RuntimeException(mysqli_error($conn));
    }
    $row = mysqli_fetch_assoc($res);
    mysqli_free_result($res);
    mysqli_close($conn);

    if (!$row) {
        send_error("not found", 404);
    }

    send_json([
        "id" => (int)$row["id"],
        "stock" => (int)$row["stock"],
    ]);
} catch (Throwable $e) {
    send_error($e->getMessage(), 500);
}
