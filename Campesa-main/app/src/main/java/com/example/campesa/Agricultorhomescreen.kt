package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private fun DataSnapshot.agString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.agDouble(path: String, default: Double = 0.0): Double {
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

private fun DataSnapshot.agInt(path: String, default: Int = 0): Int {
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

private fun DataSnapshot.agBool(path: String, default: Boolean = false): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

@Composable
fun AgricultorHomeScreen(
    onLogout: () -> Unit,
    onMisProductos: () -> Unit,
    onMisPedidos: () -> Unit,
    onPublicarProducto: () -> Unit,
    onMisVentas: () -> Unit,
    onAsistenteIA: () -> Unit,
    onNotificaciones: () -> Unit,
    onSoporteAdmin: () -> Unit,
    onInfoPersonal: () -> Unit,
    onConfiguracion: () -> Unit,
    onAcercaDe: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) {
        "preview_agricultor"
    } else {
        FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    }

    val db = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var apodo by remember { mutableStateOf("") }
    var ubicacion by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var rating by remember { mutableStateOf(4.5) }

    var totalProductos by remember { mutableIntStateOf(0) }
    var productosStockBajo by remember { mutableIntStateOf(0) }
    var totalPedidos by remember { mutableIntStateOf(0) }
    var pedidosPendientes by remember { mutableIntStateOf(0) }
    var ventasTotales by remember { mutableStateOf(0.0) }

    var showMenu by remember { mutableStateOf(false) }
    var cargando by remember { mutableStateOf(true) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val agricultorRef = database.child("agricultores").child(uid)
            val productosRef = database.child("productos")
            val pedidosRef = database.child("pedidosAgricultores").child(uid)

            val agricultorListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre = snapshot.agString("nombre")
                    apellidos = snapshot.agString("apellidos")
                    apodo = snapshot.agString("apodo")
                    ubicacion = snapshot.agString("direccion", "Perú")
                    email = snapshot.agString(
                        "email",
                        FirebaseAuth.getInstance().currentUser?.email.orEmpty()
                    )
                    rating = snapshot.agDouble("rating", 4.5)
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val productosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var activos = 0
                    var stockBajo = 0

                    snapshot.children.forEach { producto ->
                        val agricultorId = producto.agString("agricultorId")
                        val activo = producto.agBool("activo", true)

                        if (agricultorId == uid && activo) {
                            activos++

                            val stock = producto.agInt("stock")
                            val stockMinimo = producto.agInt("stockMinimo")

                            if (stockMinimo > 0 && stock <= stockMinimo) {
                                stockBajo++
                            }
                        }
                    }

                    totalProductos = activos
                    productosStockBajo = stockBajo
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var pedidos = 0
                    var pendientes = 0
                    var ventas = 0.0

                    snapshot.children.forEach { pedido ->
                        pedidos++

                        val estadoIndex = pedido.agInt("estadoIndex")
                        val total = pedido.agDouble("total")

                        if (estadoIndex < 2) {
                            pendientes++
                        }

                        ventas += total
                    }

                    totalPedidos = pedidos
                    pedidosPendientes = pendientes
                    ventasTotales = ventas
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            agricultorRef.addValueEventListener(agricultorListener)
            productosRef.addValueEventListener(productosListener)
            pedidosRef.addValueEventListener(pedidosListener)

            onDispose {
                agricultorRef.removeEventListener(agricultorListener)
                productosRef.removeEventListener(productosListener)
                pedidosRef.removeEventListener(pedidosListener)
            }
        }
    }

    val nombreVisible = apodo
        .ifBlank { nombre }
        .ifBlank { "Agricultor" }

    val nombreCompleto = "$nombre $apellidos"
        .trim()
        .ifBlank { nombreVisible }

    Box(modifier = Modifier.fillMaxSize()) {

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF5F5F0)),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(GreenDark, GreenMid)
                            )
                        )
                        .statusBarsPadding()
                        .padding(24.dp)
                ) {
                    IconButton(
                        onClick = { showMenu = true },
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .zIndex(10f)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Menu,
                            contentDescription = "Menú",
                            tint = Color.White
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(start = 58.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = nombreVisible.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = nombreVisible,
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            color = Color.White
                        )

                        if (nombreCompleto != nombreVisible) {
                            Text(
                                text = nombreCompleto,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.8f),
                                modifier = Modifier.size(14.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = ubicacion.ifBlank { "Perú" },
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.8f)
                            )
                        }

                        if (email.isNotBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = email,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.70f)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .background(GoldenBtn, RoundedCornerShape(20.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Outlined.Verified,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(14.dp)
                                )

                                Spacer(modifier = Modifier.width(4.dp))

                                Text(
                                    text = "Agricultor verificado",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (cargando) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GreenDark)
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(16.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(2.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AgricultorStatItem(valor = "$totalProductos", label = "Productos")
                            VerticalDivider(modifier = Modifier.height(40.dp))
                            AgricultorStatItem(valor = "$totalPedidos", label = "Pedidos")
                            VerticalDivider(modifier = Modifier.height(40.dp))
                            AgricultorStatItem(valor = "$rating ⭐", label = "Rating")
                        }

                        Spacer(modifier = Modifier.height(14.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            AgricultorStatItem(valor = "$pedidosPendientes", label = "Pendientes")
                            VerticalDivider(modifier = Modifier.height(40.dp))
                            AgricultorStatItem(valor = "$productosStockBajo", label = "Stock bajo")
                            VerticalDivider(modifier = Modifier.height(40.dp))
                            AgricultorStatItem(valor = "S/ ${"%.0f".format(ventasTotales)}", label = "Ventas")
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(20.dp))

                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    AgricultorMenuItem(
                        icono = Icons.Outlined.Inventory2,
                        titulo = "Mis productos",
                        subtitulo = if (productosStockBajo > 0) {
                            "$totalProductos productos · $productosStockBajo con stock bajo"
                        } else {
                            "$totalProductos productos activos"
                        },
                        colorFondo = Color(0xFFE8F5E9),
                        onClick = onMisProductos
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.ShoppingBag,
                        titulo = "Mis pedidos",
                        subtitulo = if (pedidosPendientes > 0) {
                            "$pedidosPendientes pedidos pendientes"
                        } else {
                            "Sin pedidos pendientes"
                        },
                        colorFondo = Color(0xFFE3F2FD),
                        onClick = onMisPedidos
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.AddBox,
                        titulo = "Publicar producto",
                        subtitulo = "Agrega foto, unidad, precio, stock e inventario",
                        colorFondo = Color(0xFFFFF8E1),
                        onClick = onPublicarProducto
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.SupportAgent,
                        titulo = "Comunicación con admin",
                        subtitulo = "Mensajes por reclamos, productos o soporte",
                        colorFondo = Color(0xFFE3F2FD),
                        onClick = onSoporteAdmin
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.SmartToy,
                        titulo = "Asistente IA",
                        subtitulo = "Consulta stock, ventas, precios y publicaciones",
                        colorFondo = Color(0xFFFBE9E7),
                        onClick = onAsistenteIA
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.Notifications,
                        titulo = "Avisos de Campesa",
                        subtitulo = if (productosStockBajo > 0) {
                            "$productosStockBajo productos con stock bajo"
                        } else {
                            "Avisos sobre pedidos, stock y productos"
                        },
                        colorFondo = Color(0xFFFFF3E0),
                        onClick = onNotificaciones
                    )

                    AgricultorMenuItem(
                        icono = Icons.Outlined.BarChart,
                        titulo = "Mis ventas",
                        subtitulo = "Ingresos acumulados: S/ ${"%.2f".format(ventasTotales)}",
                        colorFondo = Color(0xFFF3E5F5),
                        onClick = onMisVentas
                    )
                }

                Spacer(modifier = Modifier.height(32.dp))
            }
        }

        if (showMenu) {
            AgricultorMenuDrawer(
                onClose = { showMenu = false },
                onInfoPersonal = {
                    showMenu = false
                    onInfoPersonal()
                },
                onConfiguracion = {
                    showMenu = false
                    onConfiguracion()
                },
                onAcercaDe = {
                    showMenu = false
                    onAcercaDe()
                },
                onLogout = {
                    showMenu = false
                    onLogout()
                }
            )
        }
    }
}

@Composable
fun AgricultorStatItem(valor: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valor,
            fontWeight = FontWeight.Bold,
            fontSize = if (valor.length > 7) 16.sp else 20.sp,
            color = GreenDark
        )

        Text(
            text = label,
            fontSize = 12.sp,
            color = Color.Gray
        )
    }
}

@Composable
fun AgricultorMenuItem(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    colorFondo: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colorFondo),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = GreenDark,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text = subtitulo,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }

            Icon(
                imageVector = Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = Color.LightGray
            )
        }
    }
}