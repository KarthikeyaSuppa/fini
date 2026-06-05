package com.fini.presentation.chatbot

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Close
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import com.fini.data.llm.LlmStatus
import com.fini.domain.model.ChatActionResult
import com.fini.domain.model.ChatFormRequest
import com.fini.domain.model.ChatMessage
import com.fini.domain.model.ChatRole
import com.fini.domain.model.ChatSession
import com.fini.domain.model.FormField
import com.fini.domain.model.Transaction
import com.fini.domain.model.TransactionSource
import com.fini.domain.model.TransactionType
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.DebitRed
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.FiniNumberTextStyle
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassBubble
import com.fini.presentation.vault.VaultScreen
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val QUICK_CHIPS = listOf(
    "This month?",
    "Add transaction",
    "Show budgets",
    "Subscriptions",
    "Top spending",
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBotScreen(
    onDismiss: () -> Unit,
    viewModel: ChatBotViewModel = hiltViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        ChatBotContent(viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatBotContent(
    viewModel: ChatBotViewModel = hiltViewModel(),
    modifier: Modifier = Modifier,
) {
    val messages by viewModel.messages.collectAsState()
    val isThinking by viewModel.isThinking.collectAsState()
    val streamingText by viewModel.streamingText.collectAsState()
    val llmStatus by viewModel.llmStatus.collectAsState()
    val fillingState by viewModel.fillingState.collectAsState()
    val incompleteTransactions by viewModel.incompleteTransactions.collectAsState()
    val pastSessions by viewModel.pastSessions.collectAsState()
    val viewingSession by viewModel.viewingSession.collectAsState()
    val activeFormRequest by viewModel.activeFormRequest.collectAsState()
    val listState = rememberLazyListState()

    var inputText by remember { mutableStateOf("") }
    var showLlmProfile by remember { mutableStateOf(false) }
    var showIncompleteSheet by remember { mutableStateOf(false) }
    var showSessionsSheet by remember { mutableStateOf(false) }
    var showVaultSheet by remember { mutableStateOf(false) }

    LaunchedEffect(messages.size, streamingText?.take(20)) {
        val extra = if (streamingText != null || (isThinking && streamingText == null)) 1 else 0
        val idx = (messages.size - 1 + extra).coerceAtLeast(0)
        if (messages.isNotEmpty() || extra > 0) {
            try { listState.animateScrollToItem(idx) } catch (_: Exception) {}
        }
    }

    Column(modifier = modifier.fillMaxSize()) {
        // ── Header ────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // AI Profile icon — tappable, color-coded by LLM state
            LlmProfileAvatar(
                status = llmStatus,
                onClick = { showLlmProfile = true },
                modifier = Modifier.padding(end = 10.dp),
            )

            Column(modifier = Modifier.weight(1f)) {
                Text("Ask Bot", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = FiniGold)
                Text(
                    text = llmStatus.statusLabel,
                    fontSize = 12.sp,
                    color = llmStatusColor(llmStatus).copy(alpha = 0.85f),
                )
            }
            IconButton(onClick = { viewModel.clearHistory() }) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Clear chat history",
                    tint = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                    modifier = Modifier.size(20.dp),
                )
            }
            // Vault access — swipe up or tap to open
            IconButton(onClick = { showVaultSheet = true }) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = "Password Vault",
                    tint = FiniGold.copy(0.7f),
                    modifier = Modifier.size(20.dp),
                )
            }
            if (pastSessions.isNotEmpty()) {
                BadgedBox(
                    badge = { Badge { Text("${pastSessions.size}", fontSize = 9.sp) } },
                    modifier = Modifier.padding(end = 2.dp),
                ) {
                    IconButton(onClick = { showSessionsSheet = true }) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = "Past sessions",
                            tint = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        if (fillingState != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(8.dp),
            ) {
                Row(
                    modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Completing transaction details…",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = { viewModel.cancelFilling() },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    ) {
                        Text("Cancel", fontSize = 11.sp, color = MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
            }
        }

        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

        // ── Messages ─────────────────────────────────────────────────────────
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(messages, key = { it.id }) { msg -> MessageBubble(msg, viewModel = viewModel) }
            streamingText?.let { text ->
                item(key = "streaming") {
                    Row(modifier = Modifier.fillMaxWidth()) { StreamingBubble(text = text) }
                }
            }
            if (isThinking && streamingText == null) {
                item(key = "thinking") { Row(modifier = Modifier.fillMaxWidth()) { ThinkingBubble() } }
            }
        }

        // ── Quick chips ───────────────────────────────────────────────────────
        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(QUICK_CHIPS, key = { it }) { chip ->
                AssistChip(
                    onClick = { viewModel.sendMessage(chip); inputText = "" },
                    label = { Text(chip, fontSize = 12.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f),
                        labelColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                    ),
                )
            }
        }

        // ── Structured form card ─────────────────────────────────────────────
        activeFormRequest?.let { formReq ->
            ChatFormCard(
                formRequest = formReq,
                onSubmit = { values -> viewModel.submitForm(values) },
                onDismiss = { viewModel.dismissForm() },
            )
        }

        // ── Vault Swipe-Up Handle ──────────────────────────────────────
        // Tap OR swipe upward to open the vault
        var swipeDeltaY by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp)
                .clickable { showVaultSheet = true }
                .pointerInput(Unit) {
                    detectVerticalDragGestures(
                        onDragStart = { swipeDeltaY = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            swipeDeltaY += dragAmount
                            if (swipeDeltaY < -80f) { // dragged upward
                                showVaultSheet = true
                                swipeDeltaY = 0f
                            }
                        },
                        onDragEnd = { swipeDeltaY = 0f },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            // Pill handle
            Box(
                modifier = Modifier
                    .width(48.dp)
                    .height(4.dp)
                    .background(FiniGold.copy(0.45f), RoundedCornerShape(2.dp)),
            )
            // Hint label at the right
            Row(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    modifier = Modifier.size(11.dp),
                    tint = FiniGold.copy(0.5f),
                )
                Text(
                    "Vault",
                    fontSize = 10.sp,
                    color = FiniGold.copy(0.5f),
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // ── Input ─────────────────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .imePadding(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Ask anything or describe a transaction…", fontSize = 13.sp) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                maxLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                    unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.05f),
                ),
            )
            Spacer(Modifier.width(8.dp))
            FloatingActionButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        viewModel.sendMessage(inputText.trim())
                        inputText = ""
                    }
                },
                modifier = Modifier.size(48.dp),
                containerColor = FiniGold,
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(20.dp))
            }
        }
    }

    // ── Vault Sheet ───────────────────────────────────────────────────────────
    if (showVaultSheet) {
        ModalBottomSheet(
            onDismissRequest = { showVaultSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            VaultScreen()
        }
    }

    // ── LLM Profile Sheet ─────────────────────────────────────────────────────
    if (showLlmProfile) {
        ModalBottomSheet(
            onDismissRequest = { showLlmProfile = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            LlmProfileSheet(status = llmStatus, onRefresh = { viewModel.refreshLlm() })
        }
    }

    // ── Incomplete Transactions Sheet ─────────────────────────────────────────
    if (showIncompleteSheet && incompleteTransactions.isNotEmpty()) {
        ModalBottomSheet(
            onDismissRequest = { showIncompleteSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            IncompleteTransactionsSheet(
                transactions = incompleteTransactions,
                onTransactionClick = { txn ->
                    showIncompleteSheet = false
                    viewModel.startFilling(txn)
                },
            )
        }
    }

    // ── Past Sessions Sheet ───────────────────────────────────────────────────
    if (showSessionsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSessionsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SessionsSheet(
                sessions = pastSessions,
                onSessionClick = { session ->
                    showSessionsSheet = false
                    viewModel.viewPastSession(session)
                },
                onDeleteSession = { viewModel.deletePastSession(it.id) },
                onDeleteAll = { viewModel.deleteAllPastSessions() },
            )
        }
    }

    // ── Session viewer (read-only messages) ───────────────────────────────────
    viewingSession?.let { (session, msgs) ->
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeSessionViewer() },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            SessionViewer(session = session, messages = msgs)
        }
    }
}

