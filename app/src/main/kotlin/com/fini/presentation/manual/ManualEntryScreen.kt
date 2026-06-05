package com.fini.presentation.manual

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.TransactionType
import com.fini.presentation.richtext.FormattingToolbar
import com.fini.presentation.richtext.RichTextEditor
import com.fini.presentation.richtext.RichTextState
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.DebitRed
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManualEntryScreen(viewModel: ManualEntryViewModel = hiltViewModel()) {
    val categories by viewModel.categories.collectAsState()

    var amount by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(TransactionType.DEBIT) }
    var selectedCategoryId by remember { mutableStateOf("") }
    var merchant by remember { mutableStateOf("") }
    val descState = remember { RichTextState() }
    var dateMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedColor by remember { mutableStateOf<Int?>(null) }
    var saved by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = dateMs)

    LaunchedEffect(categories) {
        if (selectedCategoryId.isEmpty() && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TransactionType.entries.forEach { transactionType ->
                        GlassFilterChip(
                            selected = type == transactionType,
                            onClick = { type = transactionType },
                            label = if (transactionType == TransactionType.DEBIT) "Debit" else "Credit",
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                OutlinedTextField(
                    value = amount,
                    onValueChange = { if (it.matches(Regex("""^\d*\.?\d{0,2}$"""))) amount = it },
                    label = { Text("Amount (₹)") },
                    prefix = {
                        Text(
                            if (type == TransactionType.DEBIT) "-" else "+",
                            color = if (type == TransactionType.DEBIT) DebitRed else CreditGreen,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                OutlinedTextField(
                    value = merchant,
                    onValueChange = { merchant = it },
                    label = { Text("Merchant / Payee") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )

                ExposedDropdownMenuBox(
                    expanded = categoryExpanded,
                    onExpandedChange = { categoryExpanded = it },
                ) {
                    OutlinedTextField(
                        value = categories.find { it.id == selectedCategoryId }
                            ?.let { "${it.icon} ${it.name}" } ?: "Select category",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Category") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                        leadingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
                    )
                    ExposedDropdownMenu(
                        expanded = categoryExpanded,
                        onDismissRequest = { categoryExpanded = false },
                    ) {
                        categories.forEach { category ->
                            DropdownMenuItem(
                                text = { Text("${category.icon} ${category.name}") },
                                onClick = {
                                    selectedCategoryId = category.id
                                    categoryExpanded = false
                                },
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Note (optional)",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    )
                    FormattingToolbar(richTextState = descState, modifier = Modifier.fillMaxWidth())
                    RichTextEditor(
                        richTextState = descState,
                        placeholder = "Add a rich note — bold, italic, bullets…",
                        minHeight = 84.dp,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val dateLabel = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(dateMs))
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Default.CalendarToday, contentDescription = null, modifier = Modifier.height(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Date: $dateLabel")
                }

                ColorTagPicker(
                    selected = selectedColor,
                    onSelect = { selectedColor = it },
                )
            }
        }

        if (saved) {
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = CreditGreen,
                    )
                    Text(
                        "Transaction saved successfully",
                        color = CreditGreen,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }
        }

        Button(
            onClick = {
                val amountDouble = amount.toDoubleOrNull() ?: return@Button
                if (amountDouble <= 0 || merchant.isBlank() || selectedCategoryId.isEmpty()) return@Button
                viewModel.save(amountDouble, type, selectedCategoryId, merchant, descState.toMarkdown(), dateMs, selectedColor)
                amount = ""
                merchant = ""
                descState.setFromMarkdown("")
                selectedColor = null
                saved = true
            },
            modifier = Modifier.fillMaxWidth().height(56.dp),
            enabled = amount.toDoubleOrNull()?.let { it > 0 } == true && merchant.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = FiniGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            Text("Save Transaction", fontSize = 16.sp)
        }
    }

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { dateMs = it }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
            colors = DatePickerDefaults.colors(
                containerColor = MaterialTheme.colorScheme.surface,
            ),
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

/** Shared transaction colour-tag palette (ARGB ints). Used by ManualEntry + History. */
val TransactionTagColors: List<Color> = listOf(
    Color(0xFFE53935), // red
    Color(0xFFFB8C00), // orange
    Color(0xFFD4AF37), // gold
    Color(0xFF43A047), // green
    Color(0xFF00897B), // teal
    Color(0xFF4AA3DF), // blue
    Color(0xFF8B5CF6), // violet
)

@Composable
private fun ColorTagPicker(selected: Int?, onSelect: (Int?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "Colour tag (optional)",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            // "None" swatch
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (selected == null) 2.dp else 1.dp,
                        color = if (selected == null) FiniGold
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.3f),
                        shape = CircleShape,
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center,
            ) {
                Text("∅", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f))
            }
            TransactionTagColors.forEach { color ->
                val argb = color.toArgb()
                val isSel = selected == argb
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (isSel) 2.dp else 0.dp,
                            color = if (isSel) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                            shape = CircleShape,
                        )
                        .clickable { onSelect(argb) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSel) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = "selected",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
