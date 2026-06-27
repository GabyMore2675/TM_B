package com.example.campesa

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.ReceiptLong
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SeguimientoScreen(
    pedido: Pedido,
    onBack: () -> Unit
) {
    val subtotalCalculado = pedido.items.sumOf {
        it.presentacion.precio * it.cantidad
    }

    val subtotal = if (pedido.subtotal > 0.0) pedido.subtotal else subtotalCalculado
    val total = if (pedido.total > 0.0) pedido.total else subtotal + pedido.costoEnvio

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
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White
                    )
                }

                Text(
                    text = "Seguimiento",
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ReceiptLong,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(24.dp)
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Pedido #${pedido.numeroPedido}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Color.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Text(
                                text = estadoPedidoTexto(pedido.estadoIndex),
                                fontSize = 12.sp,
                                color = Color.Gray
                            )
                        }

                        EstadoChipSeguimiento(estadoIndex = pedido.estadoIndex)
                    }

                    if (pedido.fecha > 0L) {
                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "Registrado: ${formatearFechaSeguimiento(pedido.fecha)}",
                            color = Color.Gray,
                            fontSize = 12.sp
                        )
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    BarraEstados(estadoActual = pedido.estadoIndex)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.LocalShipping,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(30.dp)
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Llegada estimada",
                                color = Color.Gray,
                                fontSize = 12.sp
                            )

                            Text(
                                text = pedido.llegadaEstimada.ifBlank { "2–3 días hábiles" },
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = GreenDark
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(20.dp)
                        )

                        Spacer(modifier = Modifier.width(8.dp))

                        Column {
                            Text(
                                text = "Envío desde ${pedido.envioDesde.ifBlank { "Arequipa" }}",
                                fontSize = 13.sp,
                                color = Color.DarkGray
                            )

                            if (pedido.direccionEntrega.isNotBlank()) {
                                Text(
                                    text = "Entrega: ${pedido.direccionEntrega}",
                                    fontSize = 12.sp,
                                    color = Color.Gray,
                                    lineHeight = 17.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (pedido.tipoPago == "efectivo") Color(0xFFFFF8E1) else Color(0xFFE3F2FD)
                ),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Payment,
                        contentDescription = null,
                        tint = if (pedido.tipoPago == "efectivo") Color(0xFFF57F17) else Color(0xFF1565C0),
                        modifier = Modifier.size(28.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Forma de pago",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )

                        Text(
                            text = if (pedido.tipoPago == "efectivo") {
                                "Efectivo al recibir"
                            } else {
                                "Pago en línea"
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = if (pedido.tipoPago == "efectivo") Color(0xFFF57F17) else Color(0xFF1565C0)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Resumen del pedido",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = GreenDark
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (pedido.items.isEmpty()) {
                        Text(
                            text = pedido.itemsResumen.ifBlank { "No hay detalle de productos disponible." },
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    } else {
                        pedido.items.forEach { item ->
                            FilaItemSeguimiento(item = item)
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(10.dp))

                    FilaMontoSeguimiento(
                        label = "Subtotal",
                        monto = subtotal,
                        destacado = false
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    FilaMontoSeguimiento(
                        label = "Costo de envío",
                        monto = pedido.costoEnvio,
                        destacado = false
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    HorizontalDivider()

                    Spacer(modifier = Modifier.height(8.dp))

                    FilaMontoSeguimiento(
                        label = "Total",
                        monto = total,
                        destacado = true
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FilaItemSeguimiento(item: ItemCarrito) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = item.producto.emoji.ifBlank { "🌱" },
                fontSize = 30.sp
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column {
                Text(
                    text = item.producto.nombre,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "${item.presentacion.nombre} x${item.cantidad}",
                    color = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }

        Text(
            text = "S/ ${"%.2f".format(item.presentacion.precio * item.cantidad)}",
            fontWeight = FontWeight.Bold,
            color = GreenDark,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun FilaMontoSeguimiento(
    label: String,
    monto: Double,
    destacado: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = if (destacado) Color.Black else Color.Gray,
            fontSize = if (destacado) 16.sp else 13.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal
        )

        Text(
            text = "S/ ${"%.2f".format(monto)}",
            color = if (destacado) GreenDark else Color.Gray,
            fontSize = if (destacado) 16.sp else 13.sp,
            fontWeight = if (destacado) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun EstadoChipSeguimiento(estadoIndex: Int) {
    val (texto, color) = when (estadoIndex) {
        0 -> "En cosecha" to Color(0xFF4CAF50)
        1 -> "En camino" to Color(0xFFFF9800)
        2 -> "Entregado" to GreenDark
        else -> "Pendiente" to Color.Gray
    }

    Box(
        modifier = Modifier
            .background(color.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = texto,
            color = color,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

// ── Barra de estados animada ──────────────────────────────────────────────────

@Composable
fun BarraEstados(estadoActual: Int) {
    val estadoSeguro = estadoActual.coerceIn(0, estadosPedido.lastIndex)

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        estadosPedido.forEachIndexed { index, _ ->
            val completado = index < estadoSeguro
            val esActual = index == estadoSeguro

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (esActual) 30.dp else 23.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            completado -> GreenDark
                            esActual -> GoldenBtn
                            else -> Color.LightGray
                        }
                    )
            ) {
                if (completado) {
                    Text(
                        text = "✓",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (index < estadosPedido.size - 1) {
                val progreso by animateFloatAsState(
                    targetValue = if (index < estadoSeguro) 1f else 0f,
                    animationSpec = tween(800),
                    label = "progreso"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .background(Color.LightGray, RoundedCornerShape(2.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progreso)
                            .background(GreenDark, RoundedCornerShape(2.dp))
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(8.dp))

    Row(modifier = Modifier.fillMaxWidth()) {
        estadosPedido.forEachIndexed { index, estado ->
            Text(
                text = estado,
                fontSize = 11.sp,
                color = when {
                    index < estadoSeguro -> GreenDark
                    index == estadoSeguro -> GoldenBtn
                    else -> Color.LightGray
                },
                fontWeight = if (index == estadoSeguro) FontWeight.Bold else FontWeight.Normal,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private fun formatearFechaSeguimiento(timestamp: Long): String {
    return try {
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE")).format(Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}

private fun estadoPedidoTexto(estadoIndex: Int): String {
    return when (estadoIndex) {
        0 -> "En cosecha"
        1 -> "En camino"
        2 -> "Entregado"
        else -> "Pendiente"
    }
}
