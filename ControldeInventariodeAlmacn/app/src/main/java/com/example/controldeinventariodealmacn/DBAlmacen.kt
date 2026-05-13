package com.example.controldeinventariodealmacn

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DBAlmacen(context: Context) :
    SQLiteOpenHelper(context, "DBAlmacen", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {

        db.execSQL(
            "CREATE TABLE productos(" +
                    "codigo TEXT PRIMARY KEY," +
                    "descripcion TEXT," +
                    "stockactual INTEGER," +
                    "stockminimo INTEGER," +
                    "estado TEXT)"
        )
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {

    }
}