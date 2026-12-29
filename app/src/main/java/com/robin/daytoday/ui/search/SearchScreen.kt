package com.robin.daytoday.ui.search

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.Expense
import com.robin.daytoday.util.LocalStrings
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    symbol: String,
    viewModel: SearchViewModel,
    onBack: () -> Unit,
    onExpenseClick: (Long) -> Unit
) {
    val filters by viewModel.filters.collectAsState()
    val results by viewModel.results.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val s = LocalStrings.current
    val today = LocalDate.now()
    val categoryById = remember(categories) { categories.associateBy { it.id } }

    var pickerTarget by remember { mutableStateOf<String?>(null) }

    val expenseTotal = results.filter { !it.isIncome }.sumOf { it.amountMinor }
    val incomeTotal = results.filter { it.isIncome }.sumOf { it.amountMinor }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Search & filter")) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.tr("Back"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "filters") {
                Column(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = filters.query,
                        onValueChange = viewModel::setQuery,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(s.tr("Search notes, category, account")) },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        trailingIcon = {
                            if (filters.query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = s.tr("Clear"))
                                }
                            }
                        },
                        singleLine = true
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        RangePreset.entries.forEach { preset ->
                            FilterChip(
                                selected = filters.preset == preset,
                                onClick = { viewModel.applyPreset(preset) },
                                label = { Text(s.tr(preset.label)) }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateButton(
                            label = s.tr("From"),
                            dateText = s.dateShort(filters.from),
                            modifier = Modifier.weight(1f)
                        ) { pickerTarget = "from" }
                        DateButton(
                            label = s.tr("To"),
                            dateText = s.dateShort(filters.to),
                            modifier = Modifier.weight(1f)
                        ) { pickerTarget = "to" }
                    }

                    FilterLabel(s.tr("Type"))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filters.type == -1,
                            onClick = { viewModel.setType(-1) },
                            label = { Text(s.tr("All")) }
                        )
                        FilterChip(
                            selected = filters.type == 0,
                            onClick = { viewModel.setType(0) },
                            label = { Text(s.tr("Expense")) }
                        )
                        FilterChip(
                            selected = filters.type == 1,
                            onClick = { viewModel.setType(1) },
                            label = { Text(s.tr("Income")) }
                        )
                    }

                    FilterLabel(s.tr("Amount range"))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = filters.minText,
                            onValueChange = viewModel::setMinAmount,
                            label = { Text(s.tr("Min amount")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = filters.maxText,
                            onValueChange = viewModel::setMaxAmount,
                            label = { Text(s.tr("Max amount")) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )
                    }

                    FilterLabel(s.tr("Accounts"))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filters.account.isEmpty(),
                            onClick = { viewModel.setAccount("") },
                            label = { Text(s.tr("All accounts")) }
                        )
                        accounts.forEach { account ->
                            FilterChip(
                                selected = filters.account == account,
                                onClick = { viewModel.setAccount(account) },
                                label = { Text(account) }
                            )
                        }
                    }

                    FilterLabel(s.tr("Category"))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = filters.categoryId == -1L,
                            onClick = { viewModel.setCategory(-1L) },
                            label = { Text(s.tr("All")) }
                        )
                        categories.forEach { category ->
                            FilterChip(
                                selected = filters.categoryId == category.id,
                                onClick = { viewModel.setCategory(category.id) },
                                label = { Text("${category.emoji} ${category.name}") }
                            )
                        }
                    }

                    if (!filters.isDefault || filters.preset != RangePreset.THIS_MONTH) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(onClick = viewModel::resetFilters) {
                                Text(s.tr("Reset"))
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                s.resultsCount(results.size),
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                if (incomeTotal > 0L) {
                                    Text(
                                        s.incomePlus(s.money(incomeTotal, symbol)),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                Text(
                                    s.expenseAmount(s.money(expenseTotal, symbol)),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (results.isEmpty()) {
                item(key = "empty") {
                    Text(
                        s.tr("No results found"),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 32.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(results, key = { it.id }) { expense ->
                    val category = categoryById[expense.categoryId]
                    ResultRow(
                        expense = expense,
                        categoryName = category?.name ?: s.tr("Unknown"),
                        categoryColor = category?.let { Color(it.colorArgb) }
                            ?: MaterialTheme.colorScheme.outline,
                        emoji = category?.emoji ?: "\u2022",
                        symbol = symbol,
                        modifier = Modifier.padding(horizontal = 16.dp),
                        onClick = { onExpenseClick(expense.id) }
                    )
                }
            }
        }
    }

    val target = pickerTarget
    if (target != null) {
        val initial = if (target == "from") filters.from else filters.to
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { pickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        val date = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                        if (target == "from") viewModel.setFrom(date) else viewModel.setTo(date)
                    }
                    pickerTarget = null
                }) { Text(s.tr("OK")) }
            },
            dismissButton = {
                TextButton(onClick = { pickerTarget = null }) { Text(s.tr("Cancel")) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@Composable
private fun FilterLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
private fun DateButton(
    label: String,
    dateText: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(dateText, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun ResultRow(
    expense: Expense,
    categoryName: String,
    categoryColor: Color,
    emoji: String,
    symbol: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 15.sp)
            }
            Spacer(Modifier.width(10.dp))
            val subtitle = listOf(
                s.dateShort(LocalDate.ofEpochDay(expense.dateEpochDay)),
                expense.note,
                expense.description.replace("\n", " "),
                expense.account.takeIf { it.isNotBlank() && it != "Primary Account" } ?: ""
            ).filter { it.isNotBlank() }.joinToString(" \u2022 ")
            Column(modifier = Modifier.weight(1f)) {
                Text(categoryName, style = MaterialTheme.typography.bodyMedium)
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = if (expense.isIncome) {
                    "+${s.money(expense.amountMinor, symbol)}"
                } else {
                    s.money(expense.amountMinor, symbol)
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = if (expense.isIncome) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
