package com.fini.presentation.dashboard

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.AnalyticsSummary
import com.fini.domain.model.FundingSource
import com.fini.domain.model.Goal
import com.fini.domain.model.SavingsPot
import com.fini.domain.model.SavingsPotStatus
import com.fini.domain.model.Subscription
import com.fini.presentation.theme.AnimatedBar
import com.fini.presentation.theme.BudgetOkGreen
import com.fini.presentation.theme.BudgetOverRed
import com.fini.presentation.theme.BudgetWarnAmber
import com.fini.presentation.theme.CardEntrance
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.DebitRed
import com.fini.presentation.theme.FiniAmberWarm
import com.fini.presentation.theme.FiniBodyStyle
import com.fini.presentation.theme.FiniEyebrowStyle
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.FiniGreenAccent
import com.fini.presentation.theme.FiniGreenSoft
import com.fini.presentation.theme.FiniLabelSm
import com.fini.presentation.theme.FiniNumberTextStyle
import com.fini.presentation.theme.FiniRoseAccent
import com.fini.presentation.theme.FiniTeal
import com.fini.presentation.theme.FiniTitleMd
import com.fini.presentation.theme.FiniTitleSm
import com.fini.presentation.theme.FiniViolet
import com.fini.presentation.theme.GeistMonoFontFamily
import com.fini.presentation.theme.GlassBadge
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import com.fini.presentation.theme.SectionEyebrow
import com.fini.presentation.theme.formatIndianNumber
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin
import java.time.format.TextStyle as DateTextStyle

@Composable
fun DashboardScreen(
    incompleteCount: Int = 0,
    onNotifications: () -> Unit = {},
    onAnalytics: () -> Unit = {},
    embedded: Boolean = false,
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

    val capital by viewModel.capital.collectAsState()
    val hasSetCapital by viewModel.hasSetCapital.collectAsState()

    var showCapitalDialog by remember { mutableStateOf(false) }
    LaunchedEffect(hasSetCapital) { if (!hasSetCapital) showCapitalDialog = true }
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
        AdjustCapitalDialog(
            currentCapital = capital,
            onSet = { amount, label ->
                viewModel.setCapitalTo(amount, label)
                showEditCapitalDialog = false
            },
            onAdd = { amount, label ->
                viewModel.addCash(amount, label)
                showEditCapitalDialog = false
            },
            onSubtract = { amount, label ->
                viewModel.subtractCash(amount, label)
                showEditCapitalDialog = false
            },
            onDismiss = { showEditCapitalDialog = false },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(top = 8.dp, bottom = 130.dp),
    ) {
        // Header (greeting + bell + analytics pill) is hidden when the dashboard is embedded as the
        // Analytics "Overview" tab — that surface already has its own header and tabs.
        if (!embedded) {
            item {
                CardEntrance(0) {
                    DashboardHeader(
                        incompleteCount = incompleteCount,
                        onNotifications = onNotifications,
                        onAnalytics = onAnalytics,
                    )
                }
            }
        }
        item { CardEntrance(1) { NetCapitalHero(analytics, onEditCapital = { showEditCapitalDialog = true }) } }
        item { CardEntrance(2) { WeeklyRecapCard(weekStats) } }
        if (insight.isNotBlank()) {
            item { CardEntrance(3) { InsightCard(insight) } }
        }
        item { CardEntrance(4) { WhereItWentCard(analytics, onSeeAll = onAnalytics) } }
        item {
            CardEntrance(5) {
                SavingsPotsCard(
                    pots = savingsPots,
                    onAdd = { showAddPot = true },
                    onRelease = savingsViewModel::releasePot,
                    onSpent = savingsViewModel::markSpent,
                    onDelete = savingsViewModel::deletePot,
                )
            }
        }
        item { CardEntrance(6) { Rule502030Card(analytics) } }
        if (subscriptions.isNotEmpty()) {
            item { CardEntrance(7) { SubscriptionsCard(subscriptions) } }
        }
        item { CardEntrance(8) { BurnRateCard(analytics) } }
        item { CardEntrance(9) { CommitmentsCard(analytics) } }
        item { CardEntrance(10) { ForecastCard(forecast) } }
        item { CardEntrance(11) { EmergencyFundCard(analytics) } }
        item {
            CardEntrance(12) {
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
            onAdd = { name, amount, note, fundingSource ->
                savingsViewModel.addPot(name, amount, note, fundingSource)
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

// ── Header: date + time-based greeting + bell + avatar ───────────────────────

@Composable
private fun DashboardHeader(
    incompleteCount: Int,
    onNotifications: () -> Unit,
    onAnalytics: () -> Unit,
) {
    val hour = remember { LocalTime.now().hour }
    val greeting = remember {
        when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
    }
    val dateLabel = remember {
        LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, d MMMM", Locale("en", "IN")))
    }

    Column(modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(dateLabel, style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Spacer(Modifier.height(4.dp))
                Text(greeting, style = FiniTitleMd, color = MaterialTheme.colorScheme.onSurface)
            }
            BadgedBox(
                badge = {
                    if (incompleteCount > 0) {
                        Badge { Text("$incompleteCount", fontSize = 9.sp) }
                    }
                },
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(14.dp))
                        .clickable { onNotifications() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        Icons.Default.Notifications,
                        contentDescription = "Notifications",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DashboardQuickPills(onAnalytics = onAnalytics)
    }
}

@Composable
private fun DashboardQuickPills(onAnalytics: () -> Unit) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.055f))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(50))
            .clickable { onAnalytics() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            Icons.Default.BarChart,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f),
            modifier = Modifier.size(18.dp),
        )
        Text("Analytics", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface)
    }
}

