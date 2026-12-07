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
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.data.settings.DarkThemeStyle
import com.example.sugrnote.data.settings.ThemeMode
import com.example.sugrnote.domain.model.LongActingInsulin
import com.example.sugrnote.domain.model.ShortActingInsulin
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.HbA1cUtils
import com.example.sugrnote.ui.overview.MyCustomFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YouScreen(
    viewModel: YouViewModel,
    onNavigateToSettings: () -> Unit,
    onNavigateToDateTimeSettings: () -> Unit,
    onNavigateToHbA1c: () -> Unit,
    onNavigateToExport: () -> Unit
) {
    val prefs by viewModel.userPreferences.collectAsState()
    val latestHbA1c by viewModel.latestHbA1cTest.collectAsState()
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
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Preferences",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text("Manage Glucose Unit and Threshold") },
                leadingContent = {
                    Icon(Icons.Default.Settings, contentDescription = null)
                },
                trailingContent = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToSettings)
            )

            ListItem(
                headlineContent = { Text("Date and time") },
                leadingContent = {
                    Icon(Icons.Default.Settings, contentDescription = null)
                },
                trailingContent = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToDateTimeSettings)
            )

            Text(
                "Insulin",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text("Long-Acting Insulin") },
                supportingContent = { Text(prefs.longActingInsulin?.displayLabel ?: "Not selected") },
                leadingContent = {
                    Icon(
                        Icons.Default.Medication,
                        contentDescription = null,
                        tint = Color(0xFF9C27B0)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showLongActingDialog = true }
            )
            ListItem(
                headlineContent = { Text("Short-Acting Insulin") },
                supportingContent = { Text(prefs.shortActingInsulin?.displayLabel ?: "Not selected") },
                leadingContent = {
                    Icon(
                        Icons.Default.Medication,
                        contentDescription = null,
                        tint = Color(0xFF2196F3)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showShortActingDialog = true }
            )

            Text(
                "Lab Results",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text("HbA1c Tests") },
                supportingContent = {
                    val summary = latestHbA1c?.let {
                        "Latest: ${HbA1cUtils.formatPercentage(it.percentage)} • ${
                            DateTimeUtils.formatDate(it.toLocalDate(), prefs)
                        }"
                    } ?: "Record HbA1c percentage and test date"
                    Text(summary)
                },
                leadingContent = {
                    Icon(Icons.Default.Science, contentDescription = null)
                },
                trailingContent = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToHbA1c)
            )

            Text(
                "Data Management",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text("Export & Reports") },
                supportingContent = { Text("Export 1–12 month sliding window to PDF, HTML, or CSV") },
                leadingContent = {
                    Icon(Icons.Default.FileDownload, contentDescription = null)
                },
                trailingContent = {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onNavigateToExport)
            )

            Text(
                "Theme",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
            )
            ListItem(
                headlineContent = { Text("Theme Options") },
                supportingContent = {
                    val themeDesc = when (prefs.themeMode) {
                        ThemeMode.SYSTEM -> "System default"
                        ThemeMode.LIGHT -> "Light"
                        ThemeMode.DARK -> "Dark"
                    }
                    val styleDesc = if (prefs.themeMode != ThemeMode.LIGHT && prefs.darkThemeStyle == DarkThemeStyle.OLED) " (OLED)" else ""
                    Text("$themeDesc$styleDesc")
                },
                leadingContent = { Icon(Icons.Default.Palette, contentDescription = null) },
                modifier = Modifier.fillMaxWidth().clickable { showThemeDialog = true }
            )
            Spacer(Modifier.height(16.dp))
        }
    }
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
