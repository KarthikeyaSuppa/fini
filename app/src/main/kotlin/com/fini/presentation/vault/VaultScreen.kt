package com.fini.presentation.vault

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.PasswordEntry
import com.fini.presentation.theme.FiniGold
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.GlassFilterChip
import com.fini.presentation.theme.GlassScreenHeader
import com.fini.presentation.theme.SectionEyebrow
import java.io.File
import java.util.UUID

// ── Vault Instructions String ──────────────────────────────────────────────────
private val VAULT_INSTRUCTIONS = """
🔐 Password Vault — Secure & Private

Everything in this vault is stored encrypted inside Fini's local database, protected by a separate vault password of your choice (not your app PIN).

📋 What you can do:
  • Add credentials — title, username, email, password, URL, notes
  • Attach up to 3 images per entry (QR codes, screenshots, ID cards)
  • Edit or delete any saved credential
  • Search across all fields
  • Export as CSV for backup
  • Import from a previously exported CSV

🔑 Security tips:
  • Use a unique, strong vault password (all characters allowed)
  • Never share your vault password
  • Your vault auto-locks when you close this panel
  
📤 Import/Export format:
  Title, Username, Email, Password, URL, Notes
  (Standard CSV, one entry per line, double-quoted fields)
""".trimIndent()

// ── Entry Point Composable ─────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VaultScreen(
    viewModel: VaultViewModel = hiltViewModel(),
) {
    val lockState by viewModel.lockState.collectAsState()
    val passwordError by viewModel.passwordError.collectAsState()
    val exportStatus by viewModel.exportStatus.collectAsState()
    val entries by viewModel.entries.collectAsState()
    val context = LocalContext.current

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let { viewModel.importFromCsv(context, it) }
    }

    exportStatus?.let { msg ->
        LaunchedEffect(msg) {
            kotlinx.coroutines.delay(3000)
            viewModel.clearStatus()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
    ) {
        // Header row with vault icon
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(
                        Brush.radialGradient(listOf(FiniGold.copy(0.3f), Color.Transparent)),
                        CircleShape,
                    )
                    .border(1.dp, FiniGold.copy(0.5f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Default.Security,
                    contentDescription = null,
                    tint = FiniGold,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text("Password Vault", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = FiniGold)
                Text(
                    when (lockState) {
                        VaultLockState.SETUP -> "Set up your vault password"
                        VaultLockState.LOCKED -> "Locked — enter password to access"
                        VaultLockState.UNLOCKED -> "${entries.size} saved credential${if (entries.size != 1) "s" else ""}"
                    },
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.6f),
                )
            }
            if (lockState == VaultLockState.UNLOCKED) {
                IconButton(onClick = { viewModel.exportToCsv(context) }) {
                    Icon(Icons.Default.Share, contentDescription = "Export", tint = MaterialTheme.colorScheme.onSurface.copy(0.6f), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { importLauncher.launch("text/*") }) {
                    Icon(Icons.Default.Upload, contentDescription = "Import", tint = MaterialTheme.colorScheme.onSurface.copy(0.6f), modifier = Modifier.size(20.dp))
                }
                IconButton(onClick = { viewModel.lock() }) {
                    Icon(Icons.Default.LockOpen, contentDescription = "Lock vault", tint = MaterialTheme.colorScheme.error.copy(0.7f), modifier = Modifier.size(20.dp))
                }
            }
        }

        exportStatus?.let { msg ->
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                color = MaterialTheme.colorScheme.tertiaryContainer,
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(msg, fontSize = 12.sp, modifier = Modifier.padding(10.dp), color = MaterialTheme.colorScheme.onTertiaryContainer)
            }
        }

        // Scrollable content area
        AnimatedContent(targetState = lockState, label = "VaultContent") { state ->
            when (state) {
                VaultLockState.SETUP -> VaultSetupView(error = passwordError, onSetup = viewModel::setupVaultPassword)
                VaultLockState.LOCKED -> VaultLockedView(error = passwordError, onUnlock = viewModel::unlock)
                VaultLockState.UNLOCKED -> VaultUnlockedView(
                    entries = entries,
                    onAdd = { entry -> viewModel.addEntry(entry) },
                    onUpdate = { entry -> viewModel.updateEntry(entry) },
                    onDelete = { id -> viewModel.deleteEntry(id) },
                    onSaveImage = { uri -> viewModel.saveImage(context, uri) },
                    searchQuery = viewModel.searchQuery.collectAsState().value,
                    onSearchQuery = viewModel::setSearchQuery,
                )
            }
        }
    }
}

// ── Setup Screen ──────────────────────────────────────────────────────────────

