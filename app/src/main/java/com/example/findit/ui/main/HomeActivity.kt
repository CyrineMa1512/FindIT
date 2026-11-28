package com.example.findit.ui.main

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.findit.ui.profile.ProfileScreen
import com.example.findit.ui.theme.FindItTheme
import com.example.findit.ui.theme.rememberFindItColors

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

    Box(
        modifier = Modifier.fillMaxSize()
    ) {
        ProfileScreen(
            isDarkMode = isDarkMode,
            onDarkModeToggle = onDarkModeToggle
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
