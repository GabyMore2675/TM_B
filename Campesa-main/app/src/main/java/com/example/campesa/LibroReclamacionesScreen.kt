package com.example.campesa

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibroReclamacionesScreen(onBack: () -> Unit) {
    val auth = FirebaseAuth.getInstance()
    val uid = auth.currentUser?.uid ?: ""
    val db = FirebaseDatabase.getInstance().reference

    var tipo by remember { mutableStateOf("Reclamo") }
    var asunto by remember { mutableStateOf("") }
    var detalle by remember { mutableStateOf("") }
    var telefono by remember { mutableStateOf("") }
    var guardando by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var showSuccess by remember { mutableStateOf(false) }

    if (showSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = {
                Text(
                    text = "✅ Solicitud registrada",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text("Tu reclamo o queja fue registrado correctamente. Un administrador revisará el caso.")
            },
            confirmButton = {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    Text("Aceptar", color = Color.White)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    fun enviarReclamo() {
        if (uid.isBlank()) {
            errorMsg = "No hay usuario autenticado."
            return
        }

        if (asunto.isBlank() || detalle.isBlank()) {
            errorMsg = "Completa el asunto y el detalle."
            return
        }

        guardando = true
        errorMsg = ""

        val reclamoId = db.child("reclamaciones").push().key
            ?: "rec_${System.currentTimeMillis()}"

        val data = mapOf<String, Any>(
            "id" to reclamoId,
            "clienteUid" to uid,
            "clienteEmail" to (auth.currentUser?.email ?: ""),
            "tipo" to tipo,
            "asunto" to asunto.trim(),
            "detalle" to detalle.trim(),
            "telefono" to telefono.trim(),
            "estado" to "pendiente",
            "fecha" to System.currentTimeMillis()
        )

        db.child("reclamaciones")
            .child(reclamoId)
            .setValue(data)
            .addOnSuccessListener {
                guardando = false
                showSuccess = true
            }
            .addOnFailureListener {
                guardando = false
                errorMsg = "No se pudo registrar la solicitud."
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Libro de reclamaciones",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(1.dp)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.MenuBook,
                        contentDescription = null,
                        tint = GreenDark,
                        modifier = Modifier.size(34.dp)
                    )

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Registrar solicitud",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = GreenDark
                        )

                        Text(
                            text = "Registra un reclamo o queja sobre pedidos, productos o atención.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Reclamo", "Queja").forEach { item ->
                    val selected = tipo == item

                    AssistChip(
                        onClick = { tipo = item },
                        label = { Text(item) },
                        colors = AssistChipDefaults.assistChipColors(
                            containerColor = if (selected) GreenDark else Color.White,
                            labelColor = if (selected) Color.White else Color.Black
                        )
                    )
                }
            }

            OutlinedTextField(
                value = asunto,
                onValueChange = { asunto = it },
                label = { Text("Asunto") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
            )

            OutlinedTextField(
                value = telefono,
                onValueChange = {
                    if (it.length <= 9 && it.all { c -> c.isDigit() }) {
                        telefono = it
                    }
                },
                label = { Text("Teléfono de contacto") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
            )

            OutlinedTextField(
                value = detalle,
                onValueChange = { detalle = it },
                label = { Text("Detalle") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp),
                maxLines = 6,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
            )

            if (errorMsg.isNotBlank()) {
                Text(
                    text = errorMsg,
                    color = Color(0xFFD32F2F),
                    fontSize = 13.sp
                )
            }

            Button(
                onClick = { enviarReclamo() },
                enabled = !guardando,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
            ) {
                if (guardando) {
                    CircularProgressIndicator(
                        color = Color.White,
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = "Enviar solicitud",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
