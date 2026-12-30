package com.radioleonida.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.radioleonida.app.ui.RadioDeckScreen
import com.radioleonida.app.ui.RadioDeckViewModel
import com.radioleonida.app.ui.theme.RadioLeonidaTheme

class MainActivity : ComponentActivity() {

    private val viewModel: RadioDeckViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleOAuthIntent(intent)

        setContent {
            RadioLeonidaTheme {
                RadioDeckScreen(viewModel = viewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOAuthIntent(intent)
    }

    private fun handleOAuthIntent(intent: Intent?) {
        val data = intent?.data ?: return
        if (data.scheme == "radioleonida" && data.host == "callback") {
            viewModel.handleAuthCallback(data)
        }
    }
}
