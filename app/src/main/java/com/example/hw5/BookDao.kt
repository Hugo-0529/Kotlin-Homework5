package com.example.hw5

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import com.example.hw5.BookContract.BOOK
import com.example.hw5.BookContract.PRICE
import com.example.hw5.BookContract.TABLE

// 所有 SQL 都用 ? 參數綁定，書名含有單引號也不會出錯或被注入
class BookDao(private val db: SQLiteDatabase) {

    /** 新增成功回傳 true；書名已存在回傳 false。 */
    fun insert(book: Book): Boolean =
        db.insertWithOnConflict(TABLE, null, book.toValues(), SQLiteDatabase.CONFLICT_IGNORE) != -1L

    /** 回傳實際被修改的筆數，0 代表找不到這本書。 */
    fun updatePrice(book: Book): Int =
        db.update(TABLE, ContentValues().apply { put(PRICE, book.price) }, "$BOOK = ?", arrayOf(book.name))

    fun delete(name: String): Int = db.delete(TABLE, "$BOOK = ?", arrayOf(name))

    /** keyword 空白時列出全部，否則以書名部分比對。 */
    fun query(keyword: String = ""): List<Book> {
        val (selection, args) =
            if (keyword.isBlank()) null to null else "$BOOK LIKE ?" to arrayOf("%$keyword%")
        return db.query(TABLE, arrayOf(BOOK, PRICE), selection, args, null, null, "$BOOK ASC").use { c ->
            val bookIndex = c.getColumnIndexOrThrow(BOOK)
            val priceIndex = c.getColumnIndexOrThrow(PRICE)
            buildList { while (c.moveToNext()) add(Book(c.getString(bookIndex), c.getInt(priceIndex))) }
        }
    }
}

fun Book.toValues() = ContentValues().apply {
    put(BOOK, name)
    put(PRICE, price)
}
