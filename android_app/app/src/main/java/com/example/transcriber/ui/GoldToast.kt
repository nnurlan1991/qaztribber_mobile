package com.example.transcriber.ui

import android.content.Context
import android.view.Gravity
import android.widget.TextView
import android.widget.Toast
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb

fun showGoldToast(context: Context, message: String, duration: Int = Toast.LENGTH_SHORT) {
    val toast = Toast(context)
    toast.duration = duration
    toast.setText(message)
    toast.setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, 120)
    val view = toast.view
    if (view != null) {
        view.setBackgroundColor(Color(0xFFE6CA65).toArgb())
        view.setPadding(48, 28, 48, 28)
        val tv = view.findViewById<TextView>(android.R.id.message)
        if (tv != null) {
            tv.setTextColor(Color(0xFF221B00).toArgb())
            tv.textSize = 13f
        }
    } else {
        val tv = TextView(context)
        tv.text = message
        tv.setTextColor(Color(0xFF221B00).toArgb())
        tv.textSize = 13f
        tv.setPadding(48, 28, 48, 28)
        tv.setBackgroundColor(Color(0xFFE6CA65).toArgb())
        toast.view = tv
    }
    toast.show()
}
