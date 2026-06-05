package com.fini.presentation.settings

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.data.preferences.ThemeMode
import com.fini.presentation.theme.CreditGreen
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import com.fini.presentation.theme.GlassBadge
import com.fini.presentation.theme.GlassScreenHeader
import com.fini.presentation.theme.SectionEyebrow

private enum class SettingsTab { Appearance, Security, Sms, Ai, Finance }

// ── AI Model presets ──────────────────────────────────────────────────────────

private data class ModelPreset(
    val name: String,
    val tag: String,
    val sizeLabel: String,
    val url: String,
    val filename: String,
)

private val MODEL_PRESETS = listOf(
    ModelPreset(
        "Qwen2.5 — 0.5B", "Fastest · recommended", "~400 MB",
        "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/Qwen2.5-0.5B-Instruct-Q4_K_M.gguf",
        "Qwen2.5-0.5B-Instruct-Q4_K_M.gguf",
    ),
    ModelPreset(
        "Qwen2.5 — 1.5B", "Balanced quality", "~950 MB",
        "https://huggingface.co/Qwen/Qwen2.5-1.5B-Instruct-GGUF/resolve/main/Qwen2.5-1.5B-Instruct-Q4_K_M.gguf",
        "Qwen2.5-1.5B-Instruct-Q4_K_M.gguf",
    ),
    ModelPreset(
        "Gemma 2 — 2B IT", "Best quality", "~1.6 GB",
        "https://huggingface.co/bartowski/gemma-2-2b-it-GGUF/resolve/main/gemma-2-2b-it-Q4_K_M.gguf",
        "gemma-2-2b-it-Q4_K_M.gguf",
    ),
    ModelPreset(
        "Custom URL", "Paste your own GGUF link", "varies",
        "", "",
    ),
)

// ── Screen ────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onDismiss: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val modelDownloaded by viewModel.isModelDownloaded.collectAsState()
    val downloadUi by viewModel.downloadUi.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val modelDownloadUrl by viewModel.modelDownloadUrl.collectAsState()
    val modelFilename by viewModel.modelFilename.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    var activeTab by remember { mutableStateOf(SettingsTab.Appearance) }
    var urlText by remember(modelDownloadUrl) { mutableStateOf(modelDownloadUrl) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .navigationBarsPadding()
            .imePadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        GlassScreenHeader(title = "Settings", subtitle = "Preferences, security, AI model, and export")

        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 18.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 12.dp, horizontal = 14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                SettingsTab.entries.forEach { tab ->
                    GlassFilterChip(
                        selected = activeTab == tab,
                        onClick = { activeTab = tab },
                        label = when (tab) {
                            SettingsTab.Appearance -> "Look"
                            SettingsTab.Security   -> "Security"
                            SettingsTab.Sms        -> "SMS"
                            SettingsTab.Ai         -> "AI"
                            SettingsTab.Finance    -> "Finance"
                        },
                    )
                }
            }
        }

        when (activeTab) {
            SettingsTab.Appearance -> AppearanceTab(themeMode = themeMode, onTheme = viewModel::setTheme)
            SettingsTab.Security -> SecurityTab(
                onChangePin = viewModel::onChangePinRequest,
                onSmsPermission = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.parse("package:${context.packageName}")
                    })
                },
                onAlarmPermission = {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                },
            )
            SettingsTab.Sms -> SmsTab(
                scanTime = viewModel.scanTime.collectAsState().value,
                isScanning = isScanning,
                smsGranted = androidx.core.content.ContextCompat.checkSelfPermission(
                    context, android.Manifest.permission.READ_SMS,
                ) == android.content.pm.PackageManager.PERMISSION_GRANTED,
                onScanTime = { h, m -> viewModel.setScanTime(context, h, m) },
                onScanNow = { viewModel.scanNow(context) },
                onSmsPermission = {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = android.net.Uri.parse("package:${context.packageName}")
                    })
                },
                onAlarmPermission = {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                },
            )
            SettingsTab.Ai -> AiTab(
                modelDownloaded = modelDownloaded,
                modelFilename = modelFilename,
                downloadUi = downloadUi,
                urlText = urlText,
                onUrlChange = { urlText = it; viewModel.setModelUrl(it) },
                onFilenameChange = viewModel::setModelFilename,
                onResetUrl = {
                    viewModel.resetModelUrl()
                    urlText = modelDownloadUrl
                },
                onDownload = viewModel::downloadModel,
                onDelete = viewModel::deleteModel,
                onDismissError = viewModel::dismissError,
            )
            SettingsTab.Finance -> FinanceTab(
                patterns = viewModel.incomePatterns.collectAsState().value,
                onAddPattern = viewModel::addIncomePattern,
                onRemovePattern = viewModel::removeIncomePattern,
            )
        }

        Spacer(Modifier.height(16.dp))
    }
}

