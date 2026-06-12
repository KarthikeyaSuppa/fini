package com.fini.presentation.history

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.data.sms.SmsDedup
import com.fini.data.sms.SmsParser
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionType
import com.fini.presentation.richtext.MarkdownParser
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.DebitRed
import com.fini.presentation.theme.FiniNumberTextStyle
import com.fini.presentation.theme.GlassBadge
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import com.fini.presentation.theme.GlassScreenHeader
import com.fini.presentation.theme.SectionEyebrow
import kotlinx.coroutines.launch
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    viewModel: HistoryViewModel = hiltViewModel(),
    onNavigateToDashboard: () -> Unit = {},
    onNavigateToChat: (Transaction) -> Unit = {},
) {
    val transactions by viewModel.transactions.collectAsState()
    val incompleteTransactions by viewModel.incompleteTransactions.collectAsState()
    val filter by viewModel.filter.collectAsState()
    val query by viewModel.searchQuery.collectAsState()
    val undoBuffer by viewModel.undoBuffer.collectAsState()
    val categoryMap by viewModel.categoryMap.collectAsState()
    var selectedTransaction by remember { mutableStateOf<Transaction?>(null) }
    var showIncompleteSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(undoBuffer) {
        undoBuffer ?: return@LaunchedEffect
        scope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Transaction deleted",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.undoDelete()
            }
        }
    }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        snackbarHost = {
            SnackbarHost(snackbarHostState) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                    actionColor = MaterialTheme.colorScheme.inversePrimary,
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateToDashboard) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back to Dashboard",
                        tint = MaterialTheme.colorScheme.onSurface,
                    )
                }
                GlassScreenHeader(
                    title = "Transactions",
                    subtitle = "${transactions.size} item${if (transactions.size == 1) "" else "s"} in view",
                    modifier = Modifier.weight(1f),
                )
            }

            // Glass search bar — 48dp tall, 24dp radius
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::setSearchQuery,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                placeholder = { Text("Search merchants, notes…", fontSize = 14.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f),
                    focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                    unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                ),
            )

            androidx.compose.foundation.layout.Spacer(Modifier.height(8.dp))

            FilterRow(currentFilter = filter, onFilterChange = viewModel::setFilter)

            Spacer(Modifier.height(10.dp))

            // Amber unverified banner
            if (incompleteTransactions.isNotEmpty()) {
                UnverifiedBanner(
                    count = incompleteTransactions.size,
                    onClick = { showIncompleteSheet = true },
                )
                Spacer(Modifier.height(8.dp))
            }

            if (transactions.isEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = if (query.isNotBlank()) "No results for \"$query\"" else "No transactions here",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        textAlign = TextAlign.Center,
                    )
                    Text(
                        text = if (query.isNotBlank()) {
                            "Try a different search term"
                        } else if (filter.name != "All") {
                            "No ${filter.name.lowercase()} transactions found"
                        } else {
                            "SMS transactions will appear here automatically.\nTap Add in the dock to log one manually."
                        },
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                        textAlign = TextAlign.Center,
                        lineHeight = 20.sp,
                    )
                }
            } else {
                val grouped = transactions.groupBy { dayKey(it.date) }
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 96.dp),
                ) {
                    grouped.forEach { (dayKey, dayTransactions) ->
                        item {
                            SectionEyebrow(
                                text = dayKey,
                                modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp),
                            )
                        }
                        items(dayTransactions, key = { it.id }) { txn ->
                            val dismissState = rememberSwipeToDismissBoxState(
                                confirmValueChange = { value ->
                                    if (value == SwipeToDismissBoxValue.StartToEnd) {
                                        viewModel.deleteWithUndo(txn)
                                        true
                                    } else {
                                        false
                                    }
                                },
                            )
                            SwipeToDismissBox(
                                state = dismissState,
                                backgroundContent = {
                                    val revealed = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                if (revealed) {
                                                    MaterialTheme.colorScheme.errorContainer
                                                } else {
                                                    androidx.compose.ui.graphics.Color.Transparent
                                                },
                                                RoundedCornerShape(14.dp),
                                            )
                                            .padding(start = 20.dp),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        if (revealed) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "Delete",
                                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                },
                                enableDismissFromEndToStart = false,
                            ) {
                                TransactionCard(txn, categoryMap = categoryMap, onClick = { selectedTransaction = txn })
                            }
                        }
                    }
                }
            }
        }
    }

    selectedTransaction?.let { txn ->
        ModalBottomSheet(onDismissRequest = { selectedTransaction = null }) {
            TransactionDetailSheet(
                transaction = txn,
                categories = categoryMap.values.toList(),
                onSave = { updated ->
                    viewModel.updateTransaction(updated)
                    selectedTransaction = null
                },
            )
        }
    }

    if (showIncompleteSheet && incompleteTransactions.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showIncompleteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            IncompleteTransactionsSheet(
                transactions = incompleteTransactions,
                onTransactionClick = { txn ->
                    showIncompleteSheet = false
                    onNavigateToChat(txn)
                },
            )
        }
    }
}

