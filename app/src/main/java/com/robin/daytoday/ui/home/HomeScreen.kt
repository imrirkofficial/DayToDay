package com.robin.daytoday.ui.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.Expense
import com.robin.daytoday.ui.budgets.CategoryBudgetRow
import com.robin.daytoday.util.LocalStrings
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    symbol: String,
    viewModel: HomeViewModel,
    onAddClick: () -> Unit,
    onExpenseClick: (Long) -> Unit,
    onSearchClick: () -> Unit,
    onBudgetClick: () -> Unit,
    onAccountsClick: () -> Unit,
    onGoalsClick: () -> Unit,
    onDebtsClick: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val s = LocalStrings.current

    val grouped = remember(state.expenses) {
        state.expenses
            .groupBy { it.dateEpochDay }
            .toList()
            .sortedByDescending { it.first }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Day to Day", fontWeight = FontWeight.SemiBold)
                        Text(
                            s.tr("Expenses"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = s.tr("Search expenses"))
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add expense"))
            }
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                MonthSummary(
                    month = state.month,
                    incomeMinor = state.incomeMinor,
                    totalMinor = state.totalMinor,
                    netMinor = state.netMinor,
                    todayMinor = state.todayTotalMinor,
                    count = state.count,
                    symbol = symbol,
                    onPrevious = viewModel::previousMonth,
                    onNext = viewModel::nextMonth
                )
            }

            if (state.byCategory.isNotEmpty()) {
                item {
                    CategoryBreakdown(
                        items = state.byCategory.take(5),
                        totalMinor = state.totalMinor,
                        symbol = symbol
                    )
                }
            }

            item {
                BudgetCard(
                    spentMinor = state.totalMinor,
                    budgetMinor = state.budgetMinor,
                    symbol = symbol,
                    onClick = onBudgetClick
                )
            }

            if (state.categoryBudgets.isNotEmpty()) {
                item {
                    CategoryBudgetCard(
                        rows = state.categoryBudgets,
                        symbol = symbol,
                        onClick = onBudgetClick
                    )
                }
            }

            item {
                QuickDashboardCard(
                    accountsBalanceMinor = state.accountsBalanceMinor,
                    savedMinor = state.savedMinor,
                    goalCount = state.goalCount,
                    completedGoalCount = state.completedGoalCount,
                    receivableMinor = state.receivableMinor,
                    payableMinor = state.payableMinor,
                    symbol = symbol,
                    onAccountsClick = onAccountsClick,
                    onGoalsClick = onGoalsClick,
                    onDebtsClick = onDebtsClick
                )
            }

            if (grouped.isEmpty()) {
                item {
                    EmptyState()
                }
            }

            grouped.forEach { (epochDay, dayExpenses) ->
                item(key = "header-$epochDay") {
                    DayHeader(epochDay = epochDay, dayExpenses = dayExpenses, symbol = symbol)
                }
                items(dayExpenses, key = { it.id }) { expense ->
                    ExpenseRow(
                        expense = expense,
                        categoryName = state.categories[expense.categoryId]?.name
                            ?: s.tr("Unknown"),
                        categoryColor = state.categories[expense.categoryId]?.colorArgb
                            ?.let { Color(it) } ?: MaterialTheme.colorScheme.outline,
                        emoji = state.categories[expense.categoryId]?.emoji ?: "\u2022",
                        symbol = symbol,
                        onClick = { onExpenseClick(expense.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickDashboardCard(
    accountsBalanceMinor: Long,
    savedMinor: Long,
    goalCount: Int,
    completedGoalCount: Int,
    receivableMinor: Long,
    payableMinor: Long,
    symbol: String,
    onAccountsClick: () -> Unit,
    onGoalsClick: () -> Unit,
    onDebtsClick: () -> Unit
) {
    val s = LocalStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardTile(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onAccountsClick),
                title = "\uD83C\uDFE6 " + s.tr("Accounts"),
                value = s.money(accountsBalanceMinor, symbol),
                subtitle = s.tr("Total balance")
            )
            DashboardTile(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onGoalsClick),
                title = "\uD83C\uDFAF " + s.tr("Savings"),
                value = s.money(savedMinor, symbol),
                subtitle = s.format(
                    "%s of %s goals",
                    s.num(completedGoalCount),
                    s.num(goalCount)
                )
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DashboardTile(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onDebtsClick),
                title = "\uD83E\uDD1D " + s.tr("Receivable"),
                value = s.money(receivableMinor, symbol),
                subtitle = s.tr("To receive"),
                valueColor = MaterialTheme.colorScheme.primary
            )
            DashboardTile(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onDebtsClick),
                title = "\uD83D\uDCB8 " + s.tr("Payable"),
                value = s.money(payableMinor, symbol),
                subtitle = s.tr("To repay"),
                valueColor = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun DashboardTile(
    modifier: Modifier,
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = valueColor
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MonthSummary(
    month: YearMonth,
    incomeMinor: Long,
    totalMinor: Long,
    netMinor: Long,
    todayMinor: Long,
    count: Int,
    symbol: String,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val s = LocalStrings.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        shape = RoundedCornerShape(24.dp)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = s.tr("Previous month"),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Text(
                    text = s.monthYear(month),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = onNext) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = s.tr("Next month"),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }

            Text(
                text = s.tr("Balance"),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                style = MaterialTheme.typography.labelMedium
            )
            Text(
                text = s.moneySigned(netMinor, symbol),
                color = MaterialTheme.colorScheme.onPrimary,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatPill(label = s.tr("Income"), value = "+${s.money(incomeMinor, symbol)}")
                StatPill(label = s.tr("Expense"), value = s.money(totalMinor, symbol))
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                StatPill(label = s.tr("Today"), value = s.money(todayMinor, symbol))
                StatPill(label = s.tr("Entries"), value = s.num(count))
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Column {
        Text(
            text = label,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = value,
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun CategoryBreakdown(
    items: List<CategoryTotal>,
    totalMinor: Long,
    symbol: String
) {
    val s = LocalStrings.current
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                s.tr("Top categories"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            items.forEach { item ->
                val fraction = if (totalMinor > 0) item.totalMinor.toFloat() / totalMinor else 0f
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${item.category.emoji}  ${item.category.name}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = s.money(item.totalMinor, symbol),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surface)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                                .height(6.dp)
                                .clip(CircleShape)
                                .background(Color(item.category.colorArgb))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DayHeader(epochDay: Long, dayExpenses: List<Expense>, symbol: String) {
    val s = LocalStrings.current
    val date = LocalDate.ofEpochDay(epochDay)
    val today = LocalDate.now()
    val incomeMinor = dayExpenses.filter { it.isIncome }.sumOf { it.amountMinor }
    val expenseMinor = dayExpenses.filter { !it.isIncome }.sumOf { it.amountMinor }
    val label = s.dayHeader(date, today)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (incomeMinor > 0L) {
            Text(
                text = "+${s.money(incomeMinor, symbol)}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = s.money(expenseMinor, symbol),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ExpenseRow(
    expense: Expense,
    categoryName: String,
    categoryColor: Color,
    emoji: String,
    symbol: String,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(categoryColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 17.sp)
            }
            Spacer(Modifier.width(12.dp))
            val subtitle = listOf(
                expense.note,
                expense.description,
                expense.account.takeIf { it.isNotBlank() && it != "Primary Account" } ?: ""
            )
                .filter { it.isNotBlank() }
                .joinToString(" \u2022 ")
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = categoryName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (expense.receiptPath.isNotBlank()) {
                Icon(
                    Icons.Default.PhotoCamera,
                    contentDescription = s.tr("Receipt photo"),
                    modifier = Modifier.size(16.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(5.dp))
            }
            Text(
                text = if (expense.isIncome) {
                    "+${s.money(expense.amountMinor, symbol)}"
                } else {
                    s.money(expense.amountMinor, symbol)
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (expense.isIncome) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun BudgetCard(
    spentMinor: Long,
    budgetMinor: Long,
    symbol: String,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    if (budgetMinor <= 0L) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant
            )
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    s.tr("Set a monthly budget"),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    s.tr("Add"),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        return
    }

    val over = spentMinor > budgetMinor
    val fraction = (spentMinor.toFloat() / budgetMinor.toFloat()).coerceIn(0f, 1f)
    val remaining = budgetMinor - spentMinor

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (over) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.tr("Monthly budget"),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    s.money(budgetMinor, symbol),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            LinearProgressIndicator(
                progress = { fraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = if (over) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surface
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (over) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = if (over) {
                        s.overBudget(s.money(-remaining, symbol))
                    } else {
                        s.leftThisMonth(s.money(remaining, symbol))
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (over) MaterialTheme.colorScheme.error
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    rows: List<CategoryBudgetRow>,
    symbol: String,
    onClick: () -> Unit
) {
    val s = LocalStrings.current
    val overCount = rows.count { it.over }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (overCount > 0) MaterialTheme.colorScheme.errorContainer
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.tr("Category budgets"),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                if (overCount > 0) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        s.overBudgetCategories(overCount),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            rows.take(6).forEach { row ->
                val fraction = (row.spentMinor.toFloat() / row.budgetMinor.coerceAtLeast(1L))
                    .coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${row.category.emoji}  ${row.category.name}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            s.format(
                                "%s of %s",
                                s.money(row.spentMinor, symbol),
                                s.money(row.budgetMinor, symbol)
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (row.over) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(CircleShape),
                        color = if (row.over) MaterialTheme.colorScheme.error
                        else Color(row.category.colorArgb),
                        trackColor = MaterialTheme.colorScheme.surface
                    )
                    if (row.over) {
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
}

@Composable
private fun EmptyState() {
    val s = LocalStrings.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text("\uD83D\uDCB8", fontSize = 40.sp)
        Text(
            s.tr("No expenses this month"),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Medium
        )
        Text(
            s.tr("Tap + to add your first entry"),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
