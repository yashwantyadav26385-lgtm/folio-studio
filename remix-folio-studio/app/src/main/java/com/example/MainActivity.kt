package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.FolioApp
import com.example.ui.FolioViewModel
import com.example.ui.theme.FolioStudioTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FolioStudioTheme {
                val folioViewModel: FolioViewModel = viewModel()
                FolioApp(viewModel = folioViewModel)
            }
        }
    }
}
