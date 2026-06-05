package com.fini.presentation.analytics

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.LendRecord
import com.fini.domain.model.Subscription
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.presentation.theme.*
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private val CHART_COLORS = listOf(
    Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
    Color(0xFF9C27B0), Color(0xFF00BCD4), Color(0xFFF44336),
    Color(0xFF607D8B), Color(0xFF795548),
)

private val PLATFORM_COLORS = mapOf(
    InvestmentPlatform.GROWW    to Color(0xFF00C897),
    InvestmentPlatform.ZERODHA  to Color(0xFF387ED1),
    InvestmentPlatform.MF       to Color(0xFFFF9800),
    InvestmentPlatform.STOCKS   to Color(0xFF9C27B0),
    InvestmentPlatform.FD       to Color(0xFF4CAF50),
    InvestmentPlatform.OTHER    to Color(0xFF607D8B),
)

private val ANALYTICS_TABS = listOf("Charts", "Subscriptions", "Lend", "Savings", "Investments", "Budgets")

private val SUBSCRIPTION_PALETTE = listOf(
    "#FF7043", "#42A5F5", "#AB47BC", "#26C6DA", "#EF5350",
    "#4CAF50", "#FFA726", "#26A69A", "#7E57C2", "#EC407A",
)

// ── Analytics Screen ──────────────────────────────────────────────────────────

