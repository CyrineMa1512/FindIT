package com.example.findit.ui.auth

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.findit.ui.main.HomeActivity // <-- CHANGED HERE
import com.example.findit.ui.theme.FindItTheme
import com.example.findit.viewmodel.AuthViewModel

class RegisterActivity : ComponentActivity() {

    private val viewModel: AuthViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FindItTheme {
                RegisterScreen(
                    viewModel = viewModel,
                    onNavigateToLogin = {
                        finish()
                    },
                    onRegisterSuccess = {
                        // CHANGED HERE to point to HomeActivity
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