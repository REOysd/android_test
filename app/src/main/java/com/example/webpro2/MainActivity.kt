package com.example.webpro2

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Badge
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.webpro2.ui.theme.Webpro2Theme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Webpro2Theme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    AppRoot(modifier = Modifier.padding(innerPadding))
                }
            }
        }
    }
}

private data class Category(val id: Int, val name: String)

private data class ProductSummary(val id: Int, val name: String, val unitPrice: String, val stock: Int)

private data class ProductDetail(
    val id: Int,
    val name: String,
    val unitPrice: String,
    val costPrice: Int,
    val stock: Int,
    val imageName: String?,
    val categoryName: String?,
    val makerName: String?,
    val makerUrl: String?
)

private sealed interface Screen {
    data object Home : Screen
    data object Categories : Screen
    data class Products(val categoryId: Int?, val categoryName: String?) : Screen
    data class ProductDetailScreen(
        val goodsId: Int,
        val backCategoryId: Int?,
        val backCategoryName: String?
    ) : Screen
}

@Composable
fun AppRoot(modifier: Modifier = Modifier) {
    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var categoriesState by remember { mutableStateOf(UiState(emptyList<Category>())) }
    var productsState by remember { mutableStateOf(UiState(emptyList<ProductSummary>())) }
    var detailState by remember { mutableStateOf(UiState<ProductDetail?>(null)) }
    var isStockUpdating by remember { mutableStateOf(false) }
    var stockUpdateMessage by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    val apiBaseUrl = remember { BASE_URL.trimEnd('/') + "/api-php" }
    val imageBaseUrl = remember { BASE_URL.trimEnd('/') + "/api-php/goodsImg" }

    LaunchedEffect(screen, apiBaseUrl) {
        when (val current = screen) {
            Screen.Categories -> {
                categoriesState = UiState(emptyList(), isLoading = true)
                categoriesState = runCatching { fetchCategories(apiBaseUrl) }
                    .fold(
                        onSuccess = { UiState(data = it) },
                        onFailure = { UiState(emptyList(), error = it.message ?: "カテゴリ取得に失敗しました") }
                    )
            }
            is Screen.Products -> {
                productsState = UiState(emptyList(), isLoading = true)
                productsState = runCatching { fetchProducts(apiBaseUrl, current.categoryId) }
                    .fold(
                        onSuccess = { UiState(data = it) },
                        onFailure = { UiState(emptyList(), error = it.message ?: "商品取得に失敗しました") }
                    )
            }
            is Screen.ProductDetailScreen -> {
                detailState = UiState(null, isLoading = true)
                detailState = runCatching { fetchProductDetail(apiBaseUrl, current.goodsId) }
                    .fold(
                        onSuccess = { UiState(data = it) },
                        onFailure = { UiState(null, error = it.message ?: "商品詳細の取得に失敗しました") }
                    )
                stockUpdateMessage = null
            }
            Screen.Home -> Unit
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFFF7F8FA), Color(0xFFEAF1F6))
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0x662CA9BC), Color.Transparent),
                            radius = 320f
                        )
                    )
                    .align(Alignment.TopEnd)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (val current = screen) {
                    Screen.Home -> HomeScreen(
                        onOpenCategories = { screen = Screen.Categories },
                        onOpenProducts = { screen = Screen.Products(null, null) }
                    )
                    Screen.Categories -> CategoryListScreen(
                        state = categoriesState,
                        onBack = { screen = Screen.Home },
                        onSelectCategory = { category ->
                            screen = Screen.Products(category.id, category.name)
                        }
                    )
                    is Screen.Products -> ProductListScreen(
                        title = current.categoryName?.let { "商品一覧 - $it" } ?: "商品一覧",
                        state = productsState,
                        onBack = { screen = Screen.Home },
                        onSelectProduct = { goodsId ->
                            screen = Screen.ProductDetailScreen(goodsId, current.categoryId, current.categoryName)
                        }
                    )
                    is Screen.ProductDetailScreen -> ProductDetailScreen(
                        state = detailState,
                        imageBaseUrl = imageBaseUrl,
                        isStockUpdating = isStockUpdating,
                        stockUpdateMessage = stockUpdateMessage,
                        onBack = { screen = Screen.Products(current.backCategoryId, current.backCategoryName) },
                        onUpdateStock = { goodsId, newStock ->
                            scope.launch {
                                isStockUpdating = true
                                stockUpdateMessage = null
                                val result = runCatching { updateStock(apiBaseUrl, goodsId, newStock) }
                                isStockUpdating = false
                                result.fold(
                                    onSuccess = {
                                        stockUpdateMessage = "在庫を更新しました"
                                        detailState = detailState.copy(
                                            data = detailState.data?.copy(stock = it)
                                        )
                                    },
                                    onFailure = {
                                        stockUpdateMessage = it.message ?: "在庫更新に失敗しました"
                                    }
                                )
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    onOpenCategories: () -> Unit,
    onOpenProducts: () -> Unit
) {
    Header()
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0E4D92)),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "スマートに検索・管理",
                color = Color.White,
                style = TextStyle(
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(color = Color(0x66000000), blurRadius = 8f)
                )
            )
            Text(
                text = "カテゴリと在庫をひと目で確認",
                color = Color.White.copy(alpha = 0.9f)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Badge(
                    containerColor = Color(0xFF20C997),
                    contentColor = Color.White
                ) { Text("LIVE") }
                Badge(
                    containerColor = Color(0xFFFA5252),
                    contentColor = Color.White
                ) { Text("STOCK") }
            }
        }
    }
    Button(
        onClick = onOpenCategories,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text("カテゴリー一覧")
    }
    Button(
        onClick = onOpenProducts,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp),
        shape = RoundedCornerShape(18.dp)
    ) {
        Text("商品一覧")
    }
}