@Composable
fun AnalyticsScreen(
    viewModel: AnalyticsViewModel = hiltViewModel(),
    onDismiss: () -> Unit = {},
) {
    val analytics by viewModel.analytics.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val last3Months by viewModel.last3MonthsSpend.collectAsState()
    val dateFilter by viewModel.dateFilter.collectAsState()
    val filteredTransactions by viewModel.filteredTransactions.collectAsState()
    val incomeTransactions by viewModel.incomeTransactions.collectAsState()
    val expenseTransactions by viewModel.expenseTransactions.collectAsState()
    val topMerchants by viewModel.topMerchants.collectAsState()
    val investmentTransactions by viewModel.investmentTransactions.collectAsState()
    val investmentByPlatform by viewModel.investmentByPlatform.collectAsState()
    val exportState by viewModel.exportState.collectAsState()
    val activeLends by viewModel.activeLends.collectAsState()
    val repaidLends by viewModel.repaidLends.collectAsState()
    val userSubscriptions by viewModel.userSubscriptions.collectAsState()
    val context = LocalContext.current

    var selectedTab by remember { mutableIntStateOf(0) }

    LaunchedEffect(exportState) {
        if (exportState is ExportState.Done) {
            val uri = (exportState as ExportState.Done).uri
            viewModel.shareReport(context, uri)
            viewModel.resetExportState()
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onDismiss) {
                Icon(Icons.Default.Close, contentDescription = "Close")
            }
            GlassScreenHeader(
                title = "Analytics",
                subtitle = "Charts, trends, lends & investments",
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )
        }

        // Date filter chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DateFilter.entries.forEach { f ->
                GlassFilterChip(
                    selected = dateFilter == f,
                    onClick = { viewModel.setDateFilter(f) },
                    label = f.label,
                )
            }
        }

        // Tab row
        ScrollableTabRow(
            selectedTabIndex = selectedTab,
            edgePadding = 16.dp,
            modifier = Modifier.fillMaxWidth(),
            containerColor = Color.Transparent,
        ) {
            ANALYTICS_TABS.forEachIndexed { i, label ->
                Tab(
                    selected = selectedTab == i,
                    onClick = { selectedTab = i },
                    text = { Text(label, fontSize = 13.sp) },
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            when (selectedTab) {
                0 -> chartsTab(analytics, last3Months, expenseTransactions, exportState,
                    onExportPdf = { viewModel.exportPdf(context) },
                    onExportCsv = { viewModel.exportCsv(context) })
                1 -> subscriptionsTab(subscriptions, userSubscriptions,
                    onAddUserSub = { viewModel.addUserSubscription(it) },
                    onDeleteUserSub = { viewModel.deleteUserSubscription(it) })
                2 -> lendTab(activeLends, repaidLends,
                    onAdd = { viewModel.addLend(it) },
                    onMarkRepaid = { id, amt -> viewModel.markLendRepaid(id, amt) },
                    onDelete = { viewModel.deleteLend(it) })
                3 -> savingsTab(analytics, incomeTransactions, expenseTransactions)
                4 -> investmentsTab(investmentTransactions, investmentByPlatform, analytics)
                5 -> budgetsTab(analytics)
            }
            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

// ── Charts Tab ────────────────────────────────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.chartsTab(
    analytics: AnalyticsSummary,
    last3Months: List<Pair<String, Double>>,
    expenses: List<Transaction>,
    exportState: ExportState,
    onExportPdf: () -> Unit,
    onExportCsv: () -> Unit,
) {
    item {
        // Donut + Bar side by side
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (analytics.expensesByCategory.isNotEmpty()) {
                ExpandableChartCard(
                    title = "By Category",
                    modifier = Modifier.weight(1f),
                ) {
                    DonutChartWithTooltip(analytics)
                }
            }
            if (last3Months.any { it.second > 0 }) {
                ExpandableChartCard(
                    title = "3M Trend",
                    modifier = Modifier.weight(1f),
                ) {
                    MiniBarChart(last3Months)
                }
            }
        }
    }
    item {
        // Category breakdown full-width
        if (analytics.expensesByCategory.isNotEmpty()) {
            DonutChartCard(analytics)
        }
    }
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onExportPdf,
                modifier = Modifier.weight(1f).height(52.dp),
                enabled = exportState !is ExportState.Exporting,
            ) {
                if (exportState is ExportState.Exporting) {
                    CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Default.PictureAsPdf, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("PDF Report", maxLines = 1)
                }
            }
            OutlinedButton(
                onClick = onExportCsv,
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                Icon(Icons.Default.TableChart, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Export CSV", maxLines = 1)
            }
        }
        if (exportState is ExportState.Error) {
            Text(
                "Export failed: ${(exportState as ExportState.Error).message}",
                color = MaterialTheme.colorScheme.error,
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}

// ── Lend Tab ──────────────────────────────────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.lendTab(
    active: List<LendRecord>,
    repaid: List<LendRecord>,
    onAdd: (LendRecord) -> Unit,
    onMarkRepaid: (String, Double) -> Unit,
    onDelete: (String) -> Unit,
) {
    item {
        var showAddDialog by remember { mutableStateOf(false) }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Money I Lent", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                        Button(
                            onClick = { showAddDialog = true },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = MaterialTheme.colorScheme.onPrimary),
                        ) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add", fontSize = 12.sp)
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        MetricItem("Active", "${active.size}", MaterialTheme.colorScheme.primary)
                        MetricItem("Total Lent", formatRupees(active.sumOf { it.amount }), FiniGold)
                        MetricItem("Repaid", "${repaid.size}", BudgetOkGreen)
                    }
                }
            }

            if (showAddDialog) {
                LendAddDialog(
                    onSave = { record -> onAdd(record); showAddDialog = false },
                    onDismiss = { showAddDialog = false },
                )
            }
        }
    }

    if (active.isEmpty() && repaid.isEmpty()) {
        item {
            Text(
                "No lend records yet. Tap \"Add\" to track money you've lent.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    } else {
        if (active.isNotEmpty()) {
            item { Text("Active (Pending)", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = FiniGold) }
            items(active, key = { it.id }) { record ->
                LendRecordCard(record, onMarkRepaid = onMarkRepaid, onDelete = onDelete)
            }
        }
        if (repaid.isNotEmpty()) {
            item {
                Spacer(Modifier.height(4.dp))
                Text("Repaid", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = BudgetOkGreen)
            }
            items(repaid, key = { it.id }) { record ->
                LendRecordCard(record, onMarkRepaid = onMarkRepaid, onDelete = onDelete)
            }
        }
    }
}

// ── Subscriptions Tab ─────────────────────────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.subscriptionsTab(
    detected: List<Subscription>,
    userSubs: List<com.fini.domain.model.UserSubscription>,
    onAddUserSub: (com.fini.domain.model.UserSubscription) -> Unit,
    onDeleteUserSub: (String) -> Unit,
) {
    item {
        var showAddDialog by remember { mutableStateOf(false) }
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Subscriptions", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                Button(
                    onClick = { showAddDialog = true },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FiniGold),
                ) { Text("+ Add", fontSize = 12.sp) }
            }

            if (detected.isNotEmpty()) {
                Text("Auto-detected", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                detected.forEachIndexed { idx, sub ->
                    val color = Color(android.graphics.Color.parseColor(SUBSCRIPTION_PALETTE[idx % SUBSCRIPTION_PALETTE.size]))
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(color))
                            Column(modifier = Modifier.padding(12.dp).weight(1f)) {
                                Text(sub.merchant, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("${formatRupees(sub.amount)}/month · ${sub.occurrences}× seen",
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            }
                        }
                    }
                }
            }

            if (userSubs.isNotEmpty()) {
                Text("Your Subscriptions", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                userSubs.forEachIndexed { idx, sub ->
                    val color = try { Color(android.graphics.Color.parseColor(sub.colorHex)) } catch (e: Exception) { Color(0xFF607D8B.toInt()) }
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(modifier = Modifier.width(5.dp).height(52.dp).background(color))
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp).weight(1f)) {
                                Text(sub.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("${formatRupees(sub.amount)} · ${sub.billingCycle}",
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            }
                            IconButton(onClick = { onDeleteUserSub(sub.id) }) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }

            if (detected.isEmpty() && userSubs.isEmpty()) {
                Text("No subscriptions detected yet. Add yours manually or let SMS scan find recurring charges.",
                    fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f), lineHeight = 20.sp)
            }

            if (showAddDialog) {
                AddUserSubscriptionDialog(
                    onSave = { onAddUserSub(it); showAddDialog = false },
                    onDismiss = { showAddDialog = false },
                )
            }
        }
    }
}

