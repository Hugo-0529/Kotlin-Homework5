package com.example.hw5.client

import android.content.Context
import android.graphics.Color
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

internal fun Context.dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

internal fun AppCompatActivity.page(title: String): LinearLayout {
    val layout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(20), dp(20), dp(20), dp(20))
        setBackgroundColor(Color.rgb(248, 249, 252))
    }
    layout.addView(label(title, 26).apply { setTextColor(Color.rgb(25, 36, 65)) })
    layout.addView(label("", 8))
    setContentView(layout)
    return layout
}

internal fun Context.label(value: String, size: Int = 18): TextView = TextView(this).apply {
    text = value
    textSize = size.toFloat()
    setTextColor(Color.rgb(38, 48, 65))
    setPadding(0, dp(5), 0, dp(5))
}

internal fun Context.button(value: String, action: () -> Unit): Button = Button(this).apply {
    text = value
    setOnClickListener { action() }
}

internal fun Context.input(hintText: String, inputTypeValue: Int): EditText = EditText(this).apply {
    hint = hintText
    inputType = inputTypeValue
    textSize = 18f
    isSingleLine = true
}

internal fun LinearLayout.fill(view: View) {
    addView(view, LinearLayout.LayoutParams(-1, -2))
}
