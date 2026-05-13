package com.ucsm.registrodeasistencia

import android.content.ContentValues
import androidx.appcompat.app.AppCompatActivity
import android.os.Bundle
import android.widget.*

class MainActivity : AppCompatActivity() {

    lateinit var dbHelper: DBHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        dbHelper = DBHelper(this)

        val dni = findViewById<EditText>(R.id.edtDni)
        val nombre = findViewById<EditText>(R.id.edtNombre)
        val a1 = findViewById<EditText>(R.id.edtA1)
        val a2 = findViewById<EditText>(R.id.edtA2)
        val a3 = findViewById<EditText>(R.id.edtA3)

        val insertar = findViewById<Button>(R.id.btnInsertar)
        val actualizar = findViewById<Button>(R.id.btnActualizar)
        val eliminar = findViewById<Button>(R.id.btnEliminar)

        insertar.setOnClickListener {

            val vdni = dni.text.toString()
            val vnombre = nombre.text.toString()

            val va1 = a1.text.toString().toInt()
            val va2 = a2.text.toString().toInt()
            val va3 = a3.text.toString().toInt()

            if ((va1 != 0 && va1 != 1) ||
                (va2 != 0 && va2 != 1) ||
                (va3 != 0 && va3 != 1)) {

                Toast.makeText(this,
                    "Solo ingresar 0 o 1",
                    Toast.LENGTH_SHORT).show()

            } else {

                val suma = va1 + va2 + va3

                val resultado = when(suma) {
                    3 -> "CONFORME"
                    2 -> "CONFORME OBS"
                    else -> "NO ASISTIO"
                }

                val db = dbHelper.writableDatabase

                val valores = ContentValues()

                valores.put("dni", vdni)
                valores.put("nombre", vnombre)
                valores.put("a1", va1)
                valores.put("a2", va2)
                valores.put("a3", va3)
                valores.put("resultado", resultado)

                db.insert("asistencia", null, valores)

                Toast.makeText(this,
                    "Registro guardado",
                    Toast.LENGTH_SHORT).show()
            }
        }

        actualizar.setOnClickListener {

            val db = dbHelper.writableDatabase

            val valores = ContentValues()

            valores.put("nombre", nombre.text.toString())

            db.update(
                "asistencia",
                valores,
                "dni=?",
                arrayOf(dni.text.toString())
            )

            Toast.makeText(this,
                "Nombre actualizado",
                Toast.LENGTH_SHORT).show()
        }

        eliminar.setOnClickListener {

            val db = dbHelper.writableDatabase

            db.delete(
                "asistencia",
                "dni=?",
                arrayOf(dni.text.toString())
            )

            Toast.makeText(this,
                "Registro eliminado",
                Toast.LENGTH_SHORT).show()
        }
    }
}