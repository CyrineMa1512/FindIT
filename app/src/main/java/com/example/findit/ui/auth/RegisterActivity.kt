package com.example.findit.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.findit.ui.main.HomeActivity
import com.example.findit.ui.theme.FindItTheme
import com.example.findit.viewmodel.AuthViewModel

class RegisterActivity : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isDarkMode = intent.getBooleanExtra("IS_DARK_MODE", false)

        setContent {
            FindItTheme(darkTheme = isDarkMode) {
                RegisterScreen(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onNavigateToLogin = {
                        finish()
                    },
                    onRegisterSuccess = {
                        val intent = Intent(this, HomeActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        }
                        startActivity(intent)
                        finish()
                    }
                )
            }
        }
    }
}
