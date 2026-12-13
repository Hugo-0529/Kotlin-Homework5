package com.example.hw5

import android.database.ContentObserver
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

// 15 圖書管理系統（直接操作 SQLite），同時也是 16 章主從系統的「主」端畫面
class BookActivity : AppCompatActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val dao by lazy { BookDao(BookDbHelper.get(this).writableDatabase) }
    private val items = ArrayList<String>()
    private lateinit var adapter: ArrayAdapter<String>

    // 客戶端 App 透過 ContentProvider 修改資料時，這裡會自動重新整理
    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = refresh()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val master = intent.getBooleanExtra(EXTRA_MASTER, false)
        val root = page(if (master) "16 圖書管理主系統" else "15 圖書管理系統")
        root.fill(label(
            if (master) "資料由 BookProvider 開放給「HW5 圖書客戶端」App；客戶端修改後，這裡會自動更新。"
            else "輸入書名與價格後按下按鈕；查詢時書名留空會列出全部書籍。", 16
        ))
        val edBook = input("書名", InputType.TYPE_CLASS_TEXT)
        val edPrice = input("價格", InputType.TYPE_CLASS_NUMBER)
        root.fill(edBook)
        root.fill(edPrice)
        val status = label("", 16)

        // 共用的流程：檢查輸入 → 背景執行資料庫操作 → 顯示結果並重新整理列表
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
                status.text = withContext(Dispatchers.IO) { action(name, price ?: 0) }
                edBook.setText(""); edPrice.setText("")
                // 通知所有觀察者（包含客戶端與本畫面）重新整理列表
                contentResolver.notifyChange(BookContract.CONTENT_URI, null)
            }
        }

        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        listOf(
            button("新增") {
                run(true) { name, price ->
                    if (dao.insert(Book(name, price))) "新增：$name，價格：$price" else "「$name」已存在，請改用修改"
                }
            },
            button("修改") {
                run(true) { name, price ->
                    if (dao.updatePrice(Book(name, price)) > 0) "修改：$name，價格：$price" else "找不到「$name」"
                }
            },
            button("刪除") {
                run(false) { name, _ -> if (dao.delete(name) > 0) "刪除：$name" else "找不到「$name」" }
            },
            button("查詢") { refresh(edBook.text.toString().trim(), status) },
        ).forEach { row.addView(it, LinearLayout.LayoutParams(0, -2, 1f)) }
        root.fill(row)
        root.fill(status)

        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, items)
        val list = ListView(this).apply {
            adapter = this@BookActivity.adapter
            // 點選列表可直接帶入書名與價格，方便修改或刪除
            setOnItemClickListener { _, _, position, _ ->
                current.getOrNull(position)?.let { edBook.setText(it.name); edPrice.setText(it.price.toString()) }
            }
        }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    // 畫面在背景時系統可能凍結程序、延遲通知，所以只在畫面可見時監聽，回到畫面時再讀一次最新資料
    override fun onStart() {
        super.onStart()
        contentResolver.registerContentObserver(BookContract.CONTENT_URI, false, observer)
        refresh()
    }

    override fun onStop() {
        contentResolver.unregisterContentObserver(observer)
        super.onStop()
    }

    private var current: List<Book> = emptyList()

    private fun refresh(keyword: String = "", status: TextView? = null) {
        scope.launch {
            current = withContext(Dispatchers.IO) { dao.query(keyword) }
            items.clear()
            current.mapTo(items) { "書名：${it.name}　　價格：${it.price} 元" }
            adapter.notifyDataSetChanged()
            status?.text = "共有 ${current.size} 筆資料"
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_MASTER = "master"
    }
}