// ── NET CAPITAL hero card ─────────────────────────────────────────────────────

@Composable
private fun NetCapitalHero(analytics: AnalyticsSummary, onEditCapital: () -> Unit) {
    val monthLabel = remember {
        YearMonth.now().month.getDisplayName(DateTextStyle.SHORT, Locale("en", "IN")).uppercase(Locale.ROOT)
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 32.dp) {
        Column(modifier = Modifier.padding(24.dp)) {
            // Eyebrow + month chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SectionEyebrow("NET CAPITAL")
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(0.08f))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(50))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(monthLabel, style = FiniEyebrowStyle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.78f))
                }
            }
            Spacer(Modifier.height(10.dp))

            // Big mono balance
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    "₹",
                    fontFamily = GeistMonoFontFamily,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f),
                    modifier = Modifier.padding(bottom = 6.dp),
                )
                Text(
                    text = formatIndianNumber(analytics.capital.toLong()),
                    style = FiniNumberTextStyle.copy(fontSize = 48.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-1.7).sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Savings-rate sub-line + edit pencil
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Savings rate ${String.format("%.1f", analytics.savingsRate)}%",
                    style = FiniLabelSm,
                    fontWeight = FontWeight.SemiBold,
                    color = FiniGreenSoft,
                )
                Spacer(Modifier.width(4.dp))
                IconButton(onClick = onEditCapital, modifier = Modifier.size(20.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit balance",
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                    )
                }
            }

            Spacer(Modifier.height(20.dp))

            // Income / Expenses stat tiles
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatTile(
                    label = "INCOME",
                    amount = analytics.allCreditsTotal.toLong(),
                    amountColor = Color(0xFFA7F3D0),
                    bgColor = Color(0x1A22C55E),
                    borderColor = Color(0x3822C55E),
                    modifier = Modifier.weight(1f),
                )
                StatTile(
                    label = "EXPENSES",
                    amount = analytics.totalExpenses.toLong(),
                    amountColor = Color(0xFFFDE68A),
                    bgColor = Color(0x14F5B544),
                    borderColor = Color(0x38F5B544),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    amount: Long,
    amountColor: Color,
    bgColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(bgColor)
            .border(1.dp, borderColor, RoundedCornerShape(18.dp))
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Column {
            SectionEyebrow(label)
            Spacer(Modifier.height(4.dp))
            Text(
                "₹" + formatIndianNumber(amount),
                style = FiniNumberTextStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
                color = amountColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

// ── AI Insight card ───────────────────────────────────────────────────────────

@Composable
private fun InsightCard(insight: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0x1F22C55E), Color(0x142DD4BF)),
                    start = Offset(0f, 0f),
                    end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY),
                ),
            )
            .border(1.dp, Color(0x3822C55E), RoundedCornerShape(28.dp))
            .padding(20.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0x4D22C55E)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("✨", fontSize = 14.sp)
                }
                Text("FINI INSIGHT", style = FiniEyebrowStyle, color = Color(0xFFA7F3D0))
            }
            Spacer(Modifier.height(12.dp))
            Text(
                insight,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp,
                letterSpacing = (-0.2).sp,
            )
        }
    }
}

