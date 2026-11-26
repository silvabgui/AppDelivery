package com.exemplo.delivery

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme { App() } }
    }
}

@Composable
fun App() {
    var user by remember { mutableStateOf<AppUser?>(null) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        FirebaseAuth.getInstance().currentUser?.let {
            user = runCatching { Repo.getUser(it.uid) }.getOrNull()
        }
        loading = false
    }

    val u = user
    val logout = { Repo.logout(); user = null }
    Surface(Modifier.fillMaxSize()) {
        when {
            loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
            u == null -> AuthScreen { user = it }
            u.role == "CLIENTE" -> ClientScreen(u, logout)
            else -> RestaurantScreen(u, logout)
        }
    }
}

@Composable
fun AuthScreen(onLogged: (AppUser) -> Unit) {
    var isLogin by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var pass by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("CLIENTE") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.Center) {
        Text(if (isLogin) "Entrar" else "Criar conta", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))

        if (!isLogin) {
            OutlinedTextField(name, { name = it }, label = { Text("Nome") }, modifier = Modifier.fillMaxWidth())
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(role == "CLIENTE", { role = "CLIENTE" }); Text("Cliente")
                Spacer(Modifier.width(16.dp))
                RadioButton(role == "RESTAURANTE", { role = "RESTAURANTE" }); Text("Restaurante")
            }
        }
        OutlinedTextField(email, { email = it }, label = { Text("E-mail") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(
            pass, { pass = it }, label = { Text("Senha (mín. 6)") },
            visualTransformation = PasswordVisualTransformation(), modifier = Modifier.fillMaxWidth()
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                scope.launch {
                    try {
                        error = null
                        onLogged(
                            if (isLogin) Repo.login(email.trim(), pass)
                            else Repo.register(name.trim(), email.trim(), pass, role)
                        )
                    } catch (e: Exception) { error = e.message }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (isLogin) "Entrar" else "Cadastrar") }
        TextButton({ isLogin = !isLogin; error = null }) {
            Text(if (isLogin) "Não tem conta? Cadastre-se" else "Já tem conta? Entrar")
        }
    }
}
@Composable
fun ClientScreen(user: AppUser, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    var restaurant by remember { mutableStateOf<AppUser?>(null) }

    Column(Modifier.fillMaxSize()) {
        TopBar("Olá, ${user.name}", onLogout)
        TabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Restaurantes") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Meus pedidos") })
        }
        if (tab == 0) {
            val r = restaurant
            if (r == null) RestaurantList { restaurant = it }
            else MenuScreen(user, r) { restaurant = null }
        } else {
            OrdersList(load = { Repo.clientOrders(user.uid) }, isRestaurant = false)
        }
    }
}

@Composable
fun RestaurantList(onPick: (AppUser) -> Unit) {
    var list by remember { mutableStateOf<List<AppUser>>(emptyList()) }
    LaunchedEffect(Unit) { list = runCatching { Repo.restaurants() }.getOrDefault(emptyList()) }
    LazyColumn(Modifier.padding(16.dp)) {
        items(list) { r ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onPick(r) }) {
                Text(r.name, Modifier.padding(16.dp), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
fun MenuScreen(user: AppUser, rest: AppUser, onBack: () -> Unit) {
    var menu by remember { mutableStateOf<List<Product>>(emptyList()) }
    val cart = remember { mutableStateMapOf<String, Int>() }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(rest.uid) { menu = runCatching { Repo.products(rest.uid) }.getOrDefault(emptyList()) }
    val total = menu.sumOf { (cart[it.id] ?: 0) * it.price }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        TextButton(onBack) { Text("← Voltar") }
        Text(rest.name, style = MaterialTheme.typography.titleLarge)
        LazyColumn(Modifier.weight(1f)) {
            items(menu) { p ->
                Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleMedium)
                        Text(p.description)
                        Text("R$ %.2f".format(p.price))
                    }
                    OutlinedButton({ val q = cart[p.id] ?: 0; if (q > 0) cart[p.id] = q - 1 }) { Text("-") }
                    Text("${cart[p.id] ?: 0}", Modifier.padding(8.dp))
                    Button({ cart[p.id] = (cart[p.id] ?: 0) + 1 }) { Text("+") }
                }
            }
        }
        msg?.let { Text(it) }
        Button(
            enabled = total > 0,
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    try {
                        val items = menu.filter { (cart[it.id] ?: 0) > 0 }
                            .map { OrderItem(it.id, it.name, it.price, cart[it.id]!!) }
                        Repo.placeOrder(
                            Order(
                                clientId = user.uid, clientName = user.name,
                                restaurantId = rest.uid, restaurantName = rest.name,
                                items = items, total = total
                            )
                        )
                        cart.clear(); msg = "Pedido realizado!"
                    } catch (e: Exception) { msg = e.message }
                }
            }
        ) { Text("Fazer pedido - R$ %.2f".format(total)) }
    }
}

