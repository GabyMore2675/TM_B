package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

data class ProductoFavorito(
    val productoId: String = "",
    val nombre: String = "",
    val emoji: String = "",
    val precio: String = "",
    val unidad: String = "",
    val categoria: String = "",
    val agricultorNombre: String = "",
    val stock: Int = 0,
    val vecesComprado: Int = 0,
    val esFavoritoManual: Boolean = false
)

private fun DataSnapshot.favString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.favBool(path: String, default: Boolean = false): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

private fun DataSnapshot.favInt(path: String, default: Int = 0): Int {
    return when (val value = child(path).value) {
        is Long -> value.toInt()
        is Int -> value
        is Double -> value.toInt()
        is Float -> value.toInt()
        is Number -> value.toInt()
        else -> default
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritosScreen(
    onBack: () -> Unit,
    onProductoClick: (String) -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var productosFavoritos by remember { mutableStateOf<List<ProductoFavorito>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var filtro by remember { mutableStateOf("Todos") }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val rootRef = database

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val conteoPedidos = mutableMapOf<String, Int>()
                    val favoritosManual = mutableSetOf<String>()

                    snapshot.child("pedidos").child(uid).children.forEach { pedido ->
                        pedido.child("items").children.forEach { item ->
                            val productoId = item.favString("productoId")
                            val cantidad = item.favInt("cantidad", 1)

                            if (productoId.isNotBlank()) {
                                conteoPedidos[productoId] = (conteoPedidos[productoId] ?: 0) + cantidad
                            }
                        }
                    }

                    snapshot.child("favoritos").child(uid).children.forEach { favorito ->
                        val productoId = favorito.key ?: ""
                        val activo = favorito.favBool("activo", true)

                        if (productoId.isNotBlank() && activo) {
                            favoritosManual.add(productoId)
                        }
                    }

                    val idsUnidos = (conteoPedidos.keys + favoritosManual).toSet()

                    productosFavoritos = idsUnidos.mapNotNull { productoId ->
                        val productoNode = snapshot.child("productos").child(productoId)

                        if (!productoNode.exists()) return@mapNotNull null

                        val activo = productoNode.favBool("activo", true)
                        val stock = productoNode.favInt("stock")

                        if (!activo || stock <= 0) return@mapNotNull null

                        ProductoFavorito(
                            productoId = productoId,
                            nombre = productoNode.favString("nombre"),
                            emoji = productoNode.favString("emoji", "🌱"),
                            precio = productoNode.favString("precio", "S/ 0.00"),
                            unidad = productoNode.favString("unidad"),
                            categoria = productoNode.favString("categoria"),
                            agricultorNombre = productoNode.favString("agricultorNombre", "Agricultor"),
                            stock = stock,
                            vecesComprado = conteoPedidos[productoId] ?: 0,
                            esFavoritoManual = favoritosManual.contains(productoId)
                        )
                    }.sortedWith(
                        compareByDescending<ProductoFavorito> { it.esFavoritoManual }
                            .thenByDescending { it.vecesComprado }
                            .thenBy { it.nombre }
                    )

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "No se pudieron cargar tus favoritos"
                }
            }

            rootRef.addValueEventListener(listener)

            onDispose {
                rootRef.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    fun quitarFavorito(productoId: String) {
        val database = db ?: return
        if (uid.isBlank()) return

        database.child("favoritos")
            .child(uid)
            .child(productoId)
            .child("activo")
            .setValue(false)
            .addOnSuccessListener {
                snackMessage = "Producto quitado de favoritos"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo quitar de favoritos"
            }
    }

    val productosFiltrados = when (filtro) {
        "Favoritos" -> productosFavoritos.filter { it.esFavoritoManual }
        "Frecuentes" -> productosFavoritos.filter { it.vecesComprado > 0 }
        else -> productosFavoritos
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis favoritos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = GreenDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        when {
            cargando -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GreenDark)
                }
            }

            productosFavoritos.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🛍️", fontSize = 64.sp)

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Aún no tienes favoritos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            text = "Los productos que marques o compres\ncon frecuencia aparecerán aquí.",
                            color = Color.Gray,
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                Column(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                ) {
                    Spacer(modifier = Modifier.height(12.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(1.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "Productos guardados y frecuentes",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = GreenDark
                            )

                            Text(
                                text = "${productosFavoritos.size} productos encontrados",
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Todos", "Favoritos", "Frecuentes").forEach { item ->
                            val seleccionado = filtro == item

                            AssistChip(
                                onClick = { filtro = item },
                                label = { Text(item, fontSize = 12.sp) },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = if (seleccionado) GreenDark else Color.White,
                                    labelColor = if (seleccionado) Color.White else Color.Black
                                )
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (productosFiltrados.isEmpty()) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No hay productos en este filtro",
                                color = Color.Gray
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 90.dp)
                        ) {
                            items(
                                items = productosFiltrados,
                                key = { it.productoId }
                            ) { producto ->
                                TarjetaFavorito(
                                    pf = producto,
                                    onClick = { onProductoClick(producto.productoId) },
                                    onQuitarFavorito = {
                                        quitarFavorito(producto.productoId)
                                    }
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
private fun TarjetaFavorito(
    pf: ProductoFavorito,
    onClick: () -> Unit,
    onQuitarFavorito: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(105.dp)
                    .background(Color(0xFFE8F5E9)),
                contentAlignment = Alignment.Center
            ) {
                Text(pf.emoji, fontSize = 48.sp)

                if (pf.vecesComprado > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(6.dp)
                            .background(GoldenBtn, RoundedCornerShape(20.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "x${pf.vecesComprado}",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (pf.esFavoritoManual) {
                    IconButton(
                        onClick = onQuitarFavorito,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = "Quitar favorito",
                            tint = Color(0xFFD32F2F)
                        )
                    }
                } else {
                    Icon(
                        imageVector = Icons.Outlined.FavoriteBorder,
                        contentDescription = null,
                        tint = Color.LightGray,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = pf.nombre,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = pf.agricultorNombre,
                    fontSize = 11.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = pf.precio,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = GreenDark
                    )

                    Text(
                        text = " ${pf.unidad}",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Stock: ${pf.stock}",
                    fontSize = 10.sp,
                    color = Color.Gray
                )

                Spacer(modifier = Modifier.height(8.dp))

                Button(
                    onClick = onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(32.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Icon(
                        Icons.Default.ShoppingCart,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                        tint = Color.White
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = "Ver producto",
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}