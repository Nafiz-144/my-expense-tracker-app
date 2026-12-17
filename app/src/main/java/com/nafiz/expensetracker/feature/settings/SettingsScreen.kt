package com.nafiz.expensetracker.feature.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.nafiz.expensetracker.core.common.Constants
import com.nafiz.expensetracker.core.common.CurrencyUtils
import com.nafiz.expensetracker.core.designsystem.AppCard
import com.nafiz.expensetracker.core.designsystem.AppDimensions
import com.nafiz.expensetracker.core.designsystem.LocalAppColors
import com.nafiz.expensetracker.core.designsystem.ResponsiveMaxWidthContainer
import com.nafiz.expensetracker.domain.model.DateFormatPreference
import com.nafiz.expensetracker.domain.model.RestoreMode
import com.nafiz.expensetracker.domain.model.ThemePreference
import java.io.File
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    onOpenCategories: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = LocalAppColors.current
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showProfileEditDialog by remember { mutableStateOf(false) }

    val avatarPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::saveProfilePhoto) }

    val wallpaperPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(viewModel::saveWallpaper) }

    val jsonImportPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(viewModel::loadBackupFromUri) }

    val shareFile: (Uri, String) -> Unit = { uri, mimeType ->
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share Export"))
    }

    LaunchedEffect(state.statusMessage) {
        state.statusMessage?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearStatusMessage()
        }
    }

    state.pendingRestorePayload?.let { payload ->
        AlertDialog(
            onDismissRequest = viewModel::dismissRestoreDialog,
            title = { Text("Restore Backup") },
            text = {
                Text(
                    "Found ${payload.data.transactions.size} transactions, ${payload.data.categories.size} categories, and ${payload.data.monthlyBudgets.size} budgets. Choose how to restore:"
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmRestore(RestoreMode.MERGE) }) {
                    Text("Merge")
                }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = { viewModel.confirmRestore(RestoreMode.REPLACE) }) {
                        Text("Replace All", color = colors.expense)
                    }
                    TextButton(onClick = viewModel::dismissRestoreDialog) { Text("Cancel") }
                }
            }
        )
    }

    if (showProfileEditDialog) {
        var name by remember { mutableStateOf(state.prefs.profileName) }
        var subtitle by remember { mutableStateOf(state.prefs.profileSubtitle) }
        var goalText by remember {
            mutableStateOf(
                if (state.prefs.savingsGoalPaisa > 0L) CurrencyUtils.paisaToTakaInput(state.prefs.savingsGoalPaisa) else ""
            )
        }
        AlertDialog(
            onDismissRequest = { showProfileEditDialog = false },
            title = { Text("Edit Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Display Name") })
                    OutlinedTextField(value = subtitle, onValueChange = { subtitle = it }, label = { Text("Subtitle") })
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it },
                        label = { Text("Monthly Savings Goal (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val goalPaisa = CurrencyUtils.parseTakaToPaisa(goalText) ?: 0L
                    viewModel.saveProfile(name, subtitle, goalPaisa)
                    showProfileEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showProfileEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = Color.Transparent,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        ResponsiveMaxWidthContainer(
            maxWidth = AppDimensions.maxFormWidth,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
            // Personal Profile Card
            item {
                AppCard {
                    Text("Personal Profile", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val avatarFile = state.prefs.profileAvatarPath?.let { File(it) }?.takeIf { it.exists() }
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .clip(CircleShape)
                                .background(colors.primarySoft),
                            contentAlignment = Alignment.Center
                        ) {
                            if (avatarFile != null) {
                                AsyncImage(
                                    model = avatarFile,
                                    contentDescription = "Profile photo",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.primary, modifier = Modifier.size(30.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.prefs.profileName, style = MaterialTheme.typography.titleMedium, color = colors.text)
                            Text(state.prefs.profileSubtitle, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                        TextButton(onClick = { showProfileEditDialog = true }) { Text("Edit") }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            avatarPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text(if (state.prefs.profileAvatarPath == null) "Choose Photo" else "Change Photo")
                        }
                        if (state.prefs.profileAvatarPath != null) {
                            TextButton(onClick = viewModel::removeProfilePhoto) {
                                Text("Remove", color = colors.expense)
                            }
                        }
                    }
                }
            }

            // Background Wallpaper Card
            item {
                AppCard {
                    Text("App Background Wallpaper", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Optional personal wallpaper with adjustable readability overlay.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            wallpaperPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }) {
                            Text(if (state.prefs.wallpaperPath == null) "Choose Wallpaper" else "Change Wallpaper")
                        }
                        if (state.prefs.wallpaperPath != null) {
                            TextButton(onClick = viewModel::removeWallpaper) {
                                Text("Remove", color = colors.expense)
                            }
                        }
                    }
                    if (state.prefs.wallpaperPath != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "Overlay Opacity: ${(state.prefs.wallpaperOpacity * 100).roundToInt()}%",
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.textSecondary
                        )
                        Slider(
                            value = state.prefs.wallpaperOpacity,
                            onValueChange = viewModel::setWallpaperOpacity,
                            valueRange = Constants.MIN_WALLPAPER_OPACITY..Constants.MAX_WALLPAPER_OPACITY
                        )
                    }
                }
            }

            // Theme & Preferences
            item {
                AppCard {
                    Text("Appearance & Preferences", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Theme Mode", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { mode ->
                            FilterChip(
                                selected = state.prefs.themePreference == mode,
                                onClick = { viewModel.setTheme(mode) },
                                label = { Text(mode.label) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Date Format", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFormatPreference.entries.forEach { fmt ->
                            FilterChip(
                                selected = state.prefs.dateFormat == fmt,
                                onClick = { viewModel.setDateFormat(fmt) },
                                label = { Text(fmt.example) }
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text("Budget Warning Threshold", style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(70, 80, 90).forEach { pct ->
                            FilterChip(
                                selected = state.prefs.budgetAlertThreshold == pct,
                                onClick = { viewModel.setBudgetAlertThreshold(pct) },
                                label = { Text("$pct%") }
                            )
                        }
                    }
                }
            }

            // Categories Shortcut
            item {
                AppCard(onClick = onOpenCategories) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Category, contentDescription = null, tint = colors.primary)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Manage Categories", style = MaterialTheme.typography.titleMedium, color = colors.text)
                            Text("Customize icons, colors, or add custom categories", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                        }
                    }
                }
            }

            // Backup & Restore
            item {
                AppCard {
                    Text("Offline Backup & Export", style = MaterialTheme.typography.titleMedium, color = colors.text)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "Compatible with React Native JSON backups. All data stays on your device.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.exportBackupJson(shareFile) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Export JSON") }
                        OutlinedButton(
                            onClick = { jsonImportPicker.launch(arrayOf("application/json", "*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Restore JSON") }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { viewModel.exportTransactionsCsv(shareFile) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Export Transactions CSV") }
                }
            }

            // Smart Suggestions Reset
            if (state.prefs.ignoredSuggestions.isNotEmpty()) {
                item {
                    AppCard {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${state.prefs.ignoredSuggestions.size} ignored suggestion(s)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text
                            )
                            TextButton(onClick = viewModel::clearIgnoredSuggestions) {
                                Text("Reset")
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "${Constants.APP_NAME} v${Constants.APP_VERSION} • 100% Offline",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }
        }
    }
}