@Composable
private fun Header() {
    val gradient = Brush.horizontalGradient(
        listOf(Color(0xFF0E4D92), Color(0xFF0BA9B2))
    )
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .background(gradient)
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = "WP", color = Color.White, fontWeight = FontWeight.Bold)
                }
                Column {
                    Text(
                        text = "WebPro Market",
                        color = Color.White,
                        style = TextStyle(
                            fontSize = 22.sp,
                            fontWeight = FontWeight.SemiBold,
                            shadow = Shadow(color = Color(0x66000000), blurRadius = 8f)
                        )
                    )
                    Text(text = "カテゴリ・商品・在庫管理", color = Color.White.copy(alpha = 0.9f))
                }
            }
        }
    }
}

@Composable
private fun CategoryListScreen(
    state: UiState<List<Category>>,
    onBack: () -> Unit,
    onSelectCategory: (Category) -> Unit
) {
    ScreenTitle(title = "カテゴリー一覧", onBack = onBack)
    when {
        state.isLoading -> {
            LoadingBlock()
        }
        state.error != null -> {
            ErrorBlock(state.error)
        }
        else -> {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.data) { category ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectCategory(category) }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(text = category.name, style = MaterialTheme.typography.titleMedium)
                                Text(text = "在庫情報へ", color = Color(0xFF64748B))
                            }
                            Text(text = "→", color = MaterialTheme.colorScheme.primary, fontSize = 18.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductListScreen(
    title: String,
    state: UiState<List<ProductSummary>>,
    onBack: () -> Unit,
    onSelectProduct: (Int) -> Unit
) {
    ScreenTitle(title = title, onBack = onBack)
    when {
        state.isLoading -> {
            LoadingBlock()
        }
        state.error != null -> {
            ErrorBlock(state.error)
        }
        else -> {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(state.data) { product ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = product.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = "単価: ${product.unitPrice}円")
                                Text(text = "在庫: ${product.stock}", fontWeight = FontWeight.SemiBold)
                            }
                            TextButton(onClick = { onSelectProduct(product.id) }) {
                                Text("詳細を見る")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductDetailScreen(
    state: UiState<ProductDetail?>,
    imageBaseUrl: String,
    isStockUpdating: Boolean,
    stockUpdateMessage: String?,
    onBack: () -> Unit,
    onUpdateStock: (Int, Int) -> Unit
) {
    ScreenTitle(title = "商品詳細", onBack = onBack)
    when {
        state.isLoading -> {
            LoadingBlock()
        }
        state.error != null -> {
            ErrorBlock(state.error)
        }
        state.data == null -> {
            ErrorBlock("データがありません")
        }
        else -> {
            val detail = state.data
            var stockInput by remember(detail) { mutableStateOf(detail.stock.toString()) }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(text = detail.name, style = MaterialTheme.typography.titleLarge)
                    if (!detail.imageName.isNullOrBlank()) {
                        AsyncImage(
                            model = "$imageBaseUrl/${detail.imageName}",
                            contentDescription = detail.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(210.dp)
                                .background(Color(0xFFF1F5F9), RoundedCornerShape(16.dp))
                        )
                    }
                    InfoRow(label = "カテゴリ", value = detail.categoryName ?: "未設定")
                    InfoRow(label = "メーカー", value = detail.makerName ?: "未設定")
                    if (!detail.makerUrl.isNullOrBlank()) {
                        Text(text = detail.makerUrl, color = MaterialTheme.colorScheme.primary)
                    }
                    InfoRow(label = "単価", value = "${detail.unitPrice}円")
                    InfoRow(label = "仕入価格", value = "${detail.costPrice}円")
                    InfoRow(label = "在庫", value = detail.stock.toString())
                }
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(text = "在庫数の更新", fontWeight = FontWeight.SemiBold)
                    OutlinedTextField(
                        value = stockInput,
                        onValueChange = { stockInput = it.filter { c -> c.isDigit() } },
                        label = { Text("新しい在庫数") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(
                        onClick = {
                            val value = stockInput.toIntOrNull()
                            if (value != null) {
                                onUpdateStock(detail.id, value)
                            }
                        },
                        enabled = !isStockUpdating
                    ) {
                        Text(if (isStockUpdating) "更新中..." else "在庫を更新")
                    }
                    if (stockUpdateMessage != null) {
                        Text(text = stockUpdateMessage)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenTitle(title: String, onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.headlineSmall)
        OutlinedButton(onClick = onBack) {
            Text("戻る")
        }
    }
}

@Composable
private fun LoadingBlock() {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        CircularProgressIndicator()
        Text("読み込み中...")
    }
}

@Composable
private fun ErrorBlock(message: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(12.dp),
            color = MaterialTheme.colorScheme.onErrorContainer
        )
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(text = value, fontWeight = FontWeight.SemiBold)
    }
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Webpro2Theme {
        Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
            AppRoot(modifier = Modifier.padding(innerPadding))
        }
    }
}

private data class UiState<T>(
    val data: T,
    val isLoading: Boolean = false,
    val error: String? = null
)

private const val BASE_URL = "http://ec2-54-166-99-99.compute-1.amazonaws.com"

private suspend fun fetchCategories(apiBaseUrl: String): List<Category> = withContext(Dispatchers.IO) {
    val response = httpGet("$apiBaseUrl/categories.php")
    val json = JSONArray(response)
    val list = ArrayList<Category>(json.length())
    for (i in 0 until json.length()) {
        val obj = json.getJSONObject(i)
        list.add(
            Category(
                id = obj.getInt("id"),
                name = obj.getString("name")
            )
        )
    }
    list
}

private suspend fun fetchProducts(apiBaseUrl: String, categoryId: Int?): List<ProductSummary> = withContext(Dispatchers.IO) {
    val url = if (categoryId == null) {
        "$apiBaseUrl/products.php"
    } else {
        "$apiBaseUrl/products.php?categoryId=$categoryId"
    }
    val response = httpGet(url)
    val json = JSONArray(response)
    val list = ArrayList<ProductSummary>(json.length())
    for (i in 0 until json.length()) {
        val obj = json.getJSONObject(i)
        list.add(
            ProductSummary(
                id = obj.getInt("id"),
                name = obj.getString("name"),
                unitPrice = obj.getString("unitPrice"),
                stock = obj.getInt("stock")
            )
        )
    }
    list
}

private suspend fun fetchProductDetail(apiBaseUrl: String, goodsId: Int): ProductDetail = withContext(Dispatchers.IO) {
    val response = httpGet("$apiBaseUrl/product.php?goodsId=$goodsId")
    val json = JSONObject(response)
    val category = json.getJSONObject("category")
    val maker = json.getJSONObject("maker")
    ProductDetail(
        id = json.getInt("id"),
        name = json.getString("name"),
        unitPrice = json.getString("unitPrice"),
        costPrice = json.getInt("costPrice"),
        stock = json.getInt("stock"),
        imageName = json.optString("imageName", null),
        categoryName = category.optString("name", null),
        makerName = maker.optString("name", null),
        makerUrl = maker.optString("url", null)
    )
}

private suspend fun updateStock(apiBaseUrl: String, goodsId: Int, stock: Int): Int = withContext(Dispatchers.IO) {
    val payload = JSONObject()
        .put("goodsId", goodsId)
        .put("stock", stock)
    val response = httpPostJson("$apiBaseUrl/stock_update.php", payload.toString())
    val json = JSONObject(response)
    json.getInt("stock")
}

private fun httpGet(url: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "GET"
        connection.connectTimeout = 7000
        connection.readTimeout = 7000
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) {
            throw RuntimeException("HTTP $code: $body")
        }
        body
    } finally {
        connection.disconnect()
    }
}

private fun httpPostJson(url: String, jsonBody: String): String {
    val connection = URL(url).openConnection() as HttpURLConnection
    return try {
        connection.requestMethod = "POST"
        connection.doOutput = true
        connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
        connection.connectTimeout = 7000
        connection.readTimeout = 7000
        connection.outputStream.use { it.write(jsonBody.toByteArray()) }
        val code = connection.responseCode
        val stream = if (code in 200..299) connection.inputStream else connection.errorStream
        val body = stream.bufferedReader().use { it.readText() }
        if (code !in 200..299) {
            throw RuntimeException("HTTP $code: $body")
        }
        body
    } finally {
        connection.disconnect()
    }
}