@Composable
private fun VaultSetupView(error: String?, onSetup: (String, String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Form card
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow("Set Vault Password")
                Text(
                    "Choose a strong vault password — any characters allowed. This is separate from your app PIN.",
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface.copy(0.7f),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Vault Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Next),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = it },
                    label = { Text("Confirm Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        }

        // CTA button — outside card so it doesn't overlap with text
        Button(
            onClick = { onSetup(password, confirm) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = MaterialTheme.colorScheme.onPrimary),
        ) {
            Icon(Icons.Default.Security, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Create Vault", fontWeight = FontWeight.SemiBold)
        }

        // Instructions below
        VaultInstructionsCard()
    }
}


// ── Locked Screen ─────────────────────────────────────────────────────────────

@Composable
private fun VaultLockedView(error: String?, onUnlock: (String) -> Unit) {
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionEyebrow("Unlock Vault")
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Vault Password") },
                    modifier = Modifier.fillMaxWidth(),
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                )
                error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }
            }
        }

        Button(
            onClick = { onUnlock(password) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = MaterialTheme.colorScheme.onPrimary),
        ) {
            Icon(Icons.Default.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Unlock Vault", fontWeight = FontWeight.SemiBold)
        }

        VaultInstructionsCard()
    }
}

// ── Instructions Card ─────────────────────────────────────────────────────────

@Composable
private fun VaultInstructionsCard() {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Info, contentDescription = null, tint = FiniGold, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("How the Vault Works", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = FiniGold)
            }
            Text(
                VAULT_INSTRUCTIONS,
                fontSize = 12.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(0.75f),
                lineHeight = 18.sp,
            )
        }
    }
    Spacer(Modifier.height(80.dp))
}

// ── Unlocked Content ──────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VaultUnlockedView(
    entries: List<PasswordEntry>,
    onAdd: (PasswordEntry) -> Unit,
    onUpdate: (PasswordEntry) -> Unit,
    onDelete: (String) -> Unit,
    onSaveImage: (Uri) -> String?,
    searchQuery: String,
    onSearchQuery: (String) -> Unit,
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<PasswordEntry?>(null) }

    val displayed = if (searchQuery.isBlank()) entries
    else entries.filter {
        it.title.contains(searchQuery, true) ||
        it.username.contains(searchQuery, true) ||
        it.email.contains(searchQuery, true) ||
        it.url.contains(searchQuery, true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Search bar
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQuery,
            placeholder = { Text("Search credentials…", fontSize = 13.sp) },
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            shape = RoundedCornerShape(24.dp),
            singleLine = true,
            leadingIcon = { Icon(Icons.Default.Search, null, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotBlank()) {
                    IconButton(onClick = { onSearchQuery("") }) { Icon(Icons.Default.Clear, null, modifier = Modifier.size(16.dp)) }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(0.05f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(0.05f),
            ),
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 100.dp),
        ) {
            // Add button as first item
            item {
                Button(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = MaterialTheme.colorScheme.onPrimary),
                ) {
                    Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Credential")
                }
            }

            if (displayed.isEmpty() && searchQuery.isBlank()) {
                item {
                    Text(
                        "No passwords saved yet. Tap \"Add Credential\" to get started.",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface.copy(0.5f),
                        modifier = Modifier.padding(vertical = 16.dp),
                    )
                }
            }

            items(displayed, key = { it.id }) { entry ->
                PasswordEntryCard(
                    entry = entry,
                    onEdit = { editingEntry = it },
                    onDelete = { onDelete(it.id) },
                )
            }
        }
    }

    // Add dialog
    if (showAddDialog) {
        PasswordEntryDialog(
            entry = null,
            onSave = { entry ->
                onAdd(entry)
                showAddDialog = false
            },
            onDismiss = { showAddDialog = false },
            onSaveImage = onSaveImage,
        )
    }

    // Edit dialog
    editingEntry?.let { entry ->
        PasswordEntryDialog(
            entry = entry,
            onSave = { updated ->
                onUpdate(updated)
                editingEntry = null
            },
            onDismiss = { editingEntry = null },
            onSaveImage = onSaveImage,
        )
    }
}

// ── Password Entry Card ───────────────────────────────────────────────────────

