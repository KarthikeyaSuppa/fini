package com.fini.notification

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.fini.MainActivity
import com.fini.presentation.theme.FiniTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class ClarificationActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Open MainActivity which will show the unverified transactions in History
        startActivity(android.content.Intent(this, MainActivity::class.java).apply {
            flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("navigate_to_unverified", true)
        })
        finish()
    }
}
