package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

@Composable
fun MenuCliente(
    onInformacionPersonal: () -> Unit,
    onAyuda: () -> Unit,
    onMisPedidos: () -> Unit,
    onFavoritos: () -> Unit,
    onDirecciones: () -> Unit,
    onNotificaciones: () -> Unit,
    onInformacionLegal: () -> Unit,
    onLibroReclamaciones: () -> Unit,
    onLogout: () -> Unit,
    onEliminarCuenta: () -> Unit,
    onClose: () -> Unit
) {
    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser
    val uid = currentUser?.uid ?: ""
    val db = remember { FirebaseDatabase.getInstance().reference }

    var nombreUsuario by remember { mutableStateOf("") }
    var apellidosUsuario by remember { mutableStateOf("") }
    var apodoUsuario by remember { mutableStateOf("") }
    var emailUsuario by remember { mutableStateOf(currentUser?.email ?: "") }
    var noLeidas by remember { mutableIntStateOf(0) }
    var pedidosActivos by remember { mutableIntStateOf(0) }
    var mostrarDialogEliminar by remember { mutableStateOf(false) }

    DisposableEffect(uid) {
        if (uid.isBlank()) {
            onDispose { }
        } else {
            val clienteRef = db.child("clientes").child(uid)
            val notificacionesRef = db.child("notificaciones").child(uid)
            val pedidosRef = db.child("pedidos").child(uid)

            val clienteListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombreUsuario = snapshot.child("nombre").getValue(String::class.java) ?: ""
                    apellidosUsuario = snapshot.child("apellidos").getValue(String::class.java) ?: ""
                    apodoUsuario = snapshot.child("apodo").getValue(String::class.java) ?: ""
                    emailUsuario = snapshot.child("email").getValue(String::class.java)
                        ?: currentUser?.email
                                ?: ""
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val notificacionesListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    noLeidas = snapshot.children.count {
                        it.child("leida").getValue(Boolean::class.java) == false
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pedidosActivos = snapshot.children.count { pedido ->
                        val estadoIndex = when (val value = pedido.child("estadoIndex").value) {
                            is Long -> value.toInt()
                            is Int -> value
                            is Double -> value.toInt()
                            is Float -> value.toInt()
                            is Number -> value.toInt()
                            else -> 0
                        }

                        estadoIndex < 2
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            clienteRef.addValueEventListener(clienteListener)
            notificacionesRef.addValueEventListener(notificacionesListener)
            pedidosRef.addValueEventListener(pedidosListener)

            onDispose {
                clienteRef.removeEventListener(clienteListener)
                notificacionesRef.removeEventListener(notificacionesListener)
                pedidosRef.removeEventListener(pedidosListener)
            }
        }
    }

    if (mostrarDialogEliminar) {
        AlertDialog(
            onDismissRequest = { mostrarDialogEliminar = false },
            title = {
                Text(
                    text = "Eliminar cuenta",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "¿Seguro que deseas eliminar tu cuenta? Esta acción debe confirmarse desde la lógica de seguridad de Firebase."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        mostrarDialogEliminar = false
                        onClose()
                        onEliminarCuenta()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogEliminar = false }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    val nombreParaSaludo = apodoUsuario
        .ifBlank { nombreUsuario }
        .ifBlank { "Cliente" }

    val nombreCompleto = "$nombreUsuario $apellidosUsuario".trim()
    val inicial = nombreParaSaludo.firstOrNull()?.uppercaseChar()?.toString() ?: "C"

    BoxWithConstraints {
        val alturaMaxima = maxHeight

        ModalDrawerSheet(
            drawerContainerColor = Color.White,
            modifier = Modifier.height(alturaMaxima)
        ) {
            Column(modifier = Modifier.height(alturaMaxima)) {

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(GreenDark)
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = inicial,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "¡Hola, $nombreParaSaludo!",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )

                    if (nombreCompleto.isNotBlank() && nombreCompleto != nombreParaSaludo) {
                        Text(
                            text = nombreCompleto,
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }

                    Text(
                        text = emailUsuario,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        AccesoRapido(
                            icon = Icons.Default.Person,
                            label = "Información\npersonal",
                            onClick = {
                                onInformacionPersonal()
                                onClose()
                            },
                            modifier = Modifier.weight(1f)
                        )

                        AccesoRapido(
                            icon = Icons.Default.HeadsetMic,
                            label = "Ayuda",
                            onClick = {
                                onAyuda()
                                onClose()
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE))

                    MenuSeccion("Perfil")

                    MenuItemCliente(
                        icon = Icons.Default.LocationOn,
                        label = "Direcciones",
                        onClick = {
                            onDirecciones()
                            onClose()
                        }
                    )

                    MenuItemCliente(
                        icon = Icons.Default.FavoriteBorder,
                        label = "Favoritos",
                        onClick = {
                            onFavoritos()
                            onClose()
                        }
                    )

                    MenuSeccion("Pedidos")

                    MenuItemCliente(
                        icon = Icons.Default.ShoppingBag,
                        label = "Mis pedidos",
                        badge = pedidosActivos,
                        onClick = {
                            onMisPedidos()
                            onClose()
                        }
                    )

                    MenuSeccion("Configuración")

                    MenuItemCliente(
                        icon = Icons.Default.Notifications,
                        label = "Notificaciones",
                        badge = noLeidas,
                        onClick = {
                            onNotificaciones()
                            onClose()
                        }
                    )

                    MenuItemCliente(
                        icon = Icons.Default.Info,
                        label = "Información legal",
                        onClick = {
                            onInformacionLegal()
                            onClose()
                        }
                    )

                    MenuItemCliente(
                        icon = Icons.Default.MenuBook,
                        label = "Libro de reclamaciones",
                        onClick = {
                            onLibroReclamaciones()
                            onClose()
                        }
                    )

                    HorizontalDivider(color = Color(0xFFEEEEEE))

                    MenuSeccion("Sesión")

                    MenuItemCliente(
                        icon = Icons.AutoMirrored.Filled.ExitToApp,
                        label = "Cerrar sesión",
                        onClick = {
                            onClose()
                            onLogout()
                        }
                    )

                    MenuItemCliente(
                        icon = Icons.Default.DeleteOutline,
                        label = "Eliminar cuenta",
                        color = Color(0xFFD32F2F),
                        onClick = {
                            mostrarDialogEliminar = true
                        }
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun AccesoRapido(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1.3f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFFF2F2F2))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color(0xFF1A1A2E),
                modifier = Modifier.size(32.dp)
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = label,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
            color = Color(0xFF1A1A2E),
            lineHeight = 17.sp
        )
    }
}

@Composable
private fun MenuSeccion(titulo: String) {
    Text(
        text = titulo,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        color = Color.Black,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)
    )
}

@Composable
private fun MenuItemCliente(
    icon: ImageVector,
    label: String,
    color: Color = Color.Black,
    badge: Int = 0,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = color,
                modifier = Modifier.size(22.dp)
            )

            Spacer(modifier = Modifier.width(16.dp))

            Text(
                text = label,
                fontSize = 15.sp,
                color = color
            )
        }

        if (badge > 0) {
            Box(
                modifier = Modifier
                    .background(GoldenBtn, RoundedCornerShape(20.dp))
                    .padding(horizontal = 7.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (badge > 9) "9+" else "$badge",
                    color = Color.White,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.width(8.dp))
        }

        Icon(
            imageVector = Icons.Default.ChevronRight,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(20.dp)
        )
    }
}