@Composable
private fun PasswordEntryCard(
    entry: PasswordEntry,
    onEdit: (PasswordEntry) -> Unit,
    onDelete: (PasswordEntry) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var showPassword by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth().clickable { expanded = !expanded }) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // Initial avatar
                Box(
                    modifier = Modifier.size(36.dp)
                        .background(FiniGold.copy(0.15f), CircleShape)
                        .border(1.dp, FiniGold.copy(0.3f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        entry.title.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = FiniGold,
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (entry.username.isNotBlank()) {
                        Text(entry.username, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    } else if (entry.email.isNotBlank()) {
                        Text(entry.email, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
                Icon(
                    if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    null, modifier = Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.onSurface.copy(0.4f),
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(0.08f))

                    if (entry.email.isNotBlank()) DetailRow("Email", entry.email)
                    if (entry.username.isNotBlank()) DetailRow("Username", entry.username)

                    // Password row with show/hide
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Password", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                            Text(
                                if (showPassword) entry.password else "••••••••",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                        IconButton(onClick = { showPassword = !showPassword }, modifier = Modifier.size(32.dp)) {
                            Icon(if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.onSurface.copy(0.5f))
                        }
                    }

                    if (entry.url.isNotBlank()) DetailRow("URL", entry.url)
                    if (entry.notes.isNotBlank()) DetailRow("Notes", entry.notes)

                    // Images
                    val images = entry.imagePathList()
                    if (images.isNotEmpty()) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(images) { path ->
                                FileBitmapImage(
                                    path = path,
                                    modifier = Modifier.size(80.dp).clip(RoundedCornerShape(8.dp)),
                                )
                            }
                        }
                    }

                    // Action buttons
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        if (showDeleteConfirm) {
                            TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
                            TextButton(
                                onClick = { onDelete(entry); showDeleteConfirm = false },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) { Text("Delete") }
                        } else {
                            TextButton(onClick = { onEdit(entry) }) {
                                Icon(Icons.Default.Edit, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit")
                            }
                            TextButton(
                                onClick = { showDeleteConfirm = true },
                                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                            ) {
                                Icon(Icons.Default.Delete, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Column {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.5f))
        Text(value, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

// ── Add / Edit Dialog ─────────────────────────────────────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasswordEntryDialog(
    entry: PasswordEntry?,
    onSave: (PasswordEntry) -> Unit,
    onDismiss: () -> Unit,
    onSaveImage: (Uri) -> String?,
) {
    val isEdit = entry != null
    var title by remember { mutableStateOf(entry?.title ?: "") }
    var username by remember { mutableStateOf(entry?.username ?: "") }
    var email by remember { mutableStateOf(entry?.email ?: "") }
    var password by remember { mutableStateOf(entry?.password ?: "") }
    var url by remember { mutableStateOf(entry?.url ?: "") }
    val notesState = remember {
        com.fini.presentation.richtext.RichTextState().apply {
            entry?.notes?.takeIf { it.isNotBlank() }?.let { setFromMarkdown(it) }
        }
    }
    var showPw by remember { mutableStateOf(false) }
    var imagePaths by remember { mutableStateOf(entry?.imagePathList() ?: emptyList()) }
    var titleError by remember { mutableStateOf(false) }

    val imagePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        uris.take(3 - imagePaths.size).forEach { uri ->
            val path = onSaveImage(uri)
            if (path != null) imagePaths = imagePaths + path
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEdit) "Edit Credential" else "Add Credential", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; titleError = false },
                    label = { Text("Title *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    isError = titleError,
                    supportingText = if (titleError) ({ Text("Title is required") }) else null,
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Default.VisibilityOff else Icons.Default.Visibility, null)
                        }
                    },
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("URL") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                )
                Text("Notes", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                com.fini.presentation.richtext.FormattingToolbar(
                    richTextState = notesState,
                    modifier = Modifier.fillMaxWidth(),
                )
                com.fini.presentation.richtext.RichTextEditor(
                    richTextState = notesState,
                    placeholder = "Notes — bold, italic, bullets…",
                    minHeight = 80.dp,
                    modifier = Modifier.fillMaxWidth(),
                )

                // Image attachments
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Images (${imagePaths.size}/3)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(0.6f))
                    if (imagePaths.size < 3) {
                        TextButton(onClick = { imagePicker.launch("image/*") }) {
                            Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Add Image", fontSize = 12.sp)
                        }
                    }
                }
                if (imagePaths.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(imagePaths) { path ->
                            Box {
                                FileBitmapImage(
                                    path = path,
                                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(8.dp)),
                                )
                                IconButton(
                                    onClick = { imagePaths = imagePaths - path },
                                    modifier = Modifier.size(20.dp).align(Alignment.TopEnd)
                                        .background(MaterialTheme.colorScheme.error, CircleShape),
                                ) {
                                    Icon(Icons.Default.Close, null, modifier = Modifier.size(12.dp), tint = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) { titleError = true; return@Button }
                    val now = System.currentTimeMillis()
                    onSave(
                        PasswordEntry(
                            id = entry?.id ?: UUID.randomUUID().toString(),
                            title = title.trim(),
                            username = username.trim(),
                            email = email.trim(),
                            password = password,
                            url = url.trim(),
                            notes = notesState.toMarkdown().trim(),
                            imagePaths = imagePaths.joinToString(","),
                            createdAt = entry?.createdAt ?: now,
                            updatedAt = now,
                        )
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = FiniGold, contentColor = MaterialTheme.colorScheme.onPrimary),
            ) { Text(if (isEdit) "Update" else "Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}

// ── Local file image loader (no Coil needed) ──────────────────────────────────

@Composable
private fun FileBitmapImage(path: String, modifier: Modifier = Modifier) {
    val bitmap = remember(path) {
        try { BitmapFactory.decodeFile(path)?.asImageBitmap() } catch (e: Exception) { null }
    }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier,
            contentScale = ContentScale.Crop,
        )
    } else {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.onSurface.copy(0.1f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Icons.Default.Image,
                contentDescription = null,
                modifier = Modifier.size(24.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(0.3f),
            )
        }
    }
}
