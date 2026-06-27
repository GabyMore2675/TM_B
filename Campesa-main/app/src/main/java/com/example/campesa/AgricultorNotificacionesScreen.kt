package com.example.campesa

import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private data class NotificacionAgricultor(val id: String = "", val tipo: String = "", val titulo: String = "", val mensaje: String = "", val leida: Boolean = false, val timestamp: Long = 0L)
private fun DataSnapshot.naString(path: String, default: String = "") = child(path).getValue(String::class.java) ?: default
private fun DataSnapshot.naLong(path: String, default: Long = 0L): Long = when (val v = child(path).value) { is Long -> v; is Int -> v.toLong(); is Double -> v.toLong(); is Number -> v.toLong(); else -> default }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgricultorNotificacionesScreen(onBack: () -> Unit) {
    val uid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = FirebaseDatabase.getInstance().reference
    var notificaciones by remember { mutableStateOf<List<NotificacionAgricultor>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    DisposableEffect(uid) {
        if (uid.isBlank()) { cargando = false; onDispose { } } else {
            val ref = db.child("notificaciones").child(uid)
            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notificaciones = snapshot.children.mapNotNull { n ->
                        val id = n.key ?: return@mapNotNull null
                        NotificacionAgricultor(id, n.naString("tipo"), n.naString("titulo"), n.naString("mensaje"), n.child("leida").getValue(Boolean::class.java) ?: false, n.naLong("timestamp"))
                    }.sortedByDescending { it.timestamp }
                    cargando = false
                }
                override fun onCancelled(error: DatabaseError) { cargando = false }
            }
            ref.addValueEventListener(listener)
            onDispose { ref.removeEventListener(listener) }
        }
    }

    fun marcarTodas() {
        val updates = notificaciones.filter { !it.leida }.associate { "/notificaciones/$uid/${it.id}/leida" to true }
        if (updates.isNotEmpty()) db.updateChildren(updates)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Notificaciones", fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver", tint = GreenDark) } },
                actions = { IconButton(onClick = { marcarTodas() }) { Icon(Icons.Outlined.DoneAll, contentDescription = "Marcar todas", tint = GreenDark) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        when {
            cargando -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = GreenDark) }
            notificaciones.isEmpty() -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) { Text("Sin notificaciones", color = Color.Gray) }
            else -> LazyColumn(modifier = Modifier.padding(padding).fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(notificaciones, key = { it.id }) { notif ->
                    Card(colors = CardDefaults.cardColors(containerColor = if (notif.leida) Color.White else Color(0xFFF0FAF0)), shape = RoundedCornerShape(16.dp)) {
                        Row(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(44.dp).clip(CircleShape).background(GreenDark.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Notifications, contentDescription = null, tint = GreenDark) }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) { Text(notif.titulo.ifBlank { "Aviso" }, fontWeight = FontWeight.Bold); Text(notif.mensaje, color = Color.Gray, fontSize = 13.sp) }
                            if (!notif.leida) Box(Modifier.size(9.dp).clip(CircleShape).background(GreenDark))
                        }
                    }
                    LaunchedEffect(notif.id) { if (!notif.leida) db.child("notificaciones").child(uid).child(notif.id).child("leida").setValue(true) }
                }
            }
        }
    }
}
