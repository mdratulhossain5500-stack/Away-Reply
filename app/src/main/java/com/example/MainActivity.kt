package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.screens.AwayReplyAppShell
import com.example.ui.state.AwayReplyViewModel
import com.example.ui.theme.AwayReplyTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AwayReplyViewModel by viewModels {
        AwayReplyViewModel.Factory(application)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AwayReplyTheme {
                AwayReplyAppShell(viewModel = viewModel)
            }
        }
    }
}
