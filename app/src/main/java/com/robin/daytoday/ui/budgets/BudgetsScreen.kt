package com.robin.daytoday.ui.budgets

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.Category
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsScreen(
    symbol: String,
    viewModel: BudgetsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val s = LocalStrings.current
    var showGlobalDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<CategoryBudgetRow?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Budgets"), fontWeight = FontWeight.SemiBold) },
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
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 80.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MonthlyBudgetCard(
                    monthLabel = s.monthYear(state.month),
                    spentMinor = state.totalSpentMinor,
                    budgetMinor = state.monthlyMinor,
                    symbol = symbol,
                    onChange = { showGlobalDialog = true }
                )
            }

            item {
                val overCount = state.rows.count { it.over }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = if (overCount > 0) MaterialTheme.colorScheme.errorContainer
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            s.tr("Category budgets"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            s.format(
                                "Budgeted %s of %s",
                                s.money(state.totalCategoryBudgetMinor, symbol),
                                s.money(state.totalSpentMinor, symbol)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (overCount > 0) {
                            Spacer(Modifier.height(6.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    s.overBudgetCategories(overCount),
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    s.tr("Tap a category to set its monthly limit"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            items(state.rows, key = { it.category.id }) { row ->
                CategoryBudgetItem(row = row, symbol = symbol, onClick = { editingCategory = row })
            }
        }
    }

    if (showGlobalDialog) {
        AmountDialog(
            title = s.tr("Monthly budget"),
            symbol = symbol,
            initialMinor = state.monthlyMinor,
            hint = s.tr("Leave empty to remove the budget."),
            onDismiss = { showGlobalDialog = false },
            onSave = { minor ->
                viewModel.setGlobalBudget(minor)
                showGlobalDialog = false
            }
        )
    }

    editingCategory?.let { row ->
        AmountDialog(
            title = "${row.category.emoji} ${row.category.name}",
            symbol = symbol,
            initialMinor = row.budgetMinor,
            hint = s.tr("Leave empty to remove this category budget."),
            onDismiss = { editingCategory = null },
            onSave = { minor ->
                viewModel.setCategoryBudget(row.category.id, minor)
                editingCategory = null
            }
        )
    }
}

@Composable
private fun MonthlyBudgetCard(
    monthLabel: String,
    spentMinor: Long,
    budgetMinor: Long,
    symbol: String,
    onChange: () -> Unit
) {
    val s = LocalStrings.current
    val over = budgetMinor > 0L && spentMinor > budgetMinor
    Card(
        colors = CardDefaults.cardColors(
            containerColor = if (over) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        s.tr("Monthly budget"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        monthLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(onClick = onChange) {
                    Text(s.tr(if (budgetMinor > 0L) "Change" else "Set"))
                }
            }
            if (budgetMinor > 0L) {
                val fraction = (spentMinor.toFloat() / budgetMinor.toFloat()).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (over) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surface
                )
                Text(
                    text = if (over) {
                        s.overBudget(s.money(spentMinor - budgetMinor, symbol))
                    } else {
                        s.leftThisMonth(s.money(budgetMinor - spentMinor, symbol))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (over) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text(
                    s.tr("Not set"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBudgetItem(
    row: CategoryBudgetRow,
    symbol: String,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    val hasBudget = row.budgetMinor > 0L
    val fraction = if (hasBudget) {
        (row.spentMinor.toFloat() / row.budgetMinor.toFloat()).coerceIn(0f, 1f)
    } else 0f
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (row.over) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(row.category.colorArgb).copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(row.category.emoji, fontSize = 15.sp)
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        row.category.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        if (hasBudget) {
                            s.format(
                                "%s of %s",
                                s.money(row.spentMinor, symbol),
                                s.money(row.budgetMinor, symbol)
                            )
                        } else {
                            s.format("%s spent", s.money(row.spentMinor, symbol))
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (row.over) MaterialTheme.colorScheme.error
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    s.tr(if (hasBudget) "Edit" else "Set"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (hasBudget) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp)),
                    color = if (row.over) MaterialTheme.colorScheme.error else Color(row.category.colorArgb),
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
                if (row.over) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        s.overBudget(s.money(row.spentMinor - row.budgetMinor, symbol)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AmountDialog(
    title: String,
    symbol: String,
    initialMinor: Long,
    hint: String,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit
) {
    val s = LocalStrings.current
    var value by remember {
        mutableStateOf(if (initialMinor > 0L) Money.formatPlain(initialMinor) else "")
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = value,
                    onValueChange = { text ->
                        val normalized = Money.toAsciiDigits(text)
                        if (normalized.isEmpty() ||
                            normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))
                        ) {
                            value = normalized
                        }
                    },
                    label = { Text(s.amountLabel(symbol)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text(
                    hint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(Money.parseToMinor(value)) }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )
}
