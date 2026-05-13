package com.example.registrodenotas

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBNotas(context: Context) :
    SQLiteOpenHelper(context, "DBNotas", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE notas(" +
                    "dni TEXT PRIMARY KEY," +
                    "nombre TEXT," +
                    "nota1 REAL," +
                    "nota2 REAL," +
                    "nota3 REAL," +
                    "asistencia INTEGER," +
                    "promedio REAL)"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
    }
}