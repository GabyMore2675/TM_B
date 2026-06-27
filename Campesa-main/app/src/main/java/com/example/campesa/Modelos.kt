package com.example.campesa

// ── Modelos principales ──────────────────────────────────────────────────────

data class Producto(
    val id: String = "",
    val nombre: String = "",
    val agricultor: String = "",
    val agricultorId: String = "",
    val agricultorNombre: String = "",
    val descripcion: String = "",
    val precio: String = "",
    val precioNumero: Double = 0.0,
    val unidad: String = "",
    val emoji: String = "",
    val categoria: String = "",
    val ubicacion: String = "",
    val rating: Double = 4.5,
    val stock: Int = 0,
    val stockInicial: Int = 0,
    val stockMinimo: Int = 0,
    val activo: Boolean = true,
    val imagenUrl: String = "",
    val presentaciones: List<Presentacion> = emptyList(),
    val fechaPublicacion: Long = 0L,
    val ultimaActualizacion: Long = 0L
)

data class Presentacion(
    val nombre: String = "",
    val precio: Double = 0.0
)

data class ItemCarrito(
    val producto: Producto = Producto(),
    val presentacion: Presentacion = Presentacion(),
    var cantidad: Int = 1
)

data class Pedido(
    val numeroPedido: String = "",
    val items: List<ItemCarrito> = emptyList(),
    val tipoPago: String = "",
    val estadoIndex: Int = 0,
    val estadoTexto: String = "",
    val llegadaEstimada: String = "",
    val envioDesde: String = "",
    val direccionEntrega: String = "",
    val costoEnvio: Double = 0.0,
    val subtotal: Double = 0.0,
    val total: Double = 0.0,
    val itemsResumen: String = "",
    val fecha: Long = 0L
)

data class UsuarioCampesa(
    val uid: String = "",
    val nombre: String = "",
    val apellidos: String = "",
    val nombreCompleto: String = "",
    val email: String = "",
    val role: String = "",
    val estado: String = "activo",
    val fechaRegistro: Long = 0L
)

data class Cliente(
    val uid: String = "",
    val nombre: String = "",
    val apellidos: String = "",
    val nombreCompleto: String = "",
    val email: String = "",
    val telefono: String = "",
    val tipoDoc: String = "",
    val numeroDoc: String = "",
    val direccion: String = "",
    val role: String = "cliente",
    val estado: String = "activo",
    val fechaRegistro: Long = 0L
)

data class Agricultor(
    val uid: String = "",
    val nombre: String = "",
    val apellidos: String = "",
    val nombreCompleto: String = "",
    val apodo: String = "",
    val email: String = "",
    val telefono: String = "",
    val tipoDoc: String = "",
    val numeroDoc: String = "",
    val direccion: String = "",
    val role: String = "agricultor",
    val estado: String = "activo",
    val rating: Double = 4.5,
    val totalVentas: Double = 0.0,
    val totalPedidos: Int = 0,
    val fechaRegistro: Long = 0L
)

data class DireccionCliente(
    val id: String = "",
    val alias: String = "",
    val calle: String = "",
    val ciudad: String = "",
    val referencia: String = "",
    val esPrincipal: Boolean = false,
    val esDeRegistro: Boolean = false
)

data class MovimientoInventario(
    val id: String = "",
    val productoId: String = "",
    val tipo: String = "",
    val cantidad: Int = 0,
    val stockAnterior: Int = 0,
    val stockNuevo: Int = 0,
    val motivo: String = "",
    val pedidoId: String = "",
    val fecha: Long = 0L
)

data class Pago(
    val id: String = "",
    val pedidoId: String = "",
    val clienteUid: String = "",
    val tipoPago: String = "",
    val estadoPago: String = "",
    val monto: Double = 0.0,
    val fecha: Long = 0L
)

val estadosPedido = listOf("En cosecha", "En camino", "Entregado")

// ── Helpers para productos reales de Firebase ─────────────────────────────────

fun descripcionDe(producto: Producto): String {
    return producto.descripcion.ifBlank {
        "Producto fresco directo del agricultor, cultivado con dedicación y calidad."
    }
}

fun presentacionesDe(producto: Producto): List<Presentacion> {
    if (producto.presentaciones.isNotEmpty()) {
        return producto.presentaciones
    }

    val nombreUnidad = producto.unidad
        .replace("/", "")
        .trim()
        .ifBlank { "Unidad" }

    val precio = if (producto.precioNumero > 0.0) {
        producto.precioNumero
    } else {
        producto.precio
            .replace("S/", "")
            .trim()
            .toDoubleOrNull() ?: 0.0
    }

    return listOf(Presentacion(nombre = nombreUnidad, precio = precio))
}

fun agricultorInfoDe(producto: Producto): Triple<String, String, Double> {
    val nombreAgricultor = producto.agricultorNombre
        .ifBlank { producto.agricultor }
        .ifBlank { "Agricultor" }

    val ubicacion = producto.ubicacion.ifBlank { "Perú" }

    return Triple(nombreAgricultor, ubicacion, producto.rating)
}