// ── Weekly recap card ─────────────────────────────────────────────────────────

@Composable
private fun WeeklyRecapCard(stats: WeekStats) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(22.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                SectionEyebrow("THIS WEEK")
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        "₹",
                        fontFamily = GeistMonoFontFamily,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f),
                        modifier = Modifier.padding(bottom = 3.dp),
                    )
                    Text(
                        formatIndianNumber(stats.weekSpend.toLong()),
                        style = FiniNumberTextStyle.copy(fontSize = 26.sp, fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                    )
                }
                if (stats.streakDays > 0) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "🔥 ${stats.streakDays}-day savings streak",
                        style = FiniLabelSm,
                        fontWeight = FontWeight.SemiBold,
                        color = FiniAmberWarm,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(stats.personalityEmoji, fontSize = 28.sp)
                Text(stats.personalityName, style = FiniLabelSm, color = FiniGreenSoft, fontWeight = FontWeight.SemiBold)
                Text(
                    stats.personalityDesc,
                    style = FiniLabelSm.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                    textAlign = TextAlign.End,
                    maxLines = 2,
                )
            }
        }
    }
}

// ── "Where it went" donut card ────────────────────────────────────────────────

private val DONUT_COLORS = listOf(
    Color(0xFF34D399),
    Color(0xFF2DD4BF),
    Color(0xFFF5B544),
    Color(0xFFA78BFA),
    Color(0xFFFB7185),
    Color(0xFF60A5FA),
    Color(0xFF94A3B8),
)

