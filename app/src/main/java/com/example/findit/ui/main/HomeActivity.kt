package com.example.findit.ui.main

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.findit.data.model.Notification
import com.example.findit.ui.auth.LoginActivity
import com.example.findit.ui.myitems.MyItemsScreen
import com.example.findit.ui.notifications.NotificationScreen
import com.example.findit.ui.profile.ProfileScreen
import com.example.findit.ui.search.SearchScreen
import com.example.findit.ui.theme.FindItTheme
import com.example.findit.ui.theme.rememberFindItColors
import com.example.findit.viewmodel.AuthViewModel
import com.example.findit.viewmodel.NotificationViewModel
import kotlinx.coroutines.delay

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
    var showNotifications by remember { mutableStateOf(false) }

    val notificationViewModel = androidx.lifecycle.viewmodel.compose.viewModel<NotificationViewModel>()
    val notificationState by notificationViewModel.uiState.collectAsState()

    // Count unread notifications for the badge
    val unreadCount = notificationState.notifications.count { !it.isRead }

    var currentBannerNotification by remember { mutableStateOf<Notification?>(null) }
    val notificationQueue = remember { mutableStateListOf<Notification>() }
    var seenIds by remember { mutableStateOf(setOf<String>()) }
    var isInitialLoaded by remember { mutableStateOf(false) }

    // Populate notification queue for unread and new notifications
    LaunchedEffect(notificationState.isLoading, notificationState.errorMessage, notificationState.notifications) {
        val list = notificationState.notifications
        if (list.isEmpty() && !notificationState.isLoading) {
            isInitialLoaded = false
            seenIds = emptySet()
            currentBannerNotification = null
            notificationQueue.clear()
        } else if (!notificationState.isLoading && notificationState.errorMessage == null) {
            if (!isInitialLoaded) {
                seenIds = list.map { it.id }.toSet()
                isInitialLoaded = true
                val unreadInitial = list.filter { !it.isRead }
                for (notif in unreadInitial) {
                    if (currentBannerNotification?.id != notif.id && !notificationQueue.any { it.id == notif.id }) {
                        notificationQueue.add(notif)
                    }
                }
            } else {
                val brandNewList = list.filter { it.id !in seenIds }
                if (brandNewList.isNotEmpty()) {
                    seenIds = seenIds + brandNewList.map { it.id }
                    for (notif in brandNewList) {
                        if (!notif.isRead && currentBannerNotification?.id != notif.id && !notificationQueue.any { it.id == notif.id }) {
                            notificationQueue.add(notif)
                        }
                    }
                }
            }
        }
    }

    // Immediately clear banner or queue items when marked as read
    LaunchedEffect(notificationState.notifications) {
        val list = notificationState.notifications
        if (currentBannerNotification != null) {
            val matching = list.find { it.id == currentBannerNotification?.id }
            if (matching == null || matching.isRead) {
                currentBannerNotification = null
            }
        }
        notificationQueue.removeAll { notif ->
            list.find { it.id == notif.id }?.isRead == true
        }
    }

    // Clear banner and queue when user opens NotificationScreen
    LaunchedEffect(showNotifications) {
        if (showNotifications) {
            currentBannerNotification = null
            notificationQueue.clear()
        }
    }

    LaunchedEffect(currentBannerNotification, notificationQueue.size) {
        if (currentBannerNotification == null && notificationQueue.isNotEmpty()) {
            currentBannerNotification = notificationQueue.removeAt(0)
        }
    }

    val colors = rememberFindItColors(isDarkMode)

    Box(modifier = Modifier.fillMaxSize()) {
        if (showNotifications) {
            BackHandler {
                showNotifications = false
            }
            NotificationScreen(
                onBackClick = { showNotifications = false }
            )
        } else {
            when (selectedTab) {
                0 -> HomeScreen(
                    isDarkMode = isDarkMode,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    onProfileClick = { selectedTab = 3 },
                    unreadCount = unreadCount,
                    onNotificationClick = { showNotifications = true }
                )
                1 -> SearchScreen(
                    isDarkMode = isDarkMode,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    onNotificationClick = { showNotifications = true },
                    unreadCount = unreadCount
                )
                2 -> MyItemsScreen(
                    isDarkMode = isDarkMode,
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    unreadCount = unreadCount,
                    onNotificationClick = { showNotifications = true }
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
                    onProfileClick = { selectedTab = 3 },
                    unreadCount = unreadCount,
                    onNotificationClick = { showNotifications = true }
                )
            }
        }

        // Top notification banner overlay
        currentBannerNotification?.let { notif ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .zIndex(10f)
            ) {
                NotificationBanner(
                    notification = notif,
                    onTap = {
                        currentBannerNotification = null
                        showNotifications = true
                    },
                    onDismiss = { currentBannerNotification = null },
                    colors = colors
                )
            }
        }
    }
}

@Composable
fun NotificationBanner(
    notification: Notification,
    onTap: () -> Unit,
    onDismiss: () -> Unit,
    colors: com.example.findit.ui.theme.FindItColors
) {
    LaunchedEffect(notification.id) {
        delay(4000L)
        onDismiss()
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .clickable { onTap() }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(colors.brandPink),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = notification.title,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = notification.message,
                        fontSize = 12.sp,
                        color = colors.textMuted,
                        maxLines = 2,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = { onDismiss() },
                modifier = Modifier.size(28.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss",
                    tint = colors.textMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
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
    val authViewModel = remember { AuthViewModel() }
    val uiState by authViewModel.uiState.collectAsState()

    // Redirect to LoginActivity ONLY when the session/profile is explicitly marked invalid
    LaunchedEffect(uiState.isSessionInvalid) {
        if (uiState.isSessionInvalid) {
            val intent = Intent(context, LoginActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            context.startActivity(intent)
        }
    }

    // LOGOUT LOGIC
    val handleLogout = {
        authViewModel.logout()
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
            onLogoutClick = handleLogout,
            currentUser = uiState.currentUser,
            isLoading = uiState.isProfileLoading,
            errorMessage = uiState.errorMessage,
            isPhoneUpdating = uiState.isPhoneUpdating,
            successMessage = uiState.successMessage,
            onUpdatePhone = { newPhone -> authViewModel.updatePhoneNumber(newPhone) }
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
