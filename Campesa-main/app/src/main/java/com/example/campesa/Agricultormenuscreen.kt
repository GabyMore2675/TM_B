package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private fun DataSnapshot.menuString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.menuBool(path: String, default: Boolean = true): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

@Composable
fun AgricultorMenuDrawer(
    onClose: () -> Unit,
    onInfoPersonal: () -> Unit,
    onConfiguracion: () -> Unit,
    onAcercaDe: () -> Unit,
    onLogout: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val auth = if (isPreview) null else FirebaseAuth.getInstance()
    val uid = auth?.currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var apodo by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(auth?.currentUser?.email ?: "") }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            onDispose { }
        } else {
            val ref = database.child("agricultores").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre = snapshot.menuString("nombre")
                    apellidos = snapshot.menuString("apellidos")
                    apodo = snapshot.menuString("apodo")
                    email = snapshot.menuString("email", auth?.currentUser?.email ?: "")
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    val nombreVisible = apodo
        .ifBlank { nombre }
        .ifBlank { "Agricultor" }

    val nombreCompleto = "$nombre $apellidos".trim().ifBlank { nombreVisible }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f))
            .clickable { onClose() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.78f)
                .background(Color.White)
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(GreenDark)
                    .statusBarsPadding()
                    .padding(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = nombreVisible.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "¡Hola, ${nombreVisible.split(" ").firstOrNull() ?: "Agricultor"}!",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = Color.White
                )

                if (nombreCompleto != nombreVisible) {
                    Text(
                        text = nombreCompleto,
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }

                Text(
                    text = email,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.75f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
            ) {
                MenuOpcion(
                    icon = Icons.Outlined.Person,
                    label = "Información personal",
                    subtitulo = "Nombre, teléfono, dirección y apodo",
                    onClick = {
                        onInfoPersonal()
                        onClose()
                    }
                )

                MenuOpcion(
                    icon = Icons.Outlined.Settings,
                    label = "Configuración",
                    subtitulo = "Notificaciones y preferencias",
                    onClick = {
                        onConfiguracion()
                        onClose()
                    }
                )

                MenuOpcion(
                    icon = Icons.Outlined.Info,
                    label = "Acerca de",
                    subtitulo = "Información de Campesa",
                    onClick = {
                        onAcercaDe()
                        onClose()
                    }
                )
            }

            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onLogout() }
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFFFEBEE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Logout,
                        contentDescription = null,
                        tint = Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Text(
                    text = "Cerrar sesión",
                    fontSize = 15.sp,
                    color = Color(0xFFD32F2F),
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun MenuOpcion(
    icon: ImageVector,
    label: String,
    subtitulo: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE8F5E9)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GreenDark,
                modifier = Modifier.size(22.dp)
            )
        }

        Spacer(modifier = Modifier.width(14.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.Black
            )

            Text(
                text = subtitulo,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = Color.LightGray,
            modifier = Modifier.size(18.dp)
        )
    }
}

// ── Pantalla: Información personal del agricultor ─────────────────────────────

