package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// ── Modelo de notificación ────────────────────────────────────────────────────
// Importante: si también tienes Notificacion en Modelos.kt, bórrala de Modelos.kt.
// Debe existir solo una vez en el proyecto.

data class Notificacion(
    val id: String = "",
    val tipo: String = "",      // pedido, promo, precio, stock, soporte, sistema
    val titulo: String = "",
    val mensaje: String = "",
    val leida: Boolean = false,
    val timestamp: Long = 0L
)

private fun DataSnapshot.alertaString(path: String, default: String = ""): String {
    return child(path).value as? String ?: default
}

private fun DataSnapshot.alertaBoolean(path: String, default: Boolean = false): Boolean {
    return child(path).value as? Boolean ?: default
}

private fun DataSnapshot.alertaLong(path: String, default: Long = 0L): Long {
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

// ── Pantalla de Alertas ───────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlertasScreen(
    uid: String,
    onBack: (() -> Unit)? = null
) {
    val isPreview = LocalInspectionMode.current
    val uidFinal = if (uid.isNotBlank()) {
        uid
    } else if (!isPreview) {
        FirebaseAuth.getInstance().currentUser?.uid ?: ""
    } else {
        ""
    }

    val db = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    var notificaciones by remember { mutableStateOf<List<Notificacion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uidFinal, db) {
        val database = db

        if (database == null || uidFinal.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val ref = database
                .child("notificaciones")
                .child(uidFinal)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notificaciones = snapshot.children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null

                        Notificacion(
                            id = child.alertaString("id", id),
                            tipo = child.alertaString("tipo"),
                            titulo = child.alertaString("titulo"),
                            mensaje = child.alertaString("mensaje"),
                            leida = child.alertaBoolean("leida", false),
                            timestamp = child.alertaLong("timestamp")
                        )
                    }.sortedByDescending { it.timestamp }

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    mensaje = "No se pudieron cargar las notificaciones"
                }
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    fun marcarComoLeida(notificacion: Notificacion) {
        val database = db ?: return
        if (uidFinal.isEmpty() || notificacion.id.isBlank() || notificacion.leida) return

        database.child("notificaciones")
            .child(uidFinal)
            .child(notificacion.id)
            .child("leida")
            .setValue(true)
    }

    fun marcarTodasComoLeidas() {
        val database = db ?: return
        if (uidFinal.isEmpty()) return

        val updates = mutableMapOf<String, Any>()

        notificaciones
            .filter { !it.leida }
            .forEach { notif ->
                updates["/notificaciones/$uidFinal/${notif.id}/leida"] = true
            }

        if (updates.isNotEmpty()) {
            database.updateChildren(updates)
                .addOnSuccessListener {
                    mensaje = "Notificaciones marcadas como leídas"
                }
                .addOnFailureListener {
                    mensaje = "No se pudieron actualizar las notificaciones"
                }
        }
    }

    mensaje?.let { texto ->
        LaunchedEffect(texto) {
            kotlinx.coroutines.delay(1300)
            mensaje = null
        }
    }

    val noLeidas = notificaciones.count { !it.leida }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F0))
    ) {
        // Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Volver",
                                tint = GreenDark
                            )
                        }

                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(GreenDark.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Notificaciones",
                            fontWeight = FontWeight.Bold,
                            fontSize = 20.sp,
                            color = GreenDark
                        )

                        Text(
                            text = if (noLeidas > 0) "$noLeidas sin leer" else "Todo al día",
                            fontSize = 12.sp,
                            color = Color.Gray
                        )
                    }

                    if (noLeidas > 0) {
                        TextButton(onClick = { marcarTodasComoLeidas() }) {
                            Icon(
                                imageVector = Icons.Outlined.DoneAll,
                                contentDescription = null,
                                tint = GreenDark,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(4.dp))

                            Text(
                                text = "Marcar",
                                color = GreenDark,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (mensaje != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = mensaje ?: "",
                        color = GreenDark,
                        fontSize = 12.sp
                    )
                }
            }
        }

        when {
            cargando -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GreenDark)
                }
            }

            notificaciones.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("🔔", fontSize = 64.sp)

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Sin notificaciones",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )

                        Text(
                            text = "Aquí verás alertas de tus pedidos,\npromociones, stock y soporte.",
                            color = Color.Gray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = notificaciones,
                        key = { it.id }
                    ) { notif ->
                        TarjetaNotificacion(
                            notif = notif,
                            onLeer = { marcarComoLeida(notif) }
                        )
                    }

                    item {
                        Spacer(modifier = Modifier.height(80.dp))
                    }
                }
            }
        }
    }
}

// ── Tarjeta de notificación ───────────────────────────────────────────────────

@Composable
fun TarjetaNotificacion(
    notif: Notificacion,
    onLeer: () -> Unit
) {
    val (emoji, colorFondo, colorIcono) = when (notif.tipo) {
        "pedido" -> Triple("📦", Color(0xFFE8F5E9), GreenDark)
        "promo" -> Triple("🎁", Color(0xFFFFF8E1), Color(0xFFF57F17))
        "precio" -> Triple("📉", Color(0xFFE3F2FD), Color(0xFF1565C0))
        "stock" -> Triple("⚠️", Color(0xFFFFEBEE), Color(0xFFD32F2F))
        "soporte" -> Triple("💬", Color(0xFFF3E5F5), Color(0xFF6A1B9A))
        "sistema" -> Triple("🌱", Color(0xFFE8F5E9), GreenDark)
        else -> Triple("🔔", Color(0xFFF5F5F5), Color.Gray)
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onLeer() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (notif.leida) Color.White else Color(0xFFF0FAF0)
        ),
        elevation = CardDefaults.cardElevation(if (notif.leida) 1.dp else 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(colorFondo),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 24.sp)
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = notif.titulo.ifBlank { "Notificación" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (!notif.leida) {
                        Spacer(modifier = Modifier.width(8.dp))

                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(GreenDark)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = notif.mensaje,
                    fontSize = 13.sp,
                    color = Color.Gray,
                    lineHeight = 18.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis
                )

                if (notif.timestamp > 0L) {
                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = formatearFechaNotificacion(notif.timestamp),
                        fontSize = 10.sp,
                        color = Color.LightGray
                    )
                }
            }
        }
    }
}

private fun formatearFechaNotificacion(timestamp: Long): String {
    return try {
        val formato = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("es", "PE"))
        formato.format(Date(timestamp))
    } catch (_: Exception) {
        ""
    }
}