// ── LLM Profile Avatar ────────────────────────────────────────────────────────

@Composable
private fun LlmProfileAvatar(
    status: LlmStatus,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseColor = llmStatusColor(status)
    val isPulsing = status.isInitializing || status.isWarmingUp

    val pulseAlpha by rememberInfiniteTransition(label = "pulse")
        .animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(700, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "pulseAlpha",
        )

    val ringAlpha = if (isPulsing) pulseAlpha else 1f

    Box(
        modifier = modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(
                brush = Brush.radialGradient(
                    colors = listOf(baseColor.copy(alpha = 0.25f), baseColor.copy(alpha = 0.08f)),
                ),
            )
            .border(1.5.dp, baseColor.copy(alpha = ringAlpha), CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "AI",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = baseColor.copy(alpha = ringAlpha),
        )
    }
}

@Composable
private fun llmStatusColor(status: LlmStatus): Color = when {
    status.isInitializing || status.isWarmingUp -> MaterialTheme.colorScheme.tertiary
    status.isReady && status.warmupPassed       -> CreditGreen
    status.isReady                              -> MaterialTheme.colorScheme.primary
    status.initFailed                           -> MaterialTheme.colorScheme.error
    status.isDownloaded                         -> MaterialTheme.colorScheme.secondary
    else                                        -> MaterialTheme.colorScheme.onSurface.copy(0.4f)
}

