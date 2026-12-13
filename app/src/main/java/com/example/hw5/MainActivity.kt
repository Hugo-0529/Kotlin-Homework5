package com.example.hw5

import android.content.Intent
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = page("Kotlin Homework 5")
        root.fill(label("選擇實作練習", 18))
        root.fill(button("15  圖書管理系統（SQLite）") { startActivity(Intent(this, BookActivity::class.java)) })
        root.fill(button("16  圖書管理主系統（ContentProvider）") {
            startActivity(Intent(this, BookActivity::class.java).putExtra(BookActivity.EXTRA_MASTER, true))
        })
        root.fill(button("17  空氣品質查詢（API）") { startActivity(Intent(this, AirActivity::class.java)) })
        root.fill(label("16 章的「從」系統是另一個 App：HW5 圖書客戶端。", 14))
    }
}
