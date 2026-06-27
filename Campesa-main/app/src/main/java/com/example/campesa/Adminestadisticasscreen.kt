package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminVentaPedido(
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
    val items: List<AdminVentaItem> = emptyList()
)

data class AdminVentaItem(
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

private fun DataSnapshot.adminString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.adminInt(path: String, default: Int = 0): Int {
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

private fun DataSnapshot.adminDouble(path: String, default: Double = 0.0): Double {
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

private fun DataSnapshot.adminLong(path: String, default: Long = 0L): Long {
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

private fun estadoPedidoAdminTexto(estadoIndex: Int, estadoTexto: String): String {
    if (estadoTexto.isNotBlank()) return estadoTexto

    return when (estadoIndex) {
        0 -> "En cosecha"
        1 -> "En camino"
        2 -> "Entregado"
        else -> "Pendiente"
    }
}

private fun fechaAdminTexto(timestamp: Long): String {
    if (timestamp <= 0L) return "Sin fecha"
    return SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()).format(Date(timestamp))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminEstadisticasScreen(onBack: () -> Unit) {
    val db = remember { FirebaseDatabase.getInstance().reference }

    var totalClientes by remember { mutableIntStateOf(0) }
    var totalAgricultores by remember { mutableIntStateOf(0) }
    var totalProductos by remember { mutableIntStateOf(0) }
    var totalPedidos by remember { mutableIntStateOf(0) }
    var ingresosTotales by remember { mutableStateOf(0.0) }
    var ventas by remember { mutableStateOf<List<AdminVentaPedido>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var ventaSeleccionada by remember { mutableStateOf<AdminVentaPedido?>(null) }

    DisposableEffect(Unit) {
        val clientesRef = db.child("clientes")
        val agricultoresRef = db.child("agricultores")
        val productosRef = db.child("productos")
        val pedidosRef = db.child("pedidos")

        val clientesListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalClientes = snapshot.childrenCount.toInt()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val agricultoresListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalAgricultores = snapshot.childrenCount.toInt()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val productosListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                totalProductos = snapshot.childrenCount.toInt()
            }

            override fun onCancelled(error: DatabaseError) {}
        }

        val pedidosListener = object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                val lista = mutableListOf<AdminVentaPedido>()
                var suma = 0.0
                var cantidadPedidos = 0

                snapshot.children.forEach { clienteNode ->
                    val clienteUid = clienteNode.key.orEmpty()

                    clienteNode.children.forEach { pedidoNode ->
                        cantidadPedidos++

                        val items = pedidoNode.child("items").children.mapNotNull { item ->
                            val productoId = item.adminString("productoId")
                            if (productoId.isBlank()) return@mapNotNull null

                            AdminVentaItem(
                                productoId = productoId,
                                nombre = item.adminString("nombre"),
                                emoji = item.adminString("emoji", "🌱"),
                                cantidad = item.adminInt("cantidad"),
                                presentacionNombre = item.adminString("presentacionNombre"),
                                precioUnitario = item.adminDouble("precioUnitario"),
                                subtotal = item.adminDouble("subtotal"),
                                agricultorId = item.adminString("agricultorId"),
                                agricultorNombre = item.adminString("agricultorNombre")
                            )
                        }

                        val total = pedidoNode.adminDouble("total")
                        suma += total

                        lista.add(
                            AdminVentaPedido(
                                id = pedidoNode.adminString("id", pedidoNode.key.orEmpty()),
                                clienteUid = clienteUid,
                                clienteNombre = pedidoNode.adminString("clienteNombre"),
                                clienteEmail = pedidoNode.adminString("clienteEmail"),
                                direccionEntrega = pedidoNode.adminString("direccionEntrega"),
                                numeroPedido = pedidoNode.adminString("numeroPedido"),
                                tipoPago = pedidoNode.adminString("tipoPago"),
                                estadoIndex = pedidoNode.adminInt("estadoIndex"),
                                estadoTexto = pedidoNode.adminString("estadoTexto"),
                                itemsResumen = pedidoNode.adminString("itemsResumen"),
                                subtotal = pedidoNode.adminDouble("subtotal"),
                                costoEnvio = pedidoNode.adminDouble("costoEnvio"),
                                total = total,
                                fecha = pedidoNode.adminLong("fecha"),
                                items = items
                            )
                        )
                    }
                }

                totalPedidos = cantidadPedidos
                ingresosTotales = suma
                ventas = lista.sortedByDescending { it.fecha }
                cargando = false
            }

            override fun onCancelled(error: DatabaseError) {
                cargando = false
            }
        }

        clientesRef.addValueEventListener(clientesListener)
        agricultoresRef.addValueEventListener(agricultoresListener)
        productosRef.addValueEventListener(productosListener)
        pedidosRef.addValueEventListener(pedidosListener)

        onDispose {
            clientesRef.removeEventListener(clientesListener)
            agricultoresRef.removeEventListener(agricultoresListener)
            productosRef.removeEventListener(productosListener)
            pedidosRef.removeEventListener(pedidosListener)
        }
    }

    ventaSeleccionada?.let { venta ->
        DialogDetalleVentaAdmin(
            venta = venta,
            onDismiss = { ventaSeleccionada = null }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Estadísticas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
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
        if (cargando) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GreenDark)
            }
            return@Scaffold
        }

        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                AdminEstadisticaCard(
                    icon = Icons.Default.Group,
                    titulo = "Total de usuarios",
                    valor = "${totalClientes + totalAgricultores}",
                    subtitulo = "$totalClientes clientes · $totalAgricultores agricultores"
                )
            }

            item {
                AdminEstadisticaCard(
                    icon = Icons.Default.Inventory2,
                    titulo = "Productos publicados",
                    valor = "$totalProductos",
                    subtitulo = "En toda la plataforma"
                )
            }

            item {
                AdminEstadisticaCard(
                    icon = Icons.Default.ShoppingBag,
                    titulo = "Pedidos realizados",
                    valor = "$totalPedidos",
                    subtitulo = "Histórico total"
                )
            }

            item {
                AdminEstadisticaCard(
                    icon = Icons.Default.TrendingUp,
                    titulo = "Ingresos totales",
                    valor = "S/ ${"%.2f".format(ingresosTotales)}",
                    subtitulo = "Suma de todos los pedidos"
                )
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Ventas por pedido",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GreenDark
                )

                Text(
                    text = "Toca una venta para ver el pedido exacto.",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            if (ventas.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Aún no hay ventas registradas", color = Color.Gray)
                        }
                    }
                }
            } else {
                items(ventas, key = { it.id }) { venta ->
                    TarjetaVentaAdmin(
                        venta = venta,
                        onClick = { ventaSeleccionada = venta }
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminEstadisticaCard(
    icon: ImageVector,
    titulo: String,
    valor: String,
    subtitulo: String
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(Color(0xFFE8F5E9), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = GreenDark)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(titulo, color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text(valor, color = GreenDark, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(2.dp))
                Text(subtitulo, color = Color.Gray, fontSize = 12.sp)
            }
        }
    }
}

@Composable
private fun TarjetaVentaAdmin(
    venta: AdminVentaPedido,
    onClick: () -> Unit
) {
    val estado = estadoPedidoAdminTexto(venta.estadoIndex, venta.estadoTexto)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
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
                        text = venta.numeroPedido.ifBlank { "Pedido ${venta.id.takeLast(6)}" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )

                    Text(
                        text = venta.clienteNombre.ifBlank { venta.clienteEmail.ifBlank { "Cliente" } },
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = fechaAdminTexto(venta.fecha),
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "S/ ${"%.2f".format(venta.total)}",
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

            if (venta.itemsResumen.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = venta.itemsResumen,
                    fontSize = 12.sp,
                    color = Color.DarkGray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun DialogDetalleVentaAdmin(
    venta: AdminVentaPedido,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = "Detalle del pedido",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )

                Text(
                    text = venta.numeroPedido.ifBlank { venta.id },
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("Cliente", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(venta.clienteNombre.ifBlank { "Cliente" }, fontSize = 13.sp)
                    if (venta.clienteEmail.isNotBlank()) Text(venta.clienteEmail, fontSize = 12.sp, color = Color.Gray)
                    if (venta.direccionEntrega.isNotBlank()) Text(venta.direccionEntrega, fontSize = 12.sp, color = Color.Gray)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Estado", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(estadoPedidoAdminTexto(venta.estadoIndex, venta.estadoTexto), fontSize = 13.sp)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text("Fecha", fontWeight = FontWeight.Bold, color = GreenDark)
                    Text(fechaAdminTexto(venta.fecha), fontSize = 13.sp)
                }

                item {
                    HorizontalDivider()
                    Text("Productos", fontWeight = FontWeight.Bold, color = GreenDark)
                }

                items(venta.items) { item ->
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
                                Text(
                                    "${item.presentacionNombre} x${item.cantidad}",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                                if (item.agricultorNombre.isNotBlank()) {
                                    Text(
                                        "Agricultor: ${item.agricultorNombre}",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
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

                    FilaTotalAdmin("Subtotal", venta.subtotal)
                    FilaTotalAdmin("Envío", venta.costoEnvio)
                    FilaTotalAdmin("Total", venta.total, destacado = true)

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = if (venta.tipoPago == "efectivo") "Pago: efectivo al recibir" else "Pago: en línea",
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
private fun FilaTotalAdmin(
    label: String,
    monto: Double,
    destacado: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            fontSize = if (destacado) 15.sp else 13.sp
        )

        Text(
            text = "S/ ${"%.2f".format(monto)}",
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal,
            color = if (destacado) GreenDark else Color.Gray,
            fontSize = if (destacado) 15.sp else 13.sp
        )
    }
}