package com.example.hw5

import android.net.Uri

// 資料表名稱、欄位與 ContentProvider 的 URI 集中在這裡，避免各處各寫一份字串
object BookContract {
    const val TABLE = "books"
    const val ID = "_id"
    const val BOOK = "book"
    const val PRICE = "price"

    const val AUTHORITY = "com.example.hw5.provider"
    val CONTENT_URI: Uri = Uri.parse("content://$AUTHORITY/$TABLE")
}

data class Book(val name: String, val price: Int)
