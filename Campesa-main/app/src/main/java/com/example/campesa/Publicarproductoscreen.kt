package com.example.campesa

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import com.google.firebase.storage.FirebaseStorage

data class UnidadVentaProducto(
    val nombre: String,
    val textoPrecio: String,
    val permiteFracciones: Boolean = false,
    val fracciones: List<String> = emptyList()
)

private fun DataSnapshot.pubString(path: String, default: String = ""): String {
    return child(path).getValue(String::class.java) ?: default
}

private fun DataSnapshot.pubDouble(path: String, default: Double = 0.0): Double {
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

private fun emojiProductoCategoria(categoria: String): String {
    return when (categoria) {
        "Tubérculos" -> "🥔"
        "Verduras" -> "🥬"
        "Hortalizas" -> "🥕"
        "Frutas" -> "🍎"
        "Cereales" -> "🌽"
        "Granos" -> "🌾"
        "Legumbres" -> "🫘"
        "Hierbas" -> "🌿"
        else -> "🌱"
    }
}

private fun unidadesProductoCategoria(categoria: String): List<UnidadVentaProducto> {
    return when (categoria) {
        "Tubérculos" -> listOf(
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg", "1/4 kg")),
            UnidadVentaProducto("saco 25kg", "Precio por saco 25kg (S/)", true, listOf("1 saco", "1/2 saco")),
            UnidadVentaProducto("saco 50kg", "Precio por saco 50kg (S/)", true, listOf("1 saco", "1/2 saco")),
            UnidadVentaProducto("arroba", "Precio por arroba (S/)")
        )

        "Verduras", "Hortalizas" -> listOf(
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg", "1/4 kg")),
            UnidadVentaProducto("atado", "Precio por atado (S/)"),
            UnidadVentaProducto("docena", "Precio por docena (S/)"),
            UnidadVentaProducto("caja", "Precio por caja (S/)"),
            UnidadVentaProducto("jaba", "Precio por jaba (S/)")
        )

        "Frutas" -> listOf(
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg", "1/4 kg")),
            UnidadVentaProducto("caja", "Precio por caja (S/)"),
            UnidadVentaProducto("jaba", "Precio por jaba (S/)"),
            UnidadVentaProducto("unidad", "Precio por unidad (S/)")
        )

        "Cereales", "Granos", "Legumbres" -> listOf(
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg")),
            UnidadVentaProducto("saco 25kg", "Precio por saco 25kg (S/)", true, listOf("1 saco", "1/2 saco")),
            UnidadVentaProducto("saco 50kg", "Precio por saco 50kg (S/)", true, listOf("1 saco", "1/2 saco")),
            UnidadVentaProducto("arroba", "Precio por arroba (S/)")
        )

        "Hierbas" -> listOf(
            UnidadVentaProducto("atado", "Precio por atado (S/)"),
            UnidadVentaProducto("bolsa", "Precio por bolsa (S/)"),
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg", "1/4 kg"))
        )

        else -> listOf(
            UnidadVentaProducto("kg", "Precio por kilo (S/)", true, listOf("1 kg", "1/2 kg", "1/4 kg")),
            UnidadVentaProducto("unidad", "Precio por unidad (S/)"),
            UnidadVentaProducto("bolsa", "Precio por bolsa (S/)"),
            UnidadVentaProducto("caja", "Precio por caja (S/)")
        )
    }
}

private fun calcularPrecioPresentacionProducto(precioBase: Double, presentacion: String): Double {
    return when {
        presentacion.contains("1/2") -> precioBase / 2.0
        presentacion.contains("1/4") -> precioBase / 4.0
        else -> precioBase
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicarProductoScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }
    val storage = remember { if (isPreview) null else FirebaseStorage.getInstance().reference }

    val categorias = listOf(
        "Tubérculos",
        "Verduras",
        "Cereales",
        "Frutas",
        "Legumbres",
        "Hortalizas",
        "Granos",
        "Hierbas"
    )

    var nombre by remember { mutableStateOf("") }
    var categoria by remember { mutableStateOf("Tubérculos") }
    var unidadSeleccionada by remember { mutableStateOf(unidadesProductoCategoria("Tubérculos").first()) }
    var precio by remember { mutableStateOf("") }
    var stock by remember { mutableStateOf("") }
    var stockMinimo by remember { mutableStateOf("") }
    var descripcion by remember { mutableStateOf("") }

    var categoriaOpen by remember { mutableStateOf(false) }
    var unidadOpen by remember { mutableStateOf(false) }

    var presentacionesSeleccionadas by remember { mutableStateOf(setOf("1 kg")) }

    var imagenUri by remember { mutableStateOf<Uri?>(null) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf("") }
    var showSuccess by remember { mutableStateOf(false) }

    var agricultorNombre by remember { mutableStateOf("Agricultor") }
    var agricultorUbi by remember { mutableStateOf("Perú") }
    var agricultorRating by remember { mutableStateOf(4.5) }

    val emoji = emojiProductoCategoria(categoria)
    val unidadesDisponibles = unidadesProductoCategoria(categoria)

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            imagenUri = uri
            errorMsg = ""
        }
    }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            onDispose { }
        } else {
            val ref = database.child("agricultores").child(uid)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    val n = snapshot.pubString("nombre")
                    val a = snapshot.pubString("apellidos")

                    agricultorNombre = snapshot.pubString("nombreCompleto")
                        .ifBlank { "$n $a".trim() }
                        .ifBlank { snapshot.pubString("apodo") }
                        .ifBlank { "Agricultor" }

                    agricultorUbi = snapshot.pubString("direccion", "Perú")
                    agricultorRating = snapshot.pubDouble("rating", 4.5)
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    fun resetearCategoria(nuevaCategoria: String) {
        val nuevasUnidades = unidadesProductoCategoria(nuevaCategoria)
        val primeraUnidad = nuevasUnidades.first()

        categoria = nuevaCategoria
        unidadSeleccionada = primeraUnidad

        presentacionesSeleccionadas = if (primeraUnidad.fracciones.isNotEmpty()) {
            setOf(primeraUnidad.fracciones.first())
        } else {
            setOf(primeraUnidad.nombre)
        }
    }

    fun validarFormulario(): Boolean {
        val precioFinal = precio.trim().replace(",", ".").toDoubleOrNull()
        val stockInt = stock.trim().toIntOrNull()

        errorMsg = when {
            uid.isBlank() -> "No hay agricultor autenticado."
            nombre.isBlank() -> "Ingresa el nombre del producto."
            precioFinal == null || precioFinal <= 0.0 -> "Ingresa un precio válido."
            stockInt == null || stockInt < 0 -> "Ingresa el stock disponible."
            descripcion.isBlank() -> "Ingresa una descripción del producto."
            else -> ""
        }

        return errorMsg.isBlank()
    }

    fun armarPresentacionesMap(precioBase: Double): Map<String, Any> {
        val opciones = if (unidadSeleccionada.permiteFracciones && unidadSeleccionada.fracciones.isNotEmpty()) {
            presentacionesSeleccionadas.ifEmpty {
                setOf(unidadSeleccionada.fracciones.first())
            }
        } else {
            setOf(unidadSeleccionada.nombre)
        }

        return opciones.associate { presentacion ->
            val id = presentacion
                .lowercase()
                .replace(" ", "_")
                .replace("/", "_")

            id to mapOf(
                "nombre" to presentacion,
                "precio" to calcularPrecioPresentacionProducto(precioBase, presentacion)
            )
        }
    }

    fun guardarProducto(imagenUrl: String, avisoFoto: String = "") {
        val database = db ?: run {
            isLoading = false
            errorMsg = "Base de datos no disponible."
            return
        }

        val precioFinal = precio.trim().replace(",", ".").toDoubleOrNull() ?: 0.0
        val stockInt = stock.trim().toIntOrNull() ?: 0
        val stockMinimoInt = stockMinimo.trim().toIntOrNull() ?: 0

        val productoId = database.child("productos").push().key
            ?: "prod_${System.currentTimeMillis()}"

        val now = System.currentTimeMillis()

        val producto = mapOf<String, Any>(
            "id" to productoId,
            "nombre" to nombre.trim(),
            "precio" to "S/ ${"%.2f".format(precioFinal)}",
            "precioNumero" to precioFinal,
            "unidad" to "/ ${unidadSeleccionada.nombre}",
            "categoria" to categoria,
            "descripcion" to descripcion.trim(),
            "emoji" to emoji,
            "imagenUrl" to imagenUrl,
            "agricultorId" to uid,
            "agricultorNombre" to agricultorNombre.ifBlank { "Agricultor" },
            "ubicacion" to agricultorUbi.ifBlank { "Perú" },
            "rating" to agricultorRating,
            "stock" to stockInt,
            "stockInicial" to stockInt,
            "stockMinimo" to stockMinimoInt,
            "activo" to true,
            "presentaciones" to armarPresentacionesMap(precioFinal),
            "fechaPublicacion" to now,
            "ultimaActualizacion" to now
        )

        val movimientoId = database
            .child("inventarioMovimientos")
            .child(productoId)
            .push()
            .key ?: "mov_$now"

        val movimiento = mapOf<String, Any>(
            "id" to movimientoId,
            "productoId" to productoId,
            "tipo" to "entrada",
            "cantidad" to stockInt,
            "stockAnterior" to 0,
            "stockNuevo" to stockInt,
            "motivo" to "Stock inicial al publicar producto",
            "pedidoId" to "",
            "fecha" to now
        )

        val updates = mapOf<String, Any>(
            "/productos/$productoId" to producto,
            "/inventarioMovimientos/$productoId/$movimientoId" to movimiento
        )

        database.updateChildren(updates)
            .addOnSuccessListener {
                isLoading = false
                errorMsg = avisoFoto
                showSuccess = true
            }
            .addOnFailureListener { e ->
                isLoading = false
                errorMsg = "No se pudo guardar el producto: ${e.message ?: "error desconocido"}"
            }
    }

    fun publicarProducto() {
        if (isLoading) return
        if (!validarFormulario()) return

        isLoading = true
        errorMsg = ""

        val uri = imagenUri
        val storageRef = storage

        if (uri == null || storageRef == null) {
            guardarProducto(
                imagenUrl = "",
                avisoFoto = if (uri == null) "Producto guardado sin foto." else "Producto guardado sin foto porque Storage no está disponible."
            )
            return
        }

        val fileName = "${uid}_${System.currentTimeMillis()}.jpg"
        val imageRef = storageRef.child("productos").child(fileName)

        imageRef.putFile(uri)
            .addOnSuccessListener {
                imageRef.downloadUrl
                    .addOnSuccessListener { url ->
                        guardarProducto(imagenUrl = url.toString())
                    }
                    .addOnFailureListener { e ->
                        guardarProducto(
                            imagenUrl = "",
                            avisoFoto = "Producto guardado, pero no se pudo obtener la URL de la foto: ${e.message ?: "error desconocido"}"
                        )
                    }
            }
            .addOnFailureListener { e ->
                guardarProducto(
                    imagenUrl = "",
                    avisoFoto = "Producto guardado sin foto. Error de Storage: ${e.message ?: "revisa reglas o bucket"}"
                )
            }
    }

    if (showSuccess) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("✅ Producto publicado", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    if (errorMsg.isBlank()) {
                        "Tu producto ya está visible para los clientes en Campesa."
                    } else {
                        "Tu producto fue guardado.\n\n$errorMsg"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = onBack,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                ) {
                    Text("Aceptar", color = Color.White)
                }
            },
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Publicar producto",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver",
                            tint = Color.White
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = GreenDark)
            )
        },
        bottomBar = {
            Surface(
                color = Color.White,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    if (errorMsg.isNotBlank()) {
                        Text(
                            text = errorMsg,
                            color = Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Button(
                        onClick = { publicarProducto() },
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Default.Save,
                                contentDescription = null,
                                tint = Color.White
                            )

                            Spacer(modifier = Modifier.width(8.dp))

                            Text(
                                text = "Publicar producto",
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF5F5F0)
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 14.dp,
                bottom = 180.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Desliza hacia abajo para completar stock y descripción.",
                    color = Color.Gray,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Foto del producto",
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(165.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFE8F5E9))
                                .clickable { imagePicker.launch("image/*") },
                            contentAlignment = Alignment.Center
                        ) {
                            if (imagenUri != null) {
                                AsyncImage(
                                    model = imagenUri,
                                    contentDescription = "Foto del producto",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.Image,
                                        contentDescription = null,
                                        tint = GreenDark,
                                        modifier = Modifier.size(42.dp)
                                    )

                                    Spacer(modifier = Modifier.height(8.dp))

                                    Text(
                                        text = "Tocar para subir foto",
                                        color = GreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = { imagePicker.launch("image/*") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (imagenUri == null) "Seleccionar foto" else "Cambiar foto",
                                color = GreenDark
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Información del producto",
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )

                        OutlinedTextField(
                            value = nombre,
                            onValueChange = { nombre = it },
                            label = { Text("Nombre del producto") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.Storefront,
                                    contentDescription = null,
                                    tint = GreenDark
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenDark
                            )
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = categoria,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Categoría") },
                                trailingIcon = {
                                    IconButton(onClick = { categoriaOpen = true }) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenDark
                                )
                            )

                            DropdownMenu(
                                expanded = categoriaOpen,
                                onDismissRequest = { categoriaOpen = false }
                            ) {
                                categorias.forEach { cat ->
                                    DropdownMenuItem(
                                        text = { Text("${emojiProductoCategoria(cat)} $cat") },
                                        onClick = {
                                            resetearCategoria(cat)
                                            categoriaOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Ícono asignado por categoría: $emoji",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )

                        Box(modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = unidadSeleccionada.nombre,
                                onValueChange = {},
                                readOnly = true,
                                label = { Text("Unidad de venta") },
                                trailingIcon = {
                                    IconButton(onClick = { unidadOpen = true }) {
                                        Icon(
                                            imageVector = Icons.Default.ArrowDropDown,
                                            contentDescription = null
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenDark
                                )
                            )

                            DropdownMenu(
                                expanded = unidadOpen,
                                onDismissRequest = { unidadOpen = false }
                            ) {
                                unidadesDisponibles.forEach { unidad ->
                                    DropdownMenuItem(
                                        text = { Text(unidad.nombre) },
                                        onClick = {
                                            unidadSeleccionada = unidad
                                            presentacionesSeleccionadas =
                                                if (unidad.fracciones.isNotEmpty()) {
                                                    setOf(unidad.fracciones.first())
                                                } else {
                                                    setOf(unidad.nombre)
                                                }

                                            unidadOpen = false
                                        }
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = precio,
                            onValueChange = {
                                if (it.all { c -> c.isDigit() || c == '.' || c == ',' }) {
                                    precio = it
                                }
                            },
                            label = { Text(unidadSeleccionada.textoPrecio) },
                            placeholder = { Text("Ej: 4.50") },
                            modifier = Modifier.fillMaxWidth(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.PriceChange,
                                    contentDescription = null,
                                    tint = GreenDark
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenDark
                            )
                        )

                        if (unidadSeleccionada.permiteFracciones && unidadSeleccionada.fracciones.isNotEmpty()) {
                            Text(
                                text = "Presentaciones disponibles",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = GreenDark
                            )

                            unidadSeleccionada.fracciones.forEach { opcion ->
                                val selected = presentacionesSeleccionadas.contains(opcion)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = selected,
                                        onCheckedChange = { checked ->
                                            presentacionesSeleccionadas = if (checked) {
                                                presentacionesSeleccionadas + opcion
                                            } else {
                                                val nueva = presentacionesSeleccionadas - opcion
                                                if (nueva.isEmpty()) setOf(opcion) else nueva
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = GreenDark)
                                    )

                                    Text(opcion, fontSize = 14.sp)
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = stock,
                                onValueChange = {
                                    if (it.all { c -> c.isDigit() }) stock = it
                                },
                                label = { Text("Stock") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.Inventory2,
                                        contentDescription = null,
                                        tint = GreenDark
                                    )
                                },
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenDark
                                )
                            )

                            OutlinedTextField(
                                value = stockMinimo,
                                onValueChange = {
                                    if (it.all { c -> c.isDigit() }) stockMinimo = it
                                },
                                label = { Text("Mínimo") },
                                modifier = Modifier.weight(1f),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = GreenDark
                                )
                            )
                        }

                        OutlinedTextField(
                            value = descripcion,
                            onValueChange = { descripcion = it },
                            label = { Text("Descripción") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp),
                            maxLines = 5,
                            shape = RoundedCornerShape(12.dp),
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Default.TextFields,
                                    contentDescription = null,
                                    tint = GreenDark
                                )
                            },
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = GreenDark
                            )
                        )
                    }
                }
            }
        }
    }
}