@Composable
fun RestaurantScreen(user: AppUser, onLogout: () -> Unit) {
    var tab by remember { mutableStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar(user.name, onLogout)
        TabRow(tab) {
            Tab(tab == 0, { tab = 0 }, text = { Text("Cardápio") })
            Tab(tab == 1, { tab = 1 }, text = { Text("Pedidos") })
        }
        if (tab == 0) ProductsTab(user)
        else OrdersList(load = { Repo.restaurantOrders(user.uid) }, isRestaurant = true)
    }
}

@Composable
fun ProductsTab(user: AppUser) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var items by remember { mutableStateOf<List<Product>>(emptyList()) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reload() { items = runCatching { Repo.products(user.uid) }.getOrDefault(emptyList()) }
    LaunchedEffect(Unit) { reload() }

    Column(Modifier.padding(16.dp)) {
        OutlinedTextField(name, { name = it }, label = { Text("Nome do item") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(desc, { desc = it }, label = { Text("Descrição") }, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(price, { price = it }, label = { Text("Preço (ex.: 25.90)") }, modifier = Modifier.fillMaxWidth())
        msg?.let { Text(it) }
        Button(
            modifier = Modifier.fillMaxWidth(),
            onClick = {
                scope.launch {
                    try {
                        val v = price.replace(",", ".").toDouble()
                        Repo.addProduct(Product(restaurantId = user.uid, name = name, description = desc, price = v))
                        name = ""; desc = ""; price = ""; msg = "Item criado!"
                        reload()
                    } catch (e: Exception) { msg = "Erro: ${e.message}" }
                }
            }
        ) { Text("Adicionar item") }

        LazyColumn {
            items(items) { p ->
                ListItem(
                    headlineContent = { Text(p.name) },
                    supportingContent = { Text(p.description) },
                    trailingContent = { Text("R$ %.2f".format(p.price)) }
                )
            }
        }
    }
}

@Composable
fun OrdersList(load: suspend () -> List<Order>, isRestaurant: Boolean) {
    var orders by remember { mutableStateOf<List<Order>>(emptyList()) }
    val scope = rememberCoroutineScope()
    suspend fun reload() { orders = runCatching { load() }.getOrDefault(emptyList()) }
    LaunchedEffect(Unit) { reload() }

    LazyColumn(Modifier.padding(16.dp)) {
        item { TextButton({ scope.launch { reload() } }) { Text("Atualizar") } }
        items(orders) { o ->
            Card(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(if (isRestaurant) "Cliente: ${o.clientName}" else o.restaurantName,
                        style = MaterialTheme.typography.titleMedium)
                    o.items.forEach { Text("${it.quantity}x ${it.name}") }
                    Text("Total: R$ %.2f".format(o.total))
                    Text("Status: ${o.status}")
                    if (isRestaurant) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            listOf("EM_PREPARO", "SAIU_PARA_ENTREGA", "ENTREGUE").forEach { s ->
                                AssistChip(
                                    onClick = { scope.launch { Repo.updateStatus(o.id, s); reload() } },
                                    label = { Text(s.replace("_", " "), style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TopBar(title: String, onLogout: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        TextButton(onLogout) { Text("Sair") }
    }
}