@Composable
private fun AddUserSubscriptionDialog(
    onSave: (com.fini.domain.model.UserSubscription) -> Unit,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var cycle by remember { mutableStateOf("monthly") }
    val cycles = listOf("monthly", "weekly", "yearly")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Subscription", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(
                    value = amount, onValueChange = { amount = it },
                    label = { Text("Amount (₹)") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    cycles.forEach { c ->
                        FilterChip(selected = cycle == c, onClick = { cycle = c }, label = { Text(c.replaceFirstChar { it.uppercase() }, fontSize = 11.sp) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && amt > 0) {
                        onSave(com.fini.domain.model.UserSubscription(
                            name = name.trim(),
                            amount = amt,
                            billingCycle = cycle,
                            nextDueDate = System.currentTimeMillis() + 30 * 86400000L,
                            colorHex = SUBSCRIPTION_PALETTE[name.length % SUBSCRIPTION_PALETTE.size],
                        ))
                    }
                },
                enabled = name.isNotBlank() && amount.toDoubleOrNull() != null,
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ── Savings Tab ───────────────────────────────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.savingsTab(
    analytics: AnalyticsSummary,
    income: List<Transaction>,
    expenses: List<Transaction>,
) {
    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Savings Overview", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("Income", formatRupees(analytics.totalIncome), CreditGreen)
                    MetricItem("Expenses", formatRupees(analytics.totalExpenses), DebitRed)
                    MetricItem("Net Balance", formatRupees(analytics.netBalance),
                        if (analytics.netBalance >= 0) CreditGreen else DebitRed)
                }
                HorizontalDivider()
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("Savings Rate", "${"%.1f".format(analytics.savingsRate)}%",
                        if (analytics.savingsRate >= 20) BudgetOkGreen else BudgetWarnAmber)
                    MetricItem("SIP Total", formatRupees(analytics.sipTotal), CreditGreen)
                    MetricItem("Emergency Fund", "${"%.1f".format(analytics.emergencyFundMonths)} mo",
                        if (analytics.emergencyFundMonths >= 6) BudgetOkGreen else BudgetWarnAmber)
                }

                // Savings progress bar
                val savingsRate = analytics.savingsRate.toFloat().coerceIn(0f, 100f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Savings Progress", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                        Text("${"%.0f".format(savingsRate)}% / 20% goal", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                    LinearProgressIndicator(
                        progress = { (savingsRate / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                        color = if (savingsRate >= 20) BudgetOkGreen else BudgetWarnAmber,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(0.1f),
                    )
                }
            }
        }
    }
    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Needs / Wants / Savings Split", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                val total = (analytics.needsAmount + analytics.wantsAmount + analytics.savingsAmount).takeIf { it > 0 } ?: 1.0
                listOf(
                    Triple("Needs (50% ideal)", analytics.needsAmount, Color(0xFF2196F3)),
                    Triple("Wants (30% ideal)", analytics.wantsAmount, Color(0xFFFF9800)),
                    Triple("Savings (20% ideal)", analytics.savingsAmount, BudgetOkGreen),
                ).forEach { (label, amount, color) ->
                    val frac = (amount / total).toFloat().coerceIn(0f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                            Text("${formatRupees(amount)}  (${"%.0f".format(frac * 100)}%)",
                                fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
                        }
                        LinearProgressIndicator(
                            progress = { frac },
                            modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(3.dp)),
                            color = color,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(0.1f),
                        )
                    }
                }
            }
        }
    }
    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Top Income Sources", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                val grouped = income.groupBy { it.merchant.ifBlank { it.category } }
                    .mapValues { (_, l) -> l.sumOf { it.amount } }
                    .entries.sortedByDescending { it.value }.take(6)
                if (grouped.isEmpty()) {
                    Text("No income in this period.", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                } else {
                    val maxAmt = grouped.first().value.takeIf { it > 0 } ?: 1.0
                    grouped.forEach { (src, amt) ->
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(src, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                LinearProgressIndicator(
                                    progress = { (amt / maxAmt).toFloat().coerceIn(0.02f, 1f) },
                                    modifier = Modifier.fillMaxWidth().height(3.dp),
                                    color = CreditGreen.copy(0.6f),
                                    trackColor = MaterialTheme.colorScheme.onSurface.copy(0.08f),
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(formatRupees(amt), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = CreditGreen)
                        }
                    }
                }
            }
        }
    }
}

