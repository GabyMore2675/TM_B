package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PedidoHistorialCliente(
    val id: String = "",
    val pedido: Pedido = Pedido(),
    val fecha: Long = 0L,
    val itemsResumen: String = "",
    val direccionEntrega: String = "",
    val estadoTexto: String = ""
)

private fun DataSnapshot.mpString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.mpDouble(path: String, default: Double = 0.0): Double {
    return when (val value = child(path).value) {
        is Long -> value.toDouble()
        is Int -> value.toDouble()
        is Double -> value
        is Float -> value.toDouble()
        is Number -> value.toDouble()
        else -> default
    }
}

private fun DataSnapshot.mpInt(path: String, default: Int = 0): Int {
    return when (val value = child(path).value) {
        is Long -> value.toInt()
        is Int -> value
        is Double -> value.toInt()
        is Float -> value.toInt()
        is Number -> value.toInt()
        else -> default
    }
}

private fun DataSnapshot.mpLong(path: String, default: Long = 0L): Long {
    return when (val value = child(path).value) {
        is Long -> value
        is Int -> value.toLong()
        is Double -> value.toLong()
        is Float -> value.toLong()
        is Number -> value.toLong()
        else -> default
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisPedidosScreen(
    onBack: () -> Unit,
    onRepetirPedido: (Pedido) -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var pedidos by remember { mutableStateOf<List<PedidoHistorialCliente>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var filtro by remember { mutableStateOf("Todos") }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val pedidosRef = database.child("pedidos").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pedidos = snapshot.children.mapNotNull { pedidoNode ->
                        val id = pedidoNode.key ?: return@mapNotNull null

                        val itemsPedido = pedidoNode.child("items").children.mapNotNull { itemNode ->
                            val productoId = itemNode.mpString("productoId")
                            if (productoId.isBlank()) return@mapNotNull null

                            val precioUnitario = itemNode.mpDouble("precioUnitario")
                            val cantidad = itemNode.mpInt("cantidad")

                            val producto = Producto(
                                id = productoId,
                                nombre = itemNode.mpString("nombre"),
                                agricultor = itemNode.mpString("agricultorNombre"),
                                agricultorId = itemNode.mpString("agricultorId"),
                                agricultorNombre = itemNode.mpString("agricultorNombre"),
                                precio = "S/ ${"%.2f".format(precioUnitario)}",
                                precioNumero = precioUnitario,
                                unidad = itemNode.mpString("unidad"),
                                emoji = itemNode.mpString("emoji", "🌱"),
                                stock = 999,
                                activo = true
                            )

                            ItemCarrito(
                                producto = producto,
                                presentacion = Presentacion(
                                    nombre = itemNode.mpString("presentacionNombre")
                                        .ifBlank { producto.unidad.ifBlank { "Unidad" } },
                                    precio = precioUnitario
                                ),
                                cantidad = cantidad
                            )
                        }

                        val estadoIndex = pedidoNode.mpInt("estadoIndex")
                        val pedido = Pedido(
                            numeroPedido = pedidoNode.mpString("numeroPedido"),
                            items = itemsPedido,
                            tipoPago = pedidoNode.mpString("tipoPago", "efectivo"),
                            estadoIndex = estadoIndex,
                            llegadaEstimada = pedidoNode.mpString("llegadaEstimada", "2–3 días hábiles"),
                            envioDesde = pedidoNode.mpString("envioDesde", "Arequipa"),
                            costoEnvio = pedidoNode.mpDouble("costoEnvio"),
                            total = pedidoNode.mpDouble("total")
                        )

                        PedidoHistorialCliente(
                            id = id,
                            pedido = pedido,
                            fecha = pedidoNode.mpLong("fecha"),
                            itemsResumen = pedidoNode.mpString("itemsResumen"),
                            direccionEntrega = pedidoNode.mpString("direccionEntrega"),
                            estadoTexto = pedidoNode.mpString(
                                "estadoTexto",
                                estadosPedido.getOrElse(estadoIndex) { "Pendiente" }
                            )
                        )
                    }.sortedByDescending { it.fecha }

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "No se pudieron cargar tus pedidos"
                }
            }

            pedidosRef.addValueEventListener(listener)

            onDispose {
                pedidosRef.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    val pedidosFiltrados = when (filtro) {
        "En cosecha" -> pedidos.filter { it.pedido.estadoIndex == 0 }
        "En camino" -> pedidos.filter { it.pedido.estadoIndex == 1 }
        "Entregado" -> pedidos.filter { it.pedido.estadoIndex == 2 }
        else -> pedidos
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis pedidos",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    text = "Historial de compras",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GreenDark
                )

                Spacer(modifier = Modifier.height(8.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Todos", "En cosecha", "En camino").forEach { item ->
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

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val seleccionado = filtro == "Entregado"

                    AssistChip(
                        onClick = { filtro = "Entregado" },
                        label = { Text("Entregado", fontSize = 12.sp) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (seleccionado) GreenDark else Color.White,
                            labelColor = if (seleccionado) Color.White else Color.Black
                        )
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
            }

            if (cargando) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GreenDark)
                    }
                }
            } else if (pedidosFiltrados.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(330.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("📦", fontSize = 64.sp)

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "Aún no tienes pedidos",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Text(
                                text = "Tus pedidos aparecerán aquí",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                items(
                    items = pedidosFiltrados,
                    key = { it.id }
                ) { pedidoHistorial ->
                    TarjetaPedidoHistorial(
                        pedidoHistorial = pedidoHistorial,
                        onRepetir = {
                            onRepetirPedido(pedidoHistorial.pedido)
                            snackMessage = "Productos agregados al carrito"
                        }
                    )
                }
            }

            item {
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }
}

@Composable
private fun TarjetaPedidoHistorial(
    pedidoHistorial: PedidoHistorialCliente,
    onRepetir: () -> Unit
) {
    val pedido = pedidoHistorial.pedido

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Pedido #${pedido.numeroPedido}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                EstadoChipHistorial(estadoIndex = pedido.estadoIndex)
            }

            Spacer(modifier = Modifier.height(8.dp))

            val resumen = pedidoHistorial.itemsResumen.ifBlank {
                pedido.items.joinToString(", ") {
                    "${it.producto.nombre} x${it.cantidad}"
                }
            }

            if (resumen.isNotBlank()) {
                Text(
                    text = resumen,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (pedidoHistorial.fecha > 0L) {
                InfoPedidoHistorialRow(
                    icon = Icons.Outlined.CalendarMonth,
                    text = formatearFechaPedido(pedidoHistorial.fecha)
                )

                Spacer(modifier = Modifier.height(4.dp))
            }

            InfoPedidoHistorialRow(
                icon = Icons.Outlined.LocalShipping,
                text = "Desde ${pedido.envioDesde} · ${pedido.llegadaEstimada}"
            )

            if (pedidoHistorial.direccionEntrega.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "Entrega: ${pedidoHistorial.direccionEntrega}",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = "Total",
                        color = Color.Gray,
                        fontSize = 11.sp
                    )

                    Text(
                        text = "S/ ${"%.2f".format(pedido.total)}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = GreenDark
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Payment,
                        contentDescription = null,
                        tint = Color.Gray,
                        modifier = Modifier.size(16.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text(
                        text = if (pedido.tipoPago == "efectivo") "Efectivo" else "En línea",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onRepetir,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn),
                enabled = pedido.items.isNotEmpty()
            ) {
                Icon(
                    imageVector = Icons.Outlined.Replay,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(17.dp)
                )

                Spacer(modifier = Modifier.width(6.dp))

                Text(
                    text = "Volver a pedir",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun EstadoChipHistorial(estadoIndex: Int) {
    val (estadoTexto, estadoColor) = when (estadoIndex) {
        0 -> "En cosecha" to Color(0xFF4CAF50)
        1 -> "En camino" to Color(0xFFFF9800)
        2 -> "Entregado" to GreenDark
        else -> "Pendiente" to Color.Gray
    }

    Box(
        modifier = Modifier
            .background(estadoColor.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = estadoTexto,
            color = estadoColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InfoPedidoHistorialRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.Gray,
            modifier = Modifier.size(16.dp)
        )

        Spacer(modifier = Modifier.width(6.dp))

        Text(
            text = text,
            fontSize = 12.sp,
            color = Color.Gray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun formatearFechaPedido(timestamp: Long): String {
    return try {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE")).format(Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}