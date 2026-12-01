package com.luisamezcuadev.cimamx

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.luisamezcuadev.cimamx.ui.home.HomeScreen
import com.luisamezcuadev.cimamx.ui.home.HomeViewModel
import com.luisamezcuadev.cimamx.ui.theme.CimaMXTheme
import dagger.hilt.android.AndroidEntryPoint
import androidx.activity.SystemBarStyle

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: HomeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            CimaMXTheme {
                HomeScreen(viewModel)
            }
        }
    }
}