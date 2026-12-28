package com.chibuike.badgekeyboard

import android.content.ClipDescription
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.widget.Button
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import java.io.File

class BadgeIme : InputMethodService() {

    private val colors = listOf("blue", "gold", "green", "red", "black", "purple", "pink")
    private var small = true

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreateInputView(): View {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(4), dp(8), dp(4), dp(8))
            setBackgroundColor(0xFF1F2937.toInt())
        }

        val badges = LinearLayout(this)
        colors.forEach { color ->
            val key = ImageButton(this).apply {
                setImageResource(res("badge_$color", "drawable"))
                scaleType = ImageView.ScaleType.FIT_CENTER
                setPadding(dp(9), dp(9), dp(9), dp(9))
                setBackgroundColor(0)
                contentDescription = "$color badge"
                setOnClickListener { send(color) }
            }
            badges.addView(key, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        root.addView(badges)

        val tools = LinearLayout(this)
        fun tool(label: String, action: (Button) -> Unit) {
            val b = Button(this).apply {
                text = label
                isAllCaps = false
                setOnClickListener { action(this) }
            }
            tools.addView(b, LinearLayout.LayoutParams(0, dp(48), 1f))
        }
        tool("ABC") { getSystemService(InputMethodManager::class.java).showInputMethodPicker() }
        tool(if (small) "Size: small" else "Size: big") {
            small = !small
            it.text = if (small) "Size: small" else "Size: big"
        }
        tool("✅") { currentInputConnection?.commitText("✅", 1) }
        tool("⌫") { sendDownUpKeyEvents(KeyEvent.KEYCODE_DEL) }
        root.addView(tools)
        return root
    }

    private fun res(name: String, type: String) = resources.getIdentifier(name, type, packageName)

    private fun send(color: String) {
        val editor = currentInputEditorInfo ?: return
        val input = currentInputConnection ?: return
        val accepted = EditorInfoCompat.getContentMimeTypes(editor)
        fun accepts(mime: String) = accepted.any { ClipDescription.compareMimeTypes(mime, it) }

        // WhatsApp treats this mime type as a sticker
        val sticker = "image/webp.wasticker" in accepted
        val (ext, mime) = when {
            sticker -> "webp" to "image/webp.wasticker"
            accepts("image/png") -> "png" to "image/png"
            accepts("image/webp") -> "webp" to "image/webp"
            else -> {
                toast("This app doesn't accept images from keyboards")
                return
            }
        }

        try {
            val name = "${if (small) "small" else "big"}_$color"
            val file = File(cacheDir, "badges/$name.$ext")
            file.parentFile?.mkdirs()
            resources.openRawResource(res("${name}_$ext", "raw")).use { src ->
                file.outputStream().use { src.copyTo(it) }
            }
            val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
            var flags = 0
            if (Build.VERSION.SDK_INT >= 25) {
                flags = InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION
            } else {
                grantUriPermission(editor.packageName, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val info = InputContentInfoCompat(uri, ClipDescription("$color badge", arrayOf(mime)), null)
            if (!InputConnectionCompat.commitContent(input, editor, info, flags, null)) {
                toast("The app rejected the badge")
            }
        } catch (e: Exception) {
            toast("Couldn't send: ${e.message}")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
}