// ── Appearance ────────────────────────────────────────────────────────────────

@Composable
private fun AppearanceTab(themeMode: ThemeMode, onTheme: (ThemeMode) -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionEyebrow("Appearance")
            Text("Theme", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ThemeMode.entries.forEach { mode ->
                    GlassFilterChip(
                        selected = themeMode == mode,
                        onClick = { onTheme(mode) },
                        label = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

// ── Security ──────────────────────────────────────────────────────────────────

@Composable
private fun SecurityTab(
    onChangePin: () -> Unit,
    onSmsPermission: () -> Unit,
    onAlarmPermission: () -> Unit,
) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            SectionEyebrow("Security")
            SettingsAction("Change PIN", "Update the local unlock PIN", onChangePin)
            SettingsAction("Biometric unlock", "Uses Android biometric prompt when available") { }
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 6.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            )
            SettingsAction("Grant SMS permission", "Open Android app settings", onSmsPermission)
            SettingsAction("Grant exact alarm permission", "Allow scheduled daily processing", onAlarmPermission)
        }
    }
}

// ── SMS ───────────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SmsTab(
    scanTime: Pair<Int, Int>,
    isScanning: Boolean,
    smsGranted: Boolean,
    onScanTime: (Int, Int) -> Unit,
    onScanNow: () -> Unit,
    onSmsPermission: () -> Unit,
    onAlarmPermission: () -> Unit,
) {
    var showTimePicker by remember { mutableStateOf(false) }
    val timePickerState = rememberTimePickerState(
        initialHour = scanTime.first,
        initialMinute = scanTime.second,
        is24Hour = false,
    )

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionEyebrow("SMS Processing")

            if (!smsGranted) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "SMS permission not granted",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                        )
                        Text(
                            "Fini can't read bank/UPI messages until you allow SMS access. " +
                                "Tap Grant, enable SMS, then come back and Scan now.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f),
                        )
                        Button(
                            onClick = onSmsPermission,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                        ) { Text("Grant SMS permission") }
                    }
                }
            }

            Button(
                onClick = onScanNow,
                enabled = smsGranted && !isScanning,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = Color.White),
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Scan now", fontWeight = FontWeight.SemiBold)
            }

            Text("Daily Scan Time", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
            val h24 = scanTime.first
            val h12 = if (h24 == 0) 12 else if (h24 > 12) h24 - 12 else h24
            val amPm = if (h24 >= 12) "PM" else "AM"
            Text(
                "Scheduled at $h12:${"%02d".format(scanTime.second)} $amPm — scans the last 24 hours",
                fontSize = 13.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
            )

            OutlinedButton(
                onClick = { showTimePicker = true },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = MaterialTheme.shapes.medium,
            ) {
                Icon(Icons.Default.AccessTime, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text("Change Scan Time", fontWeight = FontWeight.Medium)
            }

            // Scanning indicator — visible immediately after time is set
            AnimatedVisibility(visible = isScanning) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    LinearProgressIndicator(modifier = Modifier.weight(1f))
                    Text(
                        "Scanning transactions…",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 4.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
            )
            SettingsAction("SMS auto-processing", "Enabled by local secure preference") { }
            SettingsAction("Grant SMS permission", "Required to read bank/payment messages", onSmsPermission)
            SettingsAction(
                "Grant exact alarm permission",
                "Keeps the scheduled processing reliable",
                onAlarmPermission,
            )
        }
    }

    if (showTimePicker) {
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        onScanTime(timePickerState.hour, timePickerState.minute)
                        showTimePicker = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = FiniGold,
                        contentColor = Color.White,
                    ),
                ) { Text("Set Time") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text(
                        "Select Daily Scan Time",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    TimePicker(state = timePickerState)
                }
            },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(28.dp),
        )
    }
}

