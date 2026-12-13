package com.example.hw5

import android.graphics.Color
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.gson.Gson
import com.google.gson.JsonParseException
import com.google.gson.annotations.SerializedName
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

// 17 空氣品質查詢系統：OkHttp 取得 JSON，Gson 轉成物件後顯示
class AirActivity : AppCompatActivity() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val records = ArrayList<AirRecord>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = page("17 空氣品質查詢系統")
        root.fill(label("資料來源：$API_URL", 14))
        val status = label("按下按鈕查詢臺北市各測站的空氣品質", 16)
        val adapter = StatusAdapter()
        val query = button("查詢臺北市空氣品質") {}
        query.setOnClickListener {
            // 查詢期間停用按鈕，避免重複送出請求
            query.isEnabled = false
            status.text = "查詢中…"
            scope.launch {
                try {
                    val result = withContext(Dispatchers.IO) { fetch() }
                    records.clear()
                    // 較嚴重的狀態排在前面
                    records.addAll(result.sortedByDescending { level(it.status) })
                    adapter.notifyDataSetChanged()
                    status.text = summary(result)
                } catch (e: IOException) {
                    status.text = "查詢失敗，請確認網路連線（${e.message}）"
                } catch (e: JsonParseException) {
                    status.text = "資料格式錯誤，無法解析"
                } finally {
                    query.isEnabled = true
                }
            }
        }
        root.fill(query)
        root.fill(status)
        root.addView(ListView(this).apply { this.adapter = adapter }, LinearLayout.LayoutParams(-1, 0, 1f))
    }

    // 在 IO 執行緒同步執行請求；use 會在結束時關閉 Response，避免連線資源外洩
    private fun fetch(): List<AirRecord> =
        client.newCall(Request.Builder().url(API_URL).build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val json = response.body?.string() ?: throw IOException("伺服器沒有回傳資料")
            Gson().fromJson(json, AirResponse::class.java)?.result?.records.orEmpty()
                .filter { !it.siteName.isNullOrBlank() }
        }

    private fun summary(result: List<AirRecord>): String {
        val counts = result.groupingBy { it.status ?: "未知" }.eachCount()
            .entries.sortedBy { level(it.key) }.joinToString("、") { "${it.key} ${it.value}" }
        val time = SimpleDateFormat("HH:mm:ss", Locale.TAIWAN).format(Date())
        return "共 ${result.size} 個測站（$counts），更新時間 $time"
    }

    // 依狀態上色，一眼就能看出哪些測站空氣品質較差
    private inner class StatusAdapter : ArrayAdapter<AirRecord>(this, android.R.layout.simple_list_item_1, records) {
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val view = super.getView(position, convertView, parent) as TextView
            val record = records[position]
            view.text = "${record.siteName}　　${record.status ?: "未知"}"
            view.textSize = 18f
            view.setTextColor(Color.rgb(38, 48, 65))
            view.setBackgroundColor(COLORS.getOrElse(level(record.status)) { Color.TRANSPARENT })
            return view
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val API_URL = "https://api.italkutalk.com/api/air"

        // 共用同一個 OkHttpClient，重複使用連線池，並設定逾時避免無限等待
        private val client = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .build()

        // 環境部 AQI 狀態由輕到重
        private val LEVELS = listOf("良好", "普通", "對敏感族群不健康", "對所有族群不健康", "非常不健康", "危害")
        private val COLORS = listOf(
            Color.rgb(200, 240, 200), Color.rgb(255, 245, 190), Color.rgb(255, 220, 180),
            Color.rgb(255, 200, 200), Color.rgb(225, 205, 240), Color.rgb(220, 190, 190),
        )

        private fun level(status: String?) = LEVELS.indexOf(status)
    }
}

// API 欄位可能缺漏，宣告成可為 null，避免 Gson 塞入 null 後在 Kotlin 端才當掉
data class AirResponse(val result: AirResult?)
data class AirResult(val records: List<AirRecord>?)
data class AirRecord(
    @SerializedName("SiteName") val siteName: String?,
    @SerializedName("Status") val status: String?,
)
