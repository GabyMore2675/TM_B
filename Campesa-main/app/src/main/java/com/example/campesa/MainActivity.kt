package com.example.campesa

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.campesa.navigation.Routes
import com.example.campesa.ui.theme.CampesaTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            CampesaTheme {
                CampesaApp()
            }
        }
    }
}

// ── Roles globales ───────────────────────────────────────────────────────────

private const val ROLE_ADMIN = "admin"
private const val ROLE_CLIENTE = "cliente"
private const val ROLE_AGRICULTOR = "agricultor"

private val ADMIN_EMAILS = setOf(
    "admin1@campesa.com",
    "admin@campesa.com"
)

// ── Resolución profesional de rol ────────────────────────────────────────────

private fun resolverRolUsuario(
    uid: String,
    email: String,
    db: DatabaseReference,
    onRolResuelto: (String) -> Unit,
    onError: (String) -> Unit
) {
    if (uid.isBlank()) {
        onError("No se encontró el UID del usuario.")
        return
    }

    val emailNormalizado = email.trim().lowercase()

    db.child("usuarios").child(uid)
        .addListenerForSingleValueEvent(object : ValueEventListener {
            override fun onDataChange(usuarioSnapshot: DataSnapshot) {
                val roleDirecto = usuarioSnapshot
                    .child("role")
                    .getValue(String::class.java)
                    .orEmpty()

                val estado = usuarioSnapshot
                    .child("estado")
                    .getValue(String::class.java)
                    .orEmpty()
                    .ifBlank { "activo" }

                if (roleDirecto.isNotBlank()) {
                    if (estado != "activo") {
                        onError("La cuenta está inactiva.")
                    } else {
                        onRolResuelto(roleDirecto)
                    }
                    return
                }

                if (emailNormalizado in ADMIN_EMAILS) {
                    crearRegistroAdminSiFalta(
                        uid = uid,
                        email = emailNormalizado,
                        db = db,
                        onSuccess = { onRolResuelto(ROLE_ADMIN) },
                        onError = onError
                    )
                    return
                }

                db.child("clientes").child(uid)
                    .addListenerForSingleValueEvent(object : ValueEventListener {
                        override fun onDataChange(clienteSnapshot: DataSnapshot) {
                            if (clienteSnapshot.exists()) {
                                db.child("usuarios").child(uid).updateChildren(
                                    mapOf(
                                        "uid" to uid,
                                        "email" to emailNormalizado,
                                        "role" to ROLE_CLIENTE,
                                        "estado" to "activo",
                                        "ultimaActualizacion" to System.currentTimeMillis()
                                    )
                                )

                                onRolResuelto(ROLE_CLIENTE)
                                return
                            }

                            db.child("agricultores").child(uid)
                                .addListenerForSingleValueEvent(object : ValueEventListener {
                                    override fun onDataChange(agricultorSnapshot: DataSnapshot) {
                                        if (agricultorSnapshot.exists()) {
                                            db.child("usuarios").child(uid).updateChildren(
                                                mapOf(
                                                    "uid" to uid,
                                                    "email" to emailNormalizado,
                                                    "role" to ROLE_AGRICULTOR,
                                                    "estado" to "activo",
                                                    "ultimaActualizacion" to System.currentTimeMillis()
                                                )
                                            )

                                            onRolResuelto(ROLE_AGRICULTOR)
                                        } else {
                                            onError(
                                                "La cuenta existe en Authentication, pero no tiene perfil en usuarios, clientes ni agricultores."
                                            )
                                        }
                                    }

                                    override fun onCancelled(error: DatabaseError) {
                                        onError(error.message)
                                    }
                                })
                        }

                        override fun onCancelled(error: DatabaseError) {
                            onError(error.message)
                        }
                    })
            }

            override fun onCancelled(error: DatabaseError) {
                onError(error.message)
            }
        })
}

