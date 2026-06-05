package com.fini.presentation.categories

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.Category
import com.fini.domain.model.NeedType
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import com.fini.presentation.theme.GlassScreenHeader
import kotlinx.coroutines.launch

private val EMOJI_LIST = listOf(
    "🍔", "🍕", "🍜", "🍱", "☕", "🍺", "🍽️",
    "🚗", "🚌", "🚇", "✈️", "🚕", "⛽",
    "🏠", "🏥", "🛍️", "🎬", "🎮", "🎵", "🎓",
    "💡", "📱", "🖥️", "🔌", "🚿", "⚡",
    "💊", "🏋️", "🐕", "🌊", "🎁", "👕", "🧴",
    "💰", "📈", "🏦", "💸", "📚", "🛒", "🧾",
)

private val PRESET_COLORS = listOf(
    "#FF7043", "#42A5F5", "#AB47BC", "#26C6DA",
    "#EF5350", "#4CAF50", "#FFA726", "#26A69A",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(viewModel: CategoriesViewModel = hiltViewModel()) {
    val categories by viewModel.categories.collectAsState()
    val usedIds by viewModel.usedCategoryIds.collectAsState()

    var showAddSheet by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddSheet = true },
                containerColor = FiniGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add category")
            }
        },
        containerColor = Color.Transparent,
    ) { padding ->
        if (categories.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No categories yet.\nTap + to add one.", color = MaterialTheme.colorScheme.onSurface.copy(0.5f), fontSize = 15.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(categories, key = { it.id }) { cat ->
                    CategoryRow(
                        category = cat,
                        onEdit = { editingCategory = cat },
                        onDelete = { viewModel.delete(cat) },
                        isUsed = usedIds.contains(cat.id),
                        snackbarHostState = snackbarHostState,
                    )
                }
                item { Spacer(Modifier.height(80.dp)) }
            }
        }
    }

    if (showAddSheet) {
        CategorySheet(
            initial = null,
            onDismiss = { showAddSheet = false },
            onSave = { name, icon, color, needType, budget ->
                viewModel.add(name, icon, color, needType, budget)
                showAddSheet = false
            }
        )
    }

    editingCategory?.let { cat ->
        CategorySheet(
            initial = cat,
            onDismiss = { editingCategory = null },
            onSave = { name, icon, color, needType, budget ->
                viewModel.update(cat.copy(name = name, icon = icon, colorHex = color, needType = needType, monthlyBudget = budget))
                editingCategory = null
            }
        )
    }
}

@Composable
private fun CategoryRow(
    category: Category,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    isUsed: Boolean,
    snackbarHostState: SnackbarHostState,
) {
    val scope = rememberCoroutineScope()
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        color = parseColor(category.colorHex).copy(alpha = 0.15f),
                        shape = CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(category.icon, fontSize = 20.sp)
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(category.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                NeedTypeBadge(category.needType)
            }
            category.monthlyBudget?.let { budget ->
                Text(
                    "₹${budget.toLong()}",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                )
                Spacer(Modifier.width(8.dp))
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(18.dp))
            }
            IconButton(
                onClick = {
                    if (isUsed) {
                        scope.launch {
                            snackbarHostState.showSnackbar("Category in use — reassign transactions first")
                        }
                    } else {
                        onDelete()
                    }
                }
            ) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete",
                    tint = if (isUsed) MaterialTheme.colorScheme.onSurface.copy(0.3f)
                           else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun NeedTypeBadge(needType: NeedType) {
    val (label, color) = when (needType) {
        NeedType.NEED -> "Need" to Color(0xFF42A5F5)
        NeedType.WANT -> "Want" to Color(0xFFFFA726)
        NeedType.SAVINGS -> "Savings" to Color(0xFF4CAF50)
    }
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = color.copy(alpha = 0.15f),
        modifier = Modifier.padding(top = 2.dp),
    ) {
        Text(label, fontSize = 10.sp, color = color, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySheet(
    initial: Category?,
    onDismiss: () -> Unit,
    onSave: (name: String, icon: String, colorHex: String, needType: NeedType, budget: Double?) -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var selectedIcon by remember { mutableStateOf(initial?.icon ?: "") }
    var selectedColor by remember { mutableStateOf(initial?.colorHex ?: PRESET_COLORS.first()) }
    var needType by remember { mutableStateOf(initial?.needType ?: NeedType.WANT) }
    var budgetText by remember { mutableStateOf(initial?.monthlyBudget?.let { it.toLong().toString() } ?: "") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            GlassScreenHeader(
                title = if (initial == null) "New Category" else "Edit Category",
                subtitle = "Choose the icon, type, color, and monthly budget",
            )

            // Emoji picker
            Text("Icon", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
            EmojiPicker(selected = selectedIcon, onSelect = { selectedIcon = it })

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Category name") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            // NeedType selector
            Text("Type", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NeedType.entries.forEach { nt ->
                    GlassFilterChip(
                        selected = needType == nt,
                        onClick = { needType = nt },
                        label = nt.name.lowercase().replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Color picker
            Text("Color", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PRESET_COLORS.forEach { hex ->
                    val c = parseColor(hex)
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .background(c, CircleShape)
                            .border(
                                width = if (selectedColor == hex) 3.dp else 0.dp,
                                color = MaterialTheme.colorScheme.onSurface,
                                shape = CircleShape,
                            )
                            .clickable { selectedColor = hex }
                    )
                }
            }

            OutlinedTextField(
                value = budgetText,
                onValueChange = { if (it.matches(Regex("""^\d*$"""))) budgetText = it },
                label = { Text("Monthly budget ₹ (optional)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(
                onClick = {
                    if (name.isNotBlank() && selectedIcon.isNotEmpty()) {
                        onSave(name.trim(), selectedIcon, selectedColor, needType, budgetText.toDoubleOrNull())
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = name.isNotBlank() && selectedIcon.isNotEmpty(),
            ) {
                Text("Save")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EmojiPicker(selected: String, onSelect: (String) -> Unit) {
    val rows = EMOJI_LIST.chunked(7)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        rows.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                row.forEach { emoji ->
                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable { onSelect(emoji) },
                        shape = RoundedCornerShape(8.dp),
                        color = if (selected == emoji)
                            MaterialTheme.colorScheme.primaryContainer
                        else
                            MaterialTheme.colorScheme.surface,
                        tonalElevation = if (selected == emoji) 4.dp else 0.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }
    }
}

private fun parseColor(hex: String): Color {
    return try {
        Color(android.graphics.Color.parseColor(hex))
    } catch (e: Exception) {
        Color(0xFF757575)
    }
}
