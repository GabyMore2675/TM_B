package com.example.registroprestamos

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBBiblioteca(context: Context) :
    SQLiteOpenHelper(context, "DBBiblioteca", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE prestamos(" +
                    "id_libro TEXT PRIMARY KEY," +
                    "titulo TEXT," +
                    "diasPrestado INTEGER," +
                    "multa REAL)"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
    }
}