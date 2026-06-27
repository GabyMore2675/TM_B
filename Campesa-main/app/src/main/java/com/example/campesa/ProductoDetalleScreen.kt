package com.example.campesa

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

@Composable
fun ProductoDetalleScreen(
    productoId: String,
    onBack: () -> Unit,
    onAgregarAlCarrito: (Producto, Presentacion, Int) -> Unit,
    onChatClick: () -> Unit
) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    val productos = rememberProductosCombinados()
    val producto = productos.firstOrNull { it.id == productoId }

    var esFavorito by remember { mutableStateOf(false) }
    var cargandoFavorito by remember { mutableStateOf(true) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    DisposableEffect(uid, productoId, db) {
        val database = db

        if (database == null || uid.isBlank() || productoId.isBlank()) {
            cargandoFavorito = false
            onDispose { }
        } else {
            val favRef = database
                .child("favoritos")
                .child(uid)
                .child(productoId)

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    esFavorito = snapshot.child("activo").getValue(Boolean::class.java) ?: false
                    cargandoFavorito = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargandoFavorito = false
                }
            }

            favRef.addValueEventListener(listener)

            onDispose {
                favRef.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    fun toggleFavorito() {
        val database = db ?: return
        if (uid.isBlank() || productoId.isBlank()) return

        val nuevoEstado = !esFavorito
        val now = System.currentTimeMillis()

        val data = mapOf(
            "productoId" to productoId,
            "activo" to nuevoEstado,
            "fecha" to now
        )

        database.child("favoritos")
            .child(uid)
            .child(productoId)
            .setValue(data)
            .addOnSuccessListener {
                snackMessage = if (nuevoEstado) {
                    "Producto agregado a favoritos"
                } else {
                    "Producto quitado de favoritos"
                }
            }
            .addOnFailureListener {
                snackMessage = "No se pudo actualizar favoritos"
            }
    }

    if (producto == null) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = GreenDark)
        }
        return
    }

    val presentaciones = presentacionesDe(producto)
    val descripcion = descripcionDe(producto)
    val (agricultorNombre, agricultorUbicacion, rating) = agricultorInfoDe(producto)

    var presentacionSeleccionada by remember(producto.id) {
        mutableStateOf(presentaciones.firstOrNull())
    }

    var cantidad by remember(producto.id) {
        mutableIntStateOf(1)
    }

    val stockDisponible = producto.stock
    val productoDisponible = producto.activo && stockDisponible > 0
    val total = (presentacionSeleccionada?.precio ?: 0.0) * cantidad

    if (cantidad > stockDisponible && stockDisponible > 0) {
        cantidad = stockDisponible
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFE8F5E9))
                    .statusBarsPadding()
                    .padding(8.dp)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.align(Alignment.CenterStart)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack,
                        contentDescription = "Regresar",
                        tint = GreenDark
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { toggleFavorito() },
                        enabled = !cargandoFavorito
                    ) {
                        Icon(
                            imageVector = if (esFavorito) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorito",
                            tint = if (esFavorito) Color(0xFFD32F2F) else GreenDark
                        )
                    }

                    IconButton(onClick = onChatClick) {
                        Icon(
                            imageVector = Icons.Default.Chat,
                            contentDescription = "Chat o ayuda",
                            tint = GreenDark
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                shadowElevation = 8.dp,
                color = GreenDark
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 12.dp)
                ) {
                    if (!productoDisponible) {
                        Text(
                            text = "Producto no disponible",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        )
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(
                                    onClick = {
                                        if (cantidad > 1) cantidad--
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                ) {
                                    Text(
                                        "−",
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = "$cantidad",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 16.dp)
                                )

                                IconButton(
                                    onClick = {
                                        if (cantidad < stockDisponible) cantidad++
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(CircleShape)
                                        .border(2.dp, Color.White, CircleShape)
                                ) {
                                    Text(
                                        "+",
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "Total",
                                    color = Color.White.copy(alpha = 0.75f),
                                    fontSize = 11.sp
                                )

                                Text(
                                    text = "S/ ${"%.2f".format(total)}",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    presentacionSeleccionada?.let {
                                        onAgregarAlCarrito(producto, it, cantidad)
                                        onBack()
                                    }
                                },
                                enabled = presentacionSeleccionada != null && productoDisponible,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GoldenBtn)
                            ) {
                                Text(
                                    text = "Agregar",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color.White
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
                    .background(Color(0xFFE8F5E9)),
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
                    Text(
                        text = producto.emoji.ifBlank { "🌱" },
                        fontSize = 100.sp
                    )
                }
            }

            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = producto.nombre,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${producto.precio} ${producto.unidad}",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = GreenDark
                        )
                    }

                    Box(
                        modifier = Modifier
                            .background(
                                if (productoDisponible) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                RoundedCornerShape(20.dp)
                            )
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = if (productoDisponible) "Stock: $stockDisponible" else "Sin stock",
                            color = if (productoDisponible) GreenDark else Color(0xFFD32F2F),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = descripcion,
                    fontSize = 14.sp,
                    color = Color.Gray,
                    lineHeight = 20.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(GreenDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("👨‍🌾", fontSize = 24.sp)
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = agricultorNombre,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color.Gray,
                                    modifier = Modifier.size(14.dp)
                                )

                                Spacer(modifier = Modifier.width(3.dp))

                                Text(
                                    text = agricultorUbicacion,
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFC107),
                                    modifier = Modifier.size(14.dp)
                                )

                                Spacer(modifier = Modifier.width(3.dp))

                                Text(
                                    text = "$rating",
                                    fontSize = 12.sp,
                                    color = Color.Gray
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = onChatClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = GreenDark)
                        ) {
                            Text("Ayuda", fontSize = 12.sp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "Elige presentación:",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Spacer(modifier = Modifier.height(10.dp))

                presentaciones.chunked(2).forEach { fila ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        fila.forEach { presentacion ->
                            val seleccionada = presentacion == presentacionSeleccionada

                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        presentacionSeleccionada = presentacion
                                    },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    2.dp,
                                    if (seleccionada) GreenDark else Color.LightGray
                                ),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (seleccionada) Color(0xFFE8F5E9) else Color.White
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = presentacion.nombre,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = if (seleccionada) GreenDark else Color.Black
                                    )

                                    Text(
                                        text = "S/ ${"%.2f".format(presentacion.precio)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = if (seleccionada) GreenDark else Color.Black
                                    )
                                }
                            }
                        }

                        if (fila.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                }

                Spacer(modifier = Modifier.height(30.dp))
            }
        }
    }
}