package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ─────────────────────────────────────────────────────────────────────────────
// HELPERS GENERALES
// ─────────────────────────────────────────────────────────────────────────────

private fun DataSnapshot.admString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.admBool(path: String, default: Boolean = false): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

private fun DataSnapshot.admInt(path: String, default: Int = 0): Int {
    return when (val value = child(path).value) {
        is Long -> value.toInt()
        is Int -> value
        is Double -> value.toInt()
        is Float -> value.toInt()
        is Number -> value.toInt()
        is String -> value.toIntOrNull() ?: default
        else -> default
    }
}

private fun DataSnapshot.admDouble(path: String, default: Double = 0.0): Double {
    return when (val value = child(path).value) {
        is Long -> value.toDouble()
        is Int -> value.toDouble()
        is Double -> value
        is Float -> value.toDouble()
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull() ?: default
        else -> default
    }
}

private fun DataSnapshot.admLong(path: String, default: Long = 0L): Long {
    return when (val value = child(path).value) {
        is Long -> value
        is Int -> value.toLong()
        is Double -> value.toLong()
        is Float -> value.toLong()
        is Number -> value.toLong()
        is String -> value.toLongOrNull() ?: default
        else -> default
    }
}

private fun fechaAdminSoporte(timestamp: Long): String {
    if (timestamp <= 0L) return "Sin fecha"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
}

