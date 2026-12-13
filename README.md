# Kotlin Homework 5

應用軟體實習作業：以 Kotlin 製作 Android App，包含 Chapter 15 圖書管理系統（SQLite）、Chapter 16 圖書管理主從系統（ContentProvider）與 Chapter 17 空氣品質查詢系統（API）。

## 專案結構

此專案有兩個 App 模組：

| 模組 | App 名稱 | 內容 |
| --- | --- | --- |
| `app` | HW5 | 15 圖書管理系統、16 主系統（提供 `BookProvider`）、17 空氣品質查詢 |
| `client` | HW5 圖書客戶端 | 16 從系統：沒有自己的資料庫，透過 `ContentResolver` 存取主系統的資料 |

| 檔案 | 內容 |
| --- | --- |
| `app/.../BookContract.kt`、`BookDbHelper.kt`、`BookDao.kt` | 資料表定義、SQLiteOpenHelper、參數化的新增／修改／刪除／查詢 |
| `app/.../BookActivity.kt` | Chapter 15 畫面，同時是 Chapter 16 主系統畫面 |
| `app/.../BookProvider.kt` | Chapter 16 ContentProvider（UriMatcher、簽章權限、資料變更通知） |
| `client/.../MainActivity.kt` | Chapter 16 從系統 |
| `app/.../AirActivity.kt` | Chapter 17 OkHttp + Gson 查詢臺北市空氣品質 |

執行畫面在 `screenshots/`。

## 功能

- 圖書管理系統：輸入書名與價格後新增、修改、刪除；查詢時書名留空列出全部，輸入部分書名可模糊搜尋；點選列表可帶入資料。
- 圖書管理主從系統：客戶端 App 透過 `content://com.example.hw5.provider/books` 新增、修改、刪除、查詢；任一端修改後，另一端的列表會自動更新。
- 空氣品質查詢系統：查詢臺北市各測站的空氣品質，依狀態上色並由嚴重到輕微排序，顯示統計與更新時間；網路錯誤時顯示原因。

## 建置與安裝

```powershell
.\gradlew.bat :app:assembleDebug :client:assembleDebug
```

請**先安裝 `app` 再安裝 `client`**。主程式定義了簽章權限 `com.example.hw5.permission.BOOKS`，客戶端必須在主程式之後安裝，並使用同一把金鑰簽署，才能取得權限。

## 參考資料

- 講義指定範例：[MMSLAB-Android-Kotlin](https://github.com/taipeitechmmslab/MMSLAB-Android-Kotlin)，參考 `Lab15`、`Lab16_1`、`Lab16_2`、`Lab17`。
