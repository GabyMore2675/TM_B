package com.example.controldeinventariodealmacn

import android.content.ContentValues
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    lateinit var edtCodigo: EditText
    lateinit var edtDescripcion: EditText
    lateinit var edtStockActual: EditText
    lateinit var edtStockMinimo: EditText

    lateinit var btnInsertar: Button
    lateinit var btnActualizar: Button
    lateinit var btnEliminar: Button

    lateinit var admin: DBAlmacen

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        edtCodigo = findViewById(R.id.edtCodigo)
        edtDescripcion = findViewById(R.id.edtDescripcion)
        edtStockActual = findViewById(R.id.edtStockActual)
        edtStockMinimo = findViewById(R.id.edtStockMinimo)

        btnInsertar = findViewById(R.id.btnInsertar)
        btnActualizar = findViewById(R.id.btnActualizar)
        btnEliminar = findViewById(R.id.btnEliminar)

        admin = DBAlmacen(this)

        btnInsertar.setOnClickListener {
            insertar()
        }

        btnActualizar.setOnClickListener {
            actualizar()
        }

        btnEliminar.setOnClickListener {
            eliminar()
        }
    }

    private fun insertar() {

        val codigo = edtCodigo.text.toString()
        val descripcion = edtDescripcion.text.toString()

        if (!codigo.matches(Regex("\\d+"))) {
            Toast.makeText(this, "Código solo numérico", Toast.LENGTH_SHORT).show()
            return
        }

        if (!descripcion.matches(Regex("[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+"))) {
            Toast.makeText(this, "Descripción solo letras", Toast.LENGTH_SHORT).show()
            return
        }

        val stockActual = edtStockActual.text.toString().toInt()
        val stockMinimo = edtStockMinimo.text.toString().toInt()

        val estado =
            if (stockActual < stockMinimo)
                "REPONER"
            else
                "DISPONIBLE"

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("codigo", codigo)
        registro.put("descripcion", descripcion)
        registro.put("stockactual", stockActual)
        registro.put("stockminimo", stockMinimo)
        registro.put("estado", estado)

        db.insert("productos", null, registro)

        Toast.makeText(this, "Producto registrado", Toast.LENGTH_SHORT).show()
    }

    private fun actualizar() {

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("descripcion", edtDescripcion.text.toString())

        val cant = db.update(
            "productos",
            registro,
            "codigo='${edtCodigo.text}'",
            null
        )

        if (cant == 1) {
            Toast.makeText(this, "Descripción actualizada", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Código no encontrado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eliminar() {

        val db = admin.writableDatabase

        val cant = db.delete(
            "productos",
            "codigo='${edtCodigo.text}'",
            null
        )

        if (cant == 1) {
            Toast.makeText(this, "Producto eliminado", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Código no encontrado", Toast.LENGTH_SHORT).show()
        }
    }
}