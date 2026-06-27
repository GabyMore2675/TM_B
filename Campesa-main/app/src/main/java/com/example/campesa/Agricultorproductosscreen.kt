package com.example.campesa

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage

data class ProductoAgricultor(
    val id: String = "",
    val nombre: String = "",
    val emoji: String = "",
    val imagenUrl: String = "",
    val precio: String = "",
    val precioNumero: Double = 0.0,
    val unidad: String = "",
    val categoria: String = "",
    val stock: Int = 0,
    val stockMinimo: Int = 0,
    val activo: Boolean = true,
    val fechaPublicacion: Long = 0L
)

private fun DataSnapshot.productoAgString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.productoAgBool(path: String, default: Boolean = true): Boolean {
    return child(path).getValue(Boolean::class.java) ?: default
}

private fun DataSnapshot.productoAgInt(path: String, default: Int = 0): Int {
    return when (val value = child(path).value) {
        is Long -> value.toInt()
        is Int -> value
        is Double -> value.toInt()
        is Float -> value.toInt()
        is Number -> value.toInt()
        is String -> value.toIntOrNull() ?: default
        else -> default
    }
}

private fun DataSnapshot.productoAgDouble(path: String, default: Double = 0.0): Double {
    return when (val value = child(path).value) {
        is Long -> value.toDouble()
        is Int -> value.toDouble()
        is Double -> value
        is Float -> value.toDouble()
        is Number -> value.toDouble()
        is String -> value.toDoubleOrNull() ?: default
        else -> default
    }
}

