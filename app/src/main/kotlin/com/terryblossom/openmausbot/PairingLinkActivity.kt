package com.terryblossom.openmausbot

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import kotlinx.coroutines.runBlocking

class PairingLinkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val rawUri = intent?.data?.toString()
        if (!rawUri.isNullOrBlank()) {
            val app = application as OpenMausApp
            runBlocking {
                app.pairFromRawInput(rawUri)
            }
        }
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
        )
        finish()
    }
}
