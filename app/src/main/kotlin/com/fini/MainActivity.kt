package com.fini

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.data.preferences.ThemeMode
import com.fini.presentation.auth.AuthScreen
import com.fini.presentation.auth.AuthState
import com.fini.presentation.auth.AuthViewModel
import com.fini.presentation.main.MainScreen
import com.fini.presentation.main.MainViewModel
import com.fini.presentation.theme.FiniBackground
import com.fini.presentation.theme.FiniTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val mainViewModel: MainViewModel = hiltViewModel()
            val themeMode by mainViewModel.themeMode.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val darkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> systemDark
            }

            FiniTheme(darkTheme = darkTheme) {
                FiniBackground {
                    val authViewModel: AuthViewModel = hiltViewModel()
                    val authState by authViewModel.authState.collectAsState()

                    when (authState) {
                        is AuthState.Authenticated -> MainScreen()
                        else -> AuthScreen(viewModel = authViewModel)
                    }
                }
            }
        }
    }
}
