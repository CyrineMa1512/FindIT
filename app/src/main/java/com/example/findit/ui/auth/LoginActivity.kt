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

class LoginActivity : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val isDarkMode = intent.getBooleanExtra("IS_DARK_MODE", false)

        // Auto-navigate to HomeActivity if user is authenticated and profile is validated
        if (viewModel.isUserLoggedIn()) {
            viewModel.checkExistingSessionAndLoadProfile {
                navigateToMain()
            }
        }

        setContent {
            FindItTheme(darkTheme = isDarkMode) {
                LoginScreen(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode,
                    onNavigateToRegister = {
                        val intent = Intent(this, RegisterActivity::class.java).apply {
                            putExtra("IS_DARK_MODE", isDarkMode)
                        }
                        startActivity(intent)
                    },
                    onLoginSuccess = {
                        navigateToMain()
                    }
                )
            }
        }
    }

    private fun navigateToMain() {
        val intent = Intent(this, HomeActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        startActivity(intent)
        finish()
    }
}
