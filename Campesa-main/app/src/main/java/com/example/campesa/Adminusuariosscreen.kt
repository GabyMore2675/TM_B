package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.database.*

data class UsuarioAdmin(
    val uid: String     = "",
    val nombre: String  = "",
    val apellidos: String = "",
    val email: String   = "",
    val telefono: String = "",
    val tipo: String    = "" // "cliente" o "agricultor"
)

@Composable
fun AdminUsuariosScreen(onBack: () -> Unit) {
    val db = FirebaseDatabase.getInstance().reference

    var usuarios   by remember { mutableStateOf<List<UsuarioAdmin>>(emptyList()) }
    var filtro      by remember { mutableStateOf("Todos") }
    var cargando    by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        val lista = mutableListOf<UsuarioAdmin>()

        db.child("clientes").addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(snapshot: DataSnapshot) {
                snapshot.children.forEach { c ->
                    lista.add(UsuarioAdmin(
                        uid       = c.key ?: "",
                        nombre    = c.child("nombre").value as? String ?: "",
                        apellidos = c.child("apellidos").value as? String ?: "",
                        email     = c.child("email").value as? String ?: "",
                        telefono  = c.child("telefono").value as? String ?: "",
                        tipo      = "cliente"
                    ))
                }
                db.child("agricultores").addListenerForSingleValueEvent(object : ValueEventListener {
                    override fun onDataChange(snapshot2: DataSnapshot) {
                        snapshot2.children.forEach { a ->
                            lista.add(UsuarioAdmin(
                                uid       = a.key ?: "",
                                nombre    = a.child("nombre").value as? String ?: "",
                                apellidos = a.child("apellidos").value as? String ?: "",
                                email     = a.child("email").value as? String ?: "",
                                telefono  = a.child("telefono").value as? String ?: "",
                                tipo      = "agricultor"
                            ))
                        }
                        usuarios = lista
                        cargando = false
                    }
                    override fun onCancelled(error: DatabaseError) { cargando = false }
                })
            }
            override fun onCancelled(error: DatabaseError) { cargando = false }
        })
    }

    val usuariosFiltrados = when (filtro) {
        "Clientes"     -> usuarios.filter { it.tipo == "cliente" }
        "Agricultores" -> usuarios.filter { it.tipo == "agricultor" }
        else           -> usuarios
    }

    Scaffold(
        topBar = {
            Box(
                modifier = Modifier.fillMaxWidth().background(Color.White)
                    .statusBarsPadding().padding(vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 8.dp)) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Volver", tint = Color.Black)
                    }
                    Text("Usuarios", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color.Black)
                }
            }
        },
        containerColor = Color(0xFFF7F7F7)
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Filtros
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Todos", "Clientes", "Agricultores").forEach { f ->
                    FilterChip(
                        selected = filtro == f,
                        onClick  = { filtro = f },
                        label    = { Text(f, fontSize = 13.sp) },
                        colors   = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GreenDark,
                            selectedLabelColor      = Color.White
                        )
                    )
                }
            }

            when {
                cargando -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = GreenDark)
                }
                usuariosFiltrados.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("Sin usuarios registrados", color = Color.Gray)
                }
                else -> LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(usuariosFiltrados) { usuario ->
                        TarjetaUsuario(usuario)
                    }
                }
            }
        }
    }
}

@Composable
fun TarjetaUsuario(usuario: UsuarioAdmin) {
    Card(
        modifier  = Modifier.fillMaxWidth(),
        shape     = RoundedCornerShape(12.dp),
        colors    = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${usuario.nombre} ${usuario.apellidos}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(
                                if (usuario.tipo == "agricultor") Color(0xFFE8F5E9) else Color(0xFFE3F2FD),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            if (usuario.tipo == "agricultor") "Agricultor" else "Cliente",
                            fontSize = 10.sp,
                            color = if (usuario.tipo == "agricultor") GreenDark else Color(0xFF1565C0),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(usuario.email, fontSize = 12.sp, color = Color.Gray)
                if (usuario.telefono.isNotEmpty()) {
                    Text(usuario.telefono, fontSize = 12.sp, color = Color.Gray)
                }
            }
        }
    }
}