package com.robin.daytoday.ui.goals

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.SavingsGoal
import com.robin.daytoday.ui.settings.CategoryPalette
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalsScreen(
    symbol: String,
    viewModel: GoalsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val s = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showAddGoal by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var deletingGoal by remember { mutableStateOf<SavingsGoal?>(null) }
    var contributing by remember { mutableStateOf<Pair<GoalRow, Boolean>?>(null) }

    LaunchedEffect(message) {
        message?.let { code ->
            val text = when (code) {
                "GOAL_ADDED" -> s.tr("Goal added")
                "GOAL_UPDATED" -> s.tr("Goal updated")
                "GOAL_DELETED" -> s.tr("Goal deleted")
                "GOAL_ADDED_MONEY" -> s.tr("Money added to goal")
                "GOAL_WITHDRAWN" -> s.tr("Money withdrawn from goal")
                "INSUFFICIENT_SAVED" -> s.tr("Insufficient saved amount")
                else -> code
            }
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Savings goals"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = s.tr("Back")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddGoal = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add goal"))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            s.tr("Total saved"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            s.money(state.totalSavedMinor, symbol),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.displaySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            s.format(
                                "%s of %s goals completed",
                                s.num(state.completedCount),
                                s.num(state.rows.size)
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            if (state.rows.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("\uD83C\uDFAF", fontSize = 40.sp)
                        Text(
                            s.tr("No savings goals yet"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            s.tr("Tap + to create a goal and start setting money aside."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(state.rows, key = { it.goal.id }) { row ->
                    GoalCard(
                        row = row,
                        symbol = symbol,
                        onClick = { editingGoal = row.goal },
                        onAdd = { contributing = row to false },
                        onWithdraw = { contributing = row to true }
                    )
                }
            }
        }
    }

    if (showAddGoal) {
        GoalEditorDialog(
            goal = null,
            symbol = symbol,
            onDismiss = { showAddGoal = false },
            onSave = { goal ->
                viewModel.saveGoal(goal) { showAddGoal = false }
            }
        )
    }

    editingGoal?.let { goal ->
        GoalEditorDialog(
            goal = goal,
            symbol = symbol,
            onDismiss = { editingGoal = null },
            onSave = { updated ->
                viewModel.saveGoal(updated) { editingGoal = null }
            },
            onDelete = {
                editingGoal = null
                deletingGoal = goal
            }
        )
    }

    deletingGoal?.let { goal ->
        AlertDialog(
            onDismissRequest = { deletingGoal = null },
            title = { Text(s.tr("Delete goal?")) },
            text = {
                Text(
                    "${goal.name}\n\n" + s.tr(
                        "The goal and its contribution history will be deleted. " +
                            "Account balances are not affected."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteGoal(goal)
                    deletingGoal = null
                }) { Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingGoal = null }) { Text(s.tr("Cancel")) }
            }
        )
    }

    contributing?.let { (row, withdraw) ->
        ContributionDialog(
            row = row,
            withdraw = withdraw,
            symbol = symbol,
            onDismiss = { contributing = null },
            onConfirm = { amountMinor, note ->
                viewModel.contribute(row.goal, amountMinor, note, withdraw) {
                    contributing = null
                }
            }
        )
    }
}

@Composable
private fun GoalCard(
    row: GoalRow,
    symbol: String,
    onClick: () -> Unit,
    onAdd: () -> Unit,
    onWithdraw: () -> Unit
) {
    val s = LocalStrings.current
    val goal = row.goal
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color(goal.colorArgb).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(goal.emoji, fontSize = 20.sp)
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            goal.name,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (row.completed) {
                            Spacer(Modifier.width(6.dp))
                            Text(
                                s.tr("Completed"),
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        s.tr("Saved so far: %s").format(s.money(row.savedMinor, symbol)) +
                            " / " + s.money(goal.targetMinor, symbol),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    goal.deadlineEpochDay?.let { epochDay ->
                        val deadline = LocalDate.ofEpochDay(epochDay)
                        val overdue = !row.completed && deadline.isBefore(LocalDate.now())
                        Text(
                            s.format("Target date: %s", s.dateMedium(deadline)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdue) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    row.monthlyNeededMinor?.let { monthly ->
                        Text(
                            s.format("Save %s per month", s.money(monthly, symbol)),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Icon(
                    Icons.Default.Edit,
                    contentDescription = s.tr("Edit goal"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { row.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(9.dp)
                    .clip(RoundedCornerShape(5.dp)),
                color = if (row.completed) MaterialTheme.colorScheme.primary
                else Color(goal.colorArgb),
                trackColor = MaterialTheme.colorScheme.surface
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.percent((row.progress * 100).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(8.dp))
                if (!row.completed) {
                    Text(
                        s.format("%s left", s.money(row.remainingMinor, symbol)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.weight(1f))
                TextButton(onClick = onAdd) { Text(s.tr("Add money")) }
                TextButton(onClick = onWithdraw, enabled = row.savedMinor > 0L) {
                    Text(s.tr("Withdraw"))
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun GoalEditorDialog(
    goal: SavingsGoal?,
    symbol: String,
    onDismiss: () -> Unit,
    onSave: (SavingsGoal) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    var name by remember(goal) { mutableStateOf(goal?.name ?: "") }
    var target by remember(goal) {
        mutableStateOf(goal?.let { Money.formatPlain(it.targetMinor) } ?: "")
    }
    var emoji by remember(goal) { mutableStateOf(goal?.emoji ?: "\uD83C\uDFAF") }
    var color by remember(goal) {
        mutableStateOf(goal?.colorArgb ?: CategoryPalette.random())
    }
    var deadline by remember(goal) {
        mutableStateOf(goal?.deadlineEpochDay?.let { LocalDate.ofEpochDay(it) })
    }
    var error by remember(goal) { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr(if (goal == null) "New goal" else "Edit goal")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(50); error = null },
                    label = { Text(s.tr("Goal name")) },
                    isError = error != null,
                    singleLine = true
                )
                OutlinedTextField(
                    value = target,
                    onValueChange = { text ->
                        val normalized = Money.toAsciiDigits(text)
                        if (normalized.isEmpty() ||
                            normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))
                        ) {
                            target = normalized
                            error = null
                        }
                    },
                    label = { Text(s.format("Target amount (%s)", symbol)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                OutlinedTextField(
                    value = emoji,
                    onValueChange = { emoji = it.take(8) },
                    label = { Text(s.tr("Emoji (optional)")) },
                    singleLine = true
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            deadline?.let { s.dateMedium(it) }
                                ?: s.tr("Set target date (optional)"),
                            maxLines = 1
                        )
                    }
                    if (deadline != null) {
                        TextButton(onClick = { deadline = null }) { Text(s.tr("Clear")) }
                    }
                }
                Text(
                    s.tr("Color"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryPalette.forEach { argb ->
                        val selected = argb == color
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    shape = CircleShape
                                )
                                .clickable { color = argb },
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (Color(argb).luminance() > 0.55f) Color.Black
                                    else Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (goal != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(s.tr("Delete goal"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = Money.parseToMinor(target)
                error = when {
                    name.isBlank() -> s.tr("Goal name is required")
                    minor <= 0L -> s.tr("Enter an amount greater than zero")
                    else -> null
                }
                if (error == null) {
                    onSave(
                        SavingsGoal(
                            id = goal?.id ?: 0L,
                            name = name.trim(),
                            targetMinor = minor,
                            deadlineEpochDay = deadline?.toEpochDay(),
                            emoji = emoji.trim().ifBlank { "\uD83C\uDFAF" },
                            colorArgb = color,
                            createdAt = goal?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )

    if (showPicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = (deadline ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        deadline = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC).toLocalDate()
                    }
                    showPicker = false
                }) { Text(s.tr("OK")) }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) { Text(s.tr("Cancel")) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun ContributionDialog(
    row: GoalRow,
    withdraw: Boolean,
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amountMinor: Long, note: String) -> Unit
) {
    val s = LocalStrings.current
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(s.tr(if (withdraw) "Withdraw from goal" else "Add money to goal"))
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    row.goal.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    s.format("Saved so far: %s", s.money(row.savedMinor, symbol)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = amount,
                    onValueChange = { text ->
                        val normalized = Money.toAsciiDigits(text)
                        if (normalized.isEmpty() ||
                            normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))
                        ) {
                            amount = normalized
                            error = null
                        }
                    },
                    label = { Text(s.amountLabel(symbol)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    isError = error != null
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(80) },
                    label = { Text(s.tr("Note (optional)")) },
                    singleLine = true
                )
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = Money.parseToMinor(amount)
                error = when {
                    minor <= 0L -> s.tr("Enter an amount greater than zero")
                    withdraw && minor > row.savedMinor -> s.tr("Insufficient saved amount")
                    else -> null
                }
                if (error == null) onConfirm(minor, note)
            }) { Text(s.tr(if (withdraw) "Withdraw" else "Add money")) }
        },
        dismissButton = {
            Row {
                if (withdraw) {
                    TextButton(onClick = { onDismiss() }) { Text(s.tr("Cancel")) }
                } else {
                    TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
                }
            }
        }
    )
}
