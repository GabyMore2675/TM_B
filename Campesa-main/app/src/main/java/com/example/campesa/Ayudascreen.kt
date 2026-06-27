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
import androidx.compose.material.icons.outlined.SupportAgent
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MensajeAyuda(
    val id: String = "",
    val texto: String = "",
    val emisorUid: String = "",
    val esAdmin: Boolean = false,
    val timestamp: Long = 0L,
    val nombreEmisor: String = ""
)

private fun DataSnapshot.ayudaString(path: String, default: String = ""): String {
    return child(path).value as? String ?: default
}

private fun DataSnapshot.ayudaBoolean(path: String, default: Boolean = false): Boolean {
    return child(path).value as? Boolean ?: default
}

private fun DataSnapshot.ayudaLong(path: String, default: Long = 0L): Long {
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
fun AyudaScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val auth = if (isPreview) null else FirebaseAuth.getInstance()
    val currentUser = auth?.currentUser
    val uid = currentUser?.uid ?: ""

    val rootRef = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    val ayudaRef = remember(uid, rootRef) {
        if (rootRef != null && uid.isNotBlank()) {
            rootRef.child("ayuda").child(uid)
        } else {
            null
        }
    }

    var mensajes by remember { mutableStateOf<List<MensajeAyuda>>(emptyList()) }
    var textoMensaje by remember { mutableStateOf("") }
    var nombreUsuario by remember { mutableStateOf("") }
    var roleUsuario by remember { mutableStateOf("") }
    var cargando by remember { mutableStateOf(true) }
    var enviando by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(uid, rootRef) {
        val database = rootRef

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val usuarioRef = database.child("usuarios").child(uid)

            val usuarioListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val role = snapshot.ayudaString("role", "cliente")
                    roleUsuario = role

                    val nombreBase = snapshot.ayudaString("nombreCompleto")
                        .ifBlank { snapshot.ayudaString("nombre") }
                        .ifBlank { currentUser?.email ?: "Usuario" }

                    nombreUsuario = nombreBase

                    val infoUpdates = mapOf<String, Any>(
                        "uid" to uid,
                        "nombre" to nombreBase,
                        "email" to (currentUser?.email ?: ""),
                        "role" to role,
                        "ultimaActividad" to ServerValue.TIMESTAMP,
                        "abierto" to true
                    )

                    database.child("ayuda")
                        .child(uid)
                        .child("info")
                        .updateChildren(infoUpdates)
                }

                override fun onCancelled(error: DatabaseError) {
                    errorMsg = "No se pudo cargar tu información."
                }
            }

            usuarioRef.addValueEventListener(usuarioListener)

            onDispose {
                usuarioRef.removeEventListener(usuarioListener)
            }
        }
    }

    DisposableEffect(uid, ayudaRef) {
        val ref = ayudaRef

        if (ref == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val mensajesRef = ref.child("mensajes")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    mensajes = snapshot.children.mapNotNull { snap ->
                        val id = snap.key ?: return@mapNotNull null

                        MensajeAyuda(
                            id = id,
                            texto = snap.ayudaString("texto"),
                            emisorUid = snap.ayudaString("emisorUid"),
                            esAdmin = snap.ayudaBoolean("esAdmin"),
                            timestamp = snap.ayudaLong("timestamp"),
                            nombreEmisor = snap.ayudaString("nombreEmisor")
                        )
                    }.sortedBy { it.timestamp }

                    cargando = false

                    scope.launch {
                        if (mensajes.isNotEmpty()) {
                            listState.animateScrollToItem(mensajes.lastIndex)
                        }
                    }
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    errorMsg = "No se pudieron cargar los mensajes."
                }
            }

            mensajesRef.addValueEventListener(listener)

            onDispose {
                mensajesRef.removeEventListener(listener)
            }
        }
    }

    fun enviarMensaje() {
        val texto = textoMensaje.trim()
        val ref = ayudaRef ?: return

        if (texto.isEmpty() || uid.isBlank()) return

        enviando = true

        val key = ref.child("mensajes").push().key ?: "msg_${System.currentTimeMillis()}"
        val now = ServerValue.TIMESTAMP

        val mensaje = mapOf(
            "id" to key,
            "texto" to texto,
            "emisorUid" to uid,
            "esAdmin" to false,
            "timestamp" to now,
            "nombreEmisor" to nombreUsuario.ifBlank { "Usuario" }
        )

        val updates = hashMapOf<String, Any>(
            "/ayuda/$uid/mensajes/$key" to mensaje,
            "/ayuda/$uid/info/uid" to uid,
            "/ayuda/$uid/info/nombre" to nombreUsuario.ifBlank { "Usuario" },
            "/ayuda/$uid/info/email" to (currentUser?.email ?: ""),
            "/ayuda/$uid/info/role" to roleUsuario.ifBlank { "cliente" },
            "/ayuda/$uid/info/ultimoMensaje" to texto,
            "/ayuda/$uid/info/ultimaActividad" to now,
            "/ayuda/$uid/info/abierto" to true,
            "/ayuda/$uid/info/noLeidosAdmin" to ServerValue.increment(1)
        )

        rootRef?.updateChildren(updates)
            ?.addOnSuccessListener {
                textoMensaje = ""
                enviando = false
            }
            ?.addOnFailureListener {
                enviando = false
                errorMsg = "No se pudo enviar el mensaje."
            }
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
                                imageVector = Icons.Outlined.SupportAgent,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Column {
                            Text(
                                text = "Soporte Campesa",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )

                            Text(
                                text = "Atención al usuario",
                                fontSize = 11.sp,
                                color = Color(0xFF4CAF50)
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
        ) {
            if (errorMsg.isNotBlank()) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))
                ) {
                    Text(
                        text = errorMsg,
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when {
                cargando -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = GreenDark)
                    }
                }

                mensajes.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(CircleShape)
                                    .background(GreenDark.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("💬", fontSize = 32.sp)
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            Text(
                                text = "¿Necesitas ayuda?",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = "Escríbenos y un administrador\nte responderá a la brevedad.",
                                fontSize = 14.sp,
                                color = Color.Gray,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        items(
                            items = mensajes,
                            key = { it.id }
                        ) { mensaje ->
                            BurbujaMensaje(
                                mensaje = mensaje,
                                esPropio = mensaje.emisorUid == uid
                            )
                        }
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
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = textoMensaje,
                        onValueChange = { textoMensaje = it },
                        placeholder = { Text("Escribe tu mensaje...", fontSize = 14.sp) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = Color(0xFFEEEEEE),
                            focusedBorderColor = GreenDark,
                            unfocusedContainerColor = Color(0xFFF5F5F5),
                            focusedContainerColor = Color(0xFFF5F5F5)
                        ),
                        maxLines = 4,
                        enabled = !enviando
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { enviarMensaje() },
                        enabled = textoMensaje.isNotBlank() && !enviando,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (textoMensaje.isNotBlank() && !enviando) GreenDark
                                else Color.LightGray
                            )
                    ) {
                        if (enviando) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Enviar",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BurbujaMensaje(
    mensaje: MensajeAyuda,
    esPropio: Boolean
) {
    val hora = remember(mensaje.timestamp) {
        if (mensaje.timestamp > 0L) {
            SimpleDateFormat("HH:mm", Locale("es", "PE")).format(Date(mensaje.timestamp))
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
                    text = if (mensaje.esAdmin) "Soporte" else mensaje.nombreEmisor.ifBlank { "Usuario" },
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

            if (hora.isNotBlank()) {
                Text(
                    text = hora,
                    fontSize = 10.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(top = 2.dp, start = 4.dp, end = 4.dp)
                )
            }
        }
    }
}