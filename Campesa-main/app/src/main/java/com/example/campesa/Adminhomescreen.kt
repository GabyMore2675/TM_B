package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.database.*

@Composable
fun AdminHomeScreen(
    onUsuarios: () -> Unit,
    onPedidos: () -> Unit,
    onProductos: () -> Unit,
    onEstadisticas: () -> Unit,
    onSoporte: () -> Unit,
    onLogout: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val db = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    var totalClientes by remember { mutableIntStateOf(0) }
    var totalAgricultores by remember { mutableIntStateOf(0) }
    var totalProductos by remember { mutableIntStateOf(0) }
    var totalPedidos by remember { mutableIntStateOf(0) }
    var pedidosPendientes by remember { mutableIntStateOf(0) }
    var ventasTotales by remember { mutableStateOf(0.0) }
    var conversacionesSoporte by remember { mutableIntStateOf(0) }
    var cargando by remember { mutableStateOf(true) }

    DisposableEffect(db) {
        val database = db

        if (database == null) {
            cargando = false
            onDispose { }
        } else {
            val clientesRef = database.child("clientes")
            val agricultoresRef = database.child("agricultores")
            val productosRef = database.child("productos")
            val pedidosRef = database.child("pedidos")
            val ayudaRef = database.child("ayuda")

            val clientesListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    totalClientes = snapshot.children.count { cliente ->
                        val estado = cliente.child("estado").getValue(String::class.java) ?: "activo"
                        estado == "activo"
                    }
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val agricultoresListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    totalAgricultores = snapshot.children.count { agricultor ->
                        val estado = agricultor.child("estado").getValue(String::class.java) ?: "activo"
                        estado == "activo"
                    }
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val productosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    totalProductos = snapshot.children.count { producto ->
                        val activo = producto.child("activo").getValue(Boolean::class.java) ?: true
                        activo
                    }
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    var contadorPedidos = 0
                    var contadorPendientes = 0
                    var sumaVentas = 0.0

                    snapshot.children.forEach { clienteNode ->
                        clienteNode.children.forEach { pedidoNode ->
                            contadorPedidos++

                            val estadoIndex = when (val value = pedidoNode.child("estadoIndex").value) {
                                is Long -> value.toInt()
                                is Int -> value
                                is Double -> value.toInt()
                                else -> 0
                            }

                            val total = when (val value = pedidoNode.child("total").value) {
                                is Long -> value.toDouble()
                                is Int -> value.toDouble()
                                is Double -> value
                                is Float -> value.toDouble()
                                else -> 0.0
                            }

                            if (estadoIndex < 2) {
                                contadorPendientes++
                            }

                            sumaVentas += total
                        }
                    }

                    totalPedidos = contadorPedidos
                    pedidosPendientes = contadorPendientes
                    ventasTotales = sumaVentas
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            val ayudaListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    conversacionesSoporte = snapshot.children.count { conversacion ->
                        val abierto = conversacion.child("info").child("abierto").getValue(Boolean::class.java) ?: false
                        abierto
                    }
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
            ayudaRef.addValueEventListener(ayudaListener)

            onDispose {
                clientesRef.removeEventListener(clientesListener)
                agricultoresRef.removeEventListener(agricultoresListener)
                productosRef.removeEventListener(productosListener)
                pedidosRef.removeEventListener(pedidosListener)
                ayudaRef.removeEventListener(ayudaListener)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF7F7F7))
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.White)
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Panel de Administración",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.Black
                )
                Text(
                    text = "Campesa",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            IconButton(onClick = onLogout) {
                Icon(
                    imageVector = Icons.Outlined.Logout,
                    contentDescription = "Cerrar sesión",
                    tint = Color(0xFFD32F2F)
                )
            }
        }

        HorizontalDivider()

        if (cargando) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(90.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = GreenDark)
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumenCard(
                valor = "$totalClientes",
                label = "Clientes",
                icono = Icons.Outlined.Person,
                modifier = Modifier.weight(1f)
            )

            ResumenCard(
                valor = "$totalAgricultores",
                label = "Agricultores",
                icono = Icons.Outlined.Agriculture,
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumenCard(
                valor = "$totalProductos",
                label = "Productos",
                icono = Icons.Outlined.Inventory2,
                modifier = Modifier.weight(1f)
            )

            ResumenCard(
                valor = "$totalPedidos",
                label = "Pedidos",
                icono = Icons.Outlined.ReceiptLong,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ResumenCard(
                valor = "$pedidosPendientes",
                label = "Pendientes",
                icono = Icons.Outlined.PendingActions,
                modifier = Modifier.weight(1f)
            )

            ResumenCard(
                valor = "S/ ${"%.2f".format(ventasTotales)}",
                label = "Ventas",
                icono = Icons.Outlined.Payments,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Text(
            text = "Gestión",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            color = Color.Gray,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(8.dp))

        Column(
            modifier = Modifier.padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            AdminListItem(
                icon = Icons.Outlined.People,
                label = "Usuarios",
                subtitulo = "Clientes, agricultores y administradores",
                badge = totalClientes + totalAgricultores,
                onClick = onUsuarios
            )

            AdminListItem(
                icon = Icons.Outlined.ReceiptLong,
                label = "Pedidos",
                subtitulo = "Pedidos registrados y seguimiento",
                badge = pedidosPendientes,
                onClick = onPedidos
            )

            AdminListItem(
                icon = Icons.Outlined.Inventory2,
                label = "Productos",
                subtitulo = "Catálogo e inventario publicado",
                badge = totalProductos,
                onClick = onProductos
            )

            AdminListItem(
                icon = Icons.Outlined.BarChart,
                label = "Estadísticas",
                subtitulo = "Ventas, pedidos y actividad general",
                badge = totalPedidos,
                onClick = onEstadisticas
            )

            AdminListItem(
                icon = Icons.Outlined.SupportAgent,
                label = "Reportes y Soporte",
                subtitulo = "Conversaciones abiertas de ayuda",
                badge = conversacionesSoporte,
                onClick = onSoporte
            )
        }

        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun ResumenCard(
    valor: String,
    label: String,
    icono: ImageVector,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icono,
                contentDescription = null,
                tint = GreenDark,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = valor,
                fontWeight = FontWeight.Bold,
                fontSize = if (valor.length > 8) 18.sp else 24.sp,
                color = GreenDark
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = label,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }
    }
}

@Composable
fun AdminListItem(
    icon: ImageVector,
    label: String,
    subtitulo: String,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF555555),
            modifier = Modifier.size(22.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )

            Text(
                text = subtitulo,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        if (badge > 0) {
            Box(
                modifier = Modifier
                    .background(GreenDark.copy(alpha = 0.12f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$badge",
                    color = GreenDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(18.dp)
        )
    }

    HorizontalDivider(color = Color(0xFFEEEEEE))
}