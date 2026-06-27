package com.example.campesa

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalInspectionMode
import com.google.firebase.database.DataSnapshot
import com.google.firebase.database.DatabaseError
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.database.ValueEventListener

/**
 * Devuelve solamente productos reales publicados en Firebase.
 *
 * Nodo usado:
 * productos/{idProducto}
 */
@Composable
fun rememberProductosCombinados(): List<Producto> {
    val isPreview = LocalInspectionMode.current
    var productosFirebase by remember { mutableStateOf<List<Producto>>(emptyList()) }

    DisposableEffect(Unit) {
        if (isPreview) {
            onDispose { }
        } else {
            val ref = FirebaseDatabase.getInstance().reference.child("productos")

            val listener = object : ValueEventListener {
                override fun onDataChange(snapshot: DataSnapshot) {
                    productosFirebase = snapshot.children.mapNotNull { productoNode ->
                        val id = productoNode.prodString("id", productoNode.key ?: "")
                        if (id.isBlank()) return@mapNotNull null

                        val activo = productoNode.prodBool("activo", true)
                        val stock = productoNode.prodInt("stock", 0)

                        if (!activo || stock <= 0) return@mapNotNull null

                        val precioNumero = productoNode.prodDouble("precioNumero", 0.0)
                        val precioTexto = productoNode.prodString(
                            "precio",
                            if (precioNumero > 0.0) "S/ ${"%.2f".format(precioNumero)}" else "S/ 0.00"
                        )

                        val presentaciones = productoNode.child("presentaciones").children.mapNotNull { pres ->
                            val nombrePres = pres.prodString("nombre")
                            if (nombrePres.isBlank()) return@mapNotNull null

                            Presentacion(
                                nombre = nombrePres,
                                precio = pres.prodDouble("precio", 0.0)
                            )
                        }

                        Producto(
                            id = id,
                            nombre = productoNode.prodString("nombre"),
                            agricultor = productoNode.prodString("agricultorNombre"),
                            agricultorId = productoNode.prodString("agricultorId"),
                            agricultorNombre = productoNode.prodString("agricultorNombre"),
                            descripcion = productoNode.prodString("descripcion"),
                            precio = precioTexto,
                            precioNumero = if (precioNumero > 0.0) {
                                precioNumero
                            } else {
                                precioTexto.replace("S/", "").trim().toDoubleOrNull() ?: 0.0
                            },
                            unidad = productoNode.prodString("unidad"),
                            emoji = productoNode.prodString("emoji", "🌱"),
                            categoria = productoNode.prodString("categoria", "Otros"),
                            ubicacion = productoNode.prodString("ubicacion", "Perú"),
                            rating = productoNode.prodDouble("rating", 4.5),
                            stock = stock,
                            stockInicial = productoNode.prodInt("stockInicial", stock),
                            stockMinimo = productoNode.prodInt("stockMinimo", 0),
                            activo = activo,
                            imagenUrl = productoNode.prodString("imagenUrl"),
                            presentaciones = presentaciones,
                            fechaPublicacion = productoNode.prodLong("fechaPublicacion", 0L),
                            ultimaActualizacion = productoNode.prodLong("ultimaActualizacion", 0L)
                        )
                    }.sortedWith(compareBy<Producto> { it.categoria }.thenBy { it.nombre })
                }

                override fun onCancelled(error: DatabaseError) {
                    productosFirebase = emptyList()
                }
            }

            ref.addValueEventListener(listener)
            onDispose { ref.removeEventListener(listener) }
        }
    }

    return productosFirebase
}

private fun DataSnapshot.prodString(path: String, default: String = ""): String {
    return child(path).value as? String ?: default
}

private fun DataSnapshot.prodBool(path: String, default: Boolean = true): Boolean {
    return child(path).value as? Boolean ?: default
}

private fun DataSnapshot.prodInt(path: String, default: Int = 0): Int {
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

private fun DataSnapshot.prodDouble(path: String, default: Double = 0.0): Double {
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

private fun DataSnapshot.prodLong(path: String, default: Long = 0L): Long {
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
