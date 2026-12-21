package com.example.presentation.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.localization.LocalArthoStrings
import com.example.core.localization.formatMoneyMinor
import com.example.core.localization.iconForCategoryKey
import com.example.core.localization.resolveCategoryLabel
import com.example.data.local.CategoryEntity
import com.example.domain.model.ArthoLanguage
import com.example.domain.model.TransactionType
import com.example.presentation.ArthoUiState
import com.example.presentation.components.CategoryIconBadge
import com.example.presentation.components.CircleIconButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoriesScreen(
    uiState: ArthoUiState,
    onBack: () -> Unit,
    onAddCustomCategory: (name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit,
    onToggleArchiveCategory: (String) -> Unit,
    onOpenBudgets: () -> Unit
) {
    BackHandler(onBack = onBack)

    val strings = LocalArthoStrings.current
    val isBn = uiState.preferences.language == ArthoLanguage.BN
    val currencyMode = uiState.preferences.currencyDisplayMode

    var showAddDialog by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val monthlyTotalsByCategory = remember(uiState.monthTransactions) {
        val map = mutableMapOf<String, Long>()
        for (tx in uiState.monthTransactions) {
            map[tx.categoryId] = (map[tx.categoryId] ?: 0L) + tx.amountMinor
        }
        map
    }

    val expenseCategories = remember(uiState.categories) {
        uiState.categories.filter { TransactionType.fromRaw(it.type) == TransactionType.EXPENSE }
    }
    val incomeCategories = remember(uiState.categories) {
        uiState.categories.filter { TransactionType.fromRaw(it.type) == TransactionType.INCOME }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header: circular back + centered title
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CircleIconButton(
                            icon = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                            contentDescription = "Back",
                            onClick = onBack,
                            testTag = "categories_back_btn"
                        )
                        Text(
                            text = strings.categoriesSection,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Subtitle matching Categories_34a29bef.png
                item {
                    Text(
                        text = if (isBn) {
                            "প্রতিটি ক্যাটাগরির জন্য মাসিক বাজেট নির্ধারণ করুন।"
                        } else {
                            "Set a monthly budget for each category."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp, bottom = 4.dp)
                    )
                }

                // 2-column grid of expense category cards
                val chunkedExpenses = expenseCategories.chunked(2)
                items(chunkedExpenses.size) { rowIndex ->
                    val pair = chunkedExpenses[rowIndex]
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        pair.forEach { cat ->
                            val label = resolveCategoryLabel(cat, strings)
                            val monthTotal = monthlyTotalsByCategory[cat.id] ?: 0L
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(20.dp))
                                    .clickable { selectedCategory = cat }
                                    .testTag("category_card_${cat.id}"),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surface
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CategoryIconBadge(
                                            category = cat,
                                            sizeDp = 42,
                                            iconSizeDp = 22
                                        )
                                        if (cat.isArchived) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = strings.archivedBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = if (isBn) {
                                            "এই মাসে ${formatMoneyMinor(monthTotal, currencyMode)}"
                                        } else {
                                            "${formatMoneyMinor(monthTotal, currencyMode)} this month"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                // Income section header
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.incomeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                // Pure white rounded income rows with right chevron
                items(incomeCategories.size) { index ->
                    val cat = incomeCategories[index]
                    val label = resolveCategoryLabel(cat, strings)
                    val monthTotal = monthlyTotalsByCategory[cat.id] ?: 0L
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable { selectedCategory = cat }
                            .testTag("category_row_${cat.id}"),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            CategoryIconBadge(
                                category = cat,
                                sizeDp = 36,
                                iconSizeDp = 18
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (cat.isArchived || monthTotal > 0L) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = buildString {
                                            if (monthTotal > 0L) {
                                                append(
                                                    if (isBn) "এই মাসে ${formatMoneyMinor(monthTotal, currencyMode)}"
                                                    else "${formatMoneyMinor(monthTotal, currencyMode)} this month"
                                                )
                                            }
                                            if (cat.isArchived) {
                                                if (isNotEmpty()) append(" · ")
                                                append(strings.archivedBadge)
                                            }
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Add custom category white pill button
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("add_custom_category_btn"),
                        shape = RoundedCornerShape(999.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.primary
                        )
                    ) {
                        Text(
                            text = "+ ${strings.addCustomCategory}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Footer matching screenshot
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isBn) {
                            "ডিফল্ট ক্যাটাগরিগুলো ইংরেজি ও বাংলা উভয় ভাষায় ব্যবহৃত হয়।"
                        } else {
                            "Default categories are shared by English and Bangla."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp)
                    )
                }
            }
        }
    }

    selectedCategory?.let { cat ->
        val label = resolveCategoryLabel(cat, strings)
        val isExpense = TransactionType.fromRaw(cat.type) == TransactionType.EXPENSE
        val total = monthlyTotalsByCategory[cat.id] ?: 0L
        AlertDialog(
            onDismissRequest = { selectedCategory = null },
            title = { Text(label) },
            text = {
                Text(
                    if (isBn) {
                        "এই মাসে মোট: ${formatMoneyMinor(total, currencyMode)}"
                    } else {
                        "Total this month: ${formatMoneyMinor(total, currencyMode)}"
                    }
                )
            },
            confirmButton = {
                if (!cat.isDefault) {
                    TextButton(
                        onClick = {
                            onToggleArchiveCategory(cat.id)
                            selectedCategory = null
                        }
                    ) {
                        Text(
                            if (cat.isArchived) {
                                if (isBn) "আর্কাইভ থেকে ফিরিয়ে আনুন" else "Restore category"
                            } else {
                                if (isBn) "আর্কাইভ করুন" else "Archive"
                            }
                        )
                    }
                } else if (isExpense) {
                    TextButton(
                        onClick = {
                            selectedCategory = null
                            onOpenBudgets()
                        }
                    ) {
                        Text(strings.navBudgets)
                    }
                } else {
                    TextButton(onClick = { selectedCategory = null }) {
                        Text(strings.save)
                    }
                }
            },
            dismissButton = {
                if (!cat.isDefault && isExpense) {
                    TextButton(
                        onClick = {
                            selectedCategory = null
                            onOpenBudgets()
                        }
                    ) {
                        Text(strings.navBudgets)
                    }
                } else {
                    TextButton(onClick = { selectedCategory = null }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }

    if (showAddDialog) {
        var catName by remember { mutableStateOf("") }
        var catType by remember { mutableStateOf(TransactionType.EXPENSE) }
        var selectedIcon by remember { mutableStateOf("category") }
        var selectedColor by remember { mutableLongStateOf(0xFF113D31L) }
        val iconChoices = listOf(
            "restaurant", "shopping_basket", "directions_bus", "school",
            "work", "laptop", "savings", "favorite"
        )
        val colorChoices = listOf(
            0xFF113D31L, 0xFFD4B46AL, 0xFF0369A1L, 0xFF6D28D9L, 0xFFA6402FL, 0xFF15803DL
        )

        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text(strings.addCustomCategory) },
            text = {
                Column {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = catType == TransactionType.EXPENSE,
                            onClick = { catType = TransactionType.EXPENSE },
                            label = { Text(strings.expenseLabel) }
                        )
                        FilterChip(
                            selected = catType == TransactionType.INCOME,
                            onClick = { catType = TransactionType.INCOME },
                            label = { Text(strings.incomeLabel) }
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = catName,
                        onValueChange = { if (it.length <= 40) catName = it },
                        label = { Text(strings.customCategoryName) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        iconChoices.forEach { iconKey ->
                            FilterChip(
                                selected = selectedIcon == iconKey,
                                onClick = { selectedIcon = iconKey },
                                label = {
                                    Icon(
                                        iconForCategoryKey(iconKey),
                                        contentDescription = iconKey,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        colorChoices.forEach { cHex ->
                            IconButton(
                                onClick = { selectedColor = cHex },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(Color(cHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (selectedColor == cHex) {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (catName.isNotBlank()) {
                            onAddCustomCategory(catName.trim(), catType, selectedIcon, selectedColor)
                            showAddDialog = false
                        }
                    }
                ) { Text(strings.save) }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) { Text(strings.cancel) }
            }
        )
    }
}
