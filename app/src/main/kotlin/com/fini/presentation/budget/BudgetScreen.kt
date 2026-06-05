package com.fini.presentation.budget

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.FiniNumberTextStyle
import com.fini.presentation.theme.GlassScreenHeader
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.BudgetStatus
import com.fini.domain.model.Category
import com.fini.presentation.theme.BudgetOkGreen
import com.fini.presentation.theme.BudgetOverRed
import com.fini.presentation.theme.BudgetWarnAmber
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetScreen(
    viewModel: BudgetViewModel = hiltViewModel(),
    onDismiss: () -> Unit = {},
) {
    val statuses by viewModel.budgetStatuses.collectAsState()
    val categories by viewModel.categories.collectAsState()

    val cal = Calendar.getInstance()
    val monthLabel = java.text.SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(cal.time)

    var showSetBudgetSheet by remember { mutableStateOf(false) }
    var editingStatus by remember { mutableStateOf<BudgetStatus?>(null) }

    // Categories that don't have a budget yet
    val budgetedCategoryIds = statuses.map { it.category.id }.toSet()
    val unbudgetedCategories = categories.filter { it.id !in budgetedCategoryIds }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showSetBudgetSheet = true },
                containerColor = FiniGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(Icons.Default.Add, contentDescription = "Set budget")
            }
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close")
                    }
                    GlassScreenHeader(
                        title = "Budget",
                        subtitle = monthLabel,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            if (statuses.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(top = 48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "No budgets set.\nTap + to add a spending limit.",
                            color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                            fontSize = 15.sp,
                        )
                    }
                }
            } else {
                // Summary chip
                item {
                    val totalBudget = statuses.sumOf { it.budget.limitAmount }
                    val totalSpent = statuses.sumOf { it.budget.spentAmount }
                    val overallPct = if (totalBudget > 0) totalSpent / totalBudget else 0.0
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
                        Row(
                            modifier = Modifier.padding(18.dp).fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column {
                                Text("Total Spent", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                Text(formatRupees(totalSpent), fontWeight = FontWeight.Bold, fontSize = 20.sp, style = FiniNumberTextStyle)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Total Budget", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                                Text(formatRupees(totalBudget), fontWeight = FontWeight.Bold, fontSize = 20.sp, color = FiniGold, style = FiniNumberTextStyle)
                            }
                        }
                        LinearProgressIndicator(
                            progress = { overallPct.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth().height(5.dp),
                            color = when {
                                overallPct > 1.0 -> BudgetOverRed
                                overallPct > 0.8 -> BudgetWarnAmber
                                else -> BudgetOkGreen
                            },
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        )
                    }
                }

                items(statuses, key = { it.budget.id }) { status ->
                    BudgetProgressCard(
                        status = status,
                        onEdit = { editingStatus = status },
                        onDelete = { viewModel.deleteBudget(status) },
                    )
                }
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }

    if (showSetBudgetSheet) {
        SetBudgetSheet(
            categories = unbudgetedCategories,
            preselectedCategory = null,
            onDismiss = { showSetBudgetSheet = false },
            onSave = { categoryId, limit ->
                viewModel.setBudget(categoryId, limit)
                showSetBudgetSheet = false
            }
        )
    }

    editingStatus?.let { status ->
        SetBudgetSheet(
            categories = listOf(status.category),
            preselectedCategory = status.category,
            onDismiss = { editingStatus = null },
            onSave = { categoryId, limit ->
                viewModel.setBudget(categoryId, limit)
                editingStatus = null
            }
        )
    }
}

@Composable
private fun BudgetProgressCard(
    status: BudgetStatus,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val progress = status.budget.percentUsed.toFloat().coerceIn(0f, 1f)
    val progressColor = when {
        status.budget.isOverBudget -> BudgetOverRed
        status.budget.percentUsed > 0.8 -> BudgetWarnAmber
        else -> BudgetOkGreen
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 16.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = progressColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(12.dp),
                ) {
                    Text(status.category.icon, fontSize = 20.sp, modifier = Modifier.padding(9.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(status.category.name, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                    Text(
                        if (status.budget.isOverBudget)
                            "Over by ${formatRupees(kotlin.math.abs(status.budget.remaining))}"
                        else
                            "${formatRupees(status.budget.remaining)} remaining",
                        fontSize = 12.sp,
                        color = progressColor,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Add, "Edit", modifier = Modifier.size(16.dp))
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Delete, "Delete",
                        tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.onSurface.copy(0.1f),
            )

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatRupees(status.budget.spentAmount), fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.7f), style = FiniNumberTextStyle)
                Text(
                    "${(status.budget.percentUsed * 100).toInt()}%",
                    fontSize = 13.sp,
                    color = progressColor,
                    fontWeight = FontWeight.Medium,
                )
                Text(formatRupees(status.budget.limitAmount), fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.7f), style = FiniNumberTextStyle)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SetBudgetSheet(
    categories: List<Category>,
    preselectedCategory: Category?,
    onDismiss: () -> Unit,
    onSave: (categoryId: String, limit: Double) -> Unit,
) {
    var selectedCategoryId by remember { mutableStateOf(preselectedCategory?.id ?: categories.firstOrNull()?.id ?: "") }
    var limitText by remember { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }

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
            GlassScreenHeader(title = "Set Monthly Budget", subtitle = "Choose a category and spending limit")

            if (categories.size > 1) {
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = it }) {
                    val selectedCat = categories.find { it.id == selectedCategoryId }
                    OutlinedTextField(
                        value = selectedCat?.let { "${it.icon} ${it.name}" } ?: "Select category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        categories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text("${cat.icon} ${cat.name}") },
                                onClick = { selectedCategoryId = cat.id; expanded = false },
                            )
                        }
                    }
                }
            } else {
                val cat = categories.firstOrNull()
                if (cat != null) {
                    Text("${cat.icon} ${cat.name}", fontWeight = FontWeight.Medium, fontSize = 16.sp)
                }
            }

            OutlinedTextField(
                value = limitText,
                onValueChange = { if (it.matches(Regex("""^\d*\.?\d{0,2}$"""))) limitText = it },
                label = { Text("Monthly limit (₹)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
            )

            Button(
                onClick = {
                    val limit = limitText.toDoubleOrNull()
                    if (limit != null && limit > 0 && selectedCategoryId.isNotEmpty()) {
                        onSave(selectedCategoryId, limit)
                    }
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                enabled = limitText.toDoubleOrNull()?.let { it > 0 } == true && selectedCategoryId.isNotEmpty(),
            ) {
                Text("Save Budget")
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun formatRupees(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(amount)
