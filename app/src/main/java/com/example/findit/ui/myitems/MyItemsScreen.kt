package com.example.findit.ui.myitems

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.findit.data.model.Claim
import com.example.findit.data.model.LostItem
import com.example.findit.data.repository.ClaimRepository
import com.example.findit.data.repository.ItemRepository
import com.example.findit.ui.claims.ClaimDetailsScreen
import com.example.findit.ui.claims.ClaimViewModel
import com.example.findit.ui.declare.DeclareItemActivity
import com.example.findit.ui.detail.ItemDetailScreen
import com.example.findit.ui.main.BottomNavigationBar
import com.example.findit.ui.theme.rememberFindItColors
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyItemsScreen(
    isDarkMode: Boolean,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    unreadCount: Int = 0,
    onNotificationClick: () -> Unit = {}
) {
    val colors = rememberFindItColors(isDarkMode)
    val itemRepository = remember { ItemRepository() }
    val claimRepository = remember { ClaimRepository() }
    val claimViewModel = remember { ClaimViewModel() }

    val currentUid = FirebaseAuth.getInstance().currentUser?.uid ?: ""
    val context = LocalContext.current

    var tab by remember { mutableIntStateOf(0) }
    var myItems by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var myClaims by remember { mutableStateOf<List<Claim>>(emptyList()) }
    var incomingClaims by remember { mutableStateOf<Map<String, List<Claim>>>(emptyMap()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshTrigger by remember { mutableIntStateOf(0) }

    var selectedClaim by remember { mutableStateOf<Claim?>(null) }
    var selectedItemForDetail by remember { mutableStateOf<LostItem?>(null) }
    var selectedMyItem by remember { mutableStateOf<LostItem?>(null) }

    if (selectedMyItem != null) {
        ItemDetailScreen(
            item = selectedMyItem!!,
            onBackClick = { selectedMyItem = null },
            unreadCount = unreadCount,
            onNotificationClick = onNotificationClick
        )
        return
    }

    if (selectedClaim != null) {
        ClaimDetailsScreen(
            claim = selectedClaim!!,
            onBackClick = { selectedClaim = null },
            onViewItemClick = { itemId ->
                itemRepository.getItems { allItems, _ ->
                    val found = allItems.firstOrNull { it.id == itemId }
                    if (found != null) {
                        selectedClaim = null
                        selectedItemForDetail = found
                    }
                }
            },
            unreadCount = unreadCount,
            onNotificationClick = onNotificationClick
        )
        return
    }

    if (selectedItemForDetail != null) {
        ItemDetailScreen(
            item = selectedItemForDetail!!,
            onBackClick = { selectedItemForDetail = null },
            unreadCount = unreadCount,
            onNotificationClick = onNotificationClick
        )
        return
    }

    val claimState by claimViewModel.uiState.collectAsState()

    LaunchedEffect(claimState.errorMessage) {
        claimState.errorMessage?.let {
            android.widget.Toast.makeText(context, it, android.widget.Toast.LENGTH_LONG).show()
            claimViewModel.clearMessages()
        }
    }

    LaunchedEffect(tab, refreshTrigger) {
        isLoading = true
        itemRepository.getItems { allItems, _ ->
            myItems = allItems.filter { it.userId == currentUid }
            claimRepository.getClaimsByClaimant(currentUid) { claims, _ ->
                myClaims = claims
                val map = mutableMapOf<String, List<Claim>>()
                var pending = myItems.size
                if (pending == 0) {
                    incomingClaims = emptyMap()
                    isLoading = false
                } else {
                    myItems.forEach { item ->
                        claimRepository.getPendingClaimsForItem(item.id) { list, _ ->
                            map[item.id] = list
                            pending--
                            if (pending == 0) {
                                incomingClaims = map
                                isLoading = false
                            }
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("My Items", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                com.example.findit.ui.components.UnreadBellButton(
                    unreadCount = unreadCount,
                    onClick = onNotificationClick,
                    isDarkMode = isDarkMode
                )
            }
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.surface)
                    .padding(4.dp)
            ) {
                MyTab("Published by Me", tab == 0, { tab = 0 }, colors, Modifier.weight(1f))
                MyTab("My Claims", tab == 1, { tab = 1 }, colors, Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(modifier = Modifier.weight(1f)) {
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPink)
                    }
                } else if (tab == 0) {
                    if (myItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("You haven't published any items yet.", color = colors.textMuted)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(myItems) { item ->
                                Box(modifier = Modifier.clickable { selectedMyItem = item }) {
                                    PublishedItemCard(
                                        item = item,
                                        claims = incomingClaims[item.id].orEmpty(),
                                        colors = colors,
                                        onApprove = { claim ->
                                            claimViewModel.approveClaim(claim) { refreshTrigger++ }
                                        },
                                        onReject = { claim ->
                                            claimViewModel.rejectClaim(claim) { refreshTrigger++ }
                                        }
                                    )
                                }
                            }
                        }
                    }
                } else {
                    if (myClaims.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("You haven't claimed any item yet.", color = colors.textMuted)
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(myClaims) { claim ->
                                Box(modifier = Modifier.clickable { selectedClaim = claim }) {
                                    ClaimCard(claim = claim, colors = colors)
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 90.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Button(
                    onClick = {
                        val intent = Intent(context, DeclareItemActivity::class.java).apply {
                            putExtra("ITEM_TYPE", "LOST")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color(0x26C94F89),
                            spotColor = Color(0x26C94F89)
                        ),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandPink)
                ) {
                    Text("+ Lost item", color = Color.White, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = {
                        val intent = Intent(context, DeclareItemActivity::class.java).apply {
                            putExtra("ITEM_TYPE", "FOUND")
                        }
                        context.startActivity(intent)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                        .shadow(
                            elevation = 8.dp,
                            shape = RoundedCornerShape(28.dp),
                            ambientColor = Color(0x26C94F89),
                            spotColor = Color(0x26C94F89)
                        ),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandYellow)
                ) {
                    Text("+ Found item", color = colors.yellowCardText, fontWeight = FontWeight.Bold)
                }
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
private fun MyTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    colors: com.example.findit.ui.theme.FindItColors,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) colors.brandPink else colors.surface)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = if (isSelected) colors.surface else colors.textPrimary,
            fontWeight = FontWeight.Bold,
            fontSize = 13.sp
        )
    }
}

@Composable
private fun PublishedItemCard(
    item: LostItem,
    claims: List<Claim>,
    colors: com.example.findit.ui.theme.FindItColors,
    onApprove: (Claim) -> Unit,
    onReject: (Claim) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                AsyncImage(
                    model = item.photoUrl,
                    contentDescription = item.titre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(70.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.brandYellow)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary)
                    Text("${item.category} • ${item.lieu}", fontSize = 12.sp, color = colors.textMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        color = when (item.status) {
                            "ACTIVE" -> colors.brandYellow
                            "CLAIM_PENDING" -> colors.brandPink
                            "RETURNED" -> colors.brandDarkPink
                            else -> colors.divider
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = item.status,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (item.status == "ACTIVE") colors.yellowCardText else Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (claims.isNotEmpty()) {
                Spacer(modifier = Modifier.height(12.dp))
                Text("Incoming Claims (${claims.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = colors.brandDarkPink)
                Spacer(modifier = Modifier.height(8.dp))
                claims.forEach { claim ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.background)
                            .padding(10.dp)
                    ) {
                        Text(claim.claimantName.ifBlank { "Student" }, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = colors.textPrimary)
                        Text(claim.message, fontSize = 12.sp, color = colors.textMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApprove(claim) },
                                colors = ButtonDefaults.buttonColors(containerColor = colors.brandPink),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Approve", fontSize = 12.sp, color = Color.White, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { onReject(claim) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).height(36.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Reject", fontSize = 12.sp, color = colors.brandDarkPink, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun ClaimCard(
    claim: Claim,
    colors: com.example.findit.ui.theme.FindItColors
) {
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            AsyncImage(
                model = claim.itemImageUrl,
                contentDescription = claim.itemTitle,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(70.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.brandYellow)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(claim.itemTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary)
                Text("Claimed on ${dateFormatter.format(Date(claim.createdAt))}", fontSize = 12.sp, color = colors.textMuted)
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = when (claim.status) {
                        Claim.STATUS_APPROVED -> Color(0xFF4CAF50)
                        Claim.STATUS_REJECTED -> Color(0xFFE53935)
                        else -> colors.brandYellow
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = claim.status,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (claim.status == Claim.STATUS_PENDING) colors.yellowCardText else Color.White,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}