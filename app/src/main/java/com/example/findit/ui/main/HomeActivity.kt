package com.example.findit.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.findit.data.repository.AuthRepository
import com.example.findit.ui.auth.LoginActivity
import com.example.findit.ui.profile.ProfileScreen
import com.example.findit.ui.search.SearchScreen // <-- IMPORT ADDED HERE
import com.example.findit.ui.theme.FindItTheme
import com.example.findit.ui.theme.rememberFindItColors
import com.example.findit.ui.myitems.MyItemsScreen
class HomeActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            var isDarkMode by remember { mutableStateOf(false) }

            FindItTheme(darkTheme = isDarkMode) {
                MainAppContainer(
                    isDarkMode = isDarkMode,
                    onDarkModeToggle = { isDarkMode = it }
                )
            }
        }
    }
}

@Composable
fun MainAppContainer(
    isDarkMode: Boolean,
    onDarkModeToggle: (Boolean) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }

    when (selectedTab) {
        0 -> HomeScreen(
            isDarkMode = isDarkMode,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onProfileClick = { selectedTab = 3 }
        )
        1 -> SearchScreen( // <-- Updated call
            isDarkMode = isDarkMode,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )
        2 -> MyItemsScreen(
            isDarkMode = isDarkMode,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it }
        )
        3 -> ProfileScreenContainer(
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            isDarkMode = isDarkMode,
            onDarkModeToggle = onDarkModeToggle
        )
        else -> HomeScreen(
            isDarkMode = isDarkMode,
            selectedTab = selectedTab,
            onTabSelected = { selectedTab = it },
            onProfileClick = { selectedTab = 3 }
        )
    }
}

@Composable
fun ProfileScreenContainer(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    isDarkMode: Boolean,
    onDarkModeToggle: (Boolean) -> Unit
) {
    val colors = rememberFindItColors(isDarkMode)
    val context = LocalContext.current
    val authRepository = remember { AuthRepository() }

    // LOGOUT LOGIC
    val handleLogout = {
        authRepository.signOut()
        val intent = Intent(context, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        context.startActivity(intent)
    }

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        ProfileScreen(
            isDarkMode = isDarkMode,
            onDarkModeToggle = onDarkModeToggle,
            onLogoutClick = handleLogout
        )

        BottomNavigationBar(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            selectedTab = selectedTab,
            onTabSelected = onTabSelected,
            navBgColor = colors.surface,
            activePillBg = colors.activePill,
            activeIconColor = colors.activeIcon,
            inactiveColor = colors.textMuted
        )
    }
}