package com.ucsm.registrodeasistencia

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBHelper(context: Context):
    SQLiteOpenHelper(context, "AsistenciaDB", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        val createTable = "CREATE TABLE asistencia(" +
                "dni TEXT PRIMARY KEY," +
                "nombre TEXT," +
                "a1 INTEGER," +
                "a2 INTEGER," +
                "a3 INTEGER," +
                "resultado TEXT)"

        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {

        db.execSQL("DROP TABLE IF EXISTS asistencia")
        onCreate(db)
    }
}