private fun crearRegistroAdminSiFalta(
    uid: String,
    email: String,
    db: DatabaseReference,
    onSuccess: () -> Unit,
    onError: (String) -> Unit
) {
    val now = System.currentTimeMillis()

    val updates = mapOf<String, Any>(
        "/usuarios/$uid/uid" to uid,
        "/usuarios/$uid/email" to email,
        "/usuarios/$uid/nombre" to "Administrador",
        "/usuarios/$uid/apellidos" to "Campesa",
        "/usuarios/$uid/nombreCompleto" to "Administrador Campesa",
        "/usuarios/$uid/role" to ROLE_ADMIN,
        "/usuarios/$uid/estado" to "activo",
        "/usuarios/$uid/fechaRegistro" to now,
        "/usuarios/$uid/ultimaActualizacion" to now,

        "/admins/$uid/uid" to uid,
        "/admins/$uid/email" to email,
        "/admins/$uid/nombre" to "Administrador",
        "/admins/$uid/apellidos" to "Campesa",
        "/admins/$uid/nombreCompleto" to "Administrador Campesa",
        "/admins/$uid/role" to ROLE_ADMIN,
        "/admins/$uid/estado" to "activo",
        "/admins/$uid/fechaRegistro" to now,
        "/admins/$uid/ultimaActualizacion" to now
    )

    db.updateChildren(updates)
        .addOnSuccessListener { onSuccess() }
        .addOnFailureListener { error ->
            onError(error.message ?: "No se pudo crear el registro de administrador.")
        }
}

private fun destinoPorRol(role: String): String {
    return when (role) {
        ROLE_ADMIN -> Routes.HOME_ADMIN
        ROLE_CLIENTE -> Routes.HOME_CLIENT
        ROLE_AGRICULTOR -> Routes.HOME_FARMER
        else -> Routes.WELCOME
    }
}

// ── App principal ────────────────────────────────────────────────────────────