private fun DataSnapshot.productoAgLong(path: String, default: Long = 0L): Long {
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
fun MisProductosScreen(
    onBack: () -> Unit,
    onAgregarProducto: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }
    val storage = remember { if (isPreview) null else FirebaseStorage.getInstance().reference }

    var productos by remember { mutableStateOf<List<ProductoAgricultor>>(emptyList()) }
    var cargando by remember { mutableStateOf(true) }

    var filtro by remember { mutableStateOf("Todos") }

    var productoAEliminar by remember { mutableStateOf<ProductoAgricultor?>(null) }

    var productoStockEditar by remember { mutableStateOf<ProductoAgricultor?>(null) }
    var nuevoStock by remember { mutableStateOf("") }
    var nuevoStockMinimo by remember { mutableStateOf("") }

    var productoFotoEditar by remember { mutableStateOf<ProductoAgricultor?>(null) }
    var nuevaFotoUri by remember { mutableStateOf<Uri?>(null) }
    var subiendoFoto by remember { mutableStateOf(false) }

    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            nuevaFotoUri = uri
        }
    }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val query = database
                .child("productos")
                .orderByChild("agricultorId")
                .equalTo(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    productos = snapshot.children.mapNotNull { child ->
                        val id = child.productoAgString("id", child.key ?: "")
                        if (id.isBlank()) return@mapNotNull null

                        ProductoAgricultor(
                            id = id,
                            nombre = child.productoAgString("nombre"),
                            emoji = child.productoAgString("emoji", "🌱"),
                            imagenUrl = child.productoAgString("imagenUrl"),
                            precio = child.productoAgString("precio", "S/ 0.00"),
                            precioNumero = child.productoAgDouble("precioNumero", 0.0),
                            unidad = child.productoAgString("unidad"),
                            categoria = child.productoAgString("categoria", "Otros"),
                            stock = child.productoAgInt("stock", 0),
                            stockMinimo = child.productoAgInt("stockMinimo", 0),
                            activo = child.productoAgBool("activo", true),
                            fechaPublicacion = child.productoAgLong("fechaPublicacion", 0L)
                        )
                    }.sortedByDescending { it.fechaPublicacion }

                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "No se pudieron cargar tus productos"
                }
            }

            query.addValueEventListener(listener)

            onDispose {
                query.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    val productosFiltrados = when (filtro) {
        "Activos" -> productos.filter { it.activo }
        "Inactivos" -> productos.filter { !it.activo }
        "Stock bajo" -> productos.filter { it.stockMinimo > 0 && it.stock <= it.stockMinimo }
        else -> productos
    }

    val totalActivos = productos.count { it.activo }
    val totalInactivos = productos.count { !it.activo }
    val totalStockBajo = productos.count { it.stockMinimo > 0 && it.stock <= it.stockMinimo }

    fun actualizarActivo(producto: ProductoAgricultor, activo: Boolean) {
        val database = db ?: return

        database.child("productos").child(producto.id)
            .updateChildren(
                mapOf(
                    "activo" to activo,
                    "ultimaActualizacion" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                snackMessage = if (activo) "Producto activado" else "Producto desactivado"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo actualizar el estado"
            }
    }

    fun abrirEditorStock(producto: ProductoAgricultor) {
        productoStockEditar = producto
        nuevoStock = producto.stock.toString()
        nuevoStockMinimo = producto.stockMinimo.toString()
    }

    fun guardarStock() {
        val producto = productoStockEditar ?: return
        val database = db ?: return

        val stockNuevo = nuevoStock.toIntOrNull()
        val minimoNuevo = nuevoStockMinimo.toIntOrNull() ?: 0

        if (stockNuevo == null || stockNuevo < 0) {
            snackMessage = "Ingresa un stock válido"
            return
        }

        if (minimoNuevo < 0) {
            snackMessage = "El stock mínimo no puede ser negativo"
            return
        }

        val now = System.currentTimeMillis()
        val movimientoId = database
            .child("inventarioMovimientos")
            .child(producto.id)
            .push()
            .key ?: "mov_$now"

        val updates = mapOf<String, Any>(
            "/productos/${producto.id}/stock" to stockNuevo,
            "/productos/${producto.id}/stockMinimo" to minimoNuevo,
            "/productos/${producto.id}/ultimaActualizacion" to now,
            "/inventarioMovimientos/${producto.id}/$movimientoId" to mapOf(
                "id" to movimientoId,
                "productoId" to producto.id,
                "tipo" to "ajuste",
                "cantidad" to (stockNuevo - producto.stock),
                "stockAnterior" to producto.stock,
                "stockNuevo" to stockNuevo,
                "motivo" to "Actualización manual de stock",
                "pedidoId" to "",
                "fecha" to now
            )
        )

        database.updateChildren(updates)
            .addOnSuccessListener {
                productoStockEditar = null
                snackMessage = "Stock actualizado"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo actualizar el stock"
            }
    }

    fun abrirEditorFoto(producto: ProductoAgricultor) {
        productoFotoEditar = producto
        nuevaFotoUri = null
    }

    fun guardarFotoProducto() {
        val producto = productoFotoEditar ?: return
        val uri = nuevaFotoUri

        val database = db ?: run {
            snackMessage = "Base de datos no disponible"
            return
        }

        val storageRef = storage ?: run {
            snackMessage = "Firebase Storage no está disponible"
            return
        }

        if (uri == null) {
            snackMessage = "Selecciona una foto primero"
            return
        }

        subiendoFoto = true

        val fileName = "${producto.id}_${System.currentTimeMillis()}.jpg"
        val imageRef = storageRef.child("productos").child(fileName)

        imageRef.putFile(uri)
            .addOnSuccessListener {
                imageRef.downloadUrl
                    .addOnSuccessListener { url ->
                        database.child("productos").child(producto.id)
                            .updateChildren(
                                mapOf(
                                    "imagenUrl" to url.toString(),
                                    "ultimaActualizacion" to System.currentTimeMillis()
                                )
                            )
                            .addOnSuccessListener {
                                subiendoFoto = false
                                productoFotoEditar = null
                                nuevaFotoUri = null
                                snackMessage = "Foto actualizada"
                            }
                            .addOnFailureListener { e ->
                                subiendoFoto = false
                                snackMessage = "No se pudo guardar la URL: ${e.message ?: "error desconocido"}"
                            }
                    }
                    .addOnFailureListener { e ->
                        subiendoFoto = false
                        snackMessage = "No se pudo obtener la URL: ${e.message ?: "error desconocido"}"
                    }
            }
            .addOnFailureListener { e ->
                subiendoFoto = false
                snackMessage = "No se pudo subir la foto: ${e.message ?: "revisa Firebase Storage"}"
            }
    }

    fun eliminarFotoProducto(producto: ProductoAgricultor) {
        val database = db ?: return

        database.child("productos").child(producto.id)
            .updateChildren(
                mapOf(
                    "imagenUrl" to "",
                    "ultimaActualizacion" to System.currentTimeMillis()
                )
            )
            .addOnSuccessListener {
                productoFotoEditar = null
                nuevaFotoUri = null
                snackMessage = "Foto eliminada"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo eliminar la foto"
            }
    }

    fun eliminarProducto(producto: ProductoAgricultor) {
        val database = db ?: return

        database.child("productos").child(producto.id)
            .removeValue()
            .addOnSuccessListener {
                productoAEliminar = null
                snackMessage = "Producto eliminado"
            }
            .addOnFailureListener {
                productoAEliminar = null
                snackMessage = "No se pudo eliminar el producto"
            }
    }

    productoAEliminar?.let { producto ->
        AlertDialog(
            onDismissRequest = { productoAEliminar = null },
            title = {
                Text("Eliminar producto", fontWeight = FontWeight.Bold)
            },
            text = {
                Text("¿Seguro que deseas eliminar \"${producto.nombre}\"? Esta acción no se puede deshacer.")
            },
            confirmButton = {
                Button(
                    onClick = { eliminarProducto(producto) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD32F2F))
                ) {
                    Text("Eliminar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { productoAEliminar = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    productoStockEditar?.let {
        AlertDialog(
            onDismissRequest = { productoStockEditar = null },
            title = {
                Text("Editar stock", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = it.nombre,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )

                    OutlinedTextField(
                        value = nuevoStock,
                        onValueChange = { value ->
                            if (value.all { c -> c.isDigit() }) nuevoStock = value
                        },
                        label = { Text("Stock actual") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenDark
                        )
                    )

                    OutlinedTextField(
                        value = nuevoStockMinimo,
                        onValueChange = { value ->
                            if (value.all { c -> c.isDigit() }) nuevoStockMinimo = value
                        },
                        label = { Text("Stock mínimo") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenDark
                        )
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { guardarStock() },
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    Text("Guardar", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { productoStockEditar = null }) {
                    Text("Cancelar", color = Color.Gray)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    productoFotoEditar?.let { producto ->
        AlertDialog(
            onDismissRequest = {
                if (!subiendoFoto) {
                    productoFotoEditar = null
                    nuevaFotoUri = null
                }
            },
            title = {
                Text("Editar foto", fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = producto.nombre,
                        fontWeight = FontWeight.Bold,
                        color = GreenDark
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFFE8F5E9))
                            .clickable(enabled = !subiendoFoto) {
                                imagePicker.launch("image/*")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        when {
                            nuevaFotoUri != null -> {
                                AsyncImage(
                                    model = nuevaFotoUri,
                                    contentDescription = "Nueva foto",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            producto.imagenUrl.isNotBlank() -> {
                                AsyncImage(
                                    model = producto.imagenUrl,
                                    contentDescription = producto.nombre,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }

                            else -> {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = GreenDark,
                                        modifier = Modifier.size(42.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        "Sin foto",
                                        color = GreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { imagePicker.launch("image/*") },
                        enabled = !subiendoFoto,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Upload,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(18.dp)
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        Text(
                            if (producto.imagenUrl.isBlank() && nuevaFotoUri == null) "Agregar foto" else "Cambiar foto",
                            color = GreenDark
                        )
                    }

                    if (producto.imagenUrl.isNotBlank()) {
                        TextButton(
                            onClick = { eliminarFotoProducto(producto) },
                            enabled = !subiendoFoto,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Eliminar foto actual", color = Color(0xFFD32F2F))
                        }
                    }

                    if (subiendoFoto) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = GreenDark
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text("Subiendo foto...", fontSize = 13.sp, color = Color.Gray)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { guardarFotoProducto() },
                    enabled = nuevaFotoUri != null && !subiendoFoto,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenDark)
                ) {
                    Text("Guardar foto", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        productoFotoEditar = null
                        nuevaFotoUri = null
                    },
                    enabled = !subiendoFoto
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
                        "Mis productos",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenDark)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAgregarProducto,
                containerColor = GoldenBtn,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Agregar producto")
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

            productos.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.Inventory2,
                            contentDescription = null,
                            tint = Color.LightGray,
                            modifier = Modifier.size(64.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Text(
                            "Aún no tienes productos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )

                        Text(
                            "Toca + para publicar tu primer producto",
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
                        .fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = 96.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            elevation = CardDefaults.cardElevation(1.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                ResumenProductoMini(
                                    valor = "$totalActivos",
                                    label = "Activos",
                                    color = GreenDark
                                )

                                VerticalDivider(modifier = Modifier.height(38.dp))

                                ResumenProductoMini(
                                    valor = "$totalInactivos",
                                    label = "Inactivos",
                                    color = Color.Gray
                                )

                                VerticalDivider(modifier = Modifier.height(38.dp))

                                ResumenProductoMini(
                                    valor = "$totalStockBajo",
                                    label = "Stock bajo",
                                    color = Color(0xFFD32F2F)
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = "Filtrar productos",
                            fontWeight = FontWeight.Bold,
                            color = Color.Gray,
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("Todos", "Activos", "Inactivos", "Stock bajo").forEach { option ->
                                FilterChip(
                                    selected = filtro == option,
                                    onClick = { filtro = option },
                                    label = {
                                        Text(option, fontSize = 12.sp)
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = GreenDark,
                                        selectedLabelColor = Color.White
                                    )
                                )
                            }
                        }
                    }

                    if (productosFiltrados.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "No hay productos en este filtro",
                                    color = Color.Gray,
                                    fontSize = 14.sp
                                )
                            }
                        }
                    } else {
                        items(productosFiltrados, key = { it.id }) { producto ->
                            TarjetaProductoAgricultor(
                                producto = producto,
                                onToggleActivo = { activo ->
                                    actualizarActivo(producto, activo)
                                },
                                onEditarStock = {
                                    abrirEditorStock(producto)
                                },
                                onEditarFoto = {
                                    abrirEditorFoto(producto)
                                },
                                onEliminar = {
                                    productoAEliminar = producto
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResumenProductoMini(
    valor: String,
    label: String,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = valor,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = color
        )

        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}

@Composable
private fun TarjetaProductoAgricultor(
    producto: ProductoAgricultor,
    onToggleActivo: (Boolean) -> Unit,
    onEditarStock: () -> Unit,
    onEditarFoto: () -> Unit,
    onEliminar: () -> Unit
) {
    val stockBajo = producto.stockMinimo > 0 && producto.stock <= producto.stockMinimo

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFE8F5E9))
                        .clickable { onEditarFoto() },
                    contentAlignment = Alignment.Center
                ) {
                    if (producto.imagenUrl.isNotBlank()) {
                        AsyncImage(
                            model = producto.imagenUrl,
                            contentDescription = producto.nombre,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(producto.emoji.ifBlank { "🌱" }, fontSize = 30.sp)
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(GreenDark),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = "Editar foto",
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = producto.nombre.ifBlank { "Producto" },
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "${producto.precio} ${producto.unidad}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = GreenDark
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        text = "Stock: ${producto.stock} · Mínimo: ${producto.stockMinimo}",
                        fontSize = 11.sp,
                        color = if (stockBajo) Color(0xFFD32F2F) else Color.Gray
                    )

                    Text(
                        text = producto.categoria,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Switch(
                        checked = producto.activo,
                        onCheckedChange = onToggleActivo,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = GreenDark,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = Color.LightGray
                        )
                    )

                    Text(
                        text = if (producto.activo) "Activo" else "Inactivo",
                        fontSize = 10.sp,
                        color = Color.Gray
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (stockBajo) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFFFEBEE), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "⚠ Stock bajo. Actualiza tu inventario.",
                        color = Color(0xFFD32F2F),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = onEditarStock,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        tint = GreenDark,
                        modifier = Modifier.size(14.dp)
                    )

                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        text = "Editar stock",
                        color = GreenDark,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(
                    onClick = onEditarFoto,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = GreenDark,
                        modifier = Modifier.size(14.dp)
                    )

                    Spacer(modifier = Modifier.width(5.dp))

                    Text(
                        text = "Foto",
                        color = GreenDark,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = onEliminar,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD32F2F))
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = null,
                    tint = Color(0xFFD32F2F),
                    modifier = Modifier.size(14.dp)
                )

                Spacer(modifier = Modifier.width(5.dp))

                Text(
                    text = "Eliminar producto",
                    color = Color(0xFFD32F2F),
                    fontSize = 12.sp
                )
            }
        }
    }
}