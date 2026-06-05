package com.fini.presentation.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import android.content.Intent
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.TextUnit
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.Goal
import com.fini.domain.model.Subscription
import com.fini.presentation.theme.BudgetOkGreen
import com.fini.presentation.theme.BudgetOverRed
import com.fini.presentation.theme.BudgetWarnAmber
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.DebitRed
import com.fini.presentation.theme.FiniBlueAccent
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.FiniNumberTextStyle
import com.fini.presentation.theme.FiniTeal
import com.fini.presentation.theme.FiniViolet
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassScreenHeader
import java.text.NumberFormat
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel = hiltViewModel(),
    goalsViewModel: GoalsViewModel = hiltViewModel(),
    gamificationViewModel: GamificationViewModel = hiltViewModel(),
    savingsViewModel: SavingsViewModel = hiltViewModel(),
) {
    val analytics by viewModel.analytics.collectAsState()
    val subscriptions by viewModel.subscriptions.collectAsState()
    val insight by viewModel.insight.collectAsState()
    val goals by goalsViewModel.goals.collectAsState()
    val forecast by goalsViewModel.forecast.collectAsState()
    val weekStats by gamificationViewModel.weekStats.collectAsState()
    val savingsPots by savingsViewModel.pots.collectAsState()
    var showAddGoal by remember { mutableStateOf(false) }
    var showAddPot by remember { mutableStateOf(false) }
    var contributeTo by remember { mutableStateOf<Goal?>(null) }

    val hasAnyData = !(analytics.totalIncome == 0.0 && analytics.totalExpenses == 0.0 && analytics.savingsAmount == 0.0)
    val capital by viewModel.capital.collectAsState()
    val context = LocalContext.current

    // Capital setup dialog: shown on first launch (before capital is set)
    var showCapitalDialog by remember { mutableStateOf(!viewModel.hasSetCapital) }
    var showEditCapitalDialog by remember { mutableStateOf(false) }

    if (showCapitalDialog) {
        CapitalSetupDialog(
            title = "Set your bank balance",
            message = "Enter your current account balance. This becomes your NET balance.",
            onConfirm = { amount ->
                viewModel.setCapital(amount)
                showCapitalDialog = false
            },
            onDismiss = { showCapitalDialog = false },
        )
    }
    if (showEditCapitalDialog) {
        CapitalSetupDialog(
            title = "Update bank balance",
            message = "Enter your current account balance.",
            initialValue = capital,
            onConfirm = { amount ->
                viewModel.setCapital(amount)
                showEditCapitalDialog = false
            },
            onDismiss = { showEditCapitalDialog = false },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassScreenHeader(
                    title = "Fini",
                    subtitle = "Private finance summary for this month",
                    modifier = Modifier.weight(1f),
                )
                if (hasAnyData) {
                    IconButton(onClick = {
                        val savingsRate = String.format("%.1f", analytics.savingsRate)
                        val topCat = analytics.expensesByCategory.entries
                            .maxByOrNull { it.value }?.key ?: "misc"
                        val shareText = buildString {
                            append("💰 My Fini Summary\n")
                            append("Income: ${formatRupees(analytics.totalIncome)}\n")
                            append("Spent: ${formatRupees(analytics.totalExpenses)}\n")
                            append("Saved: ${savingsRate}% | Top: $topCat\n")
                            append("\nTracked privately with Fini 🔒")
                        }
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                },
                                "Share summary",
                            )
                        )
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share summary")
                    }
                }
            }
        }
        if (!hasAnyData) {
            item { EmptyDashboard() }
        } else {
            item { MonthlyRecapHero(analytics) }
            if (insight.isNotBlank()) {
                item { InsightCard(insight) }
            }
            item { MonthSummaryCard(analytics, onEditCapital = { showEditCapitalDialog = true }) }
            item { WeeklyRecapCard(weekStats) }
            item {
                SavingsPotsCard(
                    pots = savingsPots,
                    onAdd = { showAddPot = true },
                    onRelease = savingsViewModel::releasePot,
                    onSpent = savingsViewModel::markSpent,
                    onDelete = savingsViewModel::deletePot,
                )
            }
            item { Rule502030Card(analytics) }
            item { CategoryBreakdownCard(analytics) }
            if (subscriptions.isNotEmpty()) {
                item { SubscriptionsCard(subscriptions) }
            }
            item { BurnRateCard(analytics) }
            item { ForecastCard(forecast) }
            item { EmergencyFundCard(analytics) }
            item {
                GoalsCard(
                    goals = goals,
                    onAdd = { showAddGoal = true },
                    onContribute = { contributeTo = it },
                    onDelete = goalsViewModel::deleteGoal,
                )
            }
        }
    }

    if (showAddGoal) {
        AddGoalDialog(
            onDismiss = { showAddGoal = false },
            onAdd = { name, target, date ->
                goalsViewModel.addGoal(name, target, date)
                showAddGoal = false
            },
        )
    }
    if (showAddPot) {
        AddSavingsPotDialog(
            onDismiss = { showAddPot = false },
            onAdd = { name, amount, note ->
                savingsViewModel.addPot(name, amount, note)
                showAddPot = false
            },
        )
    }

    contributeTo?.let { goal ->
        ContributeDialog(
            goal = goal,
            onDismiss = { contributeTo = null },
            onContribute = { amount ->
                goalsViewModel.contribute(goal.id, amount)
                contributeTo = null
            },
        )
    }
}