@Composable
fun CampesaApp() {
    val navController = rememberNavController()
    val auth = FirebaseAuth.getInstance()
    val db = FirebaseDatabase.getInstance().reference

    var uid by remember { mutableStateOf(auth.currentUser?.uid.orEmpty()) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            uid = firebaseAuth.currentUser?.uid.orEmpty()
        }

        auth.addAuthStateListener(listener)

        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val carrito = remember(uid) { mutableStateListOf<ItemCarrito>() }
    val historialPedidos = remember(uid) { mutableStateListOf<Pedido>() }
    var pedidoActual by remember(uid) { mutableStateOf<Pedido?>(null) }

    var cargandoRol by remember { mutableStateOf(true) }
    var startDestination by remember { mutableStateOf(Routes.WELCOME) }
    var mensajeGlobal by remember { mutableStateOf<String?>(null) }

    // ── Helpers seguros para Firebase ────────────────────────────────────────

    fun numeroDouble(snapshot: DataSnapshot, campo: String, default: Double = 0.0): Double {
        return when (val value = snapshot.child(campo).value) {
            is Long -> value.toDouble()
            is Int -> value.toDouble()
            is Double -> value
            is Float -> value.toDouble()
            is Number -> value.toDouble()
            is String -> value.toDoubleOrNull() ?: default
            else -> default
        }
    }

    fun numeroInt(snapshot: DataSnapshot, campo: String, default: Int = 0): Int {
        return when (val value = snapshot.child(campo).value) {
            is Long -> value.toInt()
            is Int -> value
            is Double -> value.toInt()
            is Float -> value.toInt()
            is Number -> value.toInt()
            is String -> value.toIntOrNull() ?: default
            else -> default
        }
    }

    fun numeroLong(snapshot: DataSnapshot, campo: String, default: Long = 0L): Long {
        return when (val value = snapshot.child(campo).value) {
            is Long -> value
            is Int -> value.toLong()
            is Double -> value.toLong()
            is Float -> value.toLong()
            is Number -> value.toLong()
            is String -> value.toLongOrNull() ?: default
            else -> default
        }
    }

    fun texto(snapshot: DataSnapshot, campo: String, default: String = ""): String {
        return snapshot.child(campo).getValue(String::class.java) ?: default
    }

    fun productoDesdeSnapshot(snapshot: DataSnapshot): Producto? {
        val id = texto(snapshot, "id", snapshot.key ?: "")
        if (id.isBlank()) return null

        val activo = snapshot.child("activo").getValue(Boolean::class.java) ?: true
        val stock = numeroInt(snapshot, "stock")

        val presentaciones = snapshot.child("presentaciones").children.mapNotNull { pres ->
            val nombrePres = texto(pres, "nombre")
            if (nombrePres.isBlank()) return@mapNotNull null

            Presentacion(
                nombre = nombrePres,
                precio = numeroDouble(pres, "precio")
            )
        }

        return Producto(
            id = id,
            nombre = texto(snapshot, "nombre"),
            agricultor = texto(snapshot, "agricultorNombre"),
            agricultorId = texto(snapshot, "agricultorId"),
            agricultorNombre = texto(snapshot, "agricultorNombre"),
            descripcion = texto(snapshot, "descripcion"),
            precio = texto(snapshot, "precio", "S/ 0.00"),
            precioNumero = numeroDouble(snapshot, "precioNumero"),
            unidad = texto(snapshot, "unidad"),
            emoji = texto(snapshot, "emoji", "🌱"),
            categoria = texto(snapshot, "categoria"),
            ubicacion = texto(snapshot, "ubicacion"),
            rating = numeroDouble(snapshot, "rating", 4.5),
            stock = stock,
            stockInicial = numeroInt(snapshot, "stockInicial", stock),
            stockMinimo = numeroInt(snapshot, "stockMinimo"),
            activo = activo,
            imagenUrl = texto(snapshot, "imagenUrl"),
            presentaciones = presentaciones,
            fechaPublicacion = numeroLong(snapshot, "fechaPublicacion"),
            ultimaActualizacion = numeroLong(snapshot, "ultimaActualizacion")
        )
    }

    fun guardarCarritoFirebase() {
        if (uid.isBlank()) return

        if (carrito.isEmpty()) {
            db.child("carritos").child(uid).removeValue()
            return
        }

        val data = carrito.associate { item ->
            val key = "${item.producto.id}_${item.presentacion.nombre.replace(" ", "_")}"

            key to mapOf(
                "productoId" to item.producto.id,
                "nombre" to item.producto.nombre,
                "emoji" to item.producto.emoji,
                "presentacionNombre" to item.presentacion.nombre,
                "presentacionPrecio" to item.presentacion.precio,
                "cantidad" to item.cantidad,
                "subtotal" to item.presentacion.precio * item.cantidad,
                "agricultorId" to item.producto.agricultorId,
                "agricultorNombre" to item.producto.agricultorNombre.ifBlank { item.producto.agricultor },
                "stockAlAgregar" to item.producto.stock
            )
        }

        db.child("carritos").child(uid).setValue(data)
    }

    fun limpiarSesionLocal() {
        carrito.clear()
        historialPedidos.clear()
        pedidoActual = null
    }

    fun cerrarSesion(destinoPop: String) {
        guardarCarritoFirebase()
        limpiarSesionLocal()
        auth.signOut()

        navController.navigate(Routes.WELCOME) {
            popUpTo(destinoPop) { inclusive = true }
            launchSingleTop = true
        }
    }

    // ── Resolver destino inicial según Auth + rol ────────────────────────────

    LaunchedEffect(uid) {
        cargandoRol = true

        if (uid.isBlank()) {
            startDestination = Routes.WELCOME
            cargandoRol = false
            return@LaunchedEffect
        }

        val email = auth.currentUser?.email.orEmpty()

        resolverRolUsuario(
            uid = uid,
            email = email,
            db = db,
            onRolResuelto = { role ->
                startDestination = destinoPorRol(role)
                cargandoRol = false
            },
            onError = {
                auth.signOut()
                startDestination = Routes.WELCOME
                cargandoRol = false
            }
        )
    }

    // ── Cargar carrito e historial del cliente ───────────────────────────────

    DisposableEffect(uid) {
        if (uid.isBlank()) {
            onDispose { }
        } else {
            val carritoRef = db.child("carritos").child(uid)
            val pedidosRef = db.child("pedidos").child(uid)

            val carritoListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    carrito.clear()

                    snapshot.children.forEach { itemSnap ->
                        val productoId = texto(itemSnap, "productoId")
                        val presNombre = texto(itemSnap, "presentacionNombre")
                        val presPrecio = numeroDouble(itemSnap, "presentacionPrecio")
                        val cantidad = numeroInt(itemSnap, "cantidad")

                        if (productoId.isBlank() || cantidad <= 0) return@forEach

                        db.child("productos").child(productoId)
                            .addListenerForSingleValueEvent(object : ValueEventListener {
                                override fun onDataChange(productoSnap: DataSnapshot) {
                                    val producto = productoDesdeSnapshot(productoSnap) ?: return

                                    if (!producto.activo || producto.stock <= 0) return

                                    carrito.add(
                                        ItemCarrito(
                                            producto = producto,
                                            presentacion = Presentacion(
                                                nombre = presNombre.ifBlank {
                                                    producto.unidad
                                                        .removePrefix("/")
                                                        .trim()
                                                        .ifBlank { "Unidad" }
                                                },
                                                precio = presPrecio.takeIf { it > 0.0 }
                                                    ?: producto.precioNumero
                                            ),
                                            cantidad = cantidad.coerceAtMost(producto.stock)
                                        )
                                    )
                                }

                                override fun onCancelled(error: DatabaseError) {}
                            })
                    }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            val pedidosListener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    historialPedidos.clear()

                    snapshot.children
                        .sortedByDescending { numeroLong(it, "fecha") }
                        .forEach { pedidoSnap ->
                            val itemsPedido = pedidoSnap.child("items").children.mapNotNull { itemSnap ->
                                val productoId = texto(itemSnap, "productoId")
                                if (productoId.isBlank()) return@mapNotNull null

                                val producto = Producto(
                                    id = productoId,
                                    nombre = texto(itemSnap, "nombre"),
                                    emoji = texto(itemSnap, "emoji", "🌱"),
                                    agricultorId = texto(itemSnap, "agricultorId"),
                                    agricultorNombre = texto(itemSnap, "agricultorNombre"),
                                    agricultor = texto(itemSnap, "agricultorNombre"),
                                    unidad = texto(itemSnap, "unidad"),
                                    precioNumero = numeroDouble(itemSnap, "precioUnitario")
                                )

                                ItemCarrito(
                                    producto = producto,
                                    presentacion = Presentacion(
                                        nombre = texto(itemSnap, "presentacionNombre"),
                                        precio = numeroDouble(itemSnap, "precioUnitario")
                                    ),
                                    cantidad = numeroInt(itemSnap, "cantidad")
                                )
                            }

                            val pedido = Pedido(
                                numeroPedido = texto(pedidoSnap, "numeroPedido"),
                                items = itemsPedido,
                                tipoPago = texto(pedidoSnap, "tipoPago", "efectivo"),
                                estadoIndex = numeroInt(pedidoSnap, "estadoIndex"),
                                llegadaEstimada = texto(pedidoSnap, "llegadaEstimada", "2–3 días hábiles"),
                                envioDesde = texto(pedidoSnap, "envioDesde", "Arequipa"),
                                costoEnvio = numeroDouble(pedidoSnap, "costoEnvio"),
                                subtotal = numeroDouble(pedidoSnap, "subtotal"),
                                total = numeroDouble(pedidoSnap, "total"),
                                direccionEntrega = texto(pedidoSnap, "direccionEntrega"),
                                itemsResumen = texto(pedidoSnap, "itemsResumen"),
                                fecha = numeroLong(pedidoSnap, "fecha"),
                                estadoTexto = texto(pedidoSnap, "estadoTexto")
                            )

                            historialPedidos.add(pedido)
                        }

                    pedidoActual = historialPedidos.firstOrNull { it.estadoIndex < 2 }
                }

                override fun onCancelled(error: DatabaseError) {}
            }

            carritoRef.addValueEventListener(carritoListener)
            pedidosRef.addValueEventListener(pedidosListener)

            onDispose {
                carritoRef.removeEventListener(carritoListener)
                pedidosRef.removeEventListener(pedidosListener)
            }
        }
    }

    // ── Crear pedido con validación de stock ──────────────────────────────────

    fun crearPedido(
        tipoPago: String,
        onSuccess: (Pedido) -> Unit,
        onError: (String) -> Unit
    ) {
        if (uid.isBlank()) {
            onError("No hay usuario activo.")
            return
        }

        if (carrito.isEmpty()) {
            onError("El carrito está vacío.")
            return
        }

        db.child("clientes").child(uid).get()
            .addOnSuccessListener { clienteSnap ->
                val clienteNombre = texto(clienteSnap, "nombreCompleto")
                    .ifBlank {
                        "${texto(clienteSnap, "nombre")} ${texto(clienteSnap, "apellidos")}".trim()
                    }
                    .ifBlank { "Cliente" }

                val clienteEmail = texto(clienteSnap, "email", auth.currentUser?.email ?: "")
                val direccionEntrega = texto(clienteSnap, "direccion", "Dirección no registrada")

                db.child("productos").get()
                    .addOnSuccessListener { productosSnap ->
                        for (item in carrito) {
                            val productoSnap = productosSnap.child(item.producto.id)
                            val stockActual = numeroInt(productoSnap, "stock")
                            val activo = productoSnap.child("activo").getValue(Boolean::class.java) ?: true

                            if (!productoSnap.exists() || !activo) {
                                onError("El producto ${item.producto.nombre} ya no está disponible.")
                                return@addOnSuccessListener
                            }

                            if (stockActual < item.cantidad) {
                                onError("Stock insuficiente para ${item.producto.nombre}. Disponible: $stockActual")
                                return@addOnSuccessListener
                            }
                        }

                        val costoEnvio = 15.0
                        val subtotal = carrito.sumOf { it.presentacion.precio * it.cantidad }
                        val total = subtotal + costoEnvio

                        val pedidoId = db.child("pedidos").child(uid).push().key
                            ?: "pedido_${System.currentTimeMillis()}"

                        val numero = System.currentTimeMillis().toString().takeLast(8)
                        val fechaActual = System.currentTimeMillis()
                        val numeroPedido = "CAMP-$numero"

                        val envioDesde = carrito.firstOrNull()
                            ?.producto
                            ?.ubicacion
                            ?.ifBlank { "Arequipa" }
                            ?: "Arequipa"

                        val itemsMap = carrito.mapIndexed { index, item ->
                            val itemId = "item_${index + 1}"

                            itemId to mapOf(
                                "productoId" to item.producto.id,
                                "nombre" to item.producto.nombre,
                                "emoji" to item.producto.emoji,
                                "cantidad" to item.cantidad,
                                "presentacionNombre" to item.presentacion.nombre,
                                "precioUnitario" to item.presentacion.precio,
                                "subtotal" to item.presentacion.precio * item.cantidad,
                                "agricultorId" to item.producto.agricultorId,
                                "agricultorNombre" to item.producto.agricultorNombre.ifBlank { item.producto.agricultor },
                                "unidad" to item.producto.unidad
                            )
                        }.toMap()

                        val itemsResumen = carrito.joinToString(", ") {
                            "${it.producto.nombre} x${it.cantidad}"
                        }

                        val pedidoData = mapOf(
                            "id" to pedidoId,
                            "numeroPedido" to numeroPedido,
                            "clienteUid" to uid,
                            "clienteNombre" to clienteNombre,
                            "clienteEmail" to clienteEmail,
                            "direccionEntrega" to direccionEntrega,
                            "tipoPago" to tipoPago,
                            "estadoIndex" to 0,
                            "estadoTexto" to "En cosecha",
                            "llegadaEstimada" to "2–3 días hábiles",
                            "envioDesde" to envioDesde,
                            "subtotal" to subtotal,
                            "costoEnvio" to costoEnvio,
                            "total" to total,
                            "fecha" to fechaActual,
                            "itemsResumen" to itemsResumen,
                            "items" to itemsMap
                        )

                        val updates = mutableMapOf<String, Any>(
                            "/pedidos/$uid/$pedidoId" to pedidoData,
                            "/pagos/$pedidoId" to mapOf(
                                "id" to pedidoId,
                                "pedidoId" to pedidoId,
                                "clienteUid" to uid,
                                "tipoPago" to tipoPago,
                                "estadoPago" to if (tipoPago == "efectivo") "pendiente" else "pagado",
                                "monto" to total,
                                "fecha" to fechaActual
                            )
                        )

                        val productosPorAgricultor = carrito.groupBy { it.producto.agricultorId }

                        productosPorAgricultor.forEach { (agricultorId, itemsDelAgricultor) ->
                            if (agricultorId.isBlank()) return@forEach

                            val totalAgricultor = itemsDelAgricultor.sumOf {
                                it.presentacion.precio * it.cantidad
                            }

                            val itemsAgricultorMap = itemsDelAgricultor.mapIndexed { index, item ->
                                val itemId = "item_${index + 1}"

                                itemId to mapOf(
                                    "productoId" to item.producto.id,
                                    "nombre" to item.producto.nombre,
                                    "emoji" to item.producto.emoji,
                                    "cantidad" to item.cantidad,
                                    "presentacionNombre" to item.presentacion.nombre,
                                    "precioUnitario" to item.presentacion.precio,
                                    "subtotal" to item.presentacion.precio * item.cantidad,
                                    "unidad" to item.producto.unidad
                                )
                            }.toMap()

                            val resumenAgricultor = itemsDelAgricultor.joinToString(", ") {
                                "${it.producto.nombre} x${it.cantidad}"
                            }

                            updates["/pedidosAgricultores/$agricultorId/$pedidoId"] = mapOf(
                                "id" to pedidoId,
                                "pedidoClienteId" to pedidoId,
                                "numeroPedido" to numeroPedido,
                                "clienteUid" to uid,
                                "clienteNombre" to clienteNombre,
                                "clienteEmail" to clienteEmail,
                                "direccionEntrega" to direccionEntrega,
                                "items" to resumenAgricultor,
                                "itemsDetalle" to itemsAgricultorMap,
                                "total" to totalAgricultor,
                                "tipoPago" to tipoPago,
                                "estadoIndex" to 0,
                                "estadoTexto" to "En cosecha",
                                "fecha" to fechaActual
                            )

                            val notifAgricultorId = db
                                .child("notificaciones")
                                .child(agricultorId)
                                .push()
                                .key ?: "notif_$fechaActual"

                            updates["/notificaciones/$agricultorId/$notifAgricultorId"] = mapOf(
                                "id" to notifAgricultorId,
                                "tipo" to "pedido",
                                "titulo" to "Nuevo pedido recibido",
                                "mensaje" to "Tienes un nuevo pedido: $resumenAgricultor.",
                                "leida" to false,
                                "timestamp" to fechaActual
                            )
                        }

                        val notifClienteId = db
                            .child("notificaciones")
                            .child(uid)
                            .push()
                            .key ?: "notif_$fechaActual"

                        updates["/notificaciones/$uid/$notifClienteId"] = mapOf(
                            "id" to notifClienteId,
                            "tipo" to "pedido",
                            "titulo" to "Pedido registrado",
                            "mensaje" to "Tu pedido $numeroPedido fue registrado correctamente.",
                            "leida" to false,
                            "timestamp" to fechaActual
                        )

                        db.updateChildren(updates)
                            .addOnSuccessListener {
                                carrito.forEach { item ->
                                    val productoRef = db.child("productos").child(item.producto.id)

                                    productoRef.child("stock")
                                        .runTransaction(object : Transaction.Handler {
                                            override fun doTransaction(currentData: MutableData): Transaction.Result {
                                                val stockActual = when (val value = currentData.value) {
                                                    is Long -> value.toInt()
                                                    is Int -> value
                                                    is Double -> value.toInt()
                                                    is Number -> value.toInt()
                                                    else -> 0
                                                }

                                                if (stockActual < item.cantidad) {
                                                    return Transaction.abort()
                                                }

                                                currentData.value = stockActual - item.cantidad
                                                return Transaction.success(currentData)
                                            }

                                            override fun onComplete(
                                                error: DatabaseError?,
                                                committed: Boolean,
                                                currentData: DataSnapshot?
                                            ) {
                                                if (committed && currentData != null) {
                                                    val stockNuevo = when (val value = currentData.value) {
                                                        is Long -> value.toInt()
                                                        is Int -> value
                                                        is Double -> value.toInt()
                                                        is Number -> value.toInt()
                                                        else -> 0
                                                    }

                                                    val movId = db.child("inventarioMovimientos")
                                                        .child(item.producto.id)
                                                        .push()
                                                        .key ?: "mov_${System.currentTimeMillis()}"

                                                    val stockAnterior = item.producto.stock

                                                    val movimiento = mapOf(
                                                        "id" to movId,
                                                        "productoId" to item.producto.id,
                                                        "tipo" to "salida",
                                                        "cantidad" to item.cantidad,
                                                        "stockAnterior" to stockAnterior,
                                                        "stockNuevo" to stockNuevo,
                                                        "motivo" to "Venta por pedido $numeroPedido",
                                                        "pedidoId" to pedidoId,
                                                        "fecha" to System.currentTimeMillis()
                                                    )

                                                    db.child("inventarioMovimientos")
                                                        .child(item.producto.id)
                                                        .child(movId)
                                                        .setValue(movimiento)

                                                    db.child("productos")
                                                        .child(item.producto.id)
                                                        .child("ultimaActualizacion")
                                                        .setValue(System.currentTimeMillis())
                                                }
                                            }
                                        })
                                }

                                val pedido = Pedido(
                                    numeroPedido = numeroPedido,
                                    items = carrito.toList(),
                                    tipoPago = tipoPago,
                                    estadoIndex = 0,
                                    llegadaEstimada = "2–3 días hábiles",
                                    envioDesde = envioDesde,
                                    costoEnvio = costoEnvio,
                                    subtotal = subtotal,
                                    total = total,
                                    direccionEntrega = direccionEntrega,
                                    itemsResumen = itemsResumen,
                                    fecha = fechaActual,
                                    estadoTexto = "En cosecha"
                                )

                                pedidoActual = pedido
                                historialPedidos.add(0, pedido)

                                carrito.clear()
                                db.child("carritos").child(uid).removeValue()

                                onSuccess(pedido)
                            }
                            .addOnFailureListener {
                                onError("No se pudo registrar el pedido.")
                            }
                    }
                    .addOnFailureListener {
                        onError("No se pudo validar el stock.")
                    }
            }
            .addOnFailureListener {
                onError("No se pudo cargar la información del cliente.")
            }
    }

    // ── Pantalla de carga inicial ────────────────────────────────────────────

    if (cargandoRol) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(GreenDark),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = Color.White)
        }

        return
    }

    // ── Navegación ───────────────────────────────────────────────────────────

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Routes.WELCOME) {
            WelcomeScreen(
                onLoginClick = { navController.navigate(Routes.LOGIN) },
                onRegisterClick = { navController.navigate(Routes.REGISTER) }
            )
        }

        composable(Routes.LOGIN) {
            LoginScreen(
                onBack = {
                    navController.popBackStack()
                },
                onLoginSuccess = { loginUid ->
                    val email = auth.currentUser?.email.orEmpty()

                    resolverRolUsuario(
                        uid = loginUid,
                        email = email,
                        db = db,
                        onRolResuelto = { role ->
                            val destino = destinoPorRol(role)

                            navController.navigate(destino) {
                                popUpTo(Routes.WELCOME) {
                                    inclusive = true
                                }
                                launchSingleTop = true
                            }
                        },
                        onError = { error ->
                            mensajeGlobal = error
                            auth.signOut()

                            navController.navigate(Routes.LOGIN) {
                                popUpTo(Routes.WELCOME) {
                                    inclusive = false
                                }
                                launchSingleTop = true
                            }

                            println("Error resolviendo rol: $error")
                        }
                    )
                },
                onRegisterClick = {
                    navController.navigate(Routes.REGISTER)
                }
            )
        }

        composable(Routes.REGISTER) {
            RegisterScreen(
                onBack = { navController.popBackStack() },
                onRegisterSuccess = {
                    navController.navigate(Routes.WELCOME) {
                        popUpTo(Routes.WELCOME) { inclusive = true }
                    }
                },
                onLoginClick = { navController.navigate(Routes.LOGIN) }
            )
        }

        // ── Cliente ──────────────────────────────────────────────────────────

        composable(Routes.HOME_CLIENT) {
            ClienteHomeScreen(
                navController = navController,
                carrito = carrito,
                historialPedidos = historialPedidos,
                pedidoActivo = pedidoActual,
                onProductoClick = { id ->
                    navController.navigate(Routes.productoDetalle(id))
                },
                onRealizarPedido = { tipoPago ->
                    crearPedido(
                        tipoPago = tipoPago,
                        onSuccess = {
                            navController.navigate(Routes.SEGUIMIENTO)
                        },
                        onError = { error ->
                            mensajeGlobal = error
                        }
                    )
                },
                onVerPedido = { pedido ->
                    pedidoActual = pedido
                    navController.navigate(Routes.SEGUIMIENTO)
                },
                onRepetirPedido = { pedido ->
                    pedido.items.forEach { item ->
                        val existenteIndex = carrito.indexOfFirst {
                            it.producto.id == item.producto.id &&
                                    it.presentacion.nombre == item.presentacion.nombre
                        }

                        if (existenteIndex >= 0) {
                            val existente = carrito[existenteIndex]
                            carrito[existenteIndex] = existente.copy(
                                cantidad = existente.cantidad + item.cantidad
                            )
                        } else {
                            carrito.add(item.copy())
                        }
                    }

                    guardarCarritoFirebase()
                },
                onVerSeguimiento = {
                    navController.navigate(Routes.SEGUIMIENTO)
                },
                onLogout = {
                    cerrarSesion(Routes.HOME_CLIENT)
                }
            )
        }

        composable(Routes.SEGUIMIENTO) {
            pedidoActual?.let { pedido ->
                SeguimientoScreen(
                    pedido = pedido,
                    onBack = { navController.popBackStack() }
                )
            }
        }

        composable(Routes.INFO_PERSONAL) {
            InformacionPersonalScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.DIRECCIONES) {
            DireccionesScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.FAVORITOS) {
            FavoritosScreen(
                onBack = { navController.popBackStack() },
                onProductoClick = { id ->
                    navController.navigate(Routes.productoDetalle(id))
                }
            )
        }

        composable(Routes.MIS_PEDIDOS) {
            MisPedidosScreen(
                onBack = { navController.popBackStack() },
                onRepetirPedido = { _ ->
                    mensajeGlobal = "Para volver a pedir, abre el producto desde el catálogo."
                    navController.popBackStack()
                }
            )
        }

        composable(Routes.NOTIFICACIONES) {
            NotificacionesScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ALERTAS) {
            AlertasScreen(uid = uid)
        }

        composable(Routes.AYUDA) {
            AyudaScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.INFORMACION_LEGAL) {
            InformacionLegalScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.LIBRO_RECLAMACIONES) {
            LibroReclamacionesScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Routes.PRODUCTO_DETALLE,
            arguments = listOf(navArgument("productoId") { type = NavType.StringType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getString("productoId").orEmpty()

            ProductoDetalleScreen(
                productoId = id,
                onBack = { navController.popBackStack() },
                onAgregarAlCarrito = { producto, presentacion, cantidad ->
                    val existenteIndex = carrito.indexOfFirst {
                        it.producto.id == producto.id &&
                                it.presentacion.nombre == presentacion.nombre
                    }

                    if (existenteIndex >= 0) {
                        val existente = carrito[existenteIndex]
                        val nuevaCantidad = (existente.cantidad + cantidad)
                            .coerceAtMost(producto.stock)

                        carrito[existenteIndex] = existente.copy(cantidad = nuevaCantidad)
                    } else {
                        carrito.add(
                            ItemCarrito(
                                producto = producto,
                                presentacion = presentacion,
                                cantidad = cantidad.coerceAtMost(producto.stock)
                            )
                        )
                    }

                    guardarCarritoFirebase()
                },
                onChatClick = {
                    navController.navigate(Routes.AYUDA)
                }
            )
        }

        // ── Agricultor ───────────────────────────────────────────────────────

        composable(Routes.HOME_FARMER) {
            AgricultorHomeScreen(
                onLogout = {
                    cerrarSesion(Routes.HOME_FARMER)
                },
                onMisProductos = {
                    navController.navigate(Routes.AGRICULTOR_PRODUCTOS)
                },
                onMisPedidos = {
                    navController.navigate(Routes.AGRICULTOR_PEDIDOS)
                },
                onPublicarProducto = {
                    navController.navigate(Routes.PUBLICAR_PRODUCTO)
                },
                onMisVentas = {
                    navController.navigate(Routes.AGRICULTOR_VENTAS)
                },
                onAsistenteIA = {
                    navController.navigate(Routes.AGRICULTOR_ASISTENTE_IA)
                },
                onNotificaciones = {
                    navController.navigate(Routes.AGRICULTOR_NOTIFICACIONES)
                },
                onSoporteAdmin = {
                    navController.navigate(Routes.AGRICULTOR_SOPORTE_ADMIN)
                },
                onInfoPersonal = {
                    navController.navigate(Routes.INFO_PERSONAL_AG)
                },
                onConfiguracion = {
                    navController.navigate(Routes.CONFIGURACION_AG)
                },
                onAcercaDe = {
                    navController.navigate(Routes.ACERCA_DE)
                }
            )
        }

        composable(Routes.PUBLICAR_PRODUCTO) {
            PublicarProductoScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AGRICULTOR_PEDIDOS) {
            AgricultorPedidosScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AGRICULTOR_PRODUCTOS) {
            MisProductosScreen(
                onBack = { navController.popBackStack() },
                onAgregarProducto = {
                    navController.navigate(Routes.PUBLICAR_PRODUCTO)
                }
            )
        }

        composable(Routes.AGRICULTOR_VENTAS) {
            MisVentasScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AGRICULTOR_ASISTENTE_IA) {
            AsistenteIAAgricultorScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AGRICULTOR_NOTIFICACIONES) {
            AgricultorNotificacionesScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.AGRICULTOR_SOPORTE_ADMIN) {
            AgricultorSoporteAdminScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.INFO_PERSONAL_AG) {
            InfoPersonalScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.CONFIGURACION_AG) {
            ConfiguracionAgricultorScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ACERCA_DE) {
            AcercaDeScreen(
                onBack = { navController.popBackStack() }
            )
        }

        // ── Administrador ────────────────────────────────────────────────────

        composable(Routes.HOME_ADMIN) {
            AdminHomeScreen(
                onUsuarios = {
                    navController.navigate(Routes.ADMIN_USUARIOS)
                },
                onPedidos = {
                    navController.navigate(Routes.ADMIN_PEDIDOS)
                },
                onProductos = {
                    navController.navigate(Routes.ADMIN_PRODUCTOS)
                },
                onEstadisticas = {
                    navController.navigate(Routes.ADMIN_ESTADISTICAS)
                },
                onSoporte = {
                    navController.navigate(Routes.ADMIN_SOPORTE)
                },
                onLogout = {
                    cerrarSesion(Routes.HOME_ADMIN)
                }
            )
        }

        composable(Routes.ADMIN_USUARIOS) {
            AdminUsuariosScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN_PEDIDOS) {
            AdminPedidosScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN_PRODUCTOS) {
            AdminProductosScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN_ESTADISTICAS) {
            AdminEstadisticasScreen(
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN_SOPORTE) {
            AdminSoporteScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}