private fun estadoPedidoTextoAdmin(index: Int, texto: String = ""): String {
    if (texto.isNotBlank()) return texto
    return when (index) {
        0 -> "En cosecha"
        1 -> "En camino"
        2 -> "Entregado"
        else -> "Pendiente"
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// MODELOS ADMIN
// ─────────────────────────────────────────────────────────────────────────────

data class AdminPedidoItemDetalle(
    val productoId: String = "",
    val nombre: String = "",
    val emoji: String = "",
    val cantidad: Int = 0,
    val presentacionNombre: String = "",
    val precioUnitario: Double = 0.0,
    val subtotal: Double = 0.0,
    val agricultorId: String = "",
    val agricultorNombre: String = ""
)

data class AdminPedidoResumen(
    val id: String = "",
    val clienteUid: String = "",
    val clienteNombre: String = "",
    val clienteEmail: String = "",
    val direccionEntrega: String = "",
    val numeroPedido: String = "",
    val tipoPago: String = "",
    val estadoIndex: Int = 0,
    val estadoTexto: String = "",
    val itemsResumen: String = "",
    val subtotal: Double = 0.0,
    val costoEnvio: Double = 0.0,
    val total: Double = 0.0,
    val fecha: Long = 0L,
    val items: List<AdminPedidoItemDetalle> = emptyList()
)

data class AdminProductoResumen(
    val id: String = "",
    val nombre: String = "",
    val emoji: String = "",
    val categoria: String = "",
    val precio: String = "",
    val precioNumero: Double = 0.0,
    val unidad: String = "",
    val agricultorId: String = "",
    val agricultorNombre: String = "",
    val stock: Int = 0,
    val stockMinimo: Int = 0,
    val activo: Boolean = true,
    val imagenUrl: String = "",
    val fechaPublicacion: Long = 0L
)

data class ConversacionAdminSoporte(
    val uid: String = "",
    val tipo: String = "",
    val nombre: String = "",
    val email: String = "",
    val ultimoMensaje: String = "",
    val ultimaActividad: Long = 0L,
    val noLeidos: Int = 0,
    val agricultorUid: String = "",
    val productoId: String = ""
)

data class MensajeAdminSoporte(
    val id: String = "",
    val texto: String = "",
    val emisorUid: String = "",
    val nombreEmisor: String = "",
    val esAdmin: Boolean = false,
    val timestamp: Long = 0L
)

data class ReclamoAdmin(
    val id: String = "",
    val clienteUid: String = "",
    val clienteNombre: String = "",
    val clienteEmail: String = "",
    val telefono: String = "",
    val tipo: String = "",
    val asunto: String = "",
    val detalle: String = "",
    val pedidoId: String = "",
    val productoId: String = "",
    val agricultorUid: String = "",
    val estado: String = "pendiente",
    val respuestaAdmin: String = "",
    val fecha: Long = 0L
)

// ─────────────────────────────────────────────────────────────────────────────
// ADMIN PEDIDOS
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPedidosScreen(onBack: () -> Unit) {
    val db = remember { FirebaseDatabase.getInstance().reference }

    var pedidos by remember { mutableStateOf<List<AdminPedidoResumen>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var pedidoSeleccionado by remember { mutableStateOf<AdminPedidoResumen?>(null) }

    DisposableEffect(Unit) {
        val pedidosRef = db.child("pedidos")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = mutableListOf<AdminPedidoResumen>()

                snapshot.children.forEach { clienteNode ->
                    val clienteUid = clienteNode.key.orEmpty()

                    clienteNode.children.forEach { pedidoNode ->
                        val items = pedidoNode.child("items").children.mapNotNull { item ->
                            val productoId = item.admString("productoId")
                            if (productoId.isBlank()) return@mapNotNull null

                            AdminPedidoItemDetalle(
                                productoId = productoId,
                                nombre = item.admString("nombre"),
                                emoji = item.admString("emoji", "🌱"),
                                cantidad = item.admInt("cantidad"),
                                presentacionNombre = item.admString("presentacionNombre"),
                                precioUnitario = item.admDouble("precioUnitario"),
                                subtotal = item.admDouble("subtotal"),
                                agricultorId = item.admString("agricultorId"),
                                agricultorNombre = item.admString("agricultorNombre")
                            )
                        }

                        lista.add(
                            AdminPedidoResumen(
                                id = pedidoNode.admString("id", pedidoNode.key.orEmpty()),
                                clienteUid = clienteUid,
                                clienteNombre = pedidoNode.admString("clienteNombre"),
                                clienteEmail = pedidoNode.admString("clienteEmail"),
                                direccionEntrega = pedidoNode.admString("direccionEntrega"),
                                numeroPedido = pedidoNode.admString("numeroPedido"),
                                tipoPago = pedidoNode.admString("tipoPago"),
                                estadoIndex = pedidoNode.admInt("estadoIndex"),
                                estadoTexto = pedidoNode.admString("estadoTexto"),
                                itemsResumen = pedidoNode.admString("itemsResumen"),
                                subtotal = pedidoNode.admDouble("subtotal"),
                                costoEnvio = pedidoNode.admDouble("costoEnvio"),
                                total = pedidoNode.admDouble("total"),
                                fecha = pedidoNode.admLong("fecha"),
                                items = items
                            )
                        )
                    }
                }

                pedidos = lista.sortedByDescending { it.fecha }
                cargando = false
            }

            override fun onCancelled(error: DatabaseError) {
                cargando = false
            }
        }

        pedidosRef.addValueEventListener(listener)

        onDispose {
            pedidosRef.removeEventListener(listener)
        }
    }

    pedidoSeleccionado?.let { pedido ->
        DialogDetallePedidoAdmin(
            pedido = pedido,
            onDismiss = { pedidoSeleccionado = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Pedidos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        when {
            cargando -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GreenDark)
            }

            pedidos.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("📦", fontSize = 54.sp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Sin pedidos registrados", fontWeight = FontWeight.Bold)
                    Text("Aquí aparecerán las ventas de la plataforma", color = Color.Gray, fontSize = 12.sp)
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(pedidos, key = { it.id }) { pedido ->
                    TarjetaPedidoAdmin(
                        pedido = pedido,
                        onClick = { pedidoSeleccionado = pedido }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedidoAdmin(
    pedido: AdminPedidoResumen,
    onClick: () -> Unit
) {
    val estado = estadoPedidoTextoAdmin(pedido.estadoIndex, pedido.estadoTexto)

    Card(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = pedido.numeroPedido.ifBlank { "Pedido ${pedido.id.takeLast(6)}" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Text(
                        text = pedido.clienteNombre.ifBlank { pedido.clienteEmail.ifBlank { "Cliente" } },
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = fechaAdminSoporte(pedido.fecha),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "S/ ${"%.2f".format(pedido.total)}",
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        fontSize = 15.sp
                    )

                    Text(
                        text = estado,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }
            }

            if (pedido.itemsResumen.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = pedido.itemsResumen,
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onClick,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, tint = GreenDark, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Ver detalle del pedido", color = GreenDark, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun DialogDetallePedidoAdmin(
    pedido: AdminPedidoResumen,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text("Detalle del pedido", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(
                    pedido.numeroPedido.ifBlank { pedido.id },
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Cliente", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(pedido.clienteNombre.ifBlank { "Cliente" }, fontSize = 13.sp)
                    if (pedido.clienteEmail.isNotBlank()) Text(pedido.clienteEmail, fontSize = 12.sp, color = Color.Gray)
                    if (pedido.direccionEntrega.isNotBlank()) Text(pedido.direccionEntrega, fontSize = 12.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Estado", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(estadoPedidoTextoAdmin(pedido.estadoIndex, pedido.estadoTexto), fontSize = 13.sp)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Fecha", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(fechaAdminSoporte(pedido.fecha), fontSize = 13.sp)
                }

                item {
                    HorizontalDivider()
                    Text("Productos", fontWeight = FontWeight.Bold, color = GreenDark)
                }

                items(pedido.items) { item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Row(modifier = Modifier.weight(1f)) {
                            Text(item.emoji, fontSize = 22.sp)

                            Spacer(modifier = Modifier.width(8.dp))

                            Column {
                                Text(item.nombre, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${item.presentacionNombre} x${item.cantidad}", fontSize = 12.sp, color = Color.Gray)
                                if (item.agricultorNombre.isNotBlank()) {
                                    Text("Agricultor: ${item.agricultorNombre}", fontSize = 11.sp, color = Color.Gray)
                                }
                            }
                        }

                        Text(
                            "S/ ${"%.2f".format(item.subtotal)}",
                            fontWeight = FontWeight.Bold,
                            color = GreenDark,
                            fontSize = 13.sp
                        )
                    }
                }

                item {
                    HorizontalDivider()
                    FilaTotalAdminPedido("Subtotal", pedido.subtotal)
                    FilaTotalAdminPedido("Envío", pedido.costoEnvio)
                    FilaTotalAdminPedido("Total", pedido.total, destacado = true)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (pedido.tipoPago == "efectivo") "Pago: efectivo al recibir" else "Pago: en línea",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
            ) {
                Text("Cerrar", color = Color.White)
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}

@Composable
private fun FilaTotalAdminPedido(
    label: String,
    monto: Double,
    destacado: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            label,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (destacado) 15.sp else 13.sp
        )

        Text(
            "S/ ${"%.2f".format(monto)}",
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            color = if (destacado) GreenDark else Color.Gray,
            fontSize = if (destacado) 15.sp else 13.sp
        )
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ADMIN PRODUCTOS
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductosScreen(onBack: () -> Unit) {
    val db = remember { FirebaseDatabase.getInstance().reference }

    var productos by remember { mutableStateOf<List<AdminProductoResumen>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var filtro by remember { mutableStateOf("Todos") }
    var productoAEliminar by remember { mutableStateOf<AdminProductoResumen?>(null) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackbarState = remember { SnackbarHostState() }

    DisposableEffect(Unit) {
        val ref = db.child("productos")

        val listener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                productos = snapshot.children.mapNotNull { p ->
                    val id = p.admString("id", p.key.orEmpty())
                    if (id.isBlank()) return@mapNotNull null

                    AdminProductoResumen(
                        id = id,
                        nombre = p.admString("nombre"),
                        emoji = p.admString("emoji", "🌱"),
                        categoria = p.admString("categoria", "Otros"),
                        precio = p.admString("precio", "S/ 0.00"),
                        precioNumero = p.admDouble("precioNumero"),
                        unidad = p.admString("unidad"),
                        agricultorId = p.admString("agricultorId"),
                        agricultorNombre = p.admString("agricultorNombre"),
                        stock = p.admInt("stock"),
                        stockMinimo = p.admInt("stockMinimo"),
                        activo = p.admBool("activo", true),
                        imagenUrl = p.admString("imagenUrl"),
                        fechaPublicacion = p.admLong("fechaPublicacion")
                    )
                }.sortedByDescending { it.fechaPublicacion }

                cargando = false
            }

            override fun onCancelled(error: DatabaseError) {
                cargando = false
            }
        }

        ref.addValueEventListener(listener)

        onDispose {
            ref.removeEventListener(listener)
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackbarState.showSnackbar(it)
            snackMessage = null
        }
    }

    val productosFiltrados = when (filtro) {
        "Activos" -> productos.filter { it.activo }
        "Inactivos" -> productos.filter { !it.activo }
        "Stock bajo" -> productos.filter { it.stockMinimo > 0 && it.stock <= it.stockMinimo }
        else -> productos
    }

    fun cambiarEstadoProducto(producto: AdminProductoResumen, activo: Boolean) {
        db.child("productos").child(producto.id)
            .updateChildren(
                mapOf(
                    "activo" to activo,
                    "ultimaActualizacion" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                snackMessage = if (activo) "Producto activado" else "Producto desactivado"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo actualizar el producto"
            }
    }

    fun eliminarProducto(producto: AdminProductoResumen) {
        db.child("productos").child(producto.id)
            .removeValue()
            .addOnSuccessListener {
                productoAEliminar = null
                snackMessage = "Producto eliminado"
            }
            .addOnFailureListener {
                productoAEliminar = null
                snackMessage = "No se pudo eliminar el producto"
            }
    }

    productoAEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { productoAEliminar = null },
            title = { Text("Eliminar producto", fontWeight = FontWeight.Bold) },
            text = { Text("¿Seguro que deseas eliminar \"${producto.nombre}\" del catálogo?") },
            confirmButton = {
                Button(
                    onClick = { eliminarProducto(producto) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { productoAEliminar = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Productos", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        when {
            cargando -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GreenDark)
            }

            productos.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Inventory2, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(64.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("Sin productos publicados", fontWeight = FontWeight.Bold)
                    Text("Aquí aparecerá el catálogo de agricultores", color = Color.Gray, fontSize = 12.sp)
                }
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Filtrar productos", fontWeight = FontWeight.Bold, color = Color.Gray, fontSize = 13.sp)
                    Spacer(modifier = Modifier.height(8.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Todos", "Activos", "Inactivos", "Stock bajo").forEach { option ->
                            FilterChip(
                                selected = filtro == option,
                                onClick = { filtro = option },
                                label = { Text(option, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = GreenDark,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                items(productosFiltrados, key = { it.id }) { producto ->
                    TarjetaProductoAdmin(
                        producto = producto,
                        onToggle = { activo -> cambiarEstadoProducto(producto, activo) },
                        onEliminar = { productoAEliminar = producto }
                    )
                }
            }
        }
    }
}

@Composable
private fun TarjetaProductoAdmin(
    producto: AdminProductoResumen,
    onToggle: (Boolean) -> Unit,
    onEliminar: () -> Unit
) {
    val stockBajo = producto.stockMinimo > 0 && producto.stock <= producto.stockMinimo

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE8F5E9)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(producto.emoji.ifBlank { "🌱" }, fontSize = 28.sp)
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        producto.nombre.ifBlank { "Producto" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        "${producto.precio} ${producto.unidad}",
                        color = GreenDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )

                    Text(
                        "Agricultor: ${producto.agricultorNombre.ifBlank { "No registrado" }}",
                        color = Color.Gray,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        "Stock: ${producto.stock} · ${producto.categoria}",
                        color = if (stockBajo) Color(0xFFD32F2F) else Color.Gray,
                        fontSize = 11.sp
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = producto.activo,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(
                            checkedTrackColor = GreenDark,
                            checkedThumbColor = Color.White
                        )
                    )

                    Text(
                        if (producto.activo) "Activo" else "Inactivo",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
            }

            if (stockBajo) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    "⚠ Stock bajo",
                    color = Color(0xFFD32F2F),
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onEliminar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F))
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFD32F2F), modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Eliminar producto", color = Color(0xFFD32F2F), fontSize = 12.sp)
            }
        }
    }
}

// ─────────────────────────────────────────────────────────────────────────────
// ADMIN SOPORTE
// ─────────────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminSoporteScreen(onBack: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val adminUid = auth.currentUser?.uid.orEmpty()
    val db = remember { FirebaseDatabase.getInstance().reference }

    var tabIndex by remember { mutableIntStateOf(0) }

    var conversacionesCliente by remember { mutableStateOf<List<ConversacionAdminSoporte>>(emptyList()) }
    var conversacionesAgricultor by remember { mutableStateOf<List<ConversacionAdminSoporte>>(emptyList()) }
    var reclamos by remember { mutableStateOf<List<ReclamoAdmin>>(emptyList()) }

    var conversacionSeleccionada by remember { mutableStateOf<ConversacionAdminSoporte?>(null) }
    var mensajes by remember { mutableStateOf<List<MensajeAdminSoporte>>(emptyList()) }
    var textoRespuesta by remember { mutableStateOf("") }

    var reclamoSeleccionado by remember { mutableStateOf<ReclamoAdmin?>(null) }
    var respuestaReclamo by remember { mutableStateOf("") }

    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackbarState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackbarState.showSnackbar(it)
            snackMessage = null
        }
    }

    DisposableEffect(Unit) {
        val ayudaClientesRef = db.child("ayuda")
        val ayudaAgricultoresRef = db.child("ayudaAgricultores")
        val reclamosRef = db.child("libroReclamaciones")

        val clientesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                conversacionesCliente = snapshot.children.mapNotNull { conv ->
                    val info = conv.child("info")
                    val uid = info.admString("uid", conv.key.orEmpty())
                    if (uid.isBlank()) return@mapNotNull null

                    ConversacionAdminSoporte(
                        uid = uid,
                        tipo = "cliente",
                        nombre = info.admString("nombre", "Cliente"),
                        email = info.admString("email"),
                        ultimoMensaje = info.admString("ultimoMensaje"),
                        ultimaActividad = info.admLong("ultimaActividad"),
                        noLeidos = info.admInt("noLeidosAdmin"),
                        agricultorUid = info.admString("agricultorUid"),
                        productoId = info.admString("productoId")
                    )
                }.sortedByDescending { it.ultimaActividad }
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val agricultoresListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                conversacionesAgricultor = snapshot.children.mapNotNull { conv ->
                    val info = conv.child("info")
                    val uid = info.admString("uid", conv.key.orEmpty())
                    if (uid.isBlank()) return@mapNotNull null

                    ConversacionAdminSoporte(
                        uid = uid,
                        tipo = "agricultor",
                        nombre = info.admString("nombre", "Agricultor"),
                        email = info.admString("email"),
                        ultimoMensaje = info.admString("ultimoMensaje"),
                        ultimaActividad = info.admLong("ultimaActividad"),
                        noLeidos = info.admInt("noLeidosAdmin")
                    )
                }.sortedByDescending { it.ultimaActividad }
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val reclamosListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                reclamos = snapshot.children.mapNotNull { r ->
                    val id = r.admString("id", r.key.orEmpty())
                    if (id.isBlank()) return@mapNotNull null

                    ReclamoAdmin(
                        id = id,
                        clienteUid = r.admString("clienteUid"),
                        clienteNombre = r.admString("clienteNombre", r.admString("nombre")),
                        clienteEmail = r.admString("clienteEmail", r.admString("email")),
                        telefono = r.admString("telefono"),
                        tipo = r.admString("tipo", "Reclamo"),
                        asunto = r.admString("asunto", r.admString("motivo")),
                        detalle = r.admString("detalle", r.admString("descripcion")),
                        pedidoId = r.admString("pedidoId"),
                        productoId = r.admString("productoId"),
                        agricultorUid = r.admString("agricultorUid"),
                        estado = r.admString("estado", "pendiente"),
                        respuestaAdmin = r.admString("respuestaAdmin"),
                        fecha = r.admLong("fecha", r.admLong("timestamp"))
                    )
                }.sortedByDescending { it.fecha }
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        ayudaClientesRef.addValueEventListener(clientesListener)
        ayudaAgricultoresRef.addValueEventListener(agricultoresListener)
        reclamosRef.addValueEventListener(reclamosListener)

        onDispose {
            ayudaClientesRef.removeEventListener(clientesListener)
            ayudaAgricultoresRef.removeEventListener(agricultoresListener)
            reclamosRef.removeEventListener(reclamosListener)
        }
    }

    DisposableEffect(conversacionSeleccionada) {
        val conv = conversacionSeleccionada

        if (conv == null) {
            mensajes = emptyList()
            onDispose { }
        } else {
            val base = if (conv.tipo == "cliente") "ayuda" else "ayudaAgricultores"
            val mensajesRef = db.child(base).child(conv.uid).child("mensajes")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    mensajes = snapshot.children.mapNotNull { msg ->
                        val id = msg.key.orEmpty()
                        if (id.isBlank()) return@mapNotNull null

                        MensajeAdminSoporte(
                            id = id,
                            texto = msg.admString("texto"),
                            emisorUid = msg.admString("emisorUid"),
                            nombreEmisor = msg.admString("nombreEmisor"),
                            esAdmin = msg.admBool("esAdmin"),
                            timestamp = msg.admLong("timestamp")
                        )
                    }.sortedBy { it.timestamp }

                    scope.launch {
                        if (mensajes.isNotEmpty()) {
                            listState.animateScrollToItem(mensajes.lastIndex)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            mensajesRef.addValueEventListener(listener)
            db.child(base).child(conv.uid).child("info").child("noLeidosAdmin").setValue(0)

            onDispose {
                mensajesRef.removeEventListener(listener)
            }
        }
    }

    fun enviarRespuestaChat() {
        val conv = conversacionSeleccionada ?: return
        val texto = textoRespuesta.trim()
        if (texto.isBlank()) return

        val base = if (conv.tipo == "cliente") "ayuda" else "ayudaAgricultores"
        val msgId = db.child(base).child(conv.uid).child("mensajes").push().key ?: return
        val now = ServerValue.TIMESTAMP

        val mensaje = mapOf<String, Any>(
            "id" to msgId,
            "texto" to texto,
            "emisorUid" to adminUid,
            "nombreEmisor" to "Administrador Campesa",
            "esAdmin" to true,
            "timestamp" to now
        )

        val updates = mapOf<String, Any>(
            "/$base/${conv.uid}/mensajes/$msgId" to mensaje,
            "/$base/${conv.uid}/info/ultimoMensaje" to texto,
            "/$base/${conv.uid}/info/ultimaActividad" to now,
            "/$base/${conv.uid}/info/noLeidosUsuario" to ServerValue.increment(1)
        )

        db.updateChildren(updates)
            .addOnSuccessListener { textoRespuesta = "" }
            .addOnFailureListener { snackMessage = "No se pudo enviar el mensaje" }
    }

    fun derivarClienteAAgricultor(conv: ConversacionAdminSoporte) {
        if (conv.agricultorUid.isBlank()) {
            snackMessage = "Esta conversación no tiene agricultor asociado."
            return
        }

        val texto = "El administrador derivó una consulta/reclamo del cliente ${conv.nombre}. Revisa el caso y responde por este canal."
        val msgId = db.child("ayudaAgricultores").child(conv.agricultorUid).child("mensajes").push().key ?: return

        val updates = mapOf<String, Any>(
            "/ayudaAgricultores/${conv.agricultorUid}/mensajes/$msgId" to mapOf(
                "id" to msgId,
                "texto" to texto,
                "emisorUid" to adminUid,
                "nombreEmisor" to "Administrador Campesa",
                "esAdmin" to true,
                "timestamp" to ServerValue.TIMESTAMP
            ),
            "/ayudaAgricultores/${conv.agricultorUid}/info/uid" to conv.agricultorUid,
            "/ayudaAgricultores/${conv.agricultorUid}/info/ultimoMensaje" to texto,
            "/ayudaAgricultores/${conv.agricultorUid}/info/ultimaActividad" to ServerValue.TIMESTAMP,
            "/ayudaAgricultores/${conv.agricultorUid}/info/noLeidosUsuario" to ServerValue.increment(1)
        )

        db.updateChildren(updates)
            .addOnSuccessListener { snackMessage = "Caso derivado al agricultor" }
            .addOnFailureListener { snackMessage = "No se pudo derivar el caso" }
    }

    fun responderReclamo(reclamo: ReclamoAdmin) {
        val respuesta = respuestaReclamo.trim()

        if (respuesta.isBlank()) {
            snackMessage = "Escribe una respuesta para el reclamo."
            return
        }

        val now = System.currentTimeMillis()
        val updates = mutableMapOf<String, Any>(
            "/libroReclamaciones/${reclamo.id}/estado" to "respondido",
            "/libroReclamaciones/${reclamo.id}/respuestaAdmin" to respuesta,
            "/libroReclamaciones/${reclamo.id}/fechaRespuesta" to now
        )

        if (reclamo.clienteUid.isNotBlank()) {
            val msgId = db.child("ayuda").child(reclamo.clienteUid).child("mensajes").push().key ?: "msg_$now"

            updates["/ayuda/${reclamo.clienteUid}/mensajes/$msgId"] = mapOf(
                "id" to msgId,
                "texto" to "Respuesta a tu reclamo: $respuesta",
                "emisorUid" to adminUid,
                "nombreEmisor" to "Administrador Campesa",
                "esAdmin" to true,
                "timestamp" to now
            )

            updates["/ayuda/${reclamo.clienteUid}/info/uid"] = reclamo.clienteUid
            updates["/ayuda/${reclamo.clienteUid}/info/nombre"] = reclamo.clienteNombre.ifBlank { "Cliente" }
            updates["/ayuda/${reclamo.clienteUid}/info/email"] = reclamo.clienteEmail
            updates["/ayuda/${reclamo.clienteUid}/info/ultimoMensaje"] = "Respuesta a tu reclamo"
            updates["/ayuda/${reclamo.clienteUid}/info/ultimaActividad"] = now
            updates["/ayuda/${reclamo.clienteUid}/info/noLeidosUsuario"] = ServerValue.increment(1)
        }

        if (reclamo.agricultorUid.isNotBlank()) {
            val msgIdAg = db.child("ayudaAgricultores").child(reclamo.agricultorUid).child("mensajes").push().key ?: "msg_ag_$now"

            updates["/ayudaAgricultores/${reclamo.agricultorUid}/mensajes/$msgIdAg"] = mapOf(
                "id" to msgIdAg,
                "texto" to "Existe un reclamo relacionado con un producto/pedido. Detalle: ${reclamo.detalle}",
                "emisorUid" to adminUid,
                "nombreEmisor" to "Administrador Campesa",
                "esAdmin" to true,
                "timestamp" to now
            )

            updates["/ayudaAgricultores/${reclamo.agricultorUid}/info/uid"] = reclamo.agricultorUid
            updates["/ayudaAgricultores/${reclamo.agricultorUid}/info/ultimoMensaje"] = "Reclamo relacionado con producto/pedido"
            updates["/ayudaAgricultores/${reclamo.agricultorUid}/info/ultimaActividad"] = now
            updates["/ayudaAgricultores/${reclamo.agricultorUid}/info/noLeidosUsuario"] = ServerValue.increment(1)
        }

        db.updateChildren(updates)
            .addOnSuccessListener {
                snackMessage = "Reclamo respondido"
                reclamoSeleccionado = null
                respuestaReclamo = ""
            }
            .addOnFailureListener {
                snackMessage = "No se pudo responder el reclamo"
            }
    }

    reclamoSeleccionado?.let { reclamo ->
        DialogReclamoAdmin(
            reclamo = reclamo,
            respuesta = respuestaReclamo,
            onRespuestaChange = { respuestaReclamo = it },
            onResponder = { responderReclamo(reclamo) },
            onDismiss = {
                reclamoSeleccionado = null
                respuestaReclamo = ""
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarState) },
        topBar = {
            TopAppBar(
                title = {
                    Text("Reportes y Soporte", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            if (conversacionSeleccionada != null) {
                                conversacionSeleccionada = null
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        if (conversacionSeleccionada != null) {
            val conv = conversacionSeleccionada!!

            Column(
                modifier = Modifier.padding(padding).fillMaxSize()
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            conv.nombre.ifBlank { if (conv.tipo == "cliente") "Cliente" else "Agricultor" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )

                        Text(
                            if (conv.tipo == "cliente") "Chat con cliente" else "Chat con agricultor",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        if (conv.email.isNotBlank()) {
                            Text(conv.email, fontSize = 12.sp, color = Color.Gray)
                        }

                        if (conv.tipo == "cliente" && conv.agricultorUid.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedButton(
                                onClick = { derivarClienteAAgricultor(conv) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Derivar caso al agricultor relacionado", color = GreenDark)
                            }
                        }
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 10.dp)
                ) {
                    items(mensajes) { mensaje ->
                        BurbujaAdminSoporte(mensaje = mensaje)
                    }
                }

                Surface(color = Color.White, shadowElevation = 8.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = textoRespuesta,
                            onValueChange = { textoRespuesta = it },
                            placeholder = { Text("Responder...") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(22.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            maxLines = 4
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        IconButton(
                            onClick = { enviarRespuestaChat() },
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(if (textoRespuesta.isNotBlank()) GreenDark else Color.LightGray)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar",
                                tint = Color.White
                            )
                        }
                    }
                }
            }

            return@Scaffold
        }

        Column(
            modifier = Modifier.padding(padding).fillMaxSize()
        ) {
            TabRow(
                selectedTabIndex = tabIndex,
                containerColor = Color.White,
                contentColor = GreenDark
            ) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text("Clientes") },
                    icon = { Icon(Icons.Default.Person, contentDescription = null) }
                )

                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text("Agricultores") },
                    icon = { Icon(Icons.Default.Group, contentDescription = null) }
                )

                Tab(
                    selected = tabIndex == 2,
                    onClick = { tabIndex = 2 },
                    text = { Text("Reclamos") },
                    icon = { Icon(Icons.Default.Assignment, contentDescription = null) }
                )
            }

            when (tabIndex) {
                0 -> ListaConversacionesAdmin(
                    conversaciones = conversacionesCliente,
                    emptyText = "Sin mensajes de clientes",
                    onClick = { conversacionSeleccionada = it }
                )

                1 -> ListaConversacionesAdmin(
                    conversaciones = conversacionesAgricultor,
                    emptyText = "Sin mensajes de agricultores",
                    onClick = { conversacionSeleccionada = it }
                )

                2 -> ListaReclamosAdmin(
                    reclamos = reclamos,
                    onClick = {
                        reclamoSeleccionado = it
                        respuestaReclamo = it.respuestaAdmin
                    }
                )
            }
        }
    }
}

@Composable
private fun ListaConversacionesAdmin(
    conversaciones: List<ConversacionAdminSoporte>,
    emptyText: String,
    onClick: (ConversacionAdminSoporte) -> Unit
) {
    if (conversaciones.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📋", fontSize = 52.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(emptyText, fontWeight = FontWeight.Bold)
                Text("Aquí aparecerán los mensajes recibidos", color = Color.Gray, fontSize = 12.sp)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(conversaciones, key = { it.tipo + it.uid }) { conv ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onClick(conv) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE8F5E9)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.SupportAgent, contentDescription = null, tint = GreenDark)
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            conv.nombre.ifBlank { if (conv.tipo == "cliente") "Cliente" else "Agricultor" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )

                        Text(
                            conv.ultimoMensaje.ifBlank { "Abrir conversación" },
                            fontSize = 12.sp,
                            color = Color.Gray,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            fechaAdminSoporte(conv.ultimaActividad),
                            fontSize = 11.sp,
                            color = Color.LightGray
                        )
                    }

                    if (conv.noLeidos > 0) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(GoldenBtn)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                "${conv.noLeidos}",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ListaReclamosAdmin(
    reclamos: List<ReclamoAdmin>,
    onClick: (ReclamoAdmin) -> Unit
) {
    if (reclamos.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📋", fontSize = 52.sp)
                Spacer(modifier = Modifier.height(10.dp))
                Text("Sin reclamos pendientes", fontWeight = FontWeight.Bold)
                Text("Aquí aparecerán mensajes del libro de reclamaciones", color = Color.Gray, fontSize = 12.sp)
            }
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        items(reclamos, key = { it.id }) { reclamo ->
            val respondido = reclamo.estado == "respondido"

            Card(
                modifier = Modifier.fillMaxWidth().clickable { onClick(reclamo) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                reclamo.asunto.ifBlank { reclamo.tipo.ifBlank { "Reclamo" } },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            Text(
                                reclamo.clienteNombre.ifBlank { reclamo.clienteEmail.ifBlank { "Cliente" } },
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        Box(
                            modifier = Modifier
                                .background(
                                    if (respondido) Color(0xFFE8F5E9) else Color(0xFFFFF3E0),
                                    RoundedCornerShape(18.dp)
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                if (respondido) "Respondido" else "Pendiente",
                                color = if (respondido) GreenDark else Color(0xFFF57F17),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        reclamo.detalle.ifBlank { "Sin detalle" },
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        fechaAdminSoporte(reclamo.fecha),
                        fontSize = 11.sp,
                        color = Color.LightGray
                    )
                }
            }
        }
    }
}

@Composable
private fun BurbujaAdminSoporte(mensaje: MensajeAdminSoporte) {
    val esAdmin = mensaje.esAdmin

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esAdmin) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (esAdmin) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = if (esAdmin) "Administrador" else mensaje.nombreEmisor.ifBlank { "Usuario" },
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )

            Box(
                modifier = Modifier
                    .background(
                        color = if (esAdmin) GreenDark else Color.White,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (esAdmin) 16.dp else 4.dp,
                            bottomEnd = if (esAdmin) 4.dp else 16.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    mensaje.texto,
                    color = if (esAdmin) Color.White else Color.Black,
                    fontSize = 14.sp
                )
            }

            Text(
                fechaAdminSoporte(mensaje.timestamp),
                fontSize = 10.sp,
                color = Color.LightGray,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun DialogReclamoAdmin(
    reclamo: ReclamoAdmin,
    respuesta: String,
    onRespuestaChange: (String) -> Unit,
    onResponder: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Atender reclamo", fontWeight = FontWeight.Bold)
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 470.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text("Cliente", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(reclamo.clienteNombre.ifBlank { "Cliente" }, fontSize = 13.sp)

                    if (reclamo.clienteEmail.isNotBlank()) {
                        Text(reclamo.clienteEmail, fontSize = 12.sp, color = Color.Gray)
                    }

                    if (reclamo.telefono.isNotBlank()) {
                        Text(reclamo.telefono, fontSize = 12.sp, color = Color.Gray)
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Asunto", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(reclamo.asunto.ifBlank { reclamo.tipo.ifBlank { "Reclamo" } }, fontSize = 13.sp)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Detalle", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(reclamo.detalle.ifBlank { "Sin detalle" }, fontSize = 13.sp)

                    if (reclamo.pedidoId.isNotBlank() || reclamo.productoId.isNotBlank() || reclamo.agricultorUid.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Text("Relación del caso", fontWeight = FontWeight.Bold, color = GreenDark)

                        if (reclamo.pedidoId.isNotBlank()) {
                            Text("Pedido: ${reclamo.pedidoId}", fontSize = 12.sp, color = Color.Gray)
                        }

                        if (reclamo.productoId.isNotBlank()) {
                            Text("Producto: ${reclamo.productoId}", fontSize = 12.sp, color = Color.Gray)
                        }

                        if (reclamo.agricultorUid.isNotBlank()) {
                            Text("Agricultor: ${reclamo.agricultorUid}", fontSize = 12.sp, color = Color.Gray)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = respuesta,
                        onValueChange = onRespuestaChange,
                        label = { Text("Respuesta del administrador") },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        maxLines = 5,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onResponder,
                colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
            ) {
                Text("Responder", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar", color = Color.Gray)
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}