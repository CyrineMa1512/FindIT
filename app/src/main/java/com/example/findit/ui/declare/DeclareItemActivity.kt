package com.example.findit.ui.declare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.findit.ui.theme.FindItTheme

class DeclareItemActivity : ComponentActivity() {

    private val viewModel: DeclareItemViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val editingItemId = intent.getStringExtra("ITEM_ID")
        if (!editingItemId.isNullOrBlank()) {
            viewModel.loadItemForEdit(editingItemId)
        } else {
            val initialType = intent.getStringExtra("ITEM_TYPE") ?: "LOST"
            viewModel.onTypeChange(initialType)
        }

        setContent {
            FindItTheme(darkTheme = false) {
                DeclareItemScreen(
                    viewModel = viewModel,
                    editingItemId = editingItemId,
                    onNavigateBack = {
                        finish()
                    }
                )
            }
        }
    }
}
