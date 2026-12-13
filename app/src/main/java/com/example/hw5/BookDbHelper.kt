package com.example.hw5

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.hw5.BookContract.BOOK
import com.example.hw5.BookContract.ID
import com.example.hw5.BookContract.PRICE
import com.example.hw5.BookContract.TABLE

class BookDbHelper private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, DB_NAME, null, VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        // 書名不可重複、價格不可為負，由資料庫本身把關
        db.execSQL(
            "CREATE TABLE $TABLE(" +
                "$ID INTEGER PRIMARY KEY AUTOINCREMENT, " +
                "$BOOK TEXT NOT NULL UNIQUE, " +
                "$PRICE INTEGER NOT NULL CHECK($PRICE >= 0))"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE")
        onCreate(db)
    }

    companion object {
        private const val DB_NAME = "books.db"
        private const val VERSION = 1

        @Volatile private var instance: BookDbHelper? = null

        // Activity 與 ContentProvider 共用同一個 Helper，避免同一個檔案被開兩份連線
        fun get(context: Context): BookDbHelper =
            instance ?: synchronized(this) { instance ?: BookDbHelper(context).also { instance = it } }
    }
}
