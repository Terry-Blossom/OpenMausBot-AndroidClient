package com.terryblossom.openmausbot

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity

class ShareReceiveActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val sharedText = intent?.getStringExtra(Intent.EXTRA_TEXT)
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
                if (!sharedText.isNullOrBlank()) {
                    putExtra("sharedText", sharedText)
                }
            }
        )
        finish()
    }
}
