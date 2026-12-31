package com.example.findit.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.findit.data.model.LostItem
import com.example.findit.data.repository.ItemRepository
import com.example.findit.ui.detail.ItemDetailScreen
import com.example.findit.ui.main.BottomNavigationBar
import com.example.findit.ui.theme.rememberFindItColors
import java.text.SimpleDateFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    isDarkMode: Boolean,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onNotificationClick: () -> Unit = {}
) {
    val colors = rememberFindItColors(isDarkMode)
    val repository = remember { ItemRepository() }

    var searchQuery by remember { mutableStateOf("") }
    var tabType by remember { mutableIntStateOf(0) }

    var showFilters by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("All categories") }
    var locationFilter by remember { mutableStateOf("") }

    // Date Picker States
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDateMillis by remember { mutableStateOf<Long?>(null) }
    val dateFormatter = remember { SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()) }

    var allItems by remember { mutableStateOf<List<LostItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }

    // --- NEW: State to track the selected item for navigation ---
    var selectedItem by remember { mutableStateOf<LostItem?>(null) }

    LaunchedEffect(Unit) {
        repository.getItems { items, error ->
            if (error == null) {
                allItems = items
            }
            isLoading = false
        }
    }

    val displayedItems = allItems.filter { item ->
        val matchesTab = if (tabType == 0) item.type == "LOST" else item.type == "FOUND"
        val matchesSearch = item.titre.contains(searchQuery, ignoreCase = true) ||
                item.description.contains(searchQuery, ignoreCase = true)
        val matchesCategory = selectedCategory == "All categories" || item.category == selectedCategory
        val matchesLocation = locationFilter.isEmpty() || item.lieu.contains(locationFilter, ignoreCase = true)

        matchesTab && matchesSearch && matchesCategory && matchesLocation
    }

    // --- NEW: Navigation Logic (if item selected, show details) ---
    if (selectedItem != null) {
        ItemDetailScreen(
            item = selectedItem!!,
            onBackClick = { selectedItem = null },
            currentUserId = com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid ?: ""
        )
    } else {
        // --- SHOW SEARCH SCREEN ---
        Box(modifier = Modifier.fillMaxSize()) {

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.background)
                    .padding(horizontal = 16.dp)
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                // HEADER
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Find an Item", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = colors.textPrimary)
                    IconButton(onClick = onNotificationClick) {
                        Icon(Icons.Default.Notifications, contentDescription = "Notifications", tint = colors.brandDarkPink)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // SEARCH BAR & FILTER ICON
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search by item name...", color = colors.textMuted) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colors.brandDarkPink) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = colors.surface,
                            unfocusedContainerColor = colors.surface,
                            focusedBorderColor = colors.brandPink,
                            unfocusedBorderColor = colors.divider
                        )
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    IconButton(
                        onClick = { showFilters = !showFilters },
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(if (showFilters) colors.brandDarkPink else colors.surface)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Tune,
                            contentDescription = "Filter",
                            tint = if (showFilters) colors.surface else colors.brandDarkPink
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // --- FILTER SECTION ---
                if (showFilters) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.brandPink.copy(alpha = 0.2f))
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // 1. REAL CATEGORY DROPDOWN MENU
                            Box(modifier = Modifier.weight(1f)) {
                                var expanded by remember { mutableStateOf(false) }
                                val categories = listOf("All categories", "Électronique", "Accessoires", "Documents", "Vêtements", "Autres")

                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(colors.surface)
                                        .clickable { expanded = true }
                                        .padding(horizontal = 12.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = selectedCategory,
                                            fontSize = 13.sp,
                                            color = colors.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Icon(Icons.Default.ArrowDropDown, contentDescription = null, tint = colors.textPrimary)
                                    }
                                }

                                // The Dropdown Menu itself
                                DropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false },
                                    modifier = Modifier.background(colors.surface)
                                ) {
                                    categories.forEach { category ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(category, color = if (selectedCategory == category) colors.brandDarkPink else colors.textPrimary)
                                            },
                                            onClick = {
                                                selectedCategory = category
                                                expanded = false
                                            }
                                        )
                                    }
                                }
                            }

                            // 2. LOCATION INPUT
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surface)
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                BasicTextField(
                                    value = locationFilter,
                                    onValueChange = { locationFilter = it },
                                    textStyle = TextStyle(fontSize = 13.sp, color = colors.textPrimary),
                                    decorationBox = { innerTextField ->
                                        if (locationFilter.isEmpty()) {
                                            Text("Location", fontSize = 13.sp, color = colors.textMuted)
                                        }
                                        innerTextField()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        // 3. DATE PICKER & CLEAR FILTERS
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Date Picker Pill
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surface)
                                    .clickable { showDatePicker = true }
                                    .padding(horizontal = 12.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (selectedDateMillis != null) dateFormatter.format(selectedDateMillis) else "Select date",
                                        fontSize = 13.sp,
                                        color = if (selectedDateMillis != null) colors.textPrimary else colors.textMuted
                                    )
                                    Icon(Icons.Default.CalendarToday, contentDescription = "Date", tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                }
                            }

                            // Clear Filters Text
                            Text(
                                text = "Clear filters",
                                color = colors.brandDarkPink,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                modifier = Modifier
                                    .clickable {
                                        selectedCategory = "All categories"
                                        locationFilter = ""
                                        selectedDateMillis = null
                                    }
                                    .padding(vertical = 12.dp, horizontal = 8.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                }

                // TABS
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surface)
                        .padding(4.dp)
                ) {
                    TabButton("Lost Items", tabType == 0, { tabType = 0 }, colors, Modifier.weight(1f))
                    TabButton("Found Items", tabType == 1, { tabType = 1 }, colors, Modifier.weight(1f))
                }

                Spacer(modifier = Modifier.height(16.dp))

                // LIST RESULTS
                if (isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = colors.brandPink)
                    }
                } else if (displayedItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No items found.", color = colors.textMuted)
                    }
                } else {
                    Text(
                        text = "${displayedItems.size} items • newest first",
                        fontSize = 12.sp,
                        color = colors.textMuted,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = 100.dp)
                    ) {
                        items(displayedItems) { item ->
                            // --- NEW: Pass the click handler ---
                            SearchItemCard(
                                item = item,
                                colors = colors,
                                onViewDetailsClick = { selectedItem = item }
                            )
                        }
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

    // --- THE CUSTOM PINK & YELLOW DATE PICKER DIALOG ---
    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        selectedDateMillis = datePickerState.selectedDateMillis
                        showDatePicker = false
                    }
                ) {
                    Text("OK", color = colors.brandDarkPink, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            },
            colors = DatePickerDefaults.colors(
                containerColor = colors.surface
            )
        ) {
            DatePicker(
                state = datePickerState,
                colors = DatePickerDefaults.colors(
                    titleContentColor = colors.yellowCardText,
                    headlineContentColor = colors.yellowCardText,
                    selectedDayContainerColor = colors.brandPink,
                    selectedDayContentColor = colors.surface,
                    todayDateBorderColor = colors.brandDarkPink,
                    todayContentColor = colors.brandDarkPink
                )
            )
        }
    }
}

@Composable
fun TabButton(text: String, isSelected: Boolean, onClick: () -> Unit, colors: com.example.findit.ui.theme.FindItColors, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) colors.brandPink else colors.surface)
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = text, color = if (isSelected) colors.surface else colors.textPrimary, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SearchItemCard(
    item: LostItem,
    colors: com.example.findit.ui.theme.FindItColors,
    onViewDetailsClick: () -> Unit // <-- NEW PARAMETER
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colors.surface)
    ) {
        Row(modifier = Modifier.padding(16.dp)) {

            // THE REAL IMAGE LOADER
            AsyncImage(
                model = item.photoUrl,
                contentDescription = "Item Image",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.brandYellow)
            )

            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(text = item.titre, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = colors.textPrimary)
                Spacer(modifier = Modifier.height(4.dp))
                Text(text = "${item.category} • ${item.lieu}", fontSize = 12.sp, color = colors.textMuted)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = onViewDetailsClick, // <-- UPDATED TO USE CALLBACK
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.brandPink)
                ) {
                    Text("View Details", color = colors.surface)
                }
            }
        }
    }
}