@Composable
private fun EmptyDashboard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GlassCard(modifier = Modifier.size(100.dp), cornerRadius = 28.dp) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "₹",
                    fontSize = 42.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiniGold.copy(alpha = 0.5f),
                )
            }
        }
        Text(
            "No transactions yet",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            "Your financial summary will appear here\nonce SMS transactions are detected\nor you add one manually.",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
    }
}

/**
 * The signature "hero" of the Dashboard — a painterly monthly recap card.
 * Unlike the frosted [GlassCard]s elsewhere, this uses a rich diagonal gradient
 * with hand-drawn translucent brush-strokes for a one-of-a-kind, artistic moment.
 */
@Composable
private fun MonthlyRecapHero(analytics: AnalyticsSummary) {
    val shape = RoundedCornerShape(24.dp)
    val monthLabel = remember {
        val ym = YearMonth.now()
        "${ym.month.getDisplayName(TextStyle.FULL, Locale("en", "IN"))} ${ym.year}"
    }
    val net = analytics.netBalance
    val saved = analytics.savingsRate

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(168.dp)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(FiniViolet, FiniBlueAccent, FiniTeal),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
            ),
    ) {
        // Painterly brush-strokes: a few translucent arcs sweeping across the card.
        Canvas(Modifier.matchParentSize()) {
            val stroke = Stroke(width = size.height * 0.16f, cap = StrokeCap.Round)
            drawArc(
                color = Color.White.copy(alpha = 0.14f),
                startAngle = -20f, sweepAngle = 140f, useCenter = false,
                topLeft = Offset(-size.width * 0.1f, size.height * 0.25f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.8f, size.height * 1.2f),
                style = stroke,
            )
            drawArc(
                color = FiniGold.copy(alpha = 0.30f),
                startAngle = 160f, sweepAngle = 120f, useCenter = false,
                topLeft = Offset(size.width * 0.35f, -size.height * 0.5f),
                size = androidx.compose.ui.geometry.Size(size.width * 0.9f, size.height * 1.4f),
                style = stroke,
            )
        }
        // Subtle darken at the bottom so text stays legible over the gradient.
        Box(
            Modifier.matchParentSize().background(
                Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.28f))),
            ),
        )

        Column(
            modifier = Modifier.fillMaxSize().padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "THIS MONTH · ${monthLabel.uppercase()}",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp,
            )
            Column {
                Text(
                    formatRupees(net),
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.ExtraBold,
                    style = FiniNumberTextStyle.copy(
                        fontSize = 34.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                    ),
                )
                Text(
                    if (net >= 0) "net saved this month" else "net spent this month",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                HeroStat("Income", formatRupees(analytics.totalIncome))
                HeroStat("Spent", formatRupees(analytics.totalExpenses))
                HeroStat("Savings rate", "${String.format("%.0f", saved)}%")
            }
        }
    }
}

@Composable
private fun HeroStat(label: String, value: String) {
    Column {
        Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 10.sp)
        Text(value, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun InsightCard(insight: String) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("✨ INSIGHT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = FiniGold, letterSpacing = 1.sp)
            Text(insight, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 20.sp)
        }
    }
}

