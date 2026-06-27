package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOff
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

data class Direccion(
    val id: String = "",
    val alias: String = "",
    val calle: String = "",
    val ciudad: String = "",
    val referencia: String = "",
    val esPrincipal: Boolean = false,
    val esDeRegistro: Boolean = false
)

private fun DataSnapshot.dirString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.dirBool(path: String, default: Boolean = false): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DireccionesScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var direccionRegistro by remember { mutableStateOf("") }
    var direcciones by remember { mutableStateOf<List<Direccion>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    var showDialog by remember { mutableStateOf(false) }
    var editando by remember { mutableStateOf<Direccion?>(null) }
    var direccionAEliminar by remember { mutableStateOf<Direccion?>(null) }

    var alias by remember { mutableStateOf("") }
    var calle by remember { mutableStateOf("") }
    var ciudad by remember { mutableStateOf("") }
    var referencia by remember { mutableStateOf("") }
    var hacerPrincipal by remember { mutableStateOf(false) }

    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isEmpty()) {
            cargando = false
            onDispose { }
        } else {
            val clienteRef = database.child("clientes").child(uid)
            val direccionesRef = clienteRef.child("direcciones")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    direccionRegistro = snapshot.dirString("direccion")

                    val lista = snapshot.child("direcciones").children.mapNotNull { child ->
                        val id = child.key ?: return@mapNotNull null

                        Direccion(
                            id = child.dirString("id", id),
                            alias = child.dirString("alias"),
                            calle = child.dirString("calle"),
                            ciudad = child.dirString("ciudad"),
                            referencia = child.dirString("referencia"),
                            esPrincipal = child.dirBool("esPrincipal"),
                            esDeRegistro = child.dirBool("esDeRegistro")
                        )
                    }.sortedWith(
                        compareByDescending<Direccion> { it.esPrincipal }
                            .thenByDescending { it.esDeRegistro }
                            .thenBy { it.alias }
                    )

                    direcciones = lista

                    if (direccionRegistro.isNotBlank() && lista.none { it.esDeRegistro }) {
                        val registroId = "dir_registro"

                        val dataRegistro = mapOf(
                            "id" to registroId,
                            "alias" to "Dirección principal",
                            "calle" to direccionRegistro,
                            "ciudad" to "Arequipa",
                            "referencia" to "",
                            "esPrincipal" to true,
                            "esDeRegistro" to true
                        )

                        direccionesRef.child(registroId).setValue(dataRegistro)
                    }

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "Error al cargar direcciones"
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

    fun abrirFormulario(dir: Direccion? = null) {
        editando = dir
        alias = dir?.alias ?: ""
        calle = dir?.calle ?: ""
        ciudad = dir?.ciudad ?: "Arequipa"
        referencia = dir?.referencia ?: ""
        hacerPrincipal = dir?.esPrincipal ?: direcciones.isEmpty()
        showDialog = true
    }

    fun guardarDireccion() {
        val database = db ?: return
        if (uid.isBlank()) return

        val clienteRef = database.child("clientes").child(uid)
        val dirRef = clienteRef.child("direcciones")

        val id = editando?.id ?: dirRef.push().key ?: "dir_${System.currentTimeMillis()}"

        val calleFinal = calle.trim()
        val ciudadFinal = ciudad.trim()
        val referenciaFinal = referencia.trim()
        val aliasFinal = alias.trim().ifBlank { "Dirección" }

        val direccionTexto = buildString {
            append(calleFinal)
            if (ciudadFinal.isNotBlank()) append(", $ciudadFinal")
            if (referenciaFinal.isNotBlank()) append(" - Ref: $referenciaFinal")
        }

        val updates = mutableMapOf<String, Any>(
            "/clientes/$uid/direcciones/$id/id" to id,
            "/clientes/$uid/direcciones/$id/alias" to aliasFinal,
            "/clientes/$uid/direcciones/$id/calle" to calleFinal,
            "/clientes/$uid/direcciones/$id/ciudad" to ciudadFinal,
            "/clientes/$uid/direcciones/$id/referencia" to referenciaFinal,
            "/clientes/$uid/direcciones/$id/esPrincipal" to hacerPrincipal,
            "/clientes/$uid/direcciones/$id/esDeRegistro" to (editando?.esDeRegistro ?: false)
        )

        if (hacerPrincipal) {
            direcciones.forEach { d ->
                updates["/clientes/$uid/direcciones/${d.id}/esPrincipal"] = d.id == id
            }

            updates["/clientes/$uid/direccion"] = direccionTexto
            updates["/usuarios/$uid/direccion"] = direccionTexto
        }

        database.updateChildren(updates)
            .addOnSuccessListener {
                showDialog = false
                snackMessage = if (editando != null) "Dirección actualizada" else "Dirección agregada"
            }
            .addOnFailureListener {
                snackMessage = "Error al guardar dirección"
            }
    }

    fun marcarPrincipal(dir: Direccion) {
        val database = db ?: return
        if (uid.isBlank()) return

        val direccionTexto = buildString {
            append(dir.calle)
            if (dir.ciudad.isNotBlank()) append(", ${dir.ciudad}")
            if (dir.referencia.isNotBlank()) append(" - Ref: ${dir.referencia}")
        }

        val updates = mutableMapOf<String, Any>(
            "/clientes/$uid/direccion" to direccionTexto,
            "/usuarios/$uid/direccion" to direccionTexto
        )

        direcciones.forEach { d ->
            updates["/clientes/$uid/direcciones/${d.id}/esPrincipal"] = d.id == dir.id
        }

        database.updateChildren(updates)
            .addOnSuccessListener {
                snackMessage = "Dirección principal actualizada"
            }
            .addOnFailureListener {
                snackMessage = "Error al actualizar dirección principal"
            }
    }

    fun eliminarDireccion(dir: Direccion) {
        val database = db ?: return
        if (uid.isBlank()) return

        if (dir.esDeRegistro) {
            snackMessage = "No puedes eliminar la dirección de registro. Puedes editarla."
            return
        }

        database.child("clientes")
            .child(uid)
            .child("direcciones")
            .child(dir.id)
            .removeValue()
            .addOnSuccessListener {
                snackMessage = "Dirección eliminada"

                if (dir.esPrincipal) {
                    val nuevaPrincipal = direcciones.firstOrNull { it.id != dir.id }
                    if (nuevaPrincipal != null) {
                        marcarPrincipal(nuevaPrincipal)
                    } else {
                        database.child("clientes").child(uid).child("direccion").removeValue()
                    }
                }
            }
            .addOnFailureListener {
                snackMessage = "Error al eliminar dirección"
            }
    }



    direccionAEliminar?.let { dir ->
        AlertDialog(
            onDismissRequest = { direccionAEliminar = null },
            title = { Text("Eliminar dirección", fontWeight = FontWeight.Bold) },
            text = {
                Text("¿Seguro que deseas eliminar \"${dir.alias}\"?")
            },
            confirmButton = {
                Button(
                    onClick = {
                        eliminarDireccion(dir)
                        direccionAEliminar = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { direccionAEliminar = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = {
                Text(
                    text = if (editando != null) "Editar dirección" else "Nueva dirección",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = alias,
                        onValueChange = { alias = it },
                        label = { Text("Alias") },
                        placeholder = { Text("Casa, trabajo, universidad...") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    OutlinedTextField(
                        value = calle,
                        onValueChange = { calle = it },
                        label = { Text("Dirección") },
                        placeholder = { Text("Calle / Av. / Jr.") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    OutlinedTextField(
                        value = ciudad,
                        onValueChange = { ciudad = it },
                        label = { Text("Ciudad o distrito") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    OutlinedTextField(
                        value = referencia,
                        onValueChange = { referencia = it },
                        label = { Text("Referencia") },
                        placeholder = { Text("Opcional") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = GreenDark)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = hacerPrincipal,
                            onCheckedChange = { hacerPrincipal = it },
                            colors = CheckboxDefaults.colors(checkedColor = GreenDark)
                        )

                        Text(
                            text = "Usar como dirección principal",
                            fontSize = 13.sp,
                            color = Color.DarkGray
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { guardarDireccion() },
                    enabled = calle.isNotBlank() && ciudad.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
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
                        text = "Mis direcciones",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { abrirFormulario() },
                containerColor = GreenDark,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar dirección")
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        when {
            cargando -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = GreenDark)
                }
            }

            direcciones.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.LocationOff,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            text = "Sin direcciones guardadas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            text = "Toca + para agregar una",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier
                        .padding(padding)
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(
                        items = direcciones,
                        key = { it.id }
                    ) { dir ->
                        TarjetaDireccion(
                            direccion = dir,
                            onEditar = { abrirFormulario(dir) },
                            onEliminar = { direccionAEliminar = dir },
                            onMarcarPrincipal = { marcarPrincipal(dir) }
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

@Composable
private fun TarjetaDireccion(
    direccion: Direccion,
    onEditar: () -> Unit,
    onEliminar: () -> Unit,
    onMarcarPrincipal: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(if (direccion.esPrincipal) 4.dp else 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (direccion.esPrincipal) Icons.Default.Home else Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = GreenDark,
                    modifier = Modifier.size(20.dp)
                )

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = direccion.alias.ifEmpty { "Dirección" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (direccion.esPrincipal) {
                    Box(
                        modifier = Modifier
                            .background(GreenDark.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Principal",
                            color = GreenDark,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (direccion.esDeRegistro && !direccion.esPrincipal) {
                    Spacer(modifier = Modifier.width(4.dp))

                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE3F2FD), RoundedCornerShape(20.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = "Registro",
                            color = Color(0xFF1565C0),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = direccion.calle,
                fontSize = 14.sp,
                color = Color.DarkGray
            )

            if (direccion.ciudad.isNotBlank()) {
                Text(
                    text = direccion.ciudad,
                    fontSize = 13.sp,
                    color = Color.Gray
                )
            }

            if (direccion.referencia.isNotBlank()) {
                Text(
                    text = "Ref: ${direccion.referencia}",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!direccion.esPrincipal) {
                    OutlinedButton(
                        onClick = onMarcarPrincipal,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenDark)
                    ) {
                        Text("Hacer principal", fontSize = 12.sp)
                    }
                }

                OutlinedButton(
                    onClick = onEditar,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp)
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Text("Editar", fontSize = 12.sp)
                }

                IconButton(
                    onClick = onEliminar,
                    modifier = Modifier.size(36.dp),
                    enabled = !direccion.esDeRegistro
                ) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Eliminar",
                        tint = if (direccion.esDeRegistro) Color.LightGray else Color(0xFFD32F2F),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (direccion.esDeRegistro) {
                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "Esta dirección viene de tu registro. Puedes editarla, pero no eliminarla.",
                    fontSize = 11.sp,
                    color = Color.Gray,
                    lineHeight = 15.sp
                )
            }
        }
    }
}