// ── Investments Tab ───────────────────────────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.investmentsTab(
    investments: List<Transaction>,
    byPlatform: Map<InvestmentPlatform, Double>,
    analytics: AnalyticsSummary,
) {
    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Investment Overview", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("SIP Total", formatRupees(analytics.sipTotal), CreditGreen)
                    MetricItem("Transactions", "${investments.size}", MaterialTheme.colorScheme.primary)
                    MetricItem("Savings Rate", "${"%.1f".format(analytics.savingsRate)}%",
                        if (analytics.savingsRate >= 20) BudgetOkGreen else BudgetWarnAmber)
                }
            }
        }
    }
    if (byPlatform.isNotEmpty()) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("By Platform / Type", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    val total = byPlatform.values.sum().takeIf { it > 0 } ?: 1.0
                    byPlatform.entries.sortedByDescending { it.value }.forEach { (platform, amount) ->
                        val color = PLATFORM_COLORS[platform] ?: Color(0xFF607D8B)
                        val frac = (amount / total).toFloat().coerceIn(0.02f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(modifier = Modifier.size(10.dp).background(color, CircleShape))
                                    Spacer(Modifier.width(6.dp))
                                    Text(platform.label, fontSize = 13.sp)
                                }
                                Text("${formatRupees(amount)}  (${"%.0f".format(frac * 100)}%)",
                                    fontSize = 12.sp, fontWeight = FontWeight.Medium, color = color)
                            }
                            LinearProgressIndicator(
                                progress = { frac },
                                modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                                color = color,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(0.1f),
                            )
                        }
                    }
                }
            }
        }
    }
    if (investments.isEmpty()) {
        item {
            Text(
                "No investment transactions in this period.\nTransactions categorized as 'Investment' will appear here.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    } else {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("All Investment Transactions", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    investments.forEach { tx ->
                        val platform = classifyInvestmentPlatform(tx)
                        val color = PLATFORM_COLORS[platform] ?: Color(0xFF607D8B)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier.size(8.dp).background(color, CircleShape)
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tx.merchant.ifBlank { platform.label }, fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(tx.date))}  •  ${platform.label}",
                                    fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            }
                            Text(formatRupees(tx.amount), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = color)
                        }
                    }
                }
            }
        }
    }
}

