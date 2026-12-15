package com.example.sugrnote.ui.you

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.data.settings.DarkThemeStyle
import com.example.sugrnote.data.settings.ThemeMode
import com.example.sugrnote.domain.model.LongActingInsulin
import com.example.sugrnote.domain.model.ShortActingInsulin
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.HbA1cUtils
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.overview.MyCustomFontFamily
import com.example.sugrnote.ui.theme.LocalSugrColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouScreen(
    viewModel: YouViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToHbA1c: () -> Unit,
    onNavigateToExport: () -> Unit
) {
    val prefs by viewModel.userPreferences.collectAsState()
    val latestHbA1c by viewModel.latestHbA1cTest.collectAsState()
    val sugrColors = LocalSugrColors.current
    var showThemeDialog by remember { mutableStateOf(false) }
    var showLongActingDialog by remember { mutableStateOf(false) }
    var showShortActingDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        ThemeSelectionDialog(
            currentMode = prefs.themeMode,
            currentStyle = prefs.darkThemeStyle,
            onModeSelected = { viewModel.setThemeMode(it) },
            onStyleSelected = { viewModel.setDarkThemeStyle(it) },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showLongActingDialog) {
        InsulinSelectionDialog(
            title = "Long-Acting Insulin",
            options = LongActingInsulin.entries,
            selectedOption = prefs.longActingInsulin,
            labelProvider = { it.displayLabel },
            onOptionSelected = { viewModel.setLongActingInsulin(it) },
            onDismiss = { showLongActingDialog = false }
        )
    }

    if (showShortActingDialog) {
        InsulinSelectionDialog(
            title = "Short-Acting Insulin",
            options = ShortActingInsulin.entries,
            selectedOption = prefs.shortActingInsulin,
            labelProvider = { it.displayLabel },
            onOptionSelected = { viewModel.setShortActingInsulin(it) },
            onDismiss = { showShortActingDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "You",
                        fontFamily = MyCustomFontFamily,
                        fontSize = 24.sp
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Diabetes Profile
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Diabetes Profile",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
                SugrCard(contentPadding = 0.dp) {
                    YouListRow(
                        title = "Long-Acting Insulin",
                        subtitle = prefs.longActingInsulin?.displayLabel ?: "Not selected",
                        icon = Icons.Default.Medication,
                        iconTint = sugrColors.longActing,
                        onClick = { showLongActingDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    YouListRow(
                        title = "Short-Acting Insulin",
                        subtitle = prefs.shortActingInsulin?.displayLabel ?: "Not selected",
                        icon = Icons.Default.Medication,
                        iconTint = sugrColors.shortActing,
                        onClick = { showShortActingDialog = true }
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    val hbA1cSummary = latestHbA1c?.let {
                        "Latest: ${HbA1cUtils.formatPercentage(it.percentage)} • ${
                            DateTimeUtils.formatDate(it.toLocalDate(), prefs)
                        }"
                    } ?: "Record HbA1c percentage and test date"
                    YouListRow(
                        title = "HbA1c Lab Results",
                        subtitle = hbA1cSummary,
                        icon = Icons.Default.Science,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToHbA1c
                    )
                }
            }

            // 2. Reports & Data
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Reports & Data",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
                SugrCard(contentPadding = 0.dp) {
                    YouListRow(
                        title = "Export & Reports",
                        subtitle = "Generate 1–12 month PDF, HTML, or CSV reports",
                        icon = Icons.Default.FileDownload,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onNavigateToExport
                    )
                }
            }

            // 3. App Preferences
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "App Preferences",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp)
                )
                SugrCard(contentPadding = 0.dp) {
                    YouListRow(
                        title = "Units, Targets & Formats",
                        subtitle = "${prefs.glucoseUnit.displayLabel}, glucose thresholds, date & time",
                        icon = Icons.Default.Settings,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = onNavigateToSettings
                    )
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                    )
                    val themeDesc = when (prefs.themeMode) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    }
                    val styleDesc = if (prefs.themeMode != ThemeMode.LIGHT && prefs.darkThemeStyle == DarkThemeStyle.OLED) " (OLED)" else ""
                    YouListRow(
                        title = "Appearance & Theme",
                        subtitle = "$themeDesc$styleDesc",
                        icon = Icons.Default.Palette,
                        iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                        onClick = { showThemeDialog = true }
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun YouListRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit
) {
    ListItem(
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
        },
        supportingContent = {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint
            )
        },
        trailingContent = {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> InsulinSelectionDialog(
    title: String,
    options: List<T>,
    selectedOption: T?,
    labelProvider: (T) -> String,
    onOptionSelected: (T?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { option ->
                    val isSelected = selectedOption == option
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            onOptionSelected(if (isSelected) null else option)
                        },
                        label = { Text(labelProvider(option)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        },
        dismissButton = if (selectedOption != null) {
            {
                TextButton(onClick = { onOptionSelected(null) }) {
                    Text("Clear")
                }
            }
        } else {
            null
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}

@Composable
fun ThemeSelectionDialog(
    currentMode: ThemeMode,
    currentStyle: DarkThemeStyle,
    onModeSelected: (ThemeMode) -> Unit,
    onStyleSelected: (DarkThemeStyle) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Theme") },
        text = {
            Column {
                Text("Mode", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = currentMode == ThemeMode.SYSTEM,
                        onClick = { onModeSelected(ThemeMode.SYSTEM) },
                        label = { Text("System") }
                    )
                    FilterChip(
                        selected = currentMode == ThemeMode.LIGHT,
                        onClick = { onModeSelected(ThemeMode.LIGHT) },
                        label = { Text("Light") }
                    )
                    FilterChip(
                        selected = currentMode == ThemeMode.DARK,
                        onClick = { onModeSelected(ThemeMode.DARK) },
                        label = { Text("Dark") }
                    )
                }

                if (currentMode != ThemeMode.LIGHT) {
                    Spacer(Modifier.height(24.dp))
                    Text("Dark Theme Style", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = currentStyle == DarkThemeStyle.STANDARD,
                            onClick = { onStyleSelected(DarkThemeStyle.STANDARD) },
                            label = { Text("Standard") }
                        )
                        FilterChip(
                            selected = currentStyle == DarkThemeStyle.OLED,
                            onClick = { onStyleSelected(DarkThemeStyle.OLED) },
                            label = { Text("OLED") }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Done")
            }
        }
    )
}