@Composable
private fun WhereItWentCard(analytics: AnalyticsSummary, onSeeAll: () -> Unit = {}) {
    if (analytics.expensesByCategory.isEmpty()) return
    val slices = remember(analytics.expensesByCategory) {
        analytics.expensesByCategory.entries.sortedByDescending { it.value }.take(5)
    }
    val total = remember(slices) { slices.sumOf { it.value }.takeIf { it > 0 } ?: 1.0 }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("Where it went", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
                    Text("${slices.size} categories this month", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(MaterialTheme.colorScheme.onSurface.copy(0.055f))
                        .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(50))
                        .clickable { onSeeAll() }
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text("See all", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f))
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Box(modifier = Modifier.size(140.dp)) {
                    AnimatedDonutChart(
                        slices = slices.map { it.value.toFloat() },
                        colors = DONUT_COLORS,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text("SPENT", style = FiniEyebrowStyle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "₹" + formatIndianNumber(analytics.totalExpenses.toLong()),
                            style = FiniNumberTextStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    slices.forEachIndexed { i, (cat, amount) ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(DONUT_COLORS[i % DONUT_COLORS.size]),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                cat.replaceFirstChar { it.uppercase() },
                                style = FiniLabelSm,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f),
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                "₹" + formatIndianNumber(amount.toLong()),
                                style = FiniNumberTextStyle.copy(fontSize = 12.sp),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedDonutChart(slices: List<Float>, colors: List<Color>, modifier: Modifier = Modifier) {
    var progressTarget by remember { mutableStateOf(0f) }
    val progress by animateFloatAsState(
        targetValue = progressTarget,
        animationSpec = tween(1400, easing = CubicBezierEasing(0.32f, 0.72f, 0.32f, 1f)),
        label = "donutSweep",
    )
    LaunchedEffect(Unit) { progressTarget = 1f }

    val total = slices.sum().takeIf { it > 0f } ?: 1f
    Canvas(modifier = modifier) {
        val strokeW = size.minDimension * 0.135f
        val radius = (size.minDimension - strokeW) / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val topLeft = Offset(center.x - radius, center.y - radius)
        val arcSize = Size(radius * 2f, radius * 2f)

        drawArc(
            color = Color.White.copy(alpha = 0.06f),
            startAngle = 0f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeW, cap = StrokeCap.Round),
        )
        var startAngle = -90f
        slices.forEachIndexed { i, value ->
            val fullSweep = (value / total) * 360f
            val sweep = fullSweep * progress
            if (sweep > 0.2f) {
                drawArc(
                    color = colors[i % colors.size],
                    startAngle = startAngle,
                    sweepAngle = sweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeW, cap = StrokeCap.Round),
                )
            }
            startAngle += fullSweep
        }
    }
}

// ── Savings pots ──────────────────────────────────────────────────────────────

@Composable
private fun SavingsPotsCard(
    pots: List<SavingsPot>,
    onAdd: () -> Unit,
    onRelease: (SavingsPot) -> Unit,
    onSpent: (SavingsPot) -> Unit,
    onDelete: (String) -> Unit,
) {
    val activePots = pots.filter { it.status == SavingsPotStatus.ACTIVE }
    val resolvedPots = pots.filter { it.status != SavingsPotStatus.ACTIVE }
    val maxAmount = activePots.maxOfOrNull { it.amount }?.takeIf { it > 0 } ?: 1.0
    val potColors = listOf(FiniGreenSoft, FiniTeal, FiniAmberWarm, FiniViolet)
    var resolvePot by remember { mutableStateOf<SavingsPot?>(null) }
    var showResolved by remember { mutableStateOf(false) }

    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Savings pots", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.onSurface.copy(0.055f))
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(50))
                    .clickable(onClick = onAdd)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
            ) {
                Text("+ New", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f))
            }
        }
        Spacer(Modifier.height(12.dp))

        if (activePots.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Tap + New to lock away savings.\nChoose whether the money comes out of your balance or is set aside separately.",
                    style = FiniBodyStyle,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                    lineHeight = 20.sp,
                    modifier = Modifier.padding(16.dp),
                )
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                activePots.forEachIndexed { i, pot ->
                    LiquidPotCard(
                        pot = pot,
                        fillFraction = (pot.amount / maxAmount).toFloat().coerceIn(0.10f, 0.88f),
                        accentColor = potColors[i % potColors.size],
                        onClick = { resolvePot = pot },
                    )
                }
            }
        }

        if (resolvedPots.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { showResolved = !showResolved }
                    .padding(vertical = 4.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    "Resolved (${resolvedPots.size})",
                    style = FiniLabelSm,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                )
                Text(if (showResolved) "▲" else "▼", style = FiniLabelSm.copy(fontSize = 9.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
            }
            if (showResolved) {
                Spacer(Modifier.height(6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    resolvedPots.sortedByDescending { it.resolvedAt ?: 0L }.forEach { pot ->
                        ResolvedPotRow(pot = pot, onDelete = { onDelete(pot.id) })
                    }
                }
            }
        }
    }

    resolvePot?.let { pot ->
        val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
        ResolvePotDialog(
            pot = pot,
            onRelease = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onRelease(pot)
                resolvePot = null
            },
            onSpent = {
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                onSpent(pot)
                resolvePot = null
            },
            onDelete = {
                onDelete(pot.id)
                resolvePot = null
            },
            onDismiss = { resolvePot = null },
        )
    }
}

