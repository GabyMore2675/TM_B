package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.AttachMoney
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.ShoppingCart
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private data class VentaPedidoAgricultor(
    val id: String = "",
    val numeroPedido: String = "",
    val clienteNombre: String = "",
    val clienteEmail: String = "",
    val items: String = "",
    val total: Double = 0.0,
    val tipoPago: String = "",
    val estadoIndex: Int = 0,
    val estadoTexto: String = "",
    val fecha: Long = 0L
)

private data class ProductoVendidoResumen(
    val nombre: String = "",
    val emoji: String = "🌱",
    val cantidad: Int = 0,
    val total: Double = 0.0
)

private data class ProductoStockVentas(
    val nombre: String = "",
    val emoji: String = "🌱",
    val stock: Int = 0,
    val stockMinimo: Int = 0
)

private fun DataSnapshot.ventasString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.ventasDouble(path: String, default: Double = 0.0): Double {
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

private fun DataSnapshot.ventasInt(path: String, default: Int = 0): Int {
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

private fun DataSnapshot.ventasLong(path: String, default: Long = 0L): Long {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MisVentasScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var pedidos by remember { mutableStateOf<List<VentaPedidoAgricultor>>(emptyList()) }
    var productosVendidos by remember { mutableStateOf<List<ProductoVendidoResumen>>(emptyList()) }
    var productosStockBajo by remember { mutableStateOf<List<ProductoStockVentas>>(emptyList()) }

    var totalVentas by remember { mutableStateOf(0.0) }
    var totalPedidos by remember { mutableIntStateOf(0) }
    var pedidosEntregados by remember { mutableIntStateOf(0) }
    var pedidosEnCurso by remember { mutableIntStateOf(0) }
    var ventasEfectivo by remember { mutableStateOf(0.0) }
    var ventasOnline by remember { mutableStateOf(0.0) }
    var promedioPedido by remember { mutableStateOf(0.0) }
    var cargando by remember { mutableStateOf(true) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val pedidosRef = database.child("pedidosAgricultores").child(uid)
            val productosRef = database.child("productos")

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var total = 0.0
                    var efectivo = 0.0
                    var online = 0.0
                    var entregados = 0
                    var enCurso = 0

                    val listaPedidos = mutableListOf<VentaPedidoAgricultor>()
                    val resumenProductos = mutableMapOf<String, ProductoVendidoResumen>()

                    snapshot.children.forEach { pedidoNode ->
                        val id = pedidoNode.key ?: ""
                        val monto = pedidoNode.ventasDouble("total")
                        val tipoPago = pedidoNode.ventasString("tipoPago", "efectivo")
                        val estado = pedidoNode.ventasInt("estadoIndex")

                        total += monto

                        if (tipoPago == "efectivo") {
                            efectivo += monto
                        } else {
                            online += monto
                        }

                        if (estado == 2) {
                            entregados++
                        } else {
                            enCurso++
                        }

                        listaPedidos.add(
                            VentaPedidoAgricultor(
                                id = id,
                                numeroPedido = pedidoNode.ventasString("numeroPedido", id),
                                clienteNombre = pedidoNode.ventasString("clienteNombre", "Cliente"),
                                clienteEmail = pedidoNode.ventasString("clienteEmail"),
                                items = pedidoNode.ventasString("items"),
                                total = monto,
                                tipoPago = tipoPago,
                                estadoIndex = estado,
                                estadoTexto = pedidoNode.ventasString("estadoTexto", estadosPedido.getOrElse(estado) { "Pendiente" }),
                                fecha = pedidoNode.ventasLong("fecha")
                            )
                        )

                        pedidoNode.child("itemsDetalle").children.forEach { itemNode ->
                            val productoId = itemNode.ventasString("productoId")
                            val nombre = itemNode.ventasString("nombre", "Producto")
                            val emoji = itemNode.ventasString("emoji", "🌱")
                            val cantidad = itemNode.ventasInt("cantidad")
                            val subtotal = itemNode.ventasDouble("subtotal")

                            val clave = productoId.ifBlank { nombre }
                            val anterior = resumenProductos[clave]
                            resumenProductos[clave] = ProductoVendidoResumen(
                                nombre = nombre,
                                emoji = emoji,
                                cantidad = (anterior?.cantidad ?: 0) + cantidad,
                                total = (anterior?.total ?: 0.0) + subtotal
                            )
                        }
                    }

                    totalVentas = total
                    totalPedidos = listaPedidos.size
                    pedidosEntregados = entregados
                    pedidosEnCurso = enCurso
                    ventasEfectivo = efectivo
                    ventasOnline = online
                    promedioPedido = if (listaPedidos.isNotEmpty()) total / listaPedidos.size else 0.0
                    pedidos = listaPedidos.sortedByDescending { it.fecha }
                    productosVendidos = resumenProductos.values
                        .sortedByDescending { it.total }
                        .take(5)

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val productosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    productosStockBajo = snapshot.children.mapNotNull { producto ->
                        val agricultorId = producto.ventasString("agricultorId")
                        val activo = producto.child("activo").getValue(Boolean::class.java) ?: true
                        val stock = producto.ventasInt("stock")
                        val stockMinimo = producto.ventasInt("stockMinimo")

                        if (agricultorId == uid && activo && stockMinimo > 0 && stock <= stockMinimo) {
                            ProductoStockVentas(
                                nombre = producto.ventasString("nombre", "Producto"),
                                emoji = producto.ventasString("emoji", "🌱"),
                                stock = stock,
                                stockMinimo = stockMinimo
                            )
                        } else {
                            null
                        }
                    }.sortedBy { it.stock }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            pedidosRef.addValueEventListener(pedidosListener)
            productosRef.addValueEventListener(productosListener)

            onDispose {
                pedidosRef.removeEventListener(pedidosListener)
                productosRef.removeEventListener(productosListener)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Mis Ventas",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenDark)
            )
        },
        containerColor = Color(0xFFF5F5F0)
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

        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = GreenDark),
                elevation = CardDefaults.cardElevation(4.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AttachMoney,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Ingresos totales",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "S/ ${"%.2f".format(totalVentas)}",
                        color = Color.White,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "$totalPedidos pedidos registrados",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaStatVenta(
                    icon = Icons.Default.CheckCircle,
                    color = Color(0xFF4CAF50),
                    valor = "$pedidosEntregados",
                    label = "Entregados",
                    modifier = Modifier.weight(1f)
                )

                TarjetaStatVenta(
                    icon = Icons.Default.LocalShipping,
                    color = Color(0xFFFF9800),
                    valor = "$pedidosEnCurso",
                    label = "En curso",
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TarjetaStatVenta(
                    icon = Icons.Outlined.ReceiptLong,
                    color = GreenDark,
                    valor = "$totalPedidos",
                    label = "Pedidos",
                    modifier = Modifier.weight(1f)
                )

                TarjetaStatVenta(
                    icon = Icons.Outlined.TrendingUp,
                    color = Color(0xFF6A1B9A),
                    valor = "S/ ${"%.0f".format(promedioPedido)}",
                    label = "Promedio",
                    modifier = Modifier.weight(1f)
                )
            }

            if (productosStockBajo.isNotEmpty()) {
                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Alertas de inventario",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFFD32F2F)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        productosStockBajo.take(3).forEach { producto ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.WarningAmber,
                                    contentDescription = null,
                                    tint = Color(0xFFD32F2F),
                                    modifier = Modifier.size(20.dp)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Text(
                                    text = "${producto.emoji} ${producto.nombre}: stock ${producto.stock} / mínimo ${producto.stockMinimo}",
                                    fontSize = 12.sp,
                                    color = Color(0xFFD32F2F),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Ingresos por tipo de pago",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = GreenDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    FilaIngresoVenta("💵 Efectivo", ventasEfectivo, totalVentas)
                    Spacer(modifier = Modifier.height(12.dp))
                    FilaIngresoVenta("💳 En línea", ventasOnline, totalVentas)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Productos más vendidos",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = GreenDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (productosVendidos.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Aún no hay productos vendidos",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        productosVendidos.forEachIndexed { index, producto ->
                            ProductoVendidoRow(
                                posicion = index + 1,
                                producto = producto
                            )

                            if (index < productosVendidos.lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "Últimos pedidos",
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = GreenDark
            )

            Spacer(modifier = Modifier.height(10.dp))

            if (pedidos.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Todavía no tienes ventas registradas",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                pedidos.take(5).forEach { pedido ->
                    UltimoPedidoVentaCard(pedido = pedido)
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TarjetaStatVenta(
    icon: ImageVector,
    color: Color,
    valor: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(28.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = valor,
                fontWeight = FontWeight.Bold,
                fontSize = if (valor.length > 8) 16.sp else 20.sp,
                maxLines = 1,
                color = Color.Black
            )

            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
private fun FilaIngresoVenta(
    label: String,
    monto: Double,
    total: Double
) {
    val porcentaje = if (total > 0) (monto / total).toFloat() else 0f

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium
            )

            Text(
                text = "S/ ${"%.2f".format(monto)}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = GreenDark
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        LinearProgressIndicator(
            progress = { porcentaje },
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp)),
            color = GreenDark,
            trackColor = Color(0xFFE0E0E0)
        )
    }
}

@Composable
private fun ProductoVendidoRow(
    posicion: Int,
    producto: ProductoVendidoResumen
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .background(GreenDark.copy(alpha = 0.12f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$posicion",
                color = GreenDark,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Text(
            text = producto.emoji,
            fontSize = 24.sp
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = producto.nombre,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = "${producto.cantidad} unidades vendidas",
                color = Color.Gray,
                fontSize = 11.sp
            )
        }

        Text(
            text = "S/ ${"%.2f".format(producto.total)}",
            fontWeight = FontWeight.Bold,
            color = GreenDark,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun UltimoPedidoVentaCard(pedido: VentaPedidoAgricultor) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(GreenDark.copy(alpha = 0.12f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.ShoppingCart,
                    contentDescription = null,
                    tint = GreenDark,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Pedido #${pedido.numeroPedido}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = pedido.items.ifBlank { pedido.clienteEmail.ifBlank { pedido.clienteNombre } },
                    color = Color.Gray,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "S/ ${"%.2f".format(pedido.total)}",
                    fontWeight = FontWeight.Bold,
                    color = GreenDark,
                    fontSize = 13.sp
                )

                Text(
                    text = estadosPedido.getOrElse(pedido.estadoIndex) { "Pendiente" },
                    color = Color.Gray,
                    fontSize = 10.sp
                )
            }
        }
    }
}