// ── AI Model ──────────────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AiTab(
    modelDownloaded: Boolean,
    modelFilename: String,
    downloadUi: DownloadUiState,
    urlText: String,
    onUrlChange: (String) -> Unit,
    onFilenameChange: (String) -> Unit,
    onResetUrl: () -> Unit,
    onDownload: () -> Unit,
    onDelete: () -> Unit,
    onDismissError: () -> Unit,
) {
    var showExplainer by remember { mutableStateOf(false) }
    var selectedPreset by remember {
        mutableStateOf(MODEL_PRESETS.firstOrNull { it.filename == modelFilename } ?: MODEL_PRESETS[0])
    }
    var urlEditMode by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // ── Explainer card ──────────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showExplainer = !showExplainer },
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "On-device AI — How it works",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = FiniGold,
                    )
                    Icon(
                        if (showExplainer) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = FiniGold,
                        modifier = Modifier.size(20.dp),
                    )
                }
                AnimatedVisibility(
                    visible = showExplainer,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(0.08f))
                        Text(
                            "The model runs fully offline on your device after a one-time download. " +
                            "It powers smart transaction categorisation and the chat assistant.",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.78f),
                            lineHeight = 20.sp,
                        )
                        val bullets = listOf(
                            "Smaller model = faster, less RAM  (recommended for most phones)",
                            "Larger model = better answers, needs ~3 GB free RAM",
                            "Any GGUF Q4_K_M file from llama.cpp works",
                            "One model slot — a new download replaces the old file",
                        )
                        bullets.forEach { bullet ->
                            Text(
                                "• $bullet",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(0.65f),
                                lineHeight = 18.sp,
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "To use a custom model: find a GGUF file on Hugging Face → copy the direct download link → select \"Custom URL\" below and paste it.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface.copy(0.65f),
                            lineHeight = 18.sp,
                        )
                    }
                }
            }
        }

        // ── Downloaded / active state ───────────────────────────────────────
        if (modelDownloaded) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Model Active", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                modelFilename.removeSuffix(".gguf"),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        GlassBadge("Active", CreditGreen)
                    }
                    TextButton(
                        onClick = onDelete,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(
                            "Delete & re-download",
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp,
                        )
                    }
                }
            }
            return@Column
        }

        // ── Download in progress ────────────────────────────────────────────
        if (downloadUi.isActive) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        if (downloadUi.isIndeterminate) "Connecting to server…"
                        else "Downloading… ${downloadUi.percent}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    if (downloadUi.isIndeterminate) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    } else {
                        LinearProgressIndicator(
                            progress = { downloadUi.percent / 100f },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Text(
                        "Do not close the app. Keep the screen on.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                    )
                }
            }
            return@Column
        }

        // ── Error ───────────────────────────────────────────────────────────
        downloadUi.error?.let { err ->
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Download failed", fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.error)
                    Text(err, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.7f))
                    TextButton(onClick = onDismissError, contentPadding = PaddingValues(0.dp)) {
                        Text("Dismiss", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            }
        }

        // ── Model selector ──────────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionEyebrow("Choose Model")
                MODEL_PRESETS.forEach { preset ->
                    val isSelected = selectedPreset.name == preset.name
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPreset = preset
                                if (preset.url.isNotBlank()) {
                                    onUrlChange(preset.url)
                                    onFilenameChange(preset.filename)
                                    urlEditMode = false
                                } else {
                                    urlEditMode = true
                                }
                            }
                            .then(
                                if (isSelected)
                                    Modifier.border(
                                        width = 1.5.dp,
                                        color = FiniGold.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(10.dp),
                                    )
                                else Modifier
                            )
                            .background(
                                color = if (isSelected) FiniGold.copy(alpha = 0.08f) else Color.Transparent,
                                shape = RoundedCornerShape(10.dp),
                            )
                            .padding(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    preset.name,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = if (isSelected) FiniGold else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "${preset.tag}  ·  ${preset.sizeLabel}",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface.copy(0.55f),
                                )
                            }
                            if (isSelected) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = FiniGold,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── URL field ───────────────────────────────────────────────────────
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionEyebrow("Download URL")
                OutlinedTextField(
                    value = urlText,
                    onValueChange = {
                        if (urlEditMode) {
                            onUrlChange(it)
                        }
                    },
                    label = { Text("GGUF download URL", fontSize = 12.sp) },
                    placeholder = { Text("https://huggingface.co/…", fontSize = 12.sp) },
                    modifier = Modifier.fillMaxWidth(),
                    readOnly = !urlEditMode,
                    singleLine = true,
                    maxLines = 2,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Done,
                    ),
                    trailingIcon = {
                        if (urlEditMode) {
                            IconButton(onClick = { urlEditMode = false }) {
                                Icon(Icons.Default.Check, contentDescription = "Done editing", tint = FiniGold)
                            }
                        } else {
                            IconButton(onClick = { urlEditMode = true }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit URL")
                            }
                        }
                    },
                )
                if (!urlEditMode && urlText.isNotBlank()) {
                    Text(
                        "Tap the edit icon to change the URL manually.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.45f),
                    )
                }
            }
        }

        // ── Download button ─────────────────────────────────────────────────
        Button(
            onClick = onDownload,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            enabled = urlText.startsWith("https://"),
            colors = ButtonDefaults.buttonColors(
                containerColor = FiniGold,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text("Download AI Model", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        Text(
            "One-time download · runs fully offline · replaces any existing model",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
        )
    }
}


// ── Finance Tab ───────────────────────────────────────────────────────────────

@Composable
private fun FinanceTab(
    patterns: List<String>,
    onAddPattern: (String) -> Unit,
    onRemovePattern: (String) -> Unit,
) {
    var newPattern by remember { mutableStateOf("") }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SectionEyebrow("Income Keywords")
            Text(
                "Only SMS messages containing these keywords are counted as Income. Used to identify your salary or employer.",
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                lineHeight = 18.sp,
            )

            // Add pattern row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = newPattern,
                    onValueChange = { newPattern = it },
                    modifier = Modifier.weight(1f),
                    label = { Text("Add keyword", fontSize = 12.sp) },
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp),
                )
                Button(
                    onClick = {
                        if (newPattern.isNotBlank()) {
                            onAddPattern(newPattern.trim())
                            newPattern = ""
                        }
                    },
                    enabled = newPattern.isNotBlank(),
                ) { Text("Add") }
            }

            // Existing patterns as chips
            if (patterns.isNotEmpty()) {
                androidx.compose.foundation.layout.FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    patterns.forEach { pattern ->
                        androidx.compose.material3.InputChip(
                            selected = false,
                            onClick = { onRemovePattern(pattern) },
                            label = { Text(pattern, fontSize = 12.sp) },
                            trailingIcon = { Icon(Icons.Default.Refresh, null, modifier = Modifier.size(14.dp)) },
                        )
                    }
                }
                Text("Tap a keyword to remove it.", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.4f))
            } else {
                Text("No keywords set — all CREDIT transactions count as income.", fontSize = 12.sp, color = FiniGold)
            }
        }
    }
}

// ── Shared helpers ────────────────────────────────────────────────────────────

@Composable
private fun SettingsAction(label: String, detail: String, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(vertical = 10.dp, horizontal = 4.dp),
    ) {
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                label,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                detail,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.54f),
                fontSize = 12.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
