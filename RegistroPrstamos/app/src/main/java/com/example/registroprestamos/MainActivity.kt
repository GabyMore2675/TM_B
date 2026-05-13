package com.example.registroprestamos

import android.content.ContentValues
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    lateinit var edtId: EditText
    lateinit var edtTitulo: EditText
    lateinit var edtDias: EditText

    lateinit var btnInsertar: Button
    lateinit var btnActualizar: Button
    lateinit var btnEliminar: Button

    lateinit var admin: DBBiblioteca

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        edtId = findViewById(R.id.edtId)
        edtTitulo = findViewById(R.id.edtTitulo)
        edtDias = findViewById(R.id.edtDias)

        btnInsertar = findViewById(R.id.btnInsertar)
        btnActualizar = findViewById(R.id.btnActualizar)
        btnEliminar = findViewById(R.id.btnEliminar)

        admin = DBBiblioteca(this)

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

        val id = edtId.text.toString()
        val titulo = edtTitulo.text.toString()

        if (!id.matches(Regex("\\d+"))) {
            Toast.makeText(this, "ID solo numérico", Toast.LENGTH_SHORT).show()
            return
        }

        if (!titulo.matches(Regex("[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+"))) {
            Toast.makeText(this, "Título solo letras", Toast.LENGTH_SHORT).show()
            return
        }

        val dias = edtDias.text.toString().toInt()

        if (dias > 30) {
            Toast.makeText(this, "Máximo 30 días", Toast.LENGTH_SHORT).show()
            return
        }

        var multa = 0.0

        if (dias > 7) {
            multa = (dias - 7) * 2.0
        }

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("id_libro", id)
        registro.put("titulo", titulo)
        registro.put("diasPrestado", dias)
        registro.put("multa", multa)

        db.insert("prestamos", null, registro)

        Toast.makeText(this, "Préstamo registrado", Toast.LENGTH_SHORT).show()
    }

    private fun actualizar() {

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("titulo", edtTitulo.text.toString())

        val cant = db.update(
            "prestamos",
            registro,
            "id_libro='${edtId.text}'",
            null
        )

        if (cant == 1) {
            Toast.makeText(this, "Título actualizado", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "ID no encontrado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eliminar() {

        val db = admin.writableDatabase

        val cant = db.delete(
            "prestamos",
            "id_libro='${edtId.text}'",
            null
        )

        if (cant == 1) {
            Toast.makeText(this, "Registro eliminado", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "ID no encontrado", Toast.LENGTH_SHORT).show()
        }
    }
}