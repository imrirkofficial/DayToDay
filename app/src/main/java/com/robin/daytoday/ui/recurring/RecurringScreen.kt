package com.robin.daytoday.ui.recurring

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.robin.daytoday.data.Category
import com.robin.daytoday.data.RecurringExpense
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecurringScreen(
    symbol: String,
    viewModel: RecurringViewModel,
    onBack: () -> Unit
) {
    val items by viewModel.items.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val s = LocalStrings.current

    var editing by remember { mutableStateOf<RecurringExpense?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val categoryById = categories.associateBy { it.id }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Recurring expenses")) },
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
                onClick = {
                    editing = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add recurring expense"))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Text(
                    s.tr(
                        "Bills, rent and subscriptions are added automatically on the " +
                            "chosen day each month."
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (items.isEmpty()) {
                item {
                    Text(
                        s.tr(
                            "Nothing scheduled yet. Tap + to add rent, internet or a subscription."
                        ),
                        modifier = Modifier.padding(top = 32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(items, key = { it.id }) { item ->
                val category = categoryById[item.categoryId]
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            editing = item
                            showEditor = true
                        },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = category?.let { "${it.emoji}  ${it.name}" }
                                    ?: s.tr("Unknown"),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = s.dayLabel(item.dayOfMonth) +
                                    if (item.note.isNotBlank()) " \u2022 ${item.note}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            s.money(item.amountMinor, symbol),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.padding(horizontal = 4.dp))
                        Switch(
                            checked = item.enabled,
                            onCheckedChange = { viewModel.toggle(item) }
                        )
                    }
                }
            }
        }
    }

    if (showEditor) {
        RecurringEditorDialog(
            symbol = symbol,
            categories = categories,
            existing = editing,
            onDismiss = { showEditor = false },
            onDelete = { item ->
                viewModel.delete(item)
                showEditor = false
            },
            onSave = { item ->
                viewModel.save(item)
                showEditor = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RecurringEditorDialog(
    symbol: String,
    categories: List<Category>,
    existing: RecurringExpense?,
    onDismiss: () -> Unit,
    onDelete: (RecurringExpense) -> Unit,
    onSave: (RecurringExpense) -> Unit
) {
    val s = LocalStrings.current
    var amount by remember {
        mutableStateOf(existing?.let { Money.formatPlain(it.amountMinor) } ?: "")
    }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var day by remember { mutableStateOf((existing?.dayOfMonth ?: 1).toString()) }
    var categoryId by remember {
        mutableStateOf(existing?.categoryId ?: categories.firstOrNull()?.id ?: -1L)
    }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) s.tr("New recurring expense")
                else s.tr("Edit recurring expense")
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { value ->
                        val normalized = Money.toAsciiDigits(value)
                        if (normalized.isEmpty() ||
                            normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))
                        ) {
                            amount = normalized
                            error = null
                        }
                    },
                    label = { Text(s.amountLabel(symbol)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )

                OutlinedTextField(
                    value = day,
                    onValueChange = { value ->
                        val normalized = Money.toAsciiDigits(value)
                        if (normalized.length <= 2 && normalized.all { it.isDigit() }) {
                            day = normalized
                            error = null
                        }
                    },
                    label = { Text(s.tr("Day of month (1-28)")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true
                )

                Text(s.tr("Category"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    categories.forEach { category ->
                        FilterChip(
                            selected = categoryId == category.id,
                            onClick = { categoryId = category.id },
                            label = { Text(category.name) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(60) },
                    label = { Text(s.tr("Note (optional)")) },
                    singleLine = true
                )

                error?.let {
                    Text(
                        it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = Money.parseToMinor(amount)
                val dayValue = day.toIntOrNull() ?: 0
                when {
                    minor <= 0L -> error = s.tr("Enter an amount")
                    dayValue !in 1..28 -> error = s.tr("Day must be between 1 and 28")
                    categoryId <= 0L -> error = s.tr("Pick a category")
                    else -> onSave(
                        RecurringExpense(
                            id = existing?.id ?: 0L,
                            amountMinor = minor,
                            categoryId = categoryId,
                            note = note.trim(),
                            dayOfMonth = dayValue,
                            enabled = existing?.enabled ?: true,
                            lastAddedEpochDay = existing?.lastAddedEpochDay ?: 0L
                        )
                    )
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            Row {
                if (existing != null) {
                    TextButton(onClick = { onDelete(existing) }) {
                        Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
            }
        }
    )
}
