package com.example.findit.ui.main

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.findit.data.model.LostItem
import com.example.findit.data.repository.ItemRepository
import com.example.findit.ui.components.UnreadBellButton
import com.example.findit.ui.declare.DeclareItemActivity
import com.example.findit.ui.detail.ItemDetailScreen
import com.example.findit.ui.theme.rememberFindItColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import androidx.compose.foundation.layout.statusBarsPadding

@Composable
fun HomeScreen(
    isDarkMode: Boolean = false,
    selectedTab: Int = 0,
    onTabSelected: (Int) -> Unit = {},
    onProfileClick: () -> Unit = {},
    unreadCount: Int = 0,
    onNotificationClick: () -> Unit = {}
) {
    val colors = rememberFindItColors(isDarkMode)
    val context = LocalContext.current

    val repository = remember { ItemRepository() }
    var items by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var selectedItem by remember { mutableStateOf<LostItem?>(null) }

    LaunchedEffect(Unit) {
        repository.getItems { list, _ -> items = list }
    }

    if (selectedItem != null) {
        ItemDetailScreen(
            item = selectedItem!!,
            onBackClick = { selectedItem = null },
            unreadCount = unreadCount,
            onNotificationClick = onNotificationClick
        )
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(top = 8.dp, bottom = 100.dp)
        ) {
            // HEADER
            HeaderSection(
                onProfileClick = onProfileClick,
                brandDarkPink = colors.brandDarkPink,
                textMuted = colors.textMuted,
                brandPink = colors.brandPink,
                profileBg = colors.surface,
                iconTint = colors.textPrimary,
                isDarkMode = isDarkMode,
                unreadCount = unreadCount,
                onNotificationClick = onNotificationClick
            )

            Spacer(modifier = Modifier.height(20.dp))

            // BANNER CARD
            BannerCard(
                bgColor = colors.brandYellow,
                textColor = colors.yellowCardText
            )

            Spacer(modifier = Modifier.height(20.dp))

            // ACTION CARDS ROW (Report Lost / Report Found)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                ReportActionCard(
                    modifier = Modifier.weight(1f),
                    title = "Report a Lost Item",
                    subtitle = "Tell the campus what you're missing",
                    backgroundColor = colors.brandPink,
                    icon = Icons.Default.Search,
                    iconColor = colors.brandPink,
                    textColor = Color.White,
                    subtitleColor = Color.White.copy(alpha = 0.9f),
                    chevronColor = Color.White,
                    circleBg = colors.surface,
                    onClick = {
                        val intent = Intent(context, DeclareItemActivity::class.java).apply {
                            putExtra("ITEM_TYPE", "LOST")
                        }
                        context.startActivity(intent)
                    }
                )

                ReportActionCard(
                    modifier = Modifier.weight(1f),
                    title = "Report a Found Item",
                    subtitle = "Help someone get their stuff back",
                    backgroundColor = colors.brandYellow,
                    icon = Icons.Default.VolunteerActivism,
                    iconColor = colors.yellowCardText,
                    textColor = colors.yellowCardText,
                    subtitleColor = colors.yellowCardText.copy(alpha = 0.85f),
                    chevronColor = colors.yellowCardText,
                    circleBg = colors.surface,
                    onClick = {
                        val intent = Intent(context, DeclareItemActivity::class.java).apply {
                            putExtra("ITEM_TYPE", "FOUND")
                        }
                        context.startActivity(intent)
                    }
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Recently Reported Items header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recently Reported Items",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.textPrimary
                )
                Text(
                    text = "See all",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = colors.brandDarkPink,
                    modifier = Modifier.clickable { onTabSelected(1) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            items.take(3).forEach { item ->
                HomeItemCard(item = item, colors = colors, onViewDetails = { selectedItem = item })
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Recent Lost Items section
            Text(
                text = "Recent Lost Items",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            items.filter { it.type == "LOST" }.take(3).forEach { item ->
                HomeItemCard(item = item, colors = colors, onViewDetails = { selectedItem = item })
                Spacer(modifier = Modifier.height(12.dp))
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Recent Found Items section
            Text(
                text = "Recent Found Items",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )
            Spacer(modifier = Modifier.height(12.dp))
            items.filter { it.type == "FOUND" }.take(3).forEach { item ->
                HomeItemCard(item = item, colors = colors, onViewDetails = { selectedItem = item })
                Spacer(modifier = Modifier.height(12.dp))
            }
        }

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

@Composable
private fun HeaderSection(
    onProfileClick: () -> Unit,
    brandDarkPink: Color,
    textMuted: Color,
    brandPink: Color,
    profileBg: Color,
    iconTint: Color,
    isDarkMode: Boolean,
    unreadCount: Int,
    onNotificationClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(brandPink),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = "Logo",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column {
                Text(
                    text = "FindIT",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = brandDarkPink
                )
                Text(
                    text = "Lost & Found • Campus Community",
                    fontSize = 12.sp,
                    color = textMuted
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            UnreadBellButton(
                unreadCount = unreadCount,
                onClick = onNotificationClick,
                isDarkMode = isDarkMode
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(profileBg)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Profile",
                    tint = iconTint,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun BannerCard(
    bgColor: Color,
    textColor: Color
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color(0x26C94F89),
                spotColor = Color(0x26C94F89)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(bgColor)
            .padding(22.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hello there! 👋",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lost something?",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = textColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Don't worry, we're here to help!",
                    fontSize = 13.sp,
                    color = textColor.copy(alpha = 0.85f)
                )
            }

            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color(0xFFF59E0B),
                modifier = Modifier.size(52.dp)
            )
        }
    }
}

@Composable
private fun ReportActionCard(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    backgroundColor: Color,
    icon: ImageVector,
    iconColor: Color,
    textColor: Color,
    subtitleColor: Color,
    chevronColor: Color,
    circleBg: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(170.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = Color(0x26C94F89),
                spotColor = Color(0x26C94F89)
            )
            .clip(RoundedCornerShape(28.dp))
            .background(backgroundColor)
            .clickable(onClick = onClick)
            .padding(18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(circleBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = iconColor,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = chevronColor,
                    modifier = Modifier.size(24.dp)
                )
            }

            Column {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = textColor,
                    lineHeight = 20.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    color = subtitleColor,
                    lineHeight = 16.sp
                )
            }
        }
    }
}

@Composable
private fun HomeItemCard(
    item: LostItem,
    colors: com.example.findit.ui.theme.FindItColors,
    onViewDetails: () -> Unit
) {
    val dateFormatter = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Row(modifier = Modifier.padding(16.dp)) {
            AsyncImage(
                model = item.photoUrl,
                contentDescription = item.titre,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(84.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.brandYellow)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.titre,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.textPrimary,
                        maxLines = 1
                    )
                    Surface(
                        color = if (item.type == "LOST") colors.brandPink else Color(0xFF4CAF50),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = if (item.type == "LOST") "Lost" else "Found",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = item.description,
                    fontSize = 12.sp,
                    color = colors.textMuted,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${item.category} • ${item.lieu} • ${dateFormatter.format(Date(item.date))}",
                    fontSize = 11.sp,
                    color = colors.textMuted,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onViewDetails,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandPink),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    Text("View Details", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun BottomNavigationBar(
    modifier: Modifier = Modifier,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    navBgColor: Color = Color.White,
    activePillBg: Color = Color(0xFFFCE7F3),
    activeIconColor: Color = Color(0xFFC94F89),
    inactiveColor: Color = Color(0xFF7A6472)
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .shadow(
                elevation = 8.dp,
                shape = RoundedCornerShape(32.dp),
                ambientColor = Color(0x26C94F89),
                spotColor = Color(0x26C94F89)
            )
            .clip(RoundedCornerShape(32.dp))
            .background(navBgColor)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                icon = Icons.Default.Home,
                label = "Home",
                isSelected = selectedTab == 0,
                activePillBg = activePillBg,
                activeIconColor = activeIconColor,
                inactiveColor = inactiveColor,
                onClick = { onTabSelected(0) }
            )
            NavItem(
                icon = Icons.Default.Search,
                label = "Search",
                isSelected = selectedTab == 1,
                activePillBg = activePillBg,
                activeIconColor = activeIconColor,
                inactiveColor = inactiveColor,
                onClick = { onTabSelected(1) }
            )
            NavItem(
                icon = Icons.Default.Inventory2,
                label = "My Items",
                isSelected = selectedTab == 2,
                activePillBg = activePillBg,
                activeIconColor = activeIconColor,
                inactiveColor = inactiveColor,
                onClick = { onTabSelected(2) }
            )
            NavItem(
                icon = Icons.Default.Person,
                label = "Profile",
                isSelected = selectedTab == 3,
                activePillBg = activePillBg,
                activeIconColor = activeIconColor,
                inactiveColor = inactiveColor,
                onClick = { onTabSelected(3) }
            )
        }
    }
}

@Composable
private fun NavItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    activePillBg: Color,
    activeIconColor: Color,
    inactiveColor: Color,
    onClick: () -> Unit
) {
    if (isSelected) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(24.dp))
                .background(activePillBg)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = activeIconColor,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = activeIconColor
            )
        }
    } else {
        Column(
            modifier = Modifier
                .clickable(onClick = onClick)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = inactiveColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Normal,
                color = inactiveColor
            )
        }
    }
}