@Composable
private fun ResolvedPotRow(pot: SavingsPot, onDelete: () -> Unit) {
    val released = pot.status == SavingsPotStatus.RELEASED
    val dateLabel = pot.resolvedAt?.let {
        remember(it) { SimpleDateFormat("dd MMM", Locale("en", "IN")).format(Date(it)) }
    } ?: ""
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(pot.name, style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${formatRupees(pot.amount)} · $dateLabel",
                    style = FiniLabelSm.copy(fontSize = 11.sp),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                )
            }
            GlassBadge(
                if (released) "Released" else "Spent",
                if (released) FiniGreenSoft else FiniAmberWarm,
            )
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Default.Delete,
                contentDescription = "Delete ${pot.name}",
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onDelete)
                    .padding(5.dp),
            )
        }
    }
}

@Composable
private fun ResolvePotDialog(
    pot: SavingsPot,
    onRelease: () -> Unit,
    onSpent: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val fromNet = pot.fundingSource == FundingSource.FROM_NET
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(pot.name, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${formatRupees(pot.amount)} set aside" +
                        if (fromNet) " from your balance" else " as separate money",
                    style = FiniBodyStyle,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f),
                )
                FundingSourceOption(
                    title = "Release",
                    detail = if (fromNet) {
                        "${formatRupees(pot.amount)} returns to your NET balance"
                    } else {
                        "Pot closes — NET balance unchanged (it was separate money)"
                    },
                    selected = false,
                    onClick = onRelease,
                )
                FundingSourceOption(
                    title = "Spent it",
                    detail = "Recorded as spent for its purpose — nothing returns to your balance",
                    selected = false,
                    onClick = onSpent,
                )
                TextButton(onClick = onDelete) {
                    Text("Delete pot (undo its creation)", color = FiniRoseAccent, fontSize = 13.sp)
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun LiquidPotCard(
    pot: SavingsPot,
    fillFraction: Float,
    accentColor: Color,
    onClick: () -> Unit = {},
) {
    var triggered by remember { mutableStateOf(false) }
    val animFill by animateFloatAsState(
        targetValue = if (triggered) fillFraction else 0f,
        animationSpec = tween(1600, easing = CubicBezierEasing(0.32f, 0.72f, 0.32f, 1f)),
        label = "potFill_${pot.id}",
    )
    LaunchedEffect(Unit) { triggered = true }

    val waveTransition = rememberInfiniteTransition(label = "wave_${pot.id}")
    val waveOffset by waveTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(animation = tween(4000, easing = LinearEasing)),
        label = "waveScroll",
    )

    Box(
        modifier = Modifier
            .size(width = 132.dp, height = 152.dp)
            .clip(RoundedCornerShape(24.dp))
            .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(0.14f), RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(0.04f))
            .clickable(onClick = onClick),
    ) {
        // Liquid fill with sine-wave top edge
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (animFill <= 0f) return@Canvas
            val fillH = size.height * animFill
            val baseY = size.height - fillH
            val waveAmp = size.height * 0.022f
            val shift = waveOffset * size.width
            val steps = 50

            val path = Path()
            val startY = baseY + waveAmp * sin((-shift / size.width) * 2f * PI.toFloat())
            path.moveTo(0f, startY)
            for (step in 1..steps) {
                val t = step.toFloat() / steps
                val x = t * size.width
                val y = baseY + waveAmp * sin(((x - shift) / size.width) * 2f * PI.toFloat())
                path.lineTo(x, y)
            }
            path.lineTo(size.width, size.height)
            path.lineTo(0f, size.height)
            path.close()

            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(accentColor.copy(alpha = 0.40f), accentColor.copy(alpha = 0.65f)),
                    startY = baseY,
                    endY = size.height,
                ),
            )
        }
        // Pot info overlay
        Column(
            modifier = Modifier.fillMaxSize().padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.onSurface.copy(0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Text("₹", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
            }
            Column {
                Text(pot.name, style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    formatRupees(pot.amount),
                    style = FiniNumberTextStyle.copy(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                )
                if (pot.note.isNotBlank()) {
                    Text(pot.note, style = FiniLabelSm.copy(fontSize = 10.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

// ── 50 / 30 / 20 rule card ───────────────────────────────────────────────────

@Composable
private fun Rule502030Card(analytics: AnalyticsSummary) {
    val savingsOk = analytics.savingsRate >= 20
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("50 / 30 / 20 rule", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
                    Text("Healthy ratios for the month", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                }
                Text(
                    if (savingsOk) "✨ ON TRACK" else "⚠ OFF TRACK",
                    style = FiniLabelSm,
                    fontWeight = FontWeight.Bold,
                    color = if (savingsOk) FiniGreenSoft else FiniAmberWarm,
                )
            }
            val income = analytics.totalIncome.takeIf { it > 0 } ?: 1.0
            listOf(
                Triple("Needs", analytics.needsAmount / (income * 0.5), FiniGreenSoft),
                Triple("Wants", analytics.wantsAmount / (income * 0.3), FiniAmberWarm),
                Triple("Savings", analytics.savingsAmount / (income * 0.2), FiniTeal),
            ).forEachIndexed { i, (label, ratio, color) ->
                RuleProgressRow(label, ratio.toFloat(), color, delayMs = 400 + i * 120)
            }
        }
    }
}

@Composable
private fun RuleProgressRow(label: String, ratio: Float, color: Color, delayMs: Int = 0) {
    val pct = (ratio * 100).toInt().coerceIn(0, 200)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = FiniBodyStyle, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
            Text(
                "$pct%",
                style = FiniNumberTextStyle.copy(fontSize = 12.sp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.66f),
            )
        }
        AnimatedBar(
            progress = ratio.coerceIn(0f, 1f),
            color = when {
                ratio > 1.0f -> BudgetOverRed
                ratio > 0.85f -> BudgetWarnAmber
                else -> color
            },
            height = 8.dp,
            delayMs = delayMs,
        )
    }
}

// ── Subscriptions card ────────────────────────────────────────────────────────

@Composable
private fun SubscriptionsCard(subscriptions: List<Subscription>) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Subscriptions", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
            subscriptions.take(5).forEach { sub ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(sub.merchant, style = FiniBodyStyle, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                    Text(
                        formatRupees(sub.amount),
                        style = FiniNumberTextStyle.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
        }
    }
}

// ── Burn rate card ────────────────────────────────────────────────────────────

@Composable
private fun BurnRateCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Daily burn rate", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Spacer(Modifier.height(4.dp))
                Text(
                    formatRupees(analytics.monthlyBurnRate / 30),
                    style = FiniNumberTextStyle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Monthly projection", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Spacer(Modifier.height(4.dp))
                Text(
                    formatRupees(analytics.monthlyBurnRate),
                    style = FiniNumberTextStyle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = FiniGreenAccent,
                )
            }
        }
    }
}