// ── Budgets Tab (carried over, improved) ─────────────────────────────────────

private fun androidx.compose.foundation.lazy.LazyListScope.budgetsTab(analytics: AnalyticsSummary) {
    if (analytics.budgetStatuses.isEmpty()) {
        item {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("No Budgets Set", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                    Text("Open the Budget tab in the dock to create spending limits by category.",
                        fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                }
            }
        }
        return
    }
    item {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val overCount = analytics.budgetStatuses.count { it.budget.isOverBudget }
                val warnCount = analytics.budgetStatuses.count { !it.budget.isOverBudget && it.budget.percentUsed > 0.8 }
                Text("Budget Status", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (overCount > 0) Text("$overCount over budget", fontSize = 12.sp, color = BudgetOverRed, fontWeight = FontWeight.SemiBold)
                    if (warnCount > 0) Text("$warnCount near limit", fontSize = 12.sp, color = BudgetWarnAmber, fontWeight = FontWeight.SemiBold)
                    if (overCount == 0 && warnCount == 0) Text("All budgets healthy", fontSize = 12.sp, color = BudgetOkGreen, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
    item { BudgetPerformanceCard(analytics) }
    item {
        val totalBudgeted = analytics.budgetStatuses.sumOf { it.budget.limitAmount }
        val totalSpent = analytics.budgetStatuses.sumOf { it.budget.spentAmount }
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Overall", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    MetricItem("Budgeted", formatRupees(totalBudgeted), MaterialTheme.colorScheme.primary)
                    MetricItem("Spent", formatRupees(totalSpent), DebitRed)
                    MetricItem("Remaining", formatRupees((totalBudgeted - totalSpent).coerceAtLeast(0.0)),
                        if (totalSpent <= totalBudgeted) BudgetOkGreen else BudgetOverRed)
                }
            }
        }
    }
}

// ── Expandable Chart Card ─────────────────────────────────────────────────────

@Composable
private fun ExpandableChartCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = modifier) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FiniGold)
                IconButton(onClick = { expanded = true }, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.OpenInFull, null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                }
            }
            content()
        }
    }

    if (expanded) {
        Dialog(onDismissRequest = { expanded = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = FiniGold)
                        IconButton(onClick = { expanded = false }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Default.Close, null, modifier = Modifier.size(18.dp))
                        }
                    }
                    content()
                }
            }
        }
    }
}

// ── Donut Chart With Tooltip ──────────────────────────────────────────────────

