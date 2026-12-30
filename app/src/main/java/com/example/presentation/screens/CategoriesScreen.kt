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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.example.presentation.components.HairlineDivider
import com.example.ui.theme.LocalArthoColors
import com.example.ui.theme.PureWhite

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    uiState: ArthoUiState,
    onBack: () -> Unit,
    onAddCustomCategory: (name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit,
    onUpdateCustomCategory: (categoryId: String, name: String, type: TransactionType, iconKey: String, colorHex: Long) -> Unit = { _, _, _, _, _ -> },
    onToggleArchiveCategory: (String) -> Unit,
    onDeleteCustomCategory: (String) -> Unit = {},
    onOpenBudgets: () -> Unit
) {
    BackHandler(onBack = onBack)

    val strings = LocalArthoStrings.current
    val semantic = LocalArthoColors.current
    val isBn = uiState.preferences.language == ArthoLanguage.BN
    val currencyMode = uiState.preferences.currencyDisplayMode

    var showAddDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showManageCustomSheet by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var pendingDeleteCategory by remember { mutableStateOf<CategoryEntity?>(null) }

    val monthlyTotalsByCategory = remember(uiState.monthTransactions) {
        val map = mutableMapOf<String, Long>()
        for (tx in uiState.monthTransactions) {
            map[tx.categoryId] = (map[tx.categoryId] ?: 0L) + tx.amountMinor
        }
        map
    }

    val allTimeCountByCategory = remember(uiState.allTransactions) {
        val map = mutableMapOf<String, Int>()
        for (tx in uiState.allTransactions) {
            if (tx.deletedAtMillis == null) {
                map[tx.categoryId] = (map[tx.categoryId] ?: 0) + 1
            }
        }
        map
    }

    val customCategories = remember(uiState.categories) {
        uiState.categories.filter { !it.isDefault }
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

                // Add custom category pill button + Manage/Delete custom categories button right below
                item {
                    Spacer(modifier = Modifier.height(4.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        if (customCategories.isNotEmpty()) {
                            OutlinedButton(
                                onClick = { showManageCustomSheet = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("manage_custom_categories_btn"),
                                shape = RoundedCornerShape(999.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = semantic.expenseText
                                ),
                                border = androidx.compose.foundation.BorderStroke(
                                    1.dp,
                                    semantic.expenseText.copy(alpha = 0.45f)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isBn) {
                                        "কাস্টম ক্যাটাগরি মুছুন বা ব্যবস্থাপনা (${customCategories.size})"
                                    } else {
                                        "Manage / Delete custom (${customCategories.size})"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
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
                if (isExpense) {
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
                TextButton(onClick = { selectedCategory = null }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    if (showManageCustomSheet) {
        val manageSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showManageCustomSheet = false },
            sheetState = manageSheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (isBn) "কাস্টম ক্যাটাগরি ব্যবস্থাপনা" else "Manage custom categories",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isBn) {
                        "পুরোনো হিসাব ঠিক রাখতে ব্যবহৃত ক্যাটাগরি আর্কাইভ করুন অথবা স্থায়ীভাবে মুছে ফেলুন।"
                    } else {
                        "Archive categories to keep past history intact, or permanently delete unused ones."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (customCategories.isEmpty()) {
                    Text(
                        text = if (isBn) "কোনো কাস্টম ক্যাটাগরি নেই।" else "No custom categories yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            customCategories.forEachIndexed { idx, cat ->
                                val label = resolveCategoryLabel(cat, strings)
                                val count = allTimeCountByCategory[cat.id] ?: 0
                                val typeLabel = if (TransactionType.fromRaw(cat.type) == TransactionType.EXPENSE) {
                                    strings.expenseLabel
                                } else {
                                    strings.incomeLabel
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CategoryIconBadge(
                                        category = cat,
                                        sizeDp = 38,
                                        iconSizeDp = 19
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = buildString {
                                                append(typeLabel)
                                                append(" · ")
                                                append(
                                                    if (isBn) "$count টি লেনদেন"
                                                    else "$count ${if (count == 1) "entry" else "entries"}"
                                                )
                                                if (cat.isArchived) {
                                                    append(" · ")
                                                    append(strings.archivedBadge)
                                                }
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            editingCategory = cat
                                            showAddDialog = true
                                        },
                                        modifier = Modifier.testTag("manage_edit_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Edit,
                                            contentDescription = if (isBn) "সম্পাদনা" else "Edit",
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleArchiveCategory(cat.id) },
                                        modifier = Modifier.testTag("manage_archive_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = if (cat.isArchived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                                            contentDescription = if (cat.isArchived) "Restore" else "Archive",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { pendingDeleteCategory = cat },
                                        modifier = Modifier.testTag("manage_delete_${cat.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = strings.delete,
                                            tint = semantic.expenseText
                                        )
                                    }
                                }
                                if (idx < customCategories.lastIndex) {
                                    HairlineDivider(modifier = Modifier.padding(horizontal = 14.dp))
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }

    pendingDeleteCategory?.let { cat ->
        val label = resolveCategoryLabel(cat, strings)
        val count = allTimeCountByCategory[cat.id] ?: 0
        AlertDialog(
            onDismissRequest = { pendingDeleteCategory = null },
            title = {
                Text(
                    if (isBn) "'$label' মুছে ফেলবেন?" else "Delete \"$label\"?"
                )
            },
            text = {
                Text(
                    if (count > 0) {
                        if (isBn) {
                            "এই ক্যাটাগরিটি $count টি লেনদেনে ব্যবহৃত হয়েছে। আর্কাইভ করলে পুরোনো হিসাব ঠিক থাকবে, আর মুছে ফেললে পুরোনো লেনদেন থেকে ক্যাটাগরির নাম হারিয়ে যাবে।"
                        } else {
                            "This category is used in $count ${if (count == 1) "transaction" else "transactions"}. Archiving keeps your past history accurate, while deleting removes it from past entries."
                        }
                    } else {
                        if (isBn) {
                            "এই ক্যাটাগরিতে কোনো লেনদেন নেই। এটি স্থায়ীভাবে মুছে ফেলা হবে।"
                        } else {
                            "This category has no transactions and will be permanently deleted."
                        }
                    }
                )
            },
            confirmButton = {
                if (count > 0 && !cat.isArchived) {
                    TextButton(
                        onClick = {
                            onToggleArchiveCategory(cat.id)
                            pendingDeleteCategory = null
                        }
                    ) {
                        Text(if (isBn) "আর্কাইভ করুন" else "Archive instead")
                    }
                } else {
                    TextButton(
                        onClick = {
                            onDeleteCustomCategory(cat.id)
                            pendingDeleteCategory = null
                        },
                        modifier = Modifier.testTag("confirm_delete_category_btn")
                    ) {
                        Text(strings.delete, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                Row {
                    if (count > 0 && !cat.isArchived) {
                        TextButton(
                            onClick = {
                                onDeleteCustomCategory(cat.id)
                                pendingDeleteCategory = null
                            },
                            modifier = Modifier.testTag("confirm_delete_category_btn")
                        ) {
                            Text(strings.delete, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    TextButton(onClick = { pendingDeleteCategory = null }) {
                        Text(strings.cancel)
                    }
                }
            }
        )
    }

    if (showAddDialog) {
        val editing = editingCategory
        var catName by remember(editing?.id) { mutableStateOf(editing?.customName ?: "") }
        var catType by remember(editing?.id) {
            mutableStateOf(
                editing?.let { TransactionType.fromRaw(it.type) } ?: TransactionType.EXPENSE
            )
        }
        var selectedIcon by remember(editing?.id) { mutableStateOf(editing?.iconKey ?: "local_cafe") }
        var selectedColor by remember(editing?.id) { mutableLongStateOf(editing?.colorHex ?: 0xFF113D31L) }
        val iconChoices = listOf(
            "local_cafe", "restaurant", "shopping_basket", "shopping_bag",
            "checkroom", "home", "bolt", "wifi",
            "smartphone", "directions_bus", "directions_car", "local_gas_station",
            "flight", "medical_services", "fitness_center", "favorite",
            "volunteer_activism", "child_care", "pets", "school",
            "menu_book", "build", "subscriptions", "work",
            "laptop", "storefront", "payments", "savings",
            "trending_up", "card_giftcard"
        )
        val colorChoices = listOf(
            0xFF113D31L, 0xFFD4B46AL, 0xFF0369A1L, 0xFF6D28D9L,
            0xFFA6402FL, 0xFF15803DL, 0xFFC2410CL, 0xFF475569L
        )

        val addSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = {
                showAddDialog = false
                editingCategory = null
            },
            sheetState = addSheetState,
            contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
            modifier = Modifier.statusBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editing != null) {
                        if (isBn) "কাস্টম ক্যাটাগরি সম্পাদনা" else "Edit custom category"
                    } else {
                        strings.addCustomCategory
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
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
                OutlinedTextField(
                    value = catName,
                    onValueChange = { if (it.length <= 40) catName = it },
                    label = { Text(strings.customCategoryName) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (isBn) "আইকন বাছাই করুন" else "Choose an icon",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    iconChoices.forEach { iconKey ->
                        val isSelected = selectedIcon == iconKey
                        Surface(
                            onClick = { selectedIcon = iconKey },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) {
                                Color(selectedColor).copy(alpha = 0.16f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            border = if (isSelected) {
                                androidx.compose.foundation.BorderStroke(1.5.dp, Color(selectedColor))
                            } else null,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(48.dp)
                                .testTag("custom_cat_icon_$iconKey")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = iconForCategoryKey(iconKey),
                                    contentDescription = iconKey,
                                    tint = if (isSelected) Color(selectedColor) else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
                Text(
                    text = if (isBn) "রঙ বাছাই করুন" else "Choose a color",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    colorChoices.forEach { cHex ->
                        IconButton(
                            onClick = { selectedColor = cHex },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(cHex)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (selectedColor == cHex) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(PureWhite)
                                    )
                                }
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        if (catName.isNotBlank()) {
                            if (editing != null) {
                                onUpdateCustomCategory(
                                    editing.id,
                                    catName.trim(),
                                    catType,
                                    selectedIcon,
                                    selectedColor
                                )
                            } else {
                                onAddCustomCategory(catName.trim(), catType, selectedIcon, selectedColor)
                            }
                            showAddDialog = false
                            editingCategory = null
                        }
                    },
                    enabled = catName.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = semantic.heroStart,
                        contentColor = PureWhite
                    ),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("save_custom_category_btn")
                ) {
                    Text(strings.save, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}
