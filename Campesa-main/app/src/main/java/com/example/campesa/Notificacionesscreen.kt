package com.example.campesa

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.HeadsetMic
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PriceChange
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificacionesScreen(onBack: () -> Unit) {
    val isPreview = LocalInspectionMode.current
    val uid = if (isPreview) "" else FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val db = remember {
        if (isPreview) null else FirebaseDatabase.getInstance().reference
    }

    var notifPedidos by remember { mutableStateOf(true) }
    var notifPromociones by remember { mutableStateOf(true) }
    var notifPrecios by remember { mutableStateOf(true) }
    var notifSoporte by remember { mutableStateOf(true) }
    var notifStock by remember { mutableStateOf(true) }

    var cargando by remember { mutableStateOf(true) }
    var snackMessage by remember { mutableStateOf<String?>(null) }
    val snackState = remember { SnackbarHostState() }

    DisposableEffect(uid, db) {
        val database = db

        if (database == null || uid.isBlank()) {
            cargando = false
            onDispose { }
        } else {
            val ref = database
                .child("clientes")
                .child(uid)
                .child("configuracion")
                .child("notificaciones")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    notifPedidos = snapshot.child("pedidos").getValue(Boolean::class.java) ?: true
                    notifPromociones = snapshot.child("promociones").getValue(Boolean::class.java) ?: true
                    notifPrecios = snapshot.child("precios").getValue(Boolean::class.java) ?: true
                    notifSoporte = snapshot.child("soporte").getValue(Boolean::class.java) ?: true
                    notifStock = snapshot.child("stock").getValue(Boolean::class.java) ?: true
                    cargando = false
                }

                override fun onCancelled(error: DatabaseError) {
                    cargando = false
                    snackMessage = "No se pudo cargar la configuración"
                }
            }

            ref.addValueEventListener(listener)

            onDispose {
                ref.removeEventListener(listener)
            }
        }
    }

    LaunchedEffect(snackMessage) {
        snackMessage?.let {
            snackState.showSnackbar(it)
            snackMessage = null
        }
    }

    fun guardarPreferencia(campo: String, valor: Boolean) {
        val database = db ?: return
        if (uid.isBlank()) return

        val updates = mapOf<String, Any>(
            "/clientes/$uid/configuracion/notificaciones/$campo" to valor,
            "/usuarios/$uid/configuracion/notificaciones/$campo" to valor
        )

        database.updateChildren(updates)
            .addOnSuccessListener {
                snackMessage = "Preferencia guardada"
            }
            .addOnFailureListener {
                snackMessage = "No se pudo guardar la preferencia"
            }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Notificaciones",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(GreenDark.copy(alpha = 0.10f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = GreenDark,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Preferencias de alertas",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = GreenDark
                        )

                        Text(
                            text = "Elige qué notificaciones quieres recibir en Campesa.",
                            fontSize = 12.sp,
                            color = Color.Gray,
                            lineHeight = 17.sp
                        )
                    }
                }
            }

            TarjetaSwitchNotificacion(
                icono = Icons.Default.ShoppingBag,
                titulo = "Pedidos",
                subtitulo = "Actualizaciones sobre el estado de tus pedidos",
                checked = notifPedidos,
                onToggle = {
                    notifPedidos = it
                    guardarPreferencia("pedidos", it)
                }
            )

            TarjetaSwitchNotificacion(
                icono = Icons.Default.LocalOffer,
                titulo = "Promociones",
                subtitulo = "Ofertas especiales y descuentos de temporada",
                checked = notifPromociones,
                onToggle = {
                    notifPromociones = it
                    guardarPreferencia("promociones", it)
                }
            )

            TarjetaSwitchNotificacion(
                icono = Icons.Default.PriceChange,
                titulo = "Cambios de precio",
                subtitulo = "Alertas cuando cambien precios de productos frecuentes",
                checked = notifPrecios,
                onToggle = {
                    notifPrecios = it
                    guardarPreferencia("precios", it)
                }
            )

            TarjetaSwitchNotificacion(
                icono = Icons.Default.HeadsetMic,
                titulo = "Soporte",
                subtitulo = "Respuestas de administradores a tus consultas",
                checked = notifSoporte,
                onToggle = {
                    notifSoporte = it
                    guardarPreferencia("soporte", it)
                }
            )

            TarjetaSwitchNotificacion(
                icono = Icons.Default.Storefront,
                titulo = "Productos y stock",
                subtitulo = "Avisos sobre disponibilidad de productos",
                checked = notifStock,
                onToggle = {
                    notifStock = it
                    guardarPreferencia("stock", it)
                }
            )

            Spacer(modifier = Modifier.height(8.dp))

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(containerColor = GreenDark.copy(alpha = 0.06f)),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = null,
                        tint = GreenDark,
                        modifier = Modifier.size(18.dp)
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Text(
                        text = "Estas preferencias se guardan automáticamente en Firebase. Para recibir notificaciones push reales, también debes permitir notificaciones desde la configuración del teléfono.",
                        fontSize = 12.sp,
                        color = Color.DarkGray,
                        lineHeight = 18.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun TarjetaSwitchNotificacion(
    icono: ImageVector,
    titulo: String,
    subtitulo: String,
    checked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (checked) GreenDark.copy(alpha = 0.10f)
                        else Color(0xFFF0F0F0)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icono,
                    contentDescription = null,
                    tint = if (checked) GreenDark else Color.LightGray,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titulo,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                Text(
                    text = subtitulo,
                    fontSize = 12.sp,
                    color = Color.Gray,
                    lineHeight = 16.sp
                )
            }

            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = GreenDark,
                    uncheckedThumbColor = Color.White,
                    uncheckedTrackColor = Color.LightGray
                )
            )
        }
    }
}