// ── Commitments card: money locked away outside the spendable balance ────────

@Composable
private fun CommitmentsCard(analytics: AnalyticsSummary) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Committed elsewhere", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                CommitmentStat("Lent out", analytics.lendsOutstanding, FiniAmberWarm)
                CommitmentStat("In pots", analytics.savingsPotsTotal, FiniTeal)
                CommitmentStat(
                    "Subscriptions",
                    analytics.subscriptionsTotal,
                    FiniViolet,
                    caption = if (analytics.subscriptionCount > 0) "${analytics.subscriptionCount} active" else null,
                    alignEnd = true,
                )
            }
        }
    }
}

@Composable
private fun CommitmentStat(
    label: String,
    amount: Double,
    color: Color,
    caption: String? = null,
    alignEnd: Boolean = false,
) {
    Column(horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start) {
        Text(label, style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
        Spacer(Modifier.height(4.dp))
        Text(
            formatRupees(amount),
            style = FiniNumberTextStyle,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        if (caption != null) {
            Text(caption, style = FiniLabelSm, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
        }
    }
}

// ── Emergency fund card ───────────────────────────────────────────────────────

@Composable
private fun EmergencyFundCard(analytics: AnalyticsSummary) {
    val months = analytics.emergencyFundMonths.coerceAtMost(6.0)
    val progress = (months / 6.0).toFloat().coerceIn(0f, 1f)
    val color = if (analytics.emergencyFundMonths >= 6) BudgetOkGreen else BudgetWarnAmber
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Emergency fund", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
            AnimatedBar(progress = progress, color = color, height = 8.dp)
            Text(
                "${String.format("%.1f", analytics.emergencyFundMonths)} months covered (target: 6 months)",
                style = FiniBodyStyle,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
            )
        }
    }
}

// ── Forecast card ─────────────────────────────────────────────────────────────

@Composable
private fun ForecastCard(forecast: Forecast) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(20.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text("Projected month-end", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Spacer(Modifier.height(4.dp))
                Text(
                    formatRupees(forecast.projectedBalance),
                    style = FiniNumberTextStyle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (forecast.projectedBalance >= 0) CreditGreen else DebitRed,
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text("Days left", style = FiniLabelSm, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Spacer(Modifier.height(4.dp))
                Text("${forecast.daysLeft}", style = FiniNumberTextStyle, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
        }
    }
}

// ── Goals card ────────────────────────────────────────────────────────────────

@Composable
private fun GoalsCard(
    goals: List<Goal>,
    onAdd: () -> Unit,
    onContribute: (Goal) -> Unit,
    onDelete: (String) -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Savings goals", style = FiniTitleSm, color = MaterialTheme.colorScheme.onSurface)
                TextButton(onClick = onAdd) { Text("+ Add", color = FiniGreenSoft) }
            }
            if (goals.isEmpty()) {
                Text(
                    "No goals yet — tap + Add to set a savings target.",
                    style = FiniBodyStyle,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                )
            } else {
                goals.forEach { goal ->
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(
                                goal.name + if (goal.isComplete) " ✓" else "",
                                style = FiniBodyStyle,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                "${formatRupees(goal.savedAmount)} / ${formatRupees(goal.targetAmount)}",
                                style = FiniLabelSm,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
                            )
                        }
                        AnimatedBar(
                            progress = goal.progress,
                            color = if (goal.isComplete) CreditGreen else FiniGreenAccent,
                            height = 6.dp,
                        )
                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                            TextButton(onClick = { onContribute(goal) }) {
                                Text("Add money", fontSize = 12.sp, color = FiniGreenSoft)
                            }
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

// ── Empty state ───────────────────────────────────────────────────────────────

@Composable
private fun EmptyDashboard() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GlassCard(modifier = Modifier.size(100.dp), cornerRadius = 28.dp) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("₹", fontSize = 42.sp, fontWeight = FontWeight.Bold, color = FiniGold.copy(alpha = 0.5f))
            }
        }
        Text("No transactions yet", style = FiniTitleMd, color = MaterialTheme.colorScheme.onSurface)
        Text(
            "Your financial summary will appear here\nonce SMS transactions are detected\nor you add one manually.",
            style = FiniBodyStyle,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
            textAlign = TextAlign.Center,
            lineHeight = 22.sp,
        )
    }
}