@Composable
internal fun IncompleteTransactionsSheet(
    transactions: List<Transaction>,
    onTransactionClick: (Transaction) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text("Transactions needing info", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Text(
            "${transactions.size} transaction${if (transactions.size != 1) "s" else ""} with missing details",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
            modifier = Modifier.padding(bottom = 16.dp, top = 2.dp),
        )
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp),
        ) {
            items(transactions, key = { it.id }) { txn ->
                IncompleteTransactionItem(transaction = txn, onClick = { onTransactionClick(txn) })
            }
        }
    }
}

@Composable
internal fun IncompleteTransactionItem(
    transaction: Transaction,
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        cornerRadius = 12.dp,
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (transaction.merchant.equals("Unknown", ignoreCase = true)) {
                            "Unknown merchant"
                        } else {
                            transaction.merchant
                        },
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (transaction.merchant.equals("Unknown", ignoreCase = true)) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                            .format(Date(transaction.date)),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
                    )
                }
                Text(
                    text = "${if (transaction.type == TransactionType.DEBIT) "-" else "+"}${formatRupees(transaction.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (transaction.type == TransactionType.DEBIT) DebitRed else CreditGreen,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (transaction.merchant.equals("Unknown", ignoreCase = true)) {
                    MissingChip("Unknown merchant")
                }
                if (transaction.source == com.fini.domain.model.TransactionSource.SMS && transaction.description.isBlank()) {
                    MissingChip("No description")
                }
                if (transaction.source == com.fini.domain.model.TransactionSource.SMS &&
                    transaction.category.equals("other", ignoreCase = true)
                ) {
                    MissingChip("Uncategorized")
                }
            }
            Text(
                "Tap to fill in with assistant",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.primary.copy(0.7f),
            )
        }
    }
}

@Composable
private fun MissingChip(label: String) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(0.6f),
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
        )
    }
}

@Composable
private fun FilterRow(currentFilter: HistoryFilter, onFilterChange: (HistoryFilter) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HistoryFilter.entries.forEach { filter ->
            GlassFilterChip(
                selected = currentFilter == filter,
                onClick = { onFilterChange(filter) },
                label = filter.name.lowercase().replaceFirstChar { it.uppercase() },
            )
        }
    }
}

