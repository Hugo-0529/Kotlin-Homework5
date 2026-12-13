package com.example.hw5.client

import android.content.ContentValues
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// 16.2 圖書管理「從」系統：本身沒有資料庫，全部透過 ContentResolver 存取 HW5 主程式的 BookProvider
class MainActivity : AppCompatActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>
    private lateinit var status: TextView
    private var current: List<Pair<String, Int>> = emptyList()

    // 主程式或其他客戶端修改資料後，Provider 會發出通知，這裡跟著重新整理
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = page("16 圖書管理從系統")
        root.fill(label("此 App 沒有自己的資料庫，資料來自 HW5 主程式的 ContentProvider。", 16))
        val edBook = input("書名", InputType.TYPE_CLASS_TEXT)
        val edPrice = input("價格", InputType.TYPE_CLASS_NUMBER)
        root.fill(edBook)
        root.fill(edPrice)
        status = label("", 16)

        fun run(needPrice: Boolean, action: (String, Int) -> String) {
            val name = edBook.text.toString().trim()
            val price = edPrice.text.toString().toIntOrNull()
            val error = when {
                name.isEmpty() -> "書名請勿留空"
                needPrice && (price == null || price < 0) -> "價格請輸入 0 以上的整數"
                else -> null
            }
            if (error != null) {
                status.text = error
                return
            }
            scope.launch {
                status.text = withContext(Dispatchers.IO) { safely { action(name, price ?: 0) } }
                edBook.setText(""); edPrice.setText("")
            }
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            button("新增") {
                run(true) { name, price ->
                    if (contentResolver.insert(BOOKS_URI, values(name, price)) != null) "新增：$name，價格：$price"
                    else "「$name」已存在，請改用修改"
                }
            },
            button("修改") {
                run(true) { name, price ->
                    val values = ContentValues().apply { put(PRICE, price) }
                    if (contentResolver.update(BOOKS_URI, values, "$BOOK = ?", arrayOf(name)) > 0) "修改：$name，價格：$price"
                    else "找不到「$name」"
                }
            },
            button("刪除") {
                run(false) { name, _ ->
                    if (contentResolver.delete(BOOKS_URI, "$BOOK = ?", arrayOf(name)) > 0) "刪除：$name" else "找不到「$name」"
                }
            },
            button("查詢") { refresh(edBook.text.toString().trim(), showCount = true) },
        ).forEach { row.addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
        root.fill(row)
        root.fill(status)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        val list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            setOnItemClickListener { _, _, position, _ ->
                current.getOrNull(position)?.let { edBook.setText(it.first); edPrice.setText(it.second.toString()) }
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    // 畫面在背景時系統可能凍結程序、延遲通知，所以只在畫面可見時監聽，回到畫面時再讀一次最新資料
    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(BOOKS_URI, false, observer)
        refresh()
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(observer)
        super.onStop()
    }

    private fun refresh(keyword: String = "", showCount: Boolean = false) {
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val (selection, args) =
                        if (keyword.isBlank()) null to null else "$BOOK LIKE ?" to arrayOf("%$keyword%")
                    // Provider 不存在時 query() 會回傳 null
                    contentResolver.query(BOOKS_URI, arrayOf(BOOK, PRICE), selection, args, null)?.use { c ->
                        val bookIndex = c.getColumnIndexOrThrow(BOOK)
                        val priceIndex = c.getColumnIndexOrThrow(PRICE)
                        buildList { while (c.moveToNext()) add(c.getString(bookIndex) to c.getInt(priceIndex)) }
                    }
                }
            }
            val books = result.getOrNull()
            if (books == null) {
                status.text = result.exceptionOrNull()?.let(::describe) ?: NOT_INSTALLED
                return@launch
            }
            current = books
            items.clear()
            books.mapTo(items) { "書名：${it.first}　　價格：${it.second} 元" }
            adapter.notifyDataSetChanged()
            if (showCount) status.text = "共有 ${books.size} 筆資料"
        }
    }

    // 主程式未安裝、沒有權限或資料不合法時，顯示原因而不是讓 App 閃退
    private inline fun safely(block: () -> String): String =
        try { block() } catch (e: Exception) { describe(e) }

    private fun describe(e: Throwable): String = when (e) {
        is SecurityException -> "沒有存取權限，請先安裝 HW5 主程式再重新安裝本 App"
        is IllegalArgumentException -> if (e.message?.contains("Unknown URL") == true) NOT_INSTALLED else "資料錯誤：${e.message}"
        else -> "操作失敗：${e.message}"
    }

    private fun values(name: String, price: Int) = ContentValues().apply {
        put(BOOK, name)
        put(PRICE, price)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val BOOK = "book"
        private const val PRICE = "price"
        private val BOOKS_URI: Uri = Uri.parse("content://com.example.hw5.provider/books")
        private const val NOT_INSTALLED = "找不到 HW5 主程式，請先安裝並開啟一次"
    }
}