// ── Dialogs ───────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddSavingsPotDialog(
    onDismiss: () -> Unit,
    onAdd: (name: String, amount: Double, note: String, fundingSource: FundingSource) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var fundingSource by remember { mutableStateOf(FundingSource.FROM_NET) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Savings Pot", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                FundingSourceOption(
                    title = "From my balance",
                    detail = "NET drops by this amount now — returns if you release the pot",
                    selected = fundingSource == FundingSource.FROM_NET,
                    onClick = { fundingSource = FundingSource.FROM_NET },
                )
                FundingSourceOption(
                    title = "Separate money",
                    detail = "New money set aside — NET balance unchanged",
                    selected = fundingSource == FundingSource.SEPARATE,
                    onClick = { fundingSource = FundingSource.SEPARATE },
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Pot name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = { Text("₹", fontSize = 16.sp, color = FiniGold) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val a = amountText.toDoubleOrNull() ?: 0.0
                    if (name.isNotBlank() && a > 0) onAdd(name, a, note, fundingSource)
                },
                enabled = name.isNotBlank() && amountText.toDoubleOrNull().let { it != null && it > 0 },
            ) { Text("Add Pot") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun FundingSourceOption(
    title: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) FiniGreenAccent.copy(0.55f) else MaterialTheme.colorScheme.onSurface.copy(0.14f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) FiniGreenAccent.copy(0.10f) else MaterialTheme.colorScheme.onSurface.copy(0.04f))
            .border(1.dp, borderColor, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            if (selected) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            contentDescription = title,
            tint = if (selected) FiniGreenSoft else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f),
            modifier = Modifier.size(20.dp),
        )
        Column {
            Text(title, style = FiniLabelSm, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            Text(detail, style = FiniLabelSm.copy(fontSize = 11.sp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f), lineHeight = 14.sp)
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
            Button(onClick = { target.toDoubleOrNull()?.takeIf { it > 0 && name.isNotBlank() }?.let { onAdd(name, it, null) } }) { Text("Add") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
        title = { Text("New Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Goal name (e.g. Emergency fund)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
        confirmButton = { Button(onClick = { amount.toDoubleOrNull()?.let(onContribute) }) { Text("Add") } },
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
                Text(message, style = FiniBodyStyle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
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
                    val a = text.toDoubleOrNull() ?: 0.0
                    if (a >= 0) onConfirm(a)
                },
                enabled = text.toDoubleOrNull() != null,
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Skip") } },
    )
}

/**
 * Edit NET capital by Set / Add / Subtract — so a cash gift or withdrawal is a small adjustment, not
 * a full rewrite of the balance. Add/Subtract post an adjustment entry (visible in History/Activity);
 * Set posts the signed delta to reach the target.
 */
@Composable
private fun AdjustCapitalDialog(
    currentCapital: Double,
    onSet: (Double, String?) -> Unit,
    onAdd: (Double, String?) -> Unit,
    onSubtract: (Double, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    var mode by remember { mutableStateOf("Add") }
    var text by remember { mutableStateOf("") }
    var label by remember { mutableStateOf("") }
    val amount = text.toDoubleOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Adjust balance", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Current NET: ${formatRupees(currentCapital)}", style = FiniBodyStyle, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.42f))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Add", "Subtract", "Set").forEach { m ->
                        GlassFilterChip(selected = mode == m, onClick = { mode = m }, label = m)
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.filter { c -> c.isDigit() || c == '.' } },
                    label = { Text(if (mode == "Set") "Set NET to (₹)" else "Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    leadingIcon = { Text("₹", fontSize = 16.sp, color = FiniGold) },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(if (mode == "Subtract") "Note (e.g. ATM withdrawal)" else "Note (e.g. cash gift)") },
                    singleLine = true,
                )
                if (mode != "Set" && amount != null && amount > 0) {
                    val preview = if (mode == "Add") currentCapital + amount else currentCapital - amount
                    Text("New NET: ${formatRupees(preview)}", style = FiniLabelSm, color = FiniGreenSoft)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val a = amount ?: return@Button
                    val l = label.trim().ifBlank { null }
                    when (mode) {
                        "Add" -> onAdd(a, l)
                        "Subtract" -> onSubtract(a, l)
                        else -> onSet(a, l)
                    }
                },
                enabled = amount != null && amount > 0,
            ) { Text(mode) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

// ── Helpers ───────────────────────────────────────────────────────────────────

private fun formatRupees(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale("en", "IN")).format(amount)

@Composable
fun AdaptiveAmountText(
    amount: Double,
    color: Color,
    fontWeight: FontWeight = FontWeight.Bold,
    baseSize: androidx.compose.ui.unit.TextUnit = 18.sp,
    modifier: Modifier = Modifier,
) {
    val formatted = formatRupees(amount)
    val fontSize = when {
        formatted.length > 12 -> (baseSize.value * 0.65f).sp
        formatted.length > 10 -> (baseSize.value * 0.78f).sp
        formatted.length > 8 -> (baseSize.value * 0.88f).sp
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
