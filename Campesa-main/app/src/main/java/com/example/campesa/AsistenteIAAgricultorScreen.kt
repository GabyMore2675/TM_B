package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*
import kotlinx.coroutines.launch

data class MensajeIAAgricultor(
    val texto: String,
    val esUsuario: Boolean
)

data class DatosIAAgricultor(
    val productosActivos: Int = 0,
    val productosTotal: Int = 0,
    val productosSinStock: Int = 0,
    val productosStockBajo: Int = 0,
    val pedidosPendientes: Int = 0,
    val pedidosTotal: Int = 0,
    val ventasTotales: Double = 0.0,
    val productoMayorStock: String = "",
    val productoMenorStock: String = "",
    val productosTexto: String = ""
)

private fun DataSnapshot.iaString(path: String, default: String = ""): String {
    return child(path).value as? String ?: default
}

private fun DataSnapshot.iaBool(path: String, default: Boolean = true): Boolean {
    return child(path).value as? Boolean ?: default
}

private fun DataSnapshot.iaInt(path: String, default: Int = 0): Int {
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

private fun DataSnapshot.iaDouble(path: String, default: Double = 0.0): Double {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AsistenteIAAgricultorScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
    val db = remember { if (isPreview) null else FirebaseDatabase.getInstance().reference }

    var pregunta by remember { mutableStateOf("") }
    var datos by remember { mutableStateOf(DatosIAAgricultor()) }
    var mensajes by remember {
        mutableStateOf(
            listOf(
                MensajeIAAgricultor(
                    texto = "Hola 🌾 Soy tu asistente agrícola. Puedo ayudarte con productos, stock, pedidos, ventas, precios y publicaciones.",
                    esUsuario = false
                )
            )
        )
    }

    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            onDispose { }
        } else {
            val productosRef = database.child("productos")
            val pedidosRef = database.child("pedidosAgricultores").child(uid)

            var productosActuales = emptyList<DataSnapshot>()
            var pedidosActuales = emptyList<DataSnapshot>()

            fun recalcular() {
                val productosDelAgricultor = productosActuales.filter {
                    it.iaString("agricultorId") == uid
                }

                val activos = productosDelAgricultor.count {
                    it.iaBool("activo", true)
                }

                val sinStock = productosDelAgricultor.count {
                    it.iaInt("stock") <= 0
                }

                val stockBajo = productosDelAgricultor.count {
                    val stock = it.iaInt("stock")
                    val minimo = it.iaInt("stockMinimo")
                    minimo > 0 && stock <= minimo
                }

                val productoMayor = productosDelAgricultor.maxByOrNull { it.iaInt("stock") }
                val productoMenor = productosDelAgricultor.minByOrNull { it.iaInt("stock") }

                val pendientes = pedidosActuales.count {
                    it.iaInt("estadoIndex") < 2
                }

                val ventas = pedidosActuales.sumOf {
                    it.iaDouble("total")
                }

                val productosTexto = productosDelAgricultor.joinToString("\n") {
                    "- ${it.iaString("nombre")} | ${it.iaString("categoria")} | stock ${it.iaInt("stock")} | ${it.iaString("precio")}"
                }

                datos = DatosIAAgricultor(
                    productosActivos = activos,
                    productosTotal = productosDelAgricultor.size,
                    productosSinStock = sinStock,
                    productosStockBajo = stockBajo,
                    pedidosPendientes = pendientes,
                    pedidosTotal = pedidosActuales.size,
                    ventasTotales = ventas,
                    productoMayorStock = productoMayor?.iaString("nombre") ?: "",
                    productoMenorStock = productoMenor?.iaString("nombre") ?: "",
                    productosTexto = productosTexto
                )
            }

            val productosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    productosActuales = snapshot.children.toList()
                    recalcular()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    pedidosActuales = snapshot.children.toList()
                    recalcular()
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            productosRef.addValueEventListener(productosListener)
            pedidosRef.addValueEventListener(pedidosListener)

            onDispose {
                productosRef.removeEventListener(productosListener)
                pedidosRef.removeEventListener(pedidosListener)
            }
        }
    }

    fun responder(texto: String): String {
        val p = texto.lowercase()

        return when {
            p.contains("cuantos") || p.contains("cuántos") || p.contains("productos") -> {
                "Tienes ${datos.productosTotal} productos registrados y ${datos.productosActivos} activos. " +
                        "Además, ${datos.productosSinStock} están sin stock y ${datos.productosStockBajo} tienen stock bajo."
            }

            p.contains("stock") || p.contains("reponer") || p.contains("inventario") -> {
                when {
                    datos.productosTotal == 0 ->
                        "Aún no tienes productos publicados. Primero publica productos con foto, unidad, precio y stock."

                    datos.productosSinStock > 0 ->
                        "Debes reponer productos sin stock. Tienes ${datos.productosSinStock} producto(s) agotado(s). " +
                                "También revisa tu producto con menor stock: ${datos.productoMenorStock.ifBlank { "sin datos" }}."

                    datos.productosStockBajo > 0 ->
                        "Tienes ${datos.productosStockBajo} producto(s) con stock bajo. Actualiza tu inventario antes de recibir más pedidos."

                    else ->
                        "Tu stock está estable. El producto con más stock es ${datos.productoMayorStock.ifBlank { "sin datos" }}."
                }
            }

            p.contains("pedido") || p.contains("pendiente") || p.contains("entrega") -> {
                "Tienes ${datos.pedidosTotal} pedidos registrados y ${datos.pedidosPendientes} pendientes o en curso. " +
                        if (datos.pedidosPendientes > 0) {
                            "Prioriza esos pedidos para mejorar la experiencia del cliente."
                        } else {
                            "No tienes pedidos pendientes por ahora."
                        }
            }

            p.contains("venta") || p.contains("ganancia") || p.contains("ingreso") -> {
                "Tus ventas acumuladas son S/ ${"%.2f".format(datos.ventasTotales)}. " +
                        if (datos.ventasTotales <= 0.0) {
                            "Para aumentar ventas, publica productos con fotos reales, descripción clara y presentaciones como 1 kg, 1/2 kg o saco."
                        } else {
                            "Puedes mejorar ingresos destacando productos con buen stock y actualizando precios."
                        }
            }

            p.contains("precio") || p.contains("caro") || p.contains("barato") -> {
                "Para definir precio, usa la unidad elegida: kg para venta minorista y saco, caja o jaba para venta mayorista. " +
                        "También puedes registrar precios referenciales en Firebase para comparar."
            }

            p.contains("foto") || p.contains("publicar") || p.contains("publicación") || p.contains("mejoro") -> {
                "Para mejorar una publicación: usa foto real y clara, nombre corto, descripción de calidad, stock actualizado, unidad correcta y presentaciones útiles como 1 kg, 1/2 kg o saco."
            }

            else -> {
                "Según tus datos: ${datos.productosActivos} productos activos, ${datos.pedidosPendientes} pedidos pendientes y S/ ${"%.2f".format(datos.ventasTotales)} en ventas. " +
                        "Puedes preguntarme por stock, pedidos, ventas, precios o cómo mejorar una publicación."
            }
        }
    }

    fun enviarPregunta() {
        val texto = pregunta.trim()
        if (texto.isBlank()) return

        val respuesta = responder(texto)

        mensajes = mensajes +
                MensajeIAAgricultor(texto, true) +
                MensajeIAAgricultor(respuesta, false)

        pregunta = ""

        scope.launch {
            listState.animateScrollToItem(mensajes.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Asistente IA",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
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
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = GreenDark.copy(alpha = 0.08f))
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.SmartToy,
                        contentDescription = null,
                        tint = GreenDark,
                        modifier = Modifier.size(26.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column {
                        Text(
                            "Resumen actual",
                            fontWeight = FontWeight.Bold,
                            color = GreenDark,
                            fontSize = 14.sp
                        )

                        Text(
                            "${datos.productosActivos} activos · ${datos.pedidosPendientes} pendientes · S/ ${"%.2f".format(datos.ventasTotales)} ventas",
                            color = Color.DarkGray,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(bottom = 12.dp)
            ) {
                items(mensajes) { mensaje ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mensaje.esUsuario) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .widthIn(max = 285.dp)
                                .background(
                                    color = if (mensaje.esUsuario) GreenDark else Color.White,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .padding(horizontal = 14.dp, vertical = 10.dp)
                        ) {
                            Text(
                                mensaje.texto,
                                color = if (mensaje.esUsuario) Color.White else Color.Black,
                                fontSize = 14.sp,
                                lineHeight = 20.sp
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
                        .imePadding()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = pregunta,
                        onValueChange = { pregunta = it },
                        placeholder = { Text("Pregunta al asistente...") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = GreenDark
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { enviarPregunta() },
                        modifier = Modifier
                            .size(50.dp)
                            .background(GreenDark, RoundedCornerShape(16.dp))
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar",
                            tint = Color.White
                        )
                    }
                }
            }
        }
    }
}