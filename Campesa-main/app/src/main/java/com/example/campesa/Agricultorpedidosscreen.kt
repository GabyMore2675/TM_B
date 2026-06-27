package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Update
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

private data class PedidoAgricultor(
    val id: String = "",
    val pedidoClienteId: String = "",
    val numeroPedido: String = "",
    val clienteUid: String = "",
    val clienteNombre: String = "",
    val clienteEmail: String = "",
    val direccionEntrega: String = "",
    val items: String = "",
    val total: Double = 0.0,
    val tipoPago: String = "",
    val estadoIndex: Int = 0,
    val estadoTexto: String = "",
    val fecha: Long = 0L
)

private fun DataSnapshot.pedString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.pedDouble(path: String, default: Double = 0.0): Double {
    return when (val value = child(path).value) {
        is Long -> value.toDouble()
        is Int -> value.toDouble()
        is Double -> value
        is Float -> value.toDouble()
        is Number -> value.toDouble()
        else -> default
    }
}

private fun DataSnapshot.pedInt(path: String, default: Int = 0): Int {
    return when (val value = child(path).value) {
        is Long -> value.toInt()
        is Int -> value
        is Double -> value.toInt()
        is Float -> value.toInt()
        is Number -> value.toInt()
        else -> default
    }
}

private fun DataSnapshot.pedLong(path: String, default: Long = 0L): Long {
    return when (val value = child(path).value) {
        is Long -> value
        is Int -> value.toLong()
        is Double -> value.toLong()
        is Float -> value.toLong()
        is Number -> value.toLong()
        else -> default
    }
}