@Composable
fun InfoPersonalScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val auth = if (isPreview) null else FirebaseAuth.getInstance()
    val uid = auth?.currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }
    var apodo by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(auth?.currentUser?.email ?: "") }

    var cargando by remember { mutableStateOf(true) }
    var guardando by remember { mutableStateOf(false) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val ref = database.child("agricultores").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre = snapshot.menuString("nombre")
                    apellidos = snapshot.menuString("apellidos")
                    telefono = snapshot.menuString("telefono")
                    direccion = snapshot.menuString("direccion")
                    apodo = snapshot.menuString("apodo")
                    email = snapshot.menuString("email", auth?.currentUser?.email ?: "")
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    mensaje = "Error al cargar información"
                }
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    mensaje?.let { texto ->
        AlertDialog(
            onDismissRequest = { mensaje = null },
            title = { Text(if (texto.startsWith("Error")) "Error" else "✅ Guardado") },
            text = { Text(texto) },
            confirmButton = {
                Button(
                    onClick = { mensaje = null },
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                ) {
                    Text("Aceptar", color = Color.White)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            AgricultorSubTopBar(
                titulo = "Información personal",
                onBack = onBack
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
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(84.dp)
                            .clip(CircleShape)
                            .background(GreenDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = nombre.ifBlank { apodo }.firstOrNull()?.uppercaseChar()?.toString() ?: "A",
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Editar datos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = GreenDark
                        )

                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text("Nombre") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.Person, contentDescription = null, tint = GreenDark)
                            }
                        )

                        OutlinedTextField(
                            value = apellidos,
                            onValueChange = { apellidos = it },
                            label = { Text("Apellidos") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.Badge, contentDescription = null, tint = GreenDark)
                            }
                        )

                        OutlinedTextField(
                            value = telefono,
                            onValueChange = {
                                if (it.length <= 9 && it.all { c -> c.isDigit() }) telefono = it
                            },
                            label = { Text("Teléfono") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.Phone, contentDescription = null, tint = GreenDark)
                            }
                        )

                        OutlinedTextField(
                            value = direccion,
                            onValueChange = { direccion = it },
                            label = { Text("Dirección / ubicación") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = GreenDark)
                            }
                        )

                        OutlinedTextField(
                            value = apodo,
                            onValueChange = { apodo = it },
                            label = { Text("Apodo comercial") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.Store, contentDescription = null, tint = GreenDark)
                            }
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = {},
                            label = { Text("Correo") },
                            readOnly = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                            leadingIcon = {
                                Icon(Icons.Outlined.Email, contentDescription = null, tint = GreenDark)
                            }
                        )
                    }
                }

                Button(
                    onClick = {
                        if (nombre.isBlank() || apellidos.isBlank() || telefono.isBlank() || direccion.isBlank()) {
                            mensaje = "Error: completa nombre, apellidos, teléfono y dirección."
                            return@Button
                        }

                        guardando = true

                        val nombreCompleto = "$nombre $apellidos".trim()

                        val updates = mapOf<String, Any>(
                            "/agricultores/$uid/nombre" to nombre.trim(),
                            "/agricultores/$uid/apellidos" to apellidos.trim(),
                            "/agricultores/$uid/nombreCompleto" to nombreCompleto,
                            "/agricultores/$uid/telefono" to telefono.trim(),
                            "/agricultores/$uid/direccion" to direccion.trim(),
                            "/agricultores/$uid/apodo" to apodo.trim(),
                            "/usuarios/$uid/nombre" to nombre.trim(),
                            "/usuarios/$uid/apellidos" to apellidos.trim(),
                            "/usuarios/$uid/nombreCompleto" to nombreCompleto
                        )

                        db?.updateChildren(updates)
                            ?.addOnSuccessListener {
                                guardando = false
                                mensaje = "Tu información fue actualizada correctamente."
                            }
                            ?.addOnFailureListener {
                                guardando = false
                                mensaje = "Error: no se pudo guardar la información."
                            }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn),
                    enabled = !guardando
                ) {
                    if (guardando) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "Guardar cambios",
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

// ── Pantalla: Configuración ───────────────────────────────────────────────────

@Composable
fun ConfiguracionAgricultorScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var notifPublicaciones by remember { mutableStateOf(true) }
    var notifPedidos by remember { mutableStateOf(true) }
    var notifStockBajo by remember { mutableStateOf(true) }
    var cargando by remember { mutableStateOf(true) }
    var mensaje by remember { mutableStateOf<String?>(null) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val ref = database
                .child("agricultores")
                .child(uid)
                .child("configuracion")
                .child("notificaciones")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notifPublicaciones = snapshot.menuBool("publicaciones", true)
                    notifPedidos = snapshot.menuBool("pedidos", true)
                    notifStockBajo = snapshot.menuBool("stockBajo", true)
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                }
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    fun guardarPreferencia(campo: String, valor: Boolean) {
        val database = db ?: return

        database.child("agricultores")
            .child(uid)
            .child("configuracion")
            .child("notificaciones")
            .child(campo)
            .setValue(valor)
            .addOnSuccessListener {
                mensaje = "Preferencia guardada"
            }
    }

    mensaje?.let {
        LaunchedEffect(it) {
            kotlinx.coroutines.delay(1200)
            mensaje = null
        }
    }

    Scaffold(
        topBar = {
            AgricultorSubTopBar(
                titulo = "Configuración",
                onBack = onBack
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
        } else {
            Column(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Notificaciones",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = GreenDark
                )

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(modifier = Modifier.padding(4.dp)) {
                        SwitchConfigRow(
                            titulo = "Mis publicaciones",
                            subtitulo = "Avisos cuando alguien compra tus productos",
                            checked = notifPublicaciones,
                            onCheckedChange = {
                                notifPublicaciones = it
                                guardarPreferencia("publicaciones", it)
                            }
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        SwitchConfigRow(
                            titulo = "Mis pedidos",
                            subtitulo = "Alertas de nuevos pedidos recibidos",
                            checked = notifPedidos,
                            onCheckedChange = {
                                notifPedidos = it
                                guardarPreferencia("pedidos", it)
                            }
                        )

                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))

                        SwitchConfigRow(
                            titulo = "Stock bajo",
                            subtitulo = "Avisos cuando un producto llegue al mínimo",
                            checked = notifStockBajo,
                            onCheckedChange = {
                                notifStockBajo = it
                                guardarPreferencia("stockBajo", it)
                            }
                        )
                    }
                }

                if (mensaje != null) {
                    Text(
                        text = mensaje ?: "",
                        color = GreenDark,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }

                Text(
                    text = "Las preferencias se guardan automáticamente en Firebase.",
                    fontSize = 12.sp,
                    color = Color.Gray,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SwitchConfigRow(
    titulo: String,
    subtitulo: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                fontWeight = FontWeight.Medium,
                fontSize = 14.sp
            )

            Text(
                text = subtitulo,
                fontSize = 12.sp,
                color = Color.Gray
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = GreenDark
            )
        )
    }
}

// ── Pantalla: Acerca de ───────────────────────────────────────────────────────

@Composable
fun AcercaDeScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var version by remember { mutableStateOf("1.0.0") }
    var empresa by remember { mutableStateOf("Campesa S.A.C.") }
    var pais by remember { mutableStateOf("Perú") }
    var contacto by remember { mutableStateOf("soporte@campesa.pe") }
    var web by remember { mutableStateOf("www.campesa.pe") }
    var mision by remember {
        mutableStateOf(
            "Conectamos a agricultores peruanos con consumidores directamente, eliminando intermediarios para que el campo llegue fresco a tu mesa y el agricultor reciba una retribución justa por su trabajo."
        )
    }

    DisposableEffect(db) {
        val database = db

        if (database == null) {
            onDispose { }
        } else {
            val ref = database.child("configuracionApp")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    version = snapshot.menuString("version", version)
                    empresa = snapshot.menuString("empresa", empresa)
                    pais = snapshot.menuString("pais", pais)
                    contacto = snapshot.menuString("contacto", contacto)
                    web = snapshot.menuString("web", web)
                    mision = snapshot.menuString("mision", mision)
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    Scaffold(
        topBar = {
            AgricultorSubTopBar(
                titulo = "Acerca de",
                onBack = onBack
            )
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(90.dp)
                    .clip(CircleShape)
                    .background(GreenDark),
                contentAlignment = Alignment.Center
            ) {
                Text("🌾", fontSize = 44.sp)
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Campesa",
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = GreenDark
            )

            Text(
                text = "Del campo a tu mesa, directo del agricultor",
                fontSize = 14.sp,
                color = Color.Gray,
                modifier = Modifier.padding(horizontal = 32.dp)
            )

            Spacer(modifier = Modifier.height(24.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    InfoRow(label = "Versión", valor = version)
                    HorizontalDivider()
                    InfoRow(label = "Empresa", valor = empresa)
                    HorizontalDivider()
                    InfoRow(label = "País", valor = pais)
                    HorizontalDivider()
                    InfoRow(label = "Contacto", valor = contacto)
                    HorizontalDivider()
                    InfoRow(label = "Sitio web", valor = web)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9))
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = "Nuestra misión",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = GreenDark
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = mision,
                        fontSize = 13.sp,
                        color = Color.DarkGray,
                        lineHeight = 20.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "© 2026 Campesa. Todos los derechos reservados.",
                fontSize = 11.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun InfoRow(label: String, valor: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 14.sp, color = Color.Gray)

        Text(
            valor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = Color.Black
        )
    }
}

@Composable
private fun AgricultorSubTopBar(
    titulo: String,
    onBack: () -> Unit
) {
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
                imageVector = Icons.Outlined.ArrowBack,
                contentDescription = "Volver",
                tint = Color.White
            )
        }

        Text(
            text = titulo,
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}