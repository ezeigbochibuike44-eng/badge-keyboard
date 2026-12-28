package com.chibuike.badgekeyboard

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pad = (24 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(pad, pad, pad, pad)
        }
        fun button(label: String, action: () -> Unit) = root.addView(Button(this).apply {
            text = label
            setOnClickListener { action() }
        })

        root.addView(TextView(this).apply {
            text = "Badge Keyboard\nby Chibuike"
            textSize = 22f
            gravity = Gravity.CENTER
        })
        button("1. Enable keyboard") { startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) }
        button("2. Choose keyboard") {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }
        root.addView(EditText(this).apply { hint = "Tap here to open the keyboard" })
        setContentView(root)
    }
}