@Composable
private fun TransactionCard(
    transaction: Transaction,
    categoryMap: Map<String, com.fini.domain.model.Category> = emptyMap(),
    onClick: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        cornerRadius = 22.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            transaction.color?.let { c ->
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(38.dp)
                        .background(androidx.compose.ui.graphics.Color(c), RoundedCornerShape(2.dp)),
                )
                Spacer(Modifier.width(10.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.merchant.ifBlank { transaction.category },
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(5.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val typeLabel = if (transaction.type == TransactionType.DEBIT) "Sent" else "Received"
                    val typeColor = if (transaction.type == TransactionType.DEBIT) DebitRed else CreditGreen
                    GlassBadge(text = typeLabel, color = typeColor)
                    if (transaction.category.isNotBlank()) {
                        val catName = categoryMap[transaction.category]?.name
                            ?: transaction.category.substringBefore("_").replaceFirstChar { it.uppercase() }
                        GlassBadge(
                            text = catName,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
                if (transaction.description.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        MarkdownParser.parseToAnnotatedString(transaction.description),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = if (!transaction.isVerified) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                        },
                    )
                } else if (!transaction.isVerified) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Needs review",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            val sign = if (transaction.type == TransactionType.DEBIT) "-" else "+"
            val color = if (transaction.type == TransactionType.DEBIT) DebitRed else CreditGreen
            Text(
                text = "$sign${formatRupees(transaction.amount)}",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = color,
                style = FiniNumberTextStyle,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun TransactionDetailSheet(
    transaction: Transaction,
    categories: List<com.fini.domain.model.Category>,
    onSave: (Transaction) -> Unit,
) {
    var editing by remember { mutableStateOf(false) }
    if (editing) {
        TransactionEditForm(
            transaction = transaction,
            categories = categories,
            onCancel = { editing = false },
            onSave = onSave,
        )
        return
    }
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassScreenHeader(
                title = transaction.merchant.ifBlank { "Transaction" },
                subtitle = dateTimeFormat.format(Date(transaction.date)),
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = { editing = true }) {
                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Edit")
            }
        }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailRow("Amount", "${if (transaction.type == TransactionType.DEBIT) "-" else "+"}${formatRupees(transaction.amount)}")
                DetailRow("Flow", if (transaction.type == TransactionType.DEBIT) "Debit" else "Credit")
                DetailRow("Category", transaction.category.replaceFirstChar { it.uppercase() })
                DetailRow("Source", transaction.source.name.lowercase().replaceFirstChar { it.uppercase() })
                transaction.balance?.let { DetailRow("Balance after", formatRupees(it)) }
                transaction.rawSmsAddress?.let { DetailRow("Sender", it) }
                transaction.smsBody?.let { body ->
                    SmsParser.extractReference(body)?.let { DetailRow("Ref No", it) }
                }
                if (transaction.description.isNotBlank()) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Note", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
                        Text(
                            MarkdownParser.parseToAnnotatedString(transaction.description),
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (!transaction.isVerified) DetailRow("Status", "Needs review")
            }
        }

        // Source SMS + any additional SMS the dedup merged into this transaction.
        transaction.smsBody?.let { body ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Source SMS", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
                    Text(
                        body,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                    )
                    val merged = SmsDedup.mergedBodies(transaction.additionalSmsData)
                    if (merged.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(0.08f))
                        Text(
                            "Merged duplicates (${merged.size}) — other SMS describing this same payment",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f),
                        )
                        merged.forEach { extra ->
                            Text(
                                extra,
                                fontSize = 11.sp,
                                lineHeight = 16.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun TransactionEditForm(
    transaction: Transaction,
    categories: List<com.fini.domain.model.Category>,
    onCancel: () -> Unit,
    onSave: (Transaction) -> Unit,
) {
    var merchant by remember { mutableStateOf(transaction.merchant) }
    var description by remember { mutableStateOf(transaction.description) }
    var categoryId by remember { mutableStateOf(transaction.category) }

    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassScreenHeader(
            title = "Edit transaction",
            subtitle = dateTimeFormat.format(Date(transaction.date)),
        )

        OutlinedTextField(
            value = merchant,
            onValueChange = { merchant = it },
            label = { Text("Merchant") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Text("Category", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            categories.forEach { cat ->
                GlassFilterChip(
                    selected = categoryId == cat.id,
                    onClick = { categoryId = cat.id },
                    label = cat.name,
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Note") },
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            TextButton(onClick = onCancel, modifier = Modifier.weight(1f)) {
                Text("Cancel")
            }
            Button(
                onClick = {
                    onSave(
                        transaction.copy(
                            merchant = merchant,
                            category = categoryId,
                            description = description,
                            isVerified = true,
                        ),
                    )
                },
                modifier = Modifier.weight(1f),
            ) {
                Text("Save")
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.58f))
        Text(
            value,
            modifier = Modifier.weight(1f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun UnverifiedBanner(count: Int, onClick: () -> Unit) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp)
    Box(
        modifier = androidx.compose.ui.Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(
                        com.fini.presentation.theme.FiniAmberWarm.copy(alpha = 0.14f),
                        com.fini.presentation.theme.FiniAmberWarm.copy(alpha = 0.06f),
                    ),
                ),
            )
            .border(
                1.dp,
                com.fini.presentation.theme.FiniAmberWarm.copy(alpha = 0.30f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = androidx.compose.ui.Modifier
                    .size(36.dp)
                    .clip(androidx.compose.foundation.shape.CircleShape)
                    .background(com.fini.presentation.theme.FiniAmberWarm.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    tint = com.fini.presentation.theme.FiniAmberWarm,
                    modifier = androidx.compose.ui.Modifier.size(18.dp),
                )
            }
            Column(modifier = androidx.compose.ui.Modifier.weight(1f)) {
                Text(
                    "$count incomplete transaction${if (count != 1) "s" else ""}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = com.fini.presentation.theme.FiniAmberWarm,
                )
                Text(
                    "Tap to review and fill in details",
                    fontSize = 12.sp,
                    color = com.fini.presentation.theme.FiniAmberWarm.copy(alpha = 0.70f),
                )
            }
            Icon(
                androidx.compose.material.icons.Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = null,
                tint = com.fini.presentation.theme.FiniAmberWarm.copy(0.70f),
                modifier = androidx.compose.ui.Modifier.size(16.dp).graphicsLayer { rotationZ = 180f },
            )
        }
    }
}

private val dateFormat = SimpleDateFormat("dd MMM, EEEE", Locale.getDefault())
private val dateTimeFormat = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault())
private val todayFormat = SimpleDateFormat("yyyyMMdd", Locale.getDefault())

private fun dayKey(dateMs: Long): String {
    val today = todayFormat.format(Date())
    val txnDay = todayFormat.format(Date(dateMs))
    return when (txnDay) {
        today -> "Today"
        else -> dateFormat.format(Date(dateMs))
    }
}

private fun formatRupees(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale.Builder().setLanguage("en").setRegion("IN").build()).format(amount)
