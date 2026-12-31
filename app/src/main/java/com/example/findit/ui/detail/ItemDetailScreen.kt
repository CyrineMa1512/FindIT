package com.example.findit.ui.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.findit.data.model.LostItem
import com.example.findit.ui.claims.ClaimViewModel
import com.example.findit.ui.theme.rememberFindItColors
import com.example.findit.viewmodel.ReporterContactViewModel
import com.google.firebase.auth.FirebaseAuth
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ItemDetailScreen(
    item: LostItem,
    onBackClick: () -> Unit,
    currentUserId: String = FirebaseAuth.getInstance().currentUser?.uid ?: ""
) {
    val colors = rememberFindItColors()
    val scrollState = rememberScrollState()
    val claimViewModel = remember { ClaimViewModel() }
    val claimState by claimViewModel.uiState.collectAsState()

    val reporterContactViewModel = remember { ReporterContactViewModel() }
    val reporterContactState by reporterContactViewModel.uiState.collectAsState()

    var showClaimDialog by remember { mutableStateOf(false) }
    var claimMessage by remember { mutableStateOf("") }
    var showContactDialog by remember { mutableStateOf(false) }

    val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    val formattedDate = dateFormatter.format(Date(item.date))

    val isMyOwnItem = currentUserId.isNotEmpty() && currentUserId == item.userId
    val currentEmail = FirebaseAuth.getInstance().currentUser?.email ?: ""
    val currentName = currentEmail.substringBefore("@").ifBlank { "Student" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .verticalScroll(scrollState)
            .padding(bottom = 32.dp)
    ) {
        // --- HEADER ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surface)
                    .clickable { onBackClick() },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = colors.brandDarkPink)
            }

            Text("Item Details", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(colors.surface),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = colors.brandDarkPink)
            }
        }

        // --- MAIN IMAGE ---
        AsyncImage(
            model = item.photoUrl,
            contentDescription = item.titre,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .padding(horizontal = 16.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(colors.surface)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // --- TITLE & BADGE ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = item.titre,
                fontSize = 26.sp,
                fontWeight = FontWeight.ExtraBold,
                color = colors.textPrimary,
                modifier = Modifier.weight(1f)
            )

            Surface(
                color = if (item.type == "LOST") colors.brandPink else colors.brandYellow,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = if (item.type == "LOST") "Lost" else "Found",
                    color = if (item.type == "LOST") colors.surface else colors.yellowCardText,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- DESCRIPTION ---
        Text(
            text = item.description,
            fontSize = 15.sp,
            color = colors.textMuted,
            lineHeight = 22.sp,
            modifier = Modifier.padding(horizontal = 16.dp)
        )

        Spacer(modifier = Modifier.height(24.dp))

        // --- INFO CARDS GRID ---
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.LocalOffer,
                    title = "Category",
                    value = item.category,
                    colors = colors
                )
                InfoCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.CalendarToday,
                    title = "Date",
                    value = formattedDate,
                    colors = colors
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                InfoCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.LocationOn,
                    title = "Location",
                    value = item.lieu,
                    colors = colors
                )
                InfoCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Default.Person,
                    title = "Reported by",
                    value = "Campus User",
                    colors = colors
                )
            }
        }

        Spacer(modifier = Modifier.height(32.dp))

        // --- ACTION BUTTONS ---
        Column(modifier = Modifier.padding(horizontal = 16.dp)) {
            if (!isMyOwnItem && item.status == "ACTIVE") {
                Button(
                    onClick = {
                        claimMessage = ""
                        claimViewModel.clearMessages()
                        showClaimDialog = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(28.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandYellow)
                ) {
                    Text("It's Mine! 🎒", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.yellowCardText)
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            Button(
                onClick = {
                    reporterContactViewModel.clearState()
                    showContactDialog = true
                    reporterContactViewModel.loadReporterProfile(item.userId)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(28.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.brandPink)
            ) {
                Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, tint = colors.surface)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Contact Reporter", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.surface)
            }
        }
    }

    // --- CLAIM DIALOG ---
    if (showClaimDialog) {
        AlertDialog(
            onDismissRequest = { showClaimDialog = false },
            containerColor = colors.surface,
            title = {
                Text("It's my item! 🎒", fontWeight = FontWeight.Bold, color = colors.textPrimary)
            },
            text = {
                Column {
                    Text(
                        "Explain why this item belongs to you (color, details, proof...).",
                        fontSize = 14.sp,
                        color = colors.textMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = claimMessage,
                        onValueChange = { claimMessage = it },
                        placeholder = { Text("Ex: It's my blue backpack, it has a red notebook...") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.brandDarkPink,
                            unfocusedBorderColor = colors.divider,
                            cursorColor = colors.brandDarkPink
                        )
                    )
                    claimState.errorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(err, color = Color.Red, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        claimViewModel.submitClaim(
                            item = item,
                            claimantName = currentName,
                            claimantEmail = currentEmail,
                            message = claimMessage
                        ) {
                            showClaimDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandDarkPink),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Send", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClaimDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
    }

    // --- CONTACT REPORTER DIALOG ---
    if (showContactDialog) {
        AlertDialog(
            onDismissRequest = {
                showContactDialog = false
                reporterContactViewModel.clearState()
            },
            containerColor = colors.surface,
            title = {
                Text("Contact Reporter", fontWeight = FontWeight.Bold, color = colors.textPrimary)
            },
            text = {
                Column {
                    when {
                        reporterContactState.isLoading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(120.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = colors.brandPink)
                            }
                        }
                        reporterContactState.errorMessage != null -> {
                            Text(
                                text = reporterContactState.errorMessage ?: "Erreur de chargement",
                                color = Color.Red,
                                fontSize = 14.sp
                            )
                        }
                        reporterContactState.reporterUser != null -> {
                            val user = reporterContactState.reporterUser!!
                            val firstName = user.firstName.ifBlank { "Non renseigné" }
                            val lastName = user.lastName.ifBlank { "Non renseigné" }
                            val phone = user.phone.ifBlank { "Not provided" }

                            Text(
                                text = "Informations de contact du reporter :",
                                fontSize = 13.sp,
                                color = colors.textMuted
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            ContactInfoRow(label = "First name", value = firstName, colors = colors)
                            Spacer(modifier = Modifier.height(10.dp))
                            ContactInfoRow(label = "Last name", value = lastName, colors = colors)
                            Spacer(modifier = Modifier.height(10.dp))
                            ContactInfoRow(label = "Phone number", value = phone, colors = colors)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showContactDialog = false
                        reporterContactViewModel.clearState()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandDarkPink),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }
}

@Composable
fun InfoCard(
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    colors: com.example.findit.ui.theme.FindItColors
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(16.dp)
    ) {
        Column {
            Icon(icon, contentDescription = title, tint = colors.brandDarkPink, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, fontSize = 12.sp, color = colors.textMuted)
            Spacer(modifier = Modifier.height(2.dp))
            Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
        }
    }
}

@Composable
private fun ContactInfoRow(
    label: String,
    value: String,
    colors: com.example.findit.ui.theme.FindItColors
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 14.sp, color = colors.textMuted, fontWeight = FontWeight.Medium)
        Text(text = value, fontSize = 14.sp, color = colors.textPrimary, fontWeight = FontWeight.Bold)
    }
}
