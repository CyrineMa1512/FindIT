package com.example.findit.ui.claims

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.findit.data.model.Claim
import com.example.findit.ui.components.UnreadBellButton
import com.example.findit.ui.theme.rememberFindItColors
import com.example.findit.utils.timeAgo

@Composable
fun ClaimDetailsScreen(
    claim: Claim,
    onBackClick: () -> Unit,
    onViewItemClick: (String) -> Unit,
    unreadCount: Int = 0,
    onNotificationClick: () -> Unit = {}
) {
    val colors = rememberFindItColors()
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 24.dp)
    ) {
        // --- HEADER ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.brandDarkPink
                )
            }

            Text(
                text = "Claim Details",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = colors.textPrimary
            )

            UnreadBellButton(
                unreadCount = unreadCount,
                onClick = onNotificationClick
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        // --- ITEM CARD (White Rounded Card) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(containerColor = colors.surface)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = claim.itemTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f)
                        )

                        Surface(
                            color = Color(0xFF4CAF50),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "Found",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "View item →",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.brandDarkPink,
                        modifier = Modifier.clickable { onViewItemClick(claim.itemId) }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // --- SUMMARY CARD (Yellow Rounded Card) ---
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
            colors = CardDefaults.cardColors(containerColor = colors.brandYellow)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Status",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yellowCardText
                    )

                    Surface(
                        color = when (claim.status) {
                            Claim.STATUS_APPROVED -> Color(0xFF4CAF50)
                            Claim.STATUS_REJECTED -> colors.brandPink
                            else -> colors.surface
                        },
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = when (claim.status) {
                                Claim.STATUS_APPROVED -> "Approved"
                                Claim.STATUS_REJECTED -> "Rejected"
                                else -> "Pending"
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = when (claim.status) {
                                Claim.STATUS_APPROVED, Claim.STATUS_REJECTED -> Color.White
                                else -> colors.yellowCardText
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Submitted",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yellowCardText
                    )
                    Text(
                        text = timeAgo(claim.createdAt),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.yellowCardText
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Claimed by",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yellowCardText
                    )

                    val claimantDisplayName = claim.claimantName.ifBlank { "You" }
                    val initialLetter = claimantDisplayName.take(1).uppercase()

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(colors.surface),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initialLetter,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = claimantDisplayName,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = colors.yellowCardText
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Published by",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = colors.yellowCardText
                    )
                    Text(
                        text = "Owner",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = colors.yellowCardText
                    )
                }
            }
        }
    }
}