@Composable
private fun MonthSummaryCard(
    analytics: AnalyticsSummary,
    onEditCapital: () -> Unit = {},
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Income",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 12.sp, maxLines = 1,
                )
                AdaptiveAmountText(
                    amount = analytics.totalIncome,
                    color = CreditGreen,
                    fontWeight = FontWeight.Bold,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        "NET",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        fontSize = 12.sp, maxLines = 1,
                    )
                    IconButton(onClick = onEditCapital, modifier = Modifier.size(16.dp)) {
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = "Edit capital",
                            modifier = Modifier.size(10.dp),
                            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                        )
                    }
                }
                AdaptiveAmountText(
                    amount = analytics.capital,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.ExtraBold,
                    baseSize = 20.sp,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    "Expenses",
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 12.sp, maxLines = 1,
                )
                AdaptiveAmountText(
                    amount = analytics.totalExpenses,
                    color = DebitRed,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun WeeklyRecapCard(stats: WeekStats) {
    val context = LocalContext.current
    val gradient = Brush.linearGradient(
        colors = listOf(FiniTeal.copy(alpha = 0.85f), FiniViolet.copy(alpha = 0.75f)),
    )
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(gradient)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        "THIS WEEK",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                    )
                    Text(
                        "${stats.personalityEmoji} ${stats.personalityName}",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        stats.personalityDesc,
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 12.sp,
                    )
                }
                IconButton(
                    onClick = {
                        val shareText = buildString {
                            append("${stats.personalityEmoji} I'm ${stats.personalityName} this week on Fini!\n")
                            append("Spent ${formatRupees(stats.weekSpend)} • Top: ${stats.topCategory}\n")
                            if (stats.streakDays > 0) append("🔥 ${stats.streakDays}-day streak\n")
                            append("\nPrivate finance with Fini 🔒")
                        }
                        context.startActivity(
                            Intent.createChooser(
                                Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                },
                                "Share recap",
                            )
                        )
                    },
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share weekly recap", tint = Color.White.copy(alpha = 0.8f))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column {
                    Text("Week Spend", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    Text(
                        formatRupees(stats.weekSpend),
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        style = FiniNumberTextStyle,
                    )
                }
                if (stats.streakDays > 0) {
                    Column {
                        Text("Streak", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                        Text(
                            "🔥 ${stats.streakDays}d",
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                Column {
                    Text("Top Category", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                    Text(
                        stats.topCategory.replaceFirstChar { it.uppercase() },
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun Rule502030Card(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("50/30/20 Rule", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
            val income = analytics.totalIncome.takeIf { it > 0 } ?: 1.0
            RuleProgressRow("Needs (50%)", analytics.needsAmount, income * 0.5)
            RuleProgressRow("Wants (30%)", analytics.wantsAmount, income * 0.3)
            RuleProgressRow("Savings (20%)", analytics.savingsAmount, income * 0.2)
            Text(
                "Savings rate: ${String.format("%.1f", analytics.savingsRate)}%",
                fontSize = 13.sp,
                color = if (analytics.savingsRate >= 20) CreditGreen else DebitRed,
            )
        }
    }
}

@Composable
private fun RuleProgressRow(label: String, spent: Double, target: Double) {
    val progress = (spent / target).coerceIn(0.0, 1.0).toFloat()
    val color = when {
        progress > 1.0f -> BudgetOverRed
        progress > 0.8f -> BudgetWarnAmber
        else -> BudgetOkGreen
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 13.sp)
            Text("${formatRupees(spent)} / ${formatRupees(target)}", fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
        }
        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxWidth().height(6.dp),
            color = color,
            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
        )
    }
}

private val DONUT_COLORS = listOf(
    Color(0xFF4CAF50), Color(0xFF2196F3), Color(0xFFFF9800),
    Color(0xFF9C27B0), Color(0xFF00BCD4), Color(0xFFF44336),
    Color(0xFF607D8B),
)

@Composable
private fun CategoryBreakdownCard(analytics: AnalyticsSummary) {
    if (analytics.expensesByCategory.isEmpty()) return
    val slices = analytics.expensesByCategory.entries.sortedByDescending { it.value }.take(6)
    val total = slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Spending by Category", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)

            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                DonutChart(
                    slices = slices.map { it.value.toFloat() },
                    colors = DONUT_COLORS,
                    modifier = Modifier.size(140.dp),
                )
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
                    slices.forEachIndexed { i, (cat, amount) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Canvas(Modifier.size(8.dp)) {
                                drawCircle(DONUT_COLORS[i % DONUT_COLORS.size])
                            }
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text(cat.replaceFirstChar { it.uppercase() },
                                    fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.85f))
                                Text("${(amount / total * 100).toInt()}% · ${formatRupees(amount)}",
                                    fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DonutChart(slices: List<Float>, colors: List<Color>, modifier: Modifier = Modifier) {
    val total = slices.sum().takeIf { it > 0f } ?: 1f
    Canvas(modifier = modifier) {
        val strokeWidth = size.minDimension * 0.18f
        val radius = (size.minDimension - strokeWidth) / 2f
        val center = androidx.compose.ui.geometry.Offset(size.width / 2f, size.height / 2f)
        var startAngle = -90f
        slices.forEachIndexed { i, value ->
            val sweep = value / total * 360f
            drawArc(
                color = colors[i % colors.size],
                startAngle = startAngle,
                sweepAngle = sweep - 1f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(center.x - radius, center.y - radius),
                size = androidx.compose.ui.geometry.Size(radius * 2, radius * 2),
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
            )
            startAngle += sweep
        }
    }
}

@Composable
private fun SubscriptionsCard(subscriptions: List<Subscription>) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Subscriptions Detected", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            subscriptions.take(5).forEach { sub ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(sub.merchant, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    Text(formatRupees(sub.amount), fontSize = 14.sp, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun BurnRateCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Daily Burn Rate", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 13.sp)
                Text(formatRupees(analytics.monthlyBurnRate / 30), fontWeight = FontWeight.Bold,
                    fontSize = 20.sp)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Monthly Projection", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                    fontSize = 13.sp)
                Text(formatRupees(analytics.monthlyBurnRate), fontWeight = FontWeight.Bold,
                    fontSize = 20.sp, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun EmergencyFundCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Emergency Fund", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            val months = analytics.emergencyFundMonths.coerceAtMost(6.0)
            LinearProgressIndicator(
                progress = { (months / 6.0).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = if (analytics.emergencyFundMonths >= 6) BudgetOkGreen else BudgetWarnAmber,
            )
            Text(
                "${String.format("%.1f", analytics.emergencyFundMonths)} months covered (target: 6 months)",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
            )
        }
    }
}

@Composable
private fun ForecastCard(forecast: Forecast) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Projected month-end", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 13.sp)
                Text(
                    formatRupees(forecast.projectedBalance),
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = if (forecast.projectedBalance >= 0) CreditGreen else DebitRed,
                    style = FiniNumberTextStyle,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Days left", color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f), fontSize = 13.sp)
                Text("${forecast.daysLeft}", fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
        }
    }
}

@Composable
private fun SavingsPotsCard(
    pots: List<com.fini.domain.model.SavingsPot>,
    onAdd: () -> Unit,
    onRelease: (com.fini.domain.model.SavingsPot) -> Unit,
    onSpent: (com.fini.domain.model.SavingsPot) -> Unit,
    onDelete: (String) -> Unit,
) {
    val activePots = pots.filter { it.status == com.fini.domain.model.SavingsPotStatus.ACTIVE }
    val lockedTotal = activePots.sumOf { it.amount }
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Savings Pots", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                    if (lockedTotal > 0) {
                        Text(
                            "🔒 ${formatRupees(lockedTotal)} locked",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                        )
                    }
                }
                IconButton(onClick = onAdd) {
                    Icon(
                        Icons.Default.AddCircle,
                        contentDescription = "Add savings pot",
                        tint = FiniGold,
                    )
                }
            }
            if (activePots.isEmpty()) {
                Text(
                    "Tap + to lock away savings.\nThey deduct from your NET balance until released.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                    lineHeight = 20.sp,
                )
            } else {
                activePots.forEach { pot ->
                    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 10.dp) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(pot.name, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(formatRupees(pot.amount), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = FiniGold)
                                    if (pot.note.isNotBlank()) {
                                        Text(pot.note, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                                    }
                                }
                                Column(
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = { onRelease(pot) },
                                        modifier = Modifier.height(30.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    ) {
                                        Text("Release", fontSize = 11.sp, color = CreditGreen)
                                    }
                                    OutlinedButton(
                                        onClick = { onSpent(pot) },
                                        modifier = Modifier.height(30.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                    ) {
                                        Text("Spent", fontSize = 11.sp, color = DebitRed)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSavingsPotDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, amount: Double, note: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Savings Pot", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("This amount will be deducted from your NET balance.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Pot name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = { Text("₹", fontSize = 16.sp, color = FiniGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = amountText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && amount > 0) onAdd(name, amount, note)
                },
                enabled = name.isNotBlank() && amountText.toDoubleOrNull().let { it != null && it > 0 },
            ) { Text("Add Pot") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun GoalsCard(
    goals: List<Goal>,
    onAdd: () -> Unit,
    onContribute: (Goal) -> Unit,
    onDelete: (String) -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Savings Goals", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FiniGold)
                TextButton(onClick = onAdd) { Text("+ Add") }
            }
            if (goals.isEmpty()) {
                Text(
                    "No goals yet — tap + Add to set a savings target.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f),
                )
            } else {
                goals.forEach { goal ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                goal.name + if (goal.isComplete) " ✓" else "",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                "${formatRupees(goal.savedAmount)} / ${formatRupees(goal.targetAmount)}",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                            )
                        }
                        LinearProgressIndicator(
                            progress = { goal.progress },
                            modifier = Modifier.fillMaxWidth().height(6.dp),
                            color = if (goal.isComplete) CreditGreen else FiniGold,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onContribute(goal) }) { Text("Add money", fontSize = 12.sp) }
                            TextButton(onClick = { onDelete(goal.id) }) {
                                Text("Delete", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddGoalDialog(onDismiss: () -> Unit, onAdd: (String, Double, Long?) -> Unit) {
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = { target.toDoubleOrNull()?.takeIf { it > 0 && name.isNotBlank() }?.let { onAdd(name, it, null) } },
            ) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("New Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal name (e.g. Emergency fund)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { if (it.matches(Regex("""^\d*\.?\d{0,2}$"""))) target = it },
                    label = { Text("Target amount (₹)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

@Composable
private fun ContributeDialog(goal: Goal, onDismiss: () -> Unit, onContribute: (Double) -> Unit) {
    var amount by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(onClick = { amount.toDoubleOrNull()?.let(onContribute) }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("Add to ${goal.name}") },
        text = {
            OutlinedTextField(
                value = amount,
                onValueChange = { if (it.matches(Regex("""^-?\d*\.?\d{0,2}$"""))) amount = it },
                label = { Text("Amount (₹) — use minus to withdraw") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    )
}

private fun formatRupees(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    return formatter.format(amount)
}

// ── Adaptive amount text — auto-shrinks for long rupee values ─────────────────

@Composable
fun AdaptiveAmountText(
    amount: Double,
    color: androidx.compose.ui.graphics.Color,
    fontWeight: FontWeight = FontWeight.Bold,
    baseSize: TextUnit = 18.sp,
    modifier: Modifier = Modifier,
) {
    val formatted = formatRupees(amount)
    val fontSize = when {
        formatted.length > 12 -> (baseSize.value * 0.65f).sp
        formatted.length > 10 -> (baseSize.value * 0.78f).sp
        formatted.length > 8  -> (baseSize.value * 0.88f).sp
        else -> baseSize
    }
    Text(
        text = formatted,
        color = color,
        fontWeight = fontWeight,
        fontSize = fontSize,
        style = FiniNumberTextStyle,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier,
    )
}

// ── Capital setup / edit dialog ───────────────────────────────────────────────

@Composable
fun CapitalSetupDialog(
    title: String,
    message: String,
    initialValue: Double = 0.0,
    onConfirm: (Double) -> Unit,
    onDismiss: () -> Unit,
) {
    var text by remember { mutableStateOf(if (initialValue > 0.0) initialValue.toLong().toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = { Text("₹", fontSize = 16.sp, color = FiniGold) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = text.toDoubleOrNull() ?: 0.0
                    if (amount >= 0) onConfirm(amount)
                },
                enabled = text.toDoubleOrNull() != null,
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Skip") }
        },
    )
}