// ── LLM Profile Sheet ─────────────────────────────────────────────────────────

@Composable
private fun LlmProfileSheet(status: LlmStatus, onRefresh: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("AI Model Status", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            IconButton(onClick = onRefresh) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Refresh status",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        Spacer(Modifier.height(4.dp))

        // ── Identity card ─────────────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Model", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.55f), modifier = Modifier.weight(0.35f))
                    Text(status.modelName, fontSize = 13.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(0.65f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Size", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.55f), modifier = Modifier.weight(0.35f))
                    Text(
                        if (status.modelSizeBytes > 0) "%.1f MB".format(status.modelSizeBytes / 1_000_000.0) else "—",
                        fontSize = 13.sp,
                        modifier = Modifier.weight(0.65f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Architecture", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.55f), modifier = Modifier.weight(0.35f))
                    Text("arm64-v8a  •  GGUF Q4_K_M", fontSize = 13.sp, modifier = Modifier.weight(0.65f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Context", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.55f), modifier = Modifier.weight(0.35f))
                    Text("${status.nCtx} tokens  •  ${status.nThreads} threads", fontSize = 13.sp, modifier = Modifier.weight(0.65f))
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        // ── Status steps ──────────────────────────────────────────────────────
        Text("Initialization", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(2.dp))

        StatusRow("Downloaded",  check = status.isDownloaded, pending = !status.isDownloaded,
            detail = if (status.isDownloaded) "%.1f MB".format(status.modelSizeBytes / 1_000_000.0) else "Not present — download from Settings")
        StatusRow("JNI Library", check = status.jniLoaded, pending = !status.isDownloaded && !status.jniLoaded,
            detail = if (status.jniLoaded) "libllama.so loaded" else if (status.isDownloaded) "Not loaded" else "Waiting for download")
        StatusRow("LLM Context", check = status.isReady,
            pending = status.isInitializing,
            inProgress = status.isInitializing,
            detail = when {
                status.isReady        -> "Ready  •  init in ${status.initDurationMs}ms"
                status.isInitializing -> "Loading model into memory…"
                status.initFailed     -> "Failed"
                status.isDownloaded   -> "Not started"
                else                  -> "Waiting"
            })
        StatusRow("Warmup Test", check = status.warmupPassed,
            pending = !status.isReady && !status.isWarmingUp,
            inProgress = status.isWarmingUp,
            detail = when {
                status.warmupPassed  -> "${status.warmupDurationMs}ms  •  ${"%.1f".format(status.warmupTokensPerSec ?: 0f)} tok/s"
                status.isWarmingUp   -> "Running test inference…"
                status.isReady       -> "Not run yet"
                else                 -> "Waiting"
            })

        // ── Error box ─────────────────────────────────────────────────────────
        if (status.initFailed && status.initError != null) {
            Spacer(Modifier.height(8.dp))
            Text("Error Log", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(2.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    text = status.initError,
                    fontSize = 12.sp,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    lineHeight = 18.sp,
                )
            }
            Text(
                "Fix: Settings → AI Model → Delete → re-download. If error persists, the bundled libllama.so may not have the JNI bindings for this app package.",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        // ── Warmup sample ─────────────────────────────────────────────────────
        if (status.warmupPassed && status.warmupSample != null) {
            Spacer(Modifier.height(8.dp))
            Text("Warmup Response", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
            ) {
                Text(
                    "\"${status.warmupSample}\"",
                    fontSize = 13.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp),
                )
            }
        }

        // ── Runtime stats ─────────────────────────────────────────────────────
        if (status.totalInferences > 0) {
            Spacer(Modifier.height(8.dp))
            Text("Runtime Stats", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(2.dp))
            GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 12.dp) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatRow("Total inferences", "${status.totalInferences}")
                    if (status.lastInferenceDurationMs != null)
                        StatRow("Last inference", "${status.lastInferenceDurationMs}ms")
                }
            }
        }

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun StatusRow(
    label: String,
    check: Boolean,
    pending: Boolean = false,
    inProgress: Boolean = false,
    detail: String = "",
) {
    val isPulsing = inProgress
    val pulseAlpha by rememberInfiniteTransition(label = "statusPulse")
        .animateFloat(
            initialValue = 0.4f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(600), RepeatMode.Reverse),
            label = "statusRowPulse",
        )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val (icon, color) = when {
            check      -> "✓" to CreditGreen
            inProgress -> "⟳" to MaterialTheme.colorScheme.tertiary
            pending    -> "○" to MaterialTheme.colorScheme.onSurface.copy(0.3f)
            else       -> "✗" to MaterialTheme.colorScheme.error
        }
        Text(
            icon, fontSize = 15.sp,
            color = if (isPulsing) color.copy(alpha = pulseAlpha) else color,
            modifier = Modifier.width(24.dp),
        )
        Column {
            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            if (detail.isNotBlank())
                Text(detail, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
        }
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.55f))
        Text(value, fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Message Bubble ────────────────────────────────────────────────────────────

@Composable
private fun BotMessageText(text: String) {
    val goldColor = FiniGold
    val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
    val lines = text.split('\n')
    val hasList = lines.any { it.trimStart().matches(Regex("""^[-*]\s+.+""")) || it.trimStart().matches(Regex("""^\d+\.\s+.+""")) }
    val hasTable = lines.any { it.trim().startsWith("|") && it.trim().endsWith("|") }

    if (hasList || hasTable) {
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            var tableBuffer = mutableListOf<String>()
            for (line in lines) {
                val trimmed = line.trim()
                when {
                    hasTable && trimmed.startsWith("|") && trimmed.endsWith("|") -> tableBuffer.add(line)
                    tableBuffer.isNotEmpty() -> {
                        TableBlock(tableBuffer)
                        tableBuffer = mutableListOf()
                        RenderLine(line, goldColor, surfaceVar)
                    }
                    trimmed.matches(Regex("""^[-*]\s+.+""")) -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("•", fontSize = 14.sp, color = goldColor, modifier = Modifier.padding(top = 1.dp))
                            InlineMarkdownText(trimmed.removePrefix("-").removePrefix("*").trimStart(), goldColor, surfaceVar)
                        }
                    }
                    trimmed.matches(Regex("""^\d+\.\s+.+""")) -> {
                        val num = trimmed.takeWhile { it.isDigit() }
                        val content = trimmed.dropWhile { it.isDigit() }.removePrefix(".").trimStart()
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("$num.", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = goldColor, modifier = Modifier.padding(top = 1.dp))
                            InlineMarkdownText(content, goldColor, surfaceVar)
                        }
                    }
                    else -> RenderLine(line, goldColor, surfaceVar)
                }
            }
            if (tableBuffer.isNotEmpty()) TableBlock(tableBuffer)
        }
    } else {
        val annotated = rememberInlineMarkdown(text, goldColor, surfaceVar)
        Text(text = annotated, fontSize = 14.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun RenderLine(line: String, goldColor: Color, surfaceVar: Color) {
    if (line.isNotBlank()) {
        val annotated = rememberInlineMarkdown(line, goldColor, surfaceVar)
        Text(text = annotated, fontSize = 14.sp, lineHeight = 22.sp)
    }
}

@Composable
private fun InlineMarkdownText(text: String, goldColor: Color, surfaceVar: Color) {
    val annotated = rememberInlineMarkdown(text, goldColor, surfaceVar)
    Text(text = annotated, fontSize = 14.sp, lineHeight = 20.sp)
}

@Composable
private fun TableBlock(rows: List<String>) {
    // Overflow guard: if total table content is too large, render as plain text lines
    if (rows.sumOf { it.length } > 2000) {
        val gold = FiniGold
        val surfaceVar = MaterialTheme.colorScheme.surfaceVariant
        Column { rows.forEach { RenderLine(it, gold, surfaceVar) } }
        return
    }
    val parsed = rows
        .filter { !it.trim().replace("|", "").replace("-", "").replace(" ", "").isEmpty() }
        .map { row -> row.trim().trim('|').split("|").map { it.trim() } }
    if (parsed.isEmpty()) return
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 8.dp) {
        Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            parsed.forEachIndexed { idx, cols ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    cols.forEachIndexed { colIdx, cell ->
                        Text(
                            cell,
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp,
                            fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (idx == 0) FiniGold else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (idx == 0) HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
            }
        }
    }
}

@Composable
private fun rememberInlineMarkdown(text: String, goldColor: Color, surfaceVar: Color) =
    remember(text, goldColor, surfaceVar) {
        buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                when {
                    text.startsWith("**", i) -> {
                        val end = text.indexOf("**", i + 2)
                        if (end > i + 2) {
                            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(text.substring(i + 2, end)) }
                            i = end + 2
                        } else { append(text[i]); i++ }
                    }
                    text.startsWith("*", i) && !text.startsWith("**", i) -> {
                        val end = text.indexOf("*", i + 1)
                        if (end > i + 1) {
                            withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                            i = end + 1
                        } else { append(text[i]); i++ }
                    }
                    text.startsWith("`", i) -> {
                        val end = text.indexOf("`", i + 1)
                        if (end > i + 1) {
                            withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = surfaceVar.copy(0.5f))) {
                                append(text.substring(i + 1, end))
                            }
                            i = end + 1
                        } else { append(text[i]); i++ }
                    }
                    text[i] == '₹' -> {
                        val start = i
                        i++
                        while (i < text.length && (text[i].isDigit() || text[i] == ',' || text[i] == '.')) i++
                        withStyle(SpanStyle(color = goldColor, fontWeight = FontWeight.SemiBold, fontFamily = FontFamily.Monospace)) {
                            append(text.substring(start, i))
                        }
                    }
                    else -> { append(text[i]); i++ }
                }
            }
        }
    }