@Composable
private fun DonutChartWithTooltip(analytics: AnalyticsSummary) {
    val slices = analytics.expensesByCategory.entries.sortedByDescending { it.value }.take(6)
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
    var tooltipIndex by remember { mutableIntStateOf(-1) }

    Box(contentAlignment = Alignment.Center) {
        Canvas(
            modifier = Modifier
                .size(120.dp)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = { offset ->
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val dx = offset.x - center.x
                            val dy = offset.y - center.y
                            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
                            val minDim = minOf(size.width, size.height).toFloat()
                            val minR = minDim * 0.28f
                            val maxR = minDim * 0.46f
                            if (dist in minR..maxR) {
                                var angle = Math.toDegrees(kotlin.math.atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                if (angle < 0) angle += 360f
                                var cumAngle = 0f
                                tooltipIndex = slices.indexOfFirst { (_, v) ->
                                    val sweep = (v / total * 360f).toFloat()
                                    (angle >= cumAngle && angle < cumAngle + sweep).also { cumAngle += sweep }
                                }
                            }
                            tryAwaitRelease()
                            tooltipIndex = -1
                        }
                    )
                }
        ) {
            val strokeWidth = size.minDimension * 0.18f
            val radius = (size.minDimension - strokeWidth) / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            var startAngle = -90f
            slices.forEachIndexed { i, (_, value) ->
                val sweep = (value / total * 360f).toFloat()
                drawArc(
                    color = CHART_COLORS[i % CHART_COLORS.size],
                    startAngle = startAngle, sweepAngle = sweep - 1f, useCenter = false,
                    topLeft = Offset(center.x - radius, center.y - radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
                startAngle += sweep
            }
        }

        // Center text
        if (tooltipIndex >= 0 && tooltipIndex < slices.size) {
            val (cat, amt) = slices[tooltipIndex]
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(cat.take(8), fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                Text(formatRupees(amt), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = CHART_COLORS[tooltipIndex % CHART_COLORS.size])
            }
        }
    }
}

// ── Mini Bar Chart ────────────────────────────────────────────────────────────

@Composable
private fun MiniBarChart(months: List<Pair<String, Double>>) {
    val maxVal = months.maxOfOrNull { it.second }?.takeIf { it > 0 } ?: 1.0
    Row(
        modifier = Modifier.fillMaxWidth().height(100.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        months.forEachIndexed { i, (label, amount) ->
            val frac = (amount / maxVal).toFloat().coerceIn(0.04f, 1f)
            val isLatest = i == months.size - 1
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Text(formatRupees(amount).replace("₹", "").take(5), fontSize = 7.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                Spacer(Modifier.height(2.dp))
                Box(
                    modifier = Modifier.fillMaxWidth(0.6f).fillMaxHeight(frac)
                        .background(
                            if (isLatest) CreditGreen.copy(0.8f) else Color(0xFF90CAF9).copy(0.8f),
                            RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp),
                        )
                )
                Spacer(Modifier.height(2.dp))
                Text(label, fontSize = 8.sp, fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}

// ── Donut Chart Card (full-width, expanded breakdown) ────────────────────────

@Composable
private fun DonutChartCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Spending by Category", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
            val slices = analytics.expensesByCategory.entries.sortedByDescending { it.value }.take(7)
            val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DonutChartWithTooltip(analytics)
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    slices.forEachIndexed { i, (cat, amount) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(modifier = Modifier.size(10.dp).background(CHART_COLORS[i % CHART_COLORS.size], CircleShape))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(cat.replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.8f))
                                Text("${(amount / total * 100).toInt()}%  •  ${formatRupees(amount)}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.45f))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ── Lend Record Card ──────────────────────────────────────────────────────────

@Composable
private fun LendRecordCard(
    record: LendRecord,
    onMarkRepaid: (String, Double) -> Unit,
    onDelete: (String) -> Unit,
) {
    var showRepaidDialog by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(record.friendName, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        if (record.isRepaid) GlassBadge("Repaid", BudgetOkGreen)
                        GlassBadge(
                            if (record.isOnline) "📲 Online" else "💵 Cash",
                            if (record.isOnline) Color(0xFF42A5F5) else BudgetWarnAmber,
                        )
                    }
                    Text(record.description.ifBlank { "No description" }, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(formatRupees(record.amount), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FiniGold)
                    Text(SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date(record.date)),
                        fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.45f))
                }
            }

            // Timeline row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("🟡 Lent ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(record.date))}",
                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                if (record.reminderDate != null) {
                    Text("→ Due ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(record.reminderDate))}",
                        fontSize = 10.sp, color = BudgetWarnAmber)
                }
                if (record.isRepaid && record.repaidDate != null) {
                    Text("→ ✅ Repaid ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(record.repaidDate))}",
                        fontSize = 10.sp, color = BudgetOkGreen)
                }
            }

            if (record.referenceId.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Tag, null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onSurface.copy(0.4f))
                    Spacer(Modifier.width(4.dp))
                    Text("Ref: ${record.referenceId}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                }
            }

            if (record.reminderDate != null && !record.isRepaid) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Alarm, null, modifier = Modifier.size(12.dp), tint = BudgetWarnAmber)
                    Spacer(Modifier.width(4.dp))
                    Text("Reminder: ${SimpleDateFormat("dd MMM", Locale.getDefault()).format(Date(record.reminderDate))}",
                        fontSize = 11.sp, color = BudgetWarnAmber)
                }
            }

            if (!record.isRepaid) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showRepaidDialog = true }) {
                        Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Mark Repaid", fontSize = 12.sp)
                    }
                    TextButton(
                        onClick = { onDelete(record.id) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }

    if (showRepaidDialog) {
        var repaidAmount by remember { mutableStateOf(record.amount.toString()) }
        AlertDialog(
            onDismissRequest = { showRepaidDialog = false },
            title = { Text("Mark as Repaid") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("How much did ${record.friendName} repay?")
                    OutlinedTextField(
                        value = repaidAmount,
                        onValueChange = { repaidAmount = it },
                        label = { Text("Amount") },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val amt = repaidAmount.toDoubleOrNull() ?: record.amount
                    onMarkRepaid(record.id, amt)
                    showRepaidDialog = false
                }) { Text("Confirm") }
            },
            dismissButton = { TextButton(onClick = { showRepaidDialog = false }) { Text("Cancel") } },
        )
    }
}

