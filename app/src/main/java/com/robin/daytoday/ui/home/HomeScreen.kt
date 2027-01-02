package com.robin.daytoday.ui.home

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SouthWest
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.robin.daytoday.data.Expense
import com.robin.daytoday.ui.budgets.CategoryBudgetRow
import com.robin.daytoday.ui.components.AnimatedProgressBar
import com.robin.daytoday.ui.components.AppCard
import com.robin.daytoday.ui.components.AppStatus
import com.robin.daytoday.ui.components.CategoryAvatar
import com.robin.daytoday.ui.components.EmptyState
import com.robin.daytoday.ui.components.IconBadge
import com.robin.daytoday.ui.components.ScreenTopBar
import com.robin.daytoday.util.LocalStrings
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    symbol: String,
    viewModel: HomeViewModel,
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
            ScreenTopBar(
                title = "Day to Day",
                subtitle = s.tr("Expenses"),
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = s.tr("Search expenses"))
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(
                start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp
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
                    EmptyState(
                        icon = Icons.Default.ReceiptLong,
                        title = s.tr("No expenses this month"),
                        subtitle = s.tr("Tap + to add your first entry")
                    )
                }
            }

            grouped.forEach { (epochDay, dayExpenses) ->
                item(key = "day-$epochDay") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DayHeader(epochDay = epochDay, dayExpenses = dayExpenses, symbol = symbol)
                        AppCard(
                            modifier = Modifier.fillMaxWidth(),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            dayExpenses.forEachIndexed { index, expense ->
                                if (index > 0) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(start = 60.dp, end = 14.dp),
                                        thickness = 0.6.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    )
                                }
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
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardTile(
                modifier = Modifier.weight(1f),
                onClick = onAccountsClick,
                icon = Icons.Default.AccountBalance,
                iconContainer = MaterialTheme.colorScheme.primaryContainer,
                iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
                title = s.tr("Accounts"),
                value = s.money(accountsBalanceMinor, symbol),
                subtitle = s.tr("Total balance")
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                onClick = onGoalsClick,
                icon = Icons.Default.Savings,
                iconContainer = MaterialTheme.colorScheme.tertiaryContainer,
                iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
                title = s.tr("Savings"),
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
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val income = AppStatus.income
            val expense = AppStatus.expense
            DashboardTile(
                modifier = Modifier.weight(1f),
                onClick = onDebtsClick,
                icon = Icons.AutoMirrored.Filled.TrendingUp,
                iconContainer = income.copy(alpha = 0.16f),
                iconTint = income,
                title = s.tr("Receivable"),
                value = s.money(receivableMinor, symbol),
                subtitle = s.tr("To receive"),
                valueColor = income
            )
            DashboardTile(
                modifier = Modifier.weight(1f),
                onClick = onDebtsClick,
                icon = Icons.Default.SouthWest,
                iconContainer = expense.copy(alpha = 0.16f),
                iconTint = expense,
                title = s.tr("Payable"),
                value = s.money(payableMinor, symbol),
                subtitle = s.tr("To repay"),
                valueColor = expense
            )
        }
    }
}

@Composable
private fun DashboardTile(
    modifier: Modifier,
    onClick: () -> Unit,
    icon: ImageVector,
    iconContainer: Color,
    iconTint: Color,
    title: String,
    value: String,
    subtitle: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    AppCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(
                icon = icon,
                size = 32.dp,
                containerColor = iconContainer,
                contentColor = iconTint
            )
            Spacer(Modifier.width(8.dp))
            Text(
                title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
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
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        shape = MaterialTheme.shapes.extraLarge
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onPrevious) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = s.tr("Previous month"),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
                Text(
                    text = s.monthYear(month),
                    modifier = Modifier.weight(1f),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
                IconButton(onClick = onNext) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = s.tr("Next month"),
                        tint = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Spacer(Modifier.height(2.dp))
            Text(
                text = s.tr("Balance"),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = s.moneySigned(netMinor, symbol),
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                style = MaterialTheme.typography.displaySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetric(
                    label = s.tr("Income"),
                    value = "+${s.money(incomeMinor, symbol)}",
                    modifier = Modifier.weight(1f)
                )
                SummaryMetric(
                    label = s.tr("Expense"),
                    value = s.money(totalMinor, symbol),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryMetric(
                    label = s.tr("Today"),
                    value = s.money(todayMinor, symbol),
                    modifier = Modifier.weight(1f)
                )
                SummaryMetric(
                    label = s.tr("Entries"),
                    value = s.num(count),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun SummaryMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.08f)
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CategoryBreakdown(
    items: List<CategoryTotal>,
    totalMinor: Long,
    symbol: String
) {
    val s = LocalStrings.current
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            s.tr("Top categories"),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items.forEach { item ->
                val fraction = if (totalMinor > 0) {
                    item.totalMinor.toFloat() / totalMinor
                } else 0f
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CategoryAvatar(
                        emoji = item.category.emoji,
                        color = Color(item.category.colorArgb),
                        size = 34.dp
                    )
                    Spacer(Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = item.category.name,
                                modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = s.money(item.totalMinor, symbol),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AnimatedProgressBar(
                                progress = fraction,
                                color = Color(item.category.colorArgb),
                                modifier = Modifier.weight(1f),
                                height = 6.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = s.percent((fraction * 100).toInt()),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(36.dp)
                            )
                        }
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
            .padding(top = 6.dp, start = 2.dp, end = 2.dp),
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
                color = AppStatus.income,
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
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryAvatar(emoji = emoji, color = categoryColor, size = 38.dp)
        Spacer(Modifier.width(10.dp))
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
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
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
            color = if (expense.isIncome) AppStatus.income
            else MaterialTheme.colorScheme.onSurface
        )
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
        AppCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(icon = Icons.Default.Add)
                Text(
                    s.tr("Set a monthly budget"),
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 12.dp),
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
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
    val percent = ((spentMinor.toDouble() / budgetMinor) * 100).toInt()

    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = if (over) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.tr("Monthly budget"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
            )
            Text(
                s.money(budgetMinor, symbol),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(10.dp))
        AnimatedProgressBar(
            progress = fraction,
            color = if (over) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.primary,
            trackColor = (if (over) MaterialTheme.colorScheme.onErrorContainer
            else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.10f)
        )
        Spacer(Modifier.height(8.dp))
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
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = s.percent(percent),
                style = MaterialTheme.typography.labelSmall,
                color = if (over) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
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
    AppCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        containerColor = if (overCount > 0) MaterialTheme.colorScheme.errorContainer
        else MaterialTheme.colorScheme.surfaceVariant
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                s.tr("Category budgets"),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.titleSmall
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
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            rows.take(6).forEach { row ->
                val fraction = (row.spentMinor.toFloat() / row.budgetMinor.coerceAtLeast(1L))
                    .coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${row.category.emoji}  ${row.category.name}",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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
                    AnimatedProgressBar(
                        progress = fraction,
                        color = if (row.over) MaterialTheme.colorScheme.error
                        else Color(row.category.colorArgb),
                        trackColor = (if (overCount > 0) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.10f),
                        height = 6.dp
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