@Composable
private fun MessageBubble(
    message: ChatMessage,
    viewModel: ChatBotViewModel? = null,
) {
    val isUser = message.role == ChatRole.USER
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val clipboard = LocalClipboardManager.current
    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = alignment) {
        GlassBubble(
            isUser = isUser,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            if (isUser) {
                Text(text = message.text, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface, lineHeight = 20.sp)
            } else {
                BotMessageText(text = message.text)
            }
        }

        message.actionResult?.let { result ->
            Spacer(Modifier.height(4.dp))
            ActionResultCard(result, viewModel = viewModel)
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(
                text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(message.timestamp)),
                fontSize = 10.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.4f),
            )
            IconButton(
                onClick = { clipboard.setText(AnnotatedString(message.text)) },
                modifier = Modifier.size(20.dp),
            ) {
                Icon(
                    Icons.Default.ContentCopy,
                    contentDescription = "Copy message",
                    modifier = Modifier.size(12.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(0.3f),
                )
            }
        }
    }
}

@Composable
private fun ActionResultCard(
    result: ChatActionResult,
    viewModel: ChatBotViewModel? = null,
) {
    GlassCard(modifier = Modifier.widthIn(max = 300.dp), cornerRadius = 12.dp) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            when (result) {
                is ChatActionResult.TransactionCreated -> {
                    val tx = result.transaction
                    Text("Transaction Created", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = CreditGreen)
                    Text("${tx.merchant} · ${fmt(tx.amount)}", fontSize = 13.sp)
                    Text(tx.category.replaceFirstChar { it.uppercase() }, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                }
                is ChatActionResult.TransactionDeleted -> {
                    Text("Transaction Deleted", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = DebitRed)
                    Text("${result.merchant} · ${fmt(result.amount)}", fontSize = 13.sp)
                }
                is ChatActionResult.BudgetSet -> {
                    Text("Budget Updated", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Text("${result.category.replaceFirstChar { it.uppercase() }}: ${fmt(result.limit)}/month", fontSize = 13.sp)
                }
                is ChatActionResult.SpendingQuery -> {
                    if (result.categoryFilter != null) {
                        Text(result.categoryFilter.replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        Text(fmt(result.total), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = DebitRed)
                        Text("spent this month", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                    } else {
                        Text("Spending Breakdown", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        result.breakdown.entries.sortedByDescending { it.value }.take(4).forEach { (cat, amt) ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(cat.replaceFirstChar { it.uppercase() }, fontSize = 12.sp)
                                Text(fmt(amt), fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
                is ChatActionResult.BalanceQuery -> {
                    Text("This Month", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Income", fontSize = 12.sp, color = CreditGreen)
                        Text(fmt(result.income), fontSize = 12.sp, color = CreditGreen)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Expenses", fontSize = 12.sp, color = DebitRed)
                        Text(fmt(result.expenses), fontSize = 12.sp, color = DebitRed)
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 2.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Net", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(fmt(result.net), fontSize = 13.sp, fontWeight = FontWeight.Bold,
                            color = if (result.net >= 0) CreditGreen else DebitRed)
                    }
                }
                is ChatActionResult.BudgetQuery -> {
                    if (result.statuses.isEmpty()) {
                        Text("No budgets set", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                    } else {
                        Text("Budget Status", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        result.statuses.take(4).forEach { status ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("${status.category.icon} ${status.category.name}", fontSize = 12.sp)
                                Text("${(status.budget.percentUsed * 100).toInt()}%", fontSize = 12.sp,
                                    color = if (status.budget.isOverBudget) DebitRed else CreditGreen)
                            }
                        }
                    }
                }
                is ChatActionResult.LendCreated -> {
                    Text("Lend Recorded", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FiniGold)
                    Text("${result.person} owes you ${fmt(result.amount)}", fontSize = 13.sp)
                    result.dueDate?.let {
                        Text(
                            "Due ${SimpleDateFormat("dd MMM, h:mm a", Locale.getDefault()).format(Date(it))}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                        )
                    }
                }
                is ChatActionResult.MathResult -> {
                    Text("Result", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Text(result.formatted, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold,
                        style = FiniNumberTextStyle, color = CreditGreen)
                    Text(result.expression, fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f), fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace)
                }
                is ChatActionResult.TransactionUpdated -> {
                    Text("Transaction Updated", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Before", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            Text(result.beforeMerchant, fontSize = 12.sp, color = DebitRed)
                            Text(fmt(result.beforeAmount), fontSize = 12.sp, color = DebitRed)
                        }
                        Text("→", fontSize = 16.sp, modifier = androidx.compose.ui.Modifier.padding(horizontal = 8.dp))
                        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                            Text("After", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            Text(result.afterMerchant, fontSize = 12.sp, color = CreditGreen)
                            Text(fmt(result.afterAmount), fontSize = 12.sp, color = CreditGreen)
                        }
                    }
                    Text(result.afterCategory.replaceFirstChar { it.uppercase() }, fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                }
                is ChatActionResult.ToolCall -> {
                    Text("Tool Call: ${result.toolName}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.secondary)
                    Text(result.args, fontSize = 10.sp, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                }
                is ChatActionResult.ToolResult -> {
                    Text("Result from ${result.toolName}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = CreditGreen)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            result.result,
                            modifier = Modifier.padding(8.dp),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 16.sp
                        )
                    }
                }
                is ChatActionResult.BatchEditProposal -> {
                    Text("Batch Edit Proposal", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = FiniGold)
                    Text(result.summary, fontSize = 13.sp)
                    if (viewModel != null) {
                        Button(
                            onClick = { viewModel.confirmBatchEdit(result.targetIds, result.newCategory, result.newMerchant) },
                            modifier = Modifier.fillMaxWidth().height(36.dp),
                            contentPadding = PaddingValues(0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = FiniGold)
                        ) {
                            Text("Confirm Changes", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    } else {
                        Text("(Confirmation unavailable in history)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.4f))
                    }
                }
            }
        }
    }
}

@Composable
private fun ThinkingBubble() {
    GlassBubble(
        isUser = false,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurface.copy(0.4f))
                )
            }
        }
    }
}

@Composable
private fun StreamingBubble(text: String) {
    val cursorAlpha by rememberInfiniteTransition(label = "cursor")
        .animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(480, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "cursorAlpha",
        )
    GlassBubble(isUser = false) {
        Text(
            text = text + if (cursorAlpha > 0.5f) "▌" else " ",
            fontSize = 14.sp,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
        )
    }
}

private fun fmt(amount: Double): String =
    NumberFormat.getCurrencyInstance(Locale.forLanguageTag("en-IN")).format(amount)

// ── Structured Form Card ──────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChatFormCard(
    formRequest: ChatFormRequest,
    onSubmit: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val fields: List<FormField> = when (formRequest) {
        is ChatFormRequest.AddTransaction -> formRequest.fields
        is ChatFormRequest.AddLend -> formRequest.fields
        is ChatFormRequest.ModifyTransaction -> formRequest.fields
    }
    val state = remember(formRequest) {
        mutableStateMapOf<String, String>().apply {
            fields.forEach { field ->
                val prefill = when (field) {
                    is FormField.TextInput -> field.prefill
                    is FormField.AmountInput -> field.prefill
                    is FormField.Picker -> field.prefill
                }
                if (prefill.isNotBlank()) this[field.key] = prefill
            }
        }
    }

    GlassCard(modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), cornerRadius = 16.dp) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    when (formRequest) {
                        is ChatFormRequest.AddTransaction -> "Add Transaction"
                        is ChatFormRequest.AddLend -> "Record Lend"
                        is ChatFormRequest.ModifyTransaction -> "Edit Transaction"
                    },
                    fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = FiniGold,
                )
                IconButton(onClick = onDismiss, modifier = Modifier.size(24.dp)) {
                    Icon(Icons.Default.Close, contentDescription = "Cancel form", modifier = Modifier.size(16.dp))
                }
            }

            fields.forEach { field ->
                when (field) {
                    is FormField.TextInput -> OutlinedTextField(
                        value = state[field.key] ?: "",
                        onValueChange = { state[field.key] = it },
                        label = { Text(field.label, fontSize = 12.sp) },
                        placeholder = if (field.hint.isNotBlank()) ({ Text(field.hint, fontSize = 12.sp) }) else null,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                    )
                    is FormField.AmountInput -> OutlinedTextField(
                        value = state[field.key] ?: "",
                        onValueChange = { state[field.key] = it },
                        label = { Text(field.label, fontSize = 12.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        leadingIcon = { Text("₹", fontSize = 16.sp, color = FiniGold) },
                    )
                    is FormField.Picker -> {
                        var expanded by remember { mutableStateOf(false) }
                        ExposedDropdownMenuBox(
                            expanded = expanded,
                            onExpandedChange = { expanded = !expanded },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = (state[field.key] ?: field.prefill).ifBlank { field.options.firstOrNull() ?: "" },
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(field.label, fontSize = 12.sp) },
                                modifier = Modifier.fillMaxWidth().menuAnchor(),
                                shape = RoundedCornerShape(10.dp),
                                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                            )
                            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                                field.options.forEach { option ->
                                    DropdownMenuItem(
                                        text = { Text(option.replaceFirstChar { it.uppercase() }, fontSize = 13.sp) },
                                        onClick = { state[field.key] = option; expanded = false },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Button(
                onClick = { onSubmit(state.toMap()) },
                modifier = Modifier.fillMaxWidth().height(44.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FiniGold),
            ) {
                Text("Submit", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

// ── Past Sessions Sheet ───────────────────────────────────────────────────────

@Composable
private fun SessionsSheet(
    sessions: List<ChatSession>,
    onSessionClick: (ChatSession) -> Unit,
    onDeleteSession: (ChatSession) -> Unit,
    onDeleteAll: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Chat History", fontWeight = FontWeight.Bold, fontSize = 18.sp)
            if (sessions.isNotEmpty()) {
                TextButton(onClick = onDeleteAll) {
                    Text("Clear all", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                }
            }
        }
        Text(
            "${sessions.size} past session${if (sessions.size != 1) "s" else ""}",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
            modifier = Modifier.padding(bottom = 12.dp, top = 2.dp),
        )
        if (sessions.isEmpty()) {
            Text(
                "No past sessions yet. Your conversations will appear here after you close the app.",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                modifier = Modifier.padding(vertical = 16.dp),
            )
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 32.dp),
            ) {
                items(sessions, key = { it.id }) { session ->
                    SessionListItem(
                        session = session,
                        onClick = { onSessionClick(session) },
                        onDelete = { onDeleteSession(session) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionListItem(
    session: ChatSession,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    GlassCard(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        cornerRadius = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(14.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = session.title.ifBlank { "Session" },
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault())
                        .format(Date(session.startedAt)),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                )
                Text(
                    text = "${session.messageCount} message${if (session.messageCount != 1) "s" else ""}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete session",
                    tint = MaterialTheme.colorScheme.error.copy(0.6f),
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

// ── Session Viewer (read-only) ────────────────────────────────────────────────

@Composable
private fun SessionViewer(
    session: ChatSession,
    messages: List<ChatMessage>,
) {
    val dateStr = SimpleDateFormat("dd MMM yyyy  HH:mm", Locale.getDefault())
        .format(Date(session.startedAt))
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
    ) {
        Text(
            session.title.ifBlank { "Session" },
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
        )
        Text(
            dateStr,
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
            modifier = Modifier.padding(bottom = 12.dp),
        )
        HorizontalDivider()
        LazyColumn(
            contentPadding = PaddingValues(vertical = 8.dp, horizontal = 0.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 500.dp),
        ) {
            items(messages, key = { it.id }) { msg ->
                MessageBubble(msg)
            }
        }
    }
}

// ── Incomplete Transactions Sheet ─────────────────────────────────────────────

@Composable
private fun IncompleteTransactionsSheet(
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
            contentPadding = PaddingValues(bottom = 32.dp),
        ) {
            items(transactions, key = { it.id }) { txn ->
                IncompleteTransactionItem(transaction = txn, onClick = { onTransactionClick(txn) })
            }
        }
    }
}

@Composable
private fun IncompleteTransactionItem(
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
                        text = if (transaction.merchant.equals("Unknown", ignoreCase = true))
                            "Unknown merchant"
                        else
                            transaction.merchant,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = if (transaction.merchant.equals("Unknown", ignoreCase = true))
                            MaterialTheme.colorScheme.error
                        else
                            MaterialTheme.colorScheme.onSurface,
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
                    text = "${if (transaction.type == TransactionType.DEBIT) "-" else "+"}${fmt(transaction.amount)}",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = if (transaction.type == TransactionType.DEBIT) DebitRed else CreditGreen,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (transaction.merchant.equals("Unknown", ignoreCase = true))
                    MissingChip("Unknown merchant")
                if (transaction.source == TransactionSource.SMS && transaction.description.isBlank())
                    MissingChip("No description")
                if (transaction.source == TransactionSource.SMS &&
                    transaction.category.equals("other", ignoreCase = true))
                    MissingChip("Uncategorized")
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
