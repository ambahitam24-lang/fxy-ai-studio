package com.example.core

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast

fun copyToClipboard(context: Context, label: String, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText(label, text))
    Toast.makeText(context, "$label disalin ke clipboard.", Toast.LENGTH_SHORT).show()
}

fun shareTextAsset(context: Context, title: String, content: String, mimeType: String = "text/plain") {
    val sendIntent = Intent().apply {
        action = Intent.ACTION_SEND
        putExtra(Intent.EXTRA_TITLE, title)
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
        type = mimeType
    }
    val shareIntent = Intent.createChooser(sendIntent, "Ekspor $title")
    context.startActivity(shareIntent)
}
