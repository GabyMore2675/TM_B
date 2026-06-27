package com.example.campesa

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

private fun DataSnapshot.infoString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InformacionPersonalScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val auth = if (isPreview) null else FirebaseAuth.getInstance()
    val uid = auth?.currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var nombre by remember { mutableStateOf("") }
    var apellidos by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var direccion by remember { mutableStateOf("") }
    var email by remember { mutableStateOf(auth?.currentUser?.email ?: "") }

    var cargando by remember { mutableStateOf(true) }
    var guardandoDatos by remember { mutableStateOf(false) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    var editandoEmail by remember { mutableStateOf(false) }
    var nuevoEmail by remember { mutableStateOf("") }
    var passwordActual by remember { mutableStateOf("") }
    var guardandoEmail by remember { mutableStateOf(false) }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val clienteRef = database.child("clientes").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    nombre = snapshot.infoString("nombre")
                    apellidos = snapshot.infoString("apellidos")
                    telefono = snapshot.infoString("telefono")
                    direccion = snapshot.infoString("direccion")
                    email = snapshot.infoString("email", auth?.currentUser?.email ?: "")
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "No se pudo cargar la información"
                }
            }

            clienteRef.addValueEventListener(listener)

            onDispose {
                clienteRef.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    fun guardarDatosPersonales() {
        val database = db ?: return

        if (uid.isBlank()) return

        if (nombre.isBlank() || apellidos.isBlank() || telefono.isBlank() || direccion.isBlank()) {
            snackMessage = "Completa nombre, apellidos, teléfono y dirección"
            return
        }

        if (telefono.length != 9) {
            snackMessage = "El teléfono debe tener 9 dígitos"
            return
        }

        guardandoDatos = true

        val nombreCompleto = "$nombre $apellidos".trim()

        val updates = mapOf<String, Any>(
            "/clientes/$uid/nombre" to nombre.trim(),
            "/clientes/$uid/apellidos" to apellidos.trim(),
            "/clientes/$uid/nombreCompleto" to nombreCompleto,
            "/clientes/$uid/telefono" to telefono.trim(),
            "/clientes/$uid/direccion" to direccion.trim(),

            "/usuarios/$uid/nombre" to nombre.trim(),
            "/usuarios/$uid/apellidos" to apellidos.trim(),
            "/usuarios/$uid/nombreCompleto" to nombreCompleto,
            "/usuarios/$uid/direccion" to direccion.trim()
        )

        database.updateChildren(updates)
            .addOnSuccessListener {
                guardandoDatos = false
                snackMessage = "Información actualizada correctamente"
            }
            .addOnFailureListener {
                guardandoDatos = false
                snackMessage = "Error al guardar información"
            }
    }

    fun actualizarCorreo() {
        val user = auth?.currentUser
        val currentEmail = user?.email ?: return

        if (nuevoEmail.isBlank() || passwordActual.isBlank()) {
            snackMessage = "Ingresa el nuevo correo y tu contraseña"
            return
        }

        guardandoEmail = true

        val credential = EmailAuthProvider.getCredential(currentEmail, passwordActual)

        user.reauthenticate(credential)
            .addOnSuccessListener {
                user.verifyBeforeUpdateEmail(nuevoEmail.trim())
                    .addOnSuccessListener {
                        guardandoEmail = false
                        editandoEmail = false
                        passwordActual = ""
                        snackMessage = "Te enviamos un correo de verificación a $nuevoEmail"
                    }
                    .addOnFailureListener {
                        guardandoEmail = false
                        snackMessage = it.message ?: "No se pudo actualizar el correo"
                    }
            }
            .addOnFailureListener {
                guardandoEmail = false
                snackMessage = "Contraseña incorrecta"
            }
    }

    if (editandoEmail) {
        AlertDialog(
            onDismissRequest = {
                if (!guardandoEmail) {
                    editandoEmail = false
                    passwordActual = ""
                }
            },
            title = {
                Text(
                    text = "Editar correo electrónico",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Por seguridad, ingresa tu contraseña actual para confirmar el cambio.",
                        fontSize = 12.sp,
                        color = Color.Gray
                    )

                    OutlinedTextField(
                        value = nuevoEmail,
                        onValueChange = { nuevoEmail = it },
                        label = { Text("Nuevo correo") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = passwordActual,
                        onValueChange = { passwordActual = it },
                        label = { Text("Contraseña actual") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { actualizarCorreo() },
                    enabled = nuevoEmail.isNotBlank() && passwordActual.isNotBlank() && !guardandoEmail,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    if (guardandoEmail) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Guardar", color = Color.White)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        editandoEmail = false
                        passwordActual = ""
                    },
                    enabled = !guardandoEmail
                ) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Información personal",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Atrás",
                            tint = Color.Black
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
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
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Mis datos personales",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = GreenDark
                    )

                    OutlinedTextField(
                        value = nombre,
                        onValueChange = { nombre = it },
                        label = { Text("Nombre") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = GreenDark)
                        }
                    )

                    OutlinedTextField(
                        value = apellidos,
                        onValueChange = { apellidos = it },
                        label = { Text("Apellidos") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        leadingIcon = {
                            Icon(Icons.Default.Person, contentDescription = null, tint = GreenDark)
                        }
                    )

                    OutlinedTextField(
                        value = telefono,
                        onValueChange = {
                            if (it.length <= 9 && it.all { c -> c.isDigit() }) {
                                telefono = it
                            }
                        },
                        label = { Text("Número de celular") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        leadingIcon = {
                            Icon(Icons.Default.Smartphone, contentDescription = null, tint = GreenDark)
                        }
                    )

                    OutlinedTextField(
                        value = direccion,
                        onValueChange = { direccion = it },
                        label = { Text("Dirección principal") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark),
                        leadingIcon = {
                            Icon(Icons.Default.Home, contentDescription = null, tint = GreenDark)
                        }
                    )

                    Button(
                        onClick = { guardarDatosPersonales() },
                        enabled = !guardandoDatos,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                    ) {
                        if (guardandoDatos) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                Icons.Default.Save,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "Guardar cambios",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                Column {
                    FilaInfo(
                        icon = Icons.Default.Email,
                        titulo = "E-mail",
                        subtitulo = email.ifEmpty { "No registrado" },
                        trailing = {
                            TextButton(
                                onClick = {
                                    nuevoEmail = ""
                                    passwordActual = ""
                                    editandoEmail = true
                                }
                            ) {
                                Text(
                                    text = "Editar",
                                    color = Color.Black,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    )

                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "El correo se actualiza desde Firebase Authentication y requiere verificación. Los demás datos se guardan en Realtime Database.",
                fontSize = 12.sp,
                color = Color.Gray,
                lineHeight = 17.sp
            )

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun FilaInfo(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    titulo: String,
    subtitulo: String,
    trailing: @Composable () -> Unit,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            icon,
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier
                .size(22.dp)
                .padding(top = 2.dp)
        )

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                fontSize = 16.sp,
                fontWeight = FontWeight.Medium,
                color = Color.Black
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = subtitulo,
                fontSize = 13.sp,
                color = Color.Gray,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        trailing()
    }
}