package com.example.sugrnote.ui.hba1c

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.sugrnote.data.local.HbA1cTest
import com.example.sugrnote.data.settings.UserPreferences
import com.example.sugrnote.domain.util.DateTimeUtils
import com.example.sugrnote.domain.util.GlucoseUnitConverter
import com.example.sugrnote.domain.util.HbA1cUtils
import com.example.sugrnote.ui.common.SugrCard
import com.example.sugrnote.ui.overview.MyCustomFontFamily
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HbA1cScreen(
    viewModel: HbA1cViewModel,
    onNavigateBack: () -> Unit
) {
    val tests by viewModel.tests.collectAsState()
    val prefs by viewModel.userPreferences.collectAsState()

    var showEditorDialog by remember { mutableStateOf(false) }
    var editingTest by remember { mutableStateOf<HbA1cTest?>(null) }
    var testToDelete by remember { mutableStateOf<HbA1cTest?>(null) }

    if (showEditorDialog) {
        HbA1cTestDialog(
            existingTest = editingTest,
            prefs = prefs,
            onSave = { percentage, dateTaken ->
                val current = editingTest
                if (current == null) {
                    viewModel.addTest(percentage, dateTaken)
                } else {
                    viewModel.updateTest(current, percentage, dateTaken)
                }
                showEditorDialog = false
                editingTest = null
            },
            onDismiss = {
                showEditorDialog = false
                editingTest = null
            }
        )
    }

    if (testToDelete != null) {
        val target = testToDelete!!
        AlertDialog(
            onDismissRequest = { testToDelete = null },
            title = { Text("Delete HbA1c Test") },
            text = {
                Text(
                    "Delete ${HbA1cUtils.formatPercentage(target.percentage)} recorded on ${
                        DateTimeUtils.formatDate(target.toLocalDate(), prefs)
                    }?"
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTest(target)
                        testToDelete = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { testToDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "HbA1c Tests",
                        fontFamily = MyCustomFontFamily,
                        fontSize = 22.sp
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                windowInsets = WindowInsets(0.dp)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    editingTest = null
                    showEditorDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add HbA1c test")
            }
        },
        contentWindowInsets = WindowInsets(0.dp)
    ) { padding ->
        if (tests.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "No HbA1c tests recorded",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Tap + to store your HbA1c percentage and the date it was taken.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(tests, key = { _, test -> test.id }) { index, test ->
                    HbA1cTestCard(
                        test = test,
                        isLatest = index == 0,
                        prefs = prefs,
                        onClick = {
                            editingTest = test
                            showEditorDialog = true
                        },
                        onDelete = { testToDelete = test }
                    )
                }
            }
        }
    }
}

@Composable
private fun HbA1cTestCard(
    test: HbA1cTest,
    isLatest: Boolean,
    prefs: UserPreferences,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    // ADAG estimated average glucose formula: eAG (mg/dL) = 28.7 * A1c - 46.7
    val eagMgDl = (28.7f * test.percentage - 46.7f).coerceAtLeast(0f)
    val eagFormatted = "${GlucoseUnitConverter.format(eagMgDl, prefs.glucoseUnit)} ${prefs.glucoseUnit.displayLabel}"

    SugrCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = HbA1cUtils.formatPercentage(test.percentage),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (isLatest) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "Latest",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${DateTimeUtils.formatDate(test.toLocalDate(), prefs)} · ~$eagFormatted avg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = "Delete HbA1c test",
                    tint = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HbA1cTestDialog(
    existingTest: HbA1cTest?,
    prefs: UserPreferences,
    onSave: (Float, LocalDate) -> Unit,
    onDismiss: () -> Unit
) {
    var percentText by remember(existingTest) {
        mutableStateOf(
            existingTest?.let { HbA1cUtils.formatInputValue(it.percentage) } ?: ""
        )
    }
    var selectedDate by remember(existingTest) {
        mutableStateOf(existingTest?.toLocalDate() ?: LocalDate.now())
    }
    var errorMessage by remember(existingTest) { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val todayUtcMillis = HbA1cUtils.localDateToUtcMillis(LocalDate.now())
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = HbA1cUtils.localDateToUtcMillis(selectedDate),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= todayUtcMillis
                }
            }
        )

        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            selectedDate = HbA1cUtils.utcMillisToLocalDate(millis)
                            errorMessage = null
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existingTest != null) "Edit HbA1c Test" else "Add HbA1c Test") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = percentText,
                    onValueChange = {
                        percentText = it
                        errorMessage = null
                    },
                    label = { Text("HbA1c (%)") },
                    placeholder = { Text("e.g. 6.5") },
                    suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = errorMessage != null,
                    supportingText = errorMessage?.let { msg ->
                        { Text(msg) }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showDatePicker = true }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.CalendarMonth,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Date Taken",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = DateTimeUtils.formatDate(selectedDate, prefs),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Text(
                            text = "Change",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    when (val result = HbA1cUtils.validatePercentage(percentText)) {
                        is HbA1cUtils.PercentageValidationResult.Invalid -> {
                            errorMessage = result.errorMessage
                        }
                        is HbA1cUtils.PercentageValidationResult.Valid -> {
                            if (!HbA1cUtils.isValidDateTaken(selectedDate)) {
                                errorMessage = "Date taken cannot be in the future"
                            } else {
                                onSave(result.percentage, selectedDate)
                            }
                        }
                    }
                }
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
