package com.example.hw5

import android.content.ContentProvider
import android.content.ContentUris
import android.content.ContentValues
import android.content.UriMatcher
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import com.example.hw5.BookContract.AUTHORITY
import com.example.hw5.BookContract.BOOK
import com.example.hw5.BookContract.CONTENT_URI
import com.example.hw5.BookContract.ID
import com.example.hw5.BookContract.PRICE
import com.example.hw5.BookContract.TABLE

// 16.1 圖書管理「主」系統：把 15 章的資料庫透過 ContentProvider 開放給其他 App
class BookProvider : ContentProvider() {
    private lateinit var helper: BookDbHelper

    private val matcher = UriMatcher(UriMatcher.NO_MATCH).apply {
        addURI(AUTHORITY, TABLE, BOOKS)
        addURI(AUTHORITY, "$TABLE/#", BOOK_ID)
    }

    override fun onCreate(): Boolean {
        helper = BookDbHelper.get(context ?: return false)
        return true
    }

    override fun query(
        uri: Uri, projection: Array<String>?, selection: String?,
        selectionArgs: Array<String>?, sortOrder: String?
    ): Cursor {
        val (where, args) = where(uri, selection, selectionArgs)
        return helper.readableDatabase.query(TABLE, projection, where, args, null, null, sortOrder ?: "$BOOK ASC")
            // 資料變動時，持有這個 Cursor 的一方會收到通知
            .apply { setNotificationUri(requireContext().contentResolver, CONTENT_URI) }
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? {
        require(matcher.match(uri) == BOOKS) { "不支援的 URI：$uri" }
        val book = values?.validated(requireBook = true) ?: throw IllegalArgumentException("缺少書籍資料")
        val id = helper.writableDatabase.insertWithOnConflict(TABLE, null, book, SQLiteDatabase.CONFLICT_IGNORE)
        if (id == -1L) return null // 書名已存在
        notifyChange()
        return ContentUris.withAppendedId(CONTENT_URI, id)
    }

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<String>?): Int {
        val changes = values?.validated(requireBook = false) ?: return 0
        val (where, args) = where(uri, selection, selectionArgs)
        return helper.writableDatabase.update(TABLE, changes, where, args).also { if (it > 0) notifyChange() }
    }

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<String>?): Int {
        val (where, args) = where(uri, selection, selectionArgs)
        return helper.writableDatabase.delete(TABLE, where, args).also { if (it > 0) notifyChange() }
    }

    override fun getType(uri: Uri): String = when (matcher.match(uri)) {
        BOOKS -> "vnd.android.cursor.dir/vnd.$AUTHORITY.$TABLE"
        BOOK_ID -> "vnd.android.cursor.item/vnd.$AUTHORITY.$TABLE"
        else -> throw IllegalArgumentException("不支援的 URI：$uri")
    }

    // content://.../books/3 只會作用在 _id = 3 那一筆，其餘條件交給呼叫端以 selectionArgs 帶入
    private fun where(uri: Uri, selection: String?, args: Array<String>?): Pair<String?, Array<String>?> =
        when (matcher.match(uri)) {
            BOOKS -> selection to args
            BOOK_ID -> {
                val idWhere = "$ID = ?"
                val id = arrayOf(uri.lastPathSegment!!)
                if (selection.isNullOrBlank()) idWhere to id
                else "($selection) AND $idWhere" to ((args ?: emptyArray()) + id)
            }
            else -> throw IllegalArgumentException("不支援的 URI：$uri")
        }

    // 只接受 book / price 兩個欄位，並在進資料庫前先檢查內容
    private fun ContentValues.validated(requireBook: Boolean): ContentValues {
        val result = ContentValues()
        getAsString(BOOK)?.trim()?.let {
            require(it.isNotEmpty()) { "書名不可空白" }
            result.put(BOOK, it)
        } ?: require(!requireBook) { "缺少書名" }
        getAsInteger(PRICE)?.let {
            require(it >= 0) { "價格不可為負數" }
            result.put(PRICE, it)
        } ?: require(!requireBook) { "缺少價格" }
        require(result.size() > 0) { "沒有可更新的欄位" }
        return result
    }

    private fun notifyChange() = requireContext().contentResolver.notifyChange(CONTENT_URI, null)

    companion object {
        private const val BOOKS = 1
        private const val BOOK_ID = 2
    }
}