// ── Lend Add Dialog ───────────────────────────────────────────────────────────

@Composable
private fun LendAddDialog(onSave: (LendRecord) -> Unit, onDismiss: () -> Unit) {
    var friendName by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var referenceId by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(false) }
    var nameError by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Lend Record", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Cash vs Online toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = !isOnline,
                        onClick = { isOnline = false },
                        label = { Text("💵 Cash") },
                        modifier = Modifier.weight(1f),
                    )
                    FilterChip(
                        selected = isOnline,
                        onClick = { isOnline = true },
                        label = { Text("📲 Online") },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (isOnline) {
                    Text(
                        "Online lends are already in your bank — they won't affect your NET balance. Link the transaction in the detail view later.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                        lineHeight = 16.sp,
                    )
                } else {
                    Text(
                        "Cash lend will be deducted from your NET balance.",
                        fontSize = 11.sp,
                        color = BudgetWarnAmber,
                    )
                }
                OutlinedTextField(value = friendName, onValueChange = { friendName = it; nameError = false },
                    label = { Text("Friend's Name *") }, modifier = Modifier.fillMaxWidth(), singleLine = true, isError = nameError)
                OutlinedTextField(value = amount, onValueChange = { amount = it; amountError = false },
                    label = { Text("Amount *") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal),
                    isError = amountError)
                OutlinedTextField(value = description, onValueChange = { description = it },
                    label = { Text("Description") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                OutlinedTextField(value = notes, onValueChange = { notes = it },
                    label = { Text("Notes") }, modifier = Modifier.fillMaxWidth(), maxLines = 2)
            }
        },
        confirmButton = {
            Button(onClick = {
                nameError = friendName.isBlank()
                amountError = amount.toDoubleOrNull() == null
                if (!nameError && !amountError) {
                    onSave(LendRecord(
                        id = UUID.randomUUID().toString(),
                        friendName = friendName.trim(),
                        description = description.trim(),
                        amount = amount.toDouble(),
                        date = System.currentTimeMillis(),
                        reminderDate = null,
                        isRepaid = false,
                        repaidAmount = 0.0,
                        referenceId = referenceId.trim(),
                        notes = notes.trim(),
                        isOnline = isOnline,
                    ))
                }
            }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ── Budget Performance Card ───────────────────────────────────────────────────

@Composable
private fun BudgetPerformanceCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Budget Performance", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
            analytics.budgetStatuses.forEach { status ->
                val progress = status.budget.percentUsed.toFloat().coerceIn(0f, 1f)
                val progressColor = when {
                    status.budget.isOverBudget -> BudgetOverRed
                    status.budget.percentUsed > 0.8 -> BudgetWarnAmber
                    else -> BudgetOkGreen
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(status.category.icon, fontSize = 16.sp)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(status.category.name, fontSize = 13.sp)
                            Text("${formatRupees(status.budget.spentAmount)} / ${formatRupees(status.budget.limitAmount)}",
                                fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                        }
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth().height(4.dp).padding(top = 3.dp),
                            color = progressColor,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(0.1f),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("${(status.budget.percentUsed * 100).toInt()}%", fontSize = 12.sp,
                        color = progressColor, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ── Shared helpers ────────────────────────────────────────────────────────────

@Composable
private fun MetricItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = valueColor, style = FiniNumberTextStyle)
    }
}

private fun formatRupees(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(amount)
