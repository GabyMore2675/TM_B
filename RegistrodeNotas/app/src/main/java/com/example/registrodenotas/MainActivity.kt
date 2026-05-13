package com.example.registrodenotas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
class MainActivity : AppCompatActivity() {

    lateinit var edtDni: EditText
    lateinit var edtNombre: EditText
    lateinit var edtN1: EditText
    lateinit var edtN2: EditText
    lateinit var edtN3: EditText
    lateinit var edtAsistencia: EditText

    lateinit var btnInsertar: Button
    lateinit var btnActualizar: Button
    lateinit var btnEliminar: Button

    lateinit var admin: DBNotas

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        edtDni = findViewById(R.id.edtDni)
        edtNombre = findViewById(R.id.edtNombre)
        edtN1 = findViewById(R.id.edtN1)
        edtN2 = findViewById(R.id.edtN2)
        edtN3 = findViewById(R.id.edtN3)
        edtAsistencia = findViewById(R.id.edtAsistencia)

        btnInsertar = findViewById(R.id.btnInsertar)
        btnActualizar = findViewById(R.id.btnActualizar)
        btnEliminar = findViewById(R.id.btnEliminar)

        admin = DBNotas(this)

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

        val dni = edtDni.text.toString()
        val nombre = edtNombre.text.toString()

        if (!dni.matches(Regex("\\d+"))) {
            Toast.makeText(this, "DNI solo numérico", Toast.LENGTH_SHORT).show()
            return
        }

        if (!nombre.matches(Regex("[a-zA-ZáéíóúÁÉÍÓÚñÑ ]+"))) {
            Toast.makeText(this, "Nombre solo letras", Toast.LENGTH_SHORT).show()
            return
        }

        val n1 = edtN1.text.toString().toDouble()
        val n2 = edtN2.text.toString().toDouble()
        val n3 = edtN3.text.toString().toDouble()

        val asistencia = edtAsistencia.text.toString().toInt()

        if (asistencia !in 1..3) {
            Toast.makeText(this, "Asistencia solo de 1 a 3", Toast.LENGTH_SHORT).show()
            return
        }

        var promedio = (n1 + n2 + n3) / 3

        when(asistencia) {
            3 -> promedio += 1
            1 -> promedio -= 1
        }

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("dni", dni)
        registro.put("nombre", nombre)
        registro.put("nota1", n1)
        registro.put("nota2", n2)
        registro.put("nota3", n3)
        registro.put("asistencia", asistencia)
        registro.put("promedio", promedio)

        db.insert("notas", null, registro)

        // db.close()

        Toast.makeText(this, "Registro guardado", Toast.LENGTH_SHORT).show()
    }

    private fun actualizar() {

        val db = admin.writableDatabase

        val registro = ContentValues()

        registro.put("nombre", edtNombre.text.toString())

        val cant = db.update(
            "notas",
            registro,
            "dni='${edtDni.text}'",
            null
        )

        // db.close()

        if (cant == 1) {
            Toast.makeText(this, "Nombre actualizado", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "DNI no encontrado", Toast.LENGTH_SHORT).show()
        }
    }

    private fun eliminar() {

        val db = admin.writableDatabase

        val cant = db.delete(
            "notas",
            "dni='${edtDni.text}'",
            null
        )

        // db.close()

        if (cant == 1) {
            Toast.makeText(this, "Registro eliminado", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "DNI no encontrado", Toast.LENGTH_SHORT).show()
        }
    }
}
