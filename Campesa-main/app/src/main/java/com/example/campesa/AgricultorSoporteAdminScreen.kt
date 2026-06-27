package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.SupportAgent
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MensajeAgricultorAdmin(
    val id: String = "",
    val texto: String = "",
    val emisorUid: String = "",
    val esAdmin: Boolean = false,
    val timestamp: Long = 0L,
    val nombreEmisor: String = ""
)

private fun DataSnapshot.soporteString(path: String, default: String = ""): String {
    return child(path).value as? String ?: default
}

private fun DataSnapshot.soporteBoolean(path: String, default: Boolean = false): Boolean {
    return child(path).value as? Boolean ?: default
}

private fun DataSnapshot.soporteLong(path: String, default: Long = 0L): Long {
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
fun AgricultorSoporteAdminScreen(onBack: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val uid = auth.currentUser?.uid.orEmpty()
    val db = FirebaseDatabase.getInstance().reference
    val chatRef = db.child("ayudaAgricultores").child(uid)

    var mensajes by remember { mutableStateOf<List<MensajeAgricultorAdmin>>(emptyList()) }
    var textoMensaje by remember { mutableStateOf("") }
    var nombreAgricultor by remember { mutableStateOf("Agricultor") }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(uid) {
        if (uid.isBlank()) {
            onDispose { }
        } else {
            val agricultorRef = db.child("agricultores").child(uid)
            val mensajesRef = chatRef.child("mensajes")

            val agricultorListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombreAgricultor = snapshot.soporteString("nombreCompleto")
                        .ifBlank {
                            "${snapshot.soporteString("nombre")} ${snapshot.soporteString("apellidos")}".trim()
                        }
                        .ifBlank { "Agricultor" }

                    chatRef.child("info").updateChildren(
                        mapOf(
                            "uid" to uid,
                            "nombre" to nombreAgricultor,
                            "email" to (auth.currentUser?.email ?: ""),
                            "role" to "agricultor",
                            "abierto" to true,
                            "ultimaActividad" to ServerValue.TIMESTAMP
                        )
                    )
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val mensajesListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    mensajes = snapshot.children.mapNotNull { msg ->
                        MensajeAgricultorAdmin(
                            id = msg.key ?: "",
                            texto = msg.soporteString("texto"),
                            emisorUid = msg.soporteString("emisorUid"),
                            esAdmin = msg.soporteBoolean("esAdmin"),
                            timestamp = msg.soporteLong("timestamp"),
                            nombreEmisor = msg.soporteString("nombreEmisor")
                        )
                    }.sortedBy { it.timestamp }

                    scope.launch {
                        if (mensajes.isNotEmpty()) {
                            listState.animateScrollToItem(mensajes.size - 1)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            agricultorRef.addValueEventListener(agricultorListener)
            mensajesRef.addValueEventListener(mensajesListener)

            onDispose {
                agricultorRef.removeEventListener(agricultorListener)
                mensajesRef.removeEventListener(mensajesListener)
            }
        }
    }

    fun enviarMensaje() {
        val texto = textoMensaje.trim()
        if (texto.isBlank() || uid.isBlank()) return

        val key = chatRef.child("mensajes").push().key ?: return

        val mensaje = mapOf<String, Any>(
            "id" to key,
            "texto" to texto,
            "emisorUid" to uid,
            "esAdmin" to false,
            "timestamp" to ServerValue.TIMESTAMP,
            "nombreEmisor" to nombreAgricultor
        )

        val updates = mapOf<String, Any>(
            "/ayudaAgricultores/$uid/mensajes/$key" to mensaje,
            "/ayudaAgricultores/$uid/info/uid" to uid,
            "/ayudaAgricultores/$uid/info/nombre" to nombreAgricultor,
            "/ayudaAgricultores/$uid/info/email" to (auth.currentUser?.email ?: ""),
            "/ayudaAgricultores/$uid/info/role" to "agricultor",
            "/ayudaAgricultores/$uid/info/ultimoMensaje" to texto,
            "/ayudaAgricultores/$uid/info/ultimaActividad" to ServerValue.TIMESTAMP,
            "/ayudaAgricultores/$uid/info/noLeidosAdmin" to ServerValue.increment(1)
        )

        db.updateChildren(updates)
        textoMensaje = ""
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(GreenDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SupportAgent,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "Comunicación con admin",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Text(
                                text = "Problemas con productos o reclamos",
                                fontSize = 11.sp,
                                color = Color.Gray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = GreenDark
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (mensajes.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("💬", fontSize = 60.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Sin mensajes aún",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp
                        )
                        Text(
                            text = "Aquí podrás comunicarte con el administrador.",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(mensajes) { mensaje ->
                        BurbujaSoporteAgricultor(
                            mensaje = mensaje,
                            esPropio = mensaje.emisorUid == uid
                        )
                    }
                }
            }

            Surface(
                color = Color.White,
                shadowElevation = 8.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textoMensaje,
                        onValueChange = { textoMensaje = it },
                        placeholder = { Text("Escribe tu mensaje...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenDark,
                            unfocusedBorderColor = Color(0xFFDDDDDD)
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { enviarMensaje() },
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (textoMensaje.isNotBlank()) GreenDark else Color.LightGray)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BurbujaSoporteAgricultor(
    mensaje: MensajeAgricultorAdmin,
    esPropio: Boolean
) {
    val hora = remember(mensaje.timestamp) {
        if (mensaje.timestamp > 0L) {
            SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(mensaje.timestamp))
        } else {
            ""
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (esPropio) Arrangement.End else Arrangement.Start
    ) {
        Column(
            horizontalAlignment = if (esPropio) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!esPropio) {
                Text(
                    text = "Administrador",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
            }

            Box(
                modifier = Modifier
                    .background(
                        color = if (esPropio) GreenDark else Color.White,
                        shape = RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (esPropio) 16.dp else 4.dp,
                            bottomEnd = if (esPropio) 4.dp else 16.dp
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Text(
                    text = mensaje.texto,
                    color = if (esPropio) Color.White else Color.Black,
                    fontSize = 14.sp
                )
            }

            Text(
                text = hora,
                fontSize = 10.sp,
                color = Color.Gray,
                modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
            )
        }
    }
}