@Composable
fun AgricultorPedidosScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var pedidos by remember { mutableStateOf<List<PedidoAgricultor>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var filtro by remember { mutableStateOf("Todos") }
    var mensaje by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val ref = database.child("pedidosAgricultores").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pedidos = snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null

                        PedidoAgricultor(
                            id = id,
                            pedidoClienteId = child.pedString("pedidoClienteId", id),
                            numeroPedido = child.pedString("numeroPedido", id),
                            clienteUid = child.pedString("clienteUid"),
                            clienteNombre = child.pedString("clienteNombre", "Cliente"),
                            clienteEmail = child.pedString("clienteEmail"),
                            direccionEntrega = child.pedString("direccionEntrega"),
                            items = child.pedString("items"),
                            total = child.pedDouble("total"),
                            tipoPago = child.pedString("tipoPago", "efectivo"),
                            estadoIndex = child.pedInt("estadoIndex"),
                            estadoTexto = child.pedString("estadoTexto", "En cosecha"),
                            fecha = child.pedLong("fecha")
                        )
                    }.sortedByDescending { it.fecha }

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    mensaje = "Error al cargar pedidos"
                }
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    fun cambiarEstadoPedido(pedido: PedidoAgricultor, nuevoEstado: Int) {
        val database = db ?: return
        val nuevoTexto = estadosPedido.getOrElse(nuevoEstado) { "Pendiente" }
        val fechaActual = System.currentTimeMillis()

        val updates = mutableMapOf<String, Any>(
            "/pedidosAgricultores/$uid/${pedido.id}/estadoIndex" to nuevoEstado,
            "/pedidosAgricultores/$uid/${pedido.id}/estadoTexto" to nuevoTexto
        )

        if (pedido.clienteUid.isNotBlank()) {
            updates["/pedidos/${pedido.clienteUid}/${pedido.pedidoClienteId}/estadoIndex"] = nuevoEstado
            updates["/pedidos/${pedido.clienteUid}/${pedido.pedidoClienteId}/estadoTexto"] = nuevoTexto
        }

        database.updateChildren(updates)
            .addOnSuccessListener {
                mensaje = "Estado actualizado a: $nuevoTexto"

                if (pedido.clienteUid.isNotBlank()) {
                    val notifId = database
                        .child("notificaciones")
                        .child(pedido.clienteUid)
                        .push()
                        .key ?: "notif_$fechaActual"

                    val notificacion = mapOf(
                        "id" to notifId,
                        "tipo" to "pedido",
                        "titulo" to "Pedido actualizado",
                        "mensaje" to "Tu pedido ${pedido.numeroPedido} ahora está en estado: $nuevoTexto.",
                        "leida" to false,
                        "timestamp" to fechaActual
                    )

                    database.child("notificaciones")
                        .child(pedido.clienteUid)
                        .child(notifId)
                        .setValue(notificacion)
                }
            }
            .addOnFailureListener {
                mensaje = "No se pudo actualizar el estado"
            }
    }

    val pedidosFiltrados = when (filtro) {
        "En cosecha" -> pedidos.filter { it.estadoIndex == 0 }
        "En camino" -> pedidos.filter { it.estadoIndex == 1 }
        "Entregado" -> pedidos.filter { it.estadoIndex == 2 }
        else -> pedidos
    }

    mensaje?.let { texto ->
        LaunchedEffect(texto) {
            kotlinx.coroutines.delay(1300)
            mensaje = null
        }
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenDark)
                    .statusBarsPadding()
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 8.dp)
                ) {
                    Icon(
                        Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Mis Pedidos",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "Filtrar pedidos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.Gray
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Todos", "En cosecha", "En camino", "Entregado").forEach { item ->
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

                    if (mensaje != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = mensaje ?: "",
                            color = GreenDark,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                }

                if (cargando) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp),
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
                                .height(260.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("📦", fontSize = 64.sp)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "Sin pedidos aún",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                                Text(
                                    text = "Aquí aparecerán los pedidos de tus clientes",
                                    color = Color.Gray,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = pedidosFiltrados,
                        key = { it.id }
                    ) { pedido ->
                        TarjetaPedidoAgricultor(
                            pedido = pedido,
                            onCambiarEstado = { nuevoEstado ->
                                cambiarEstadoPedido(pedido, nuevoEstado)
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun TarjetaPedidoAgricultor(
    pedido: PedidoAgricultor,
    onCambiarEstado: (Int) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Pedido #${pedido.numeroPedido}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Text(
                        text = pedido.items.ifBlank { "Sin resumen de productos" },
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                EstadoBadge(estadoIndex = pedido.estadoIndex)
            }

            Spacer(modifier = Modifier.height(12.dp))

            InfoPedidoRow(
                icon = Icons.Outlined.Email,
                texto = pedido.clienteEmail.ifBlank { pedido.clienteNombre.ifBlank { "Cliente" } }
            )

            if (pedido.direccionEntrega.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                InfoPedidoRow(
                    icon = Icons.Outlined.LocationOn,
                    texto = pedido.direccionEntrega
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
                        fontSize = 11.sp,
                        color = Color.Gray
                    )

                    Text(
                        text = "S/ ${"%.2f".format(pedido.total)}",
                        fontWeight = FontWeight.Bold,
                        color = GreenDark,
                        fontSize = 17.sp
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

            Box {
                OutlinedButton(
                    onClick = { showMenu = true },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    enabled = pedido.estadoIndex < 2
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Update,
                        contentDescription = null,
                        tint = if (pedido.estadoIndex < 2) GreenDark else Color.Gray,
                        modifier = Modifier.size(17.dp)
                    )

                    Spacer(modifier = Modifier.width(6.dp))

                    Text(
                        text = if (pedido.estadoIndex < 2) "Cambiar estado" else "Pedido entregado",
                        color = if (pedido.estadoIndex < 2) GreenDark else Color.Gray,
                        fontSize = 13.sp
                    )
                }

                DropdownMenu(
                    expanded = showMenu,
                    onDismissRequest = { showMenu = false }
                ) {
                    estadosPedido.forEachIndexed { index, estado ->
                        DropdownMenuItem(
                            text = { Text(estado) },
                            enabled = index != pedido.estadoIndex,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.ReceiptLong,
                                    contentDescription = null
                                )
                            },
                            onClick = {
                                onCambiarEstado(index)
                                showMenu = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoPedidoRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    texto: String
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
            text = texto,
            color = Color.Gray,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}