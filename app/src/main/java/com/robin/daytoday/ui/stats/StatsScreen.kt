package com.robin.daytoday.ui.stats

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.ui.components.AnimatedProgressBar
import com.robin.daytoday.ui.components.AppCard
import com.robin.daytoday.ui.components.AppStatus
import com.robin.daytoday.ui.components.CategoryAvatar
import com.robin.daytoday.ui.components.DonutChart
import com.robin.daytoday.ui.components.DonutSlice
import com.robin.daytoday.ui.components.IconBadge
import com.robin.daytoday.ui.components.ScreenTopBar
import com.robin.daytoday.ui.home.CategoryTotal
import com.robin.daytoday.util.LocalStrings
import java.time.LocalDate
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    symbol: String,
    viewModel: StatsViewModel,
    onOpenReport: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val s = LocalStrings.current

    Scaffold(
        topBar = {
            ScreenTopBar(
                title = s.tr("Statistics"),
                actions = {
                    FilledTonalButton(
                        onClick = onOpenReport,
                        modifier = Modifier.padding(end = 8.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            Icons.Default.Description,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(s.tr("Report"), style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatsSummaryCard(
                state = state,
                symbol = symbol,
                onPrevious = viewModel::previousMonth,
                onNext = viewModel::nextMonth
            )

            if (state.trend.isNotEmpty()) {
                TrendCard(
                    trend = state.trend,
                    yearTrend = state.yearTrend,
                    year = state.month.year
                )
            }

            InsightsCard(state = state, symbol = symbol)

            SpendingHeatmapCard(
                month = state.month,
                dailyTotals = state.dailyTotals,
                symbol = symbol
            )

            state.highestDay?.let { (epochDay, total) ->
                HighestDayCard(
                    value = s.money(total, symbol),
                    subtitle = s.dateMedium(LocalDate.ofEpochDay(epochDay))
                )
            }

            if (state.byCategory.isNotEmpty()) {
                CategoryDonutCard(
                    items = state.byCategory,
                    totalMinor = state.totalMinor,
                    symbol = symbol
                )
            }

            if (state.dailyTotals.isNotEmpty()) {
                AppCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        s.tr("Daily trend"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(12.dp))
                    DailyBars(state.dailyTotals)
                }
            }

            if (state.byCategory.isNotEmpty()) {
                Text(
                    s.tr("By category"),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
                AppCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    state.byCategory.forEachIndexed { index, item ->
                        if (index > 0) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 60.dp, end = 14.dp),
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                        }
                        CategoryStatRow(
                            name = item.category.name,
                            emoji = item.category.emoji,
                            color = Color(item.category.colorArgb),
                            totalMinor = item.totalMinor,
                            total = state.totalMinor,
                            symbol = symbol
                        )
                    }
                }
            }

            Spacer(Modifier.height(84.dp))
        }
    }
}

@Composable
private fun StatsSummaryCard(
    state: StatsUiState,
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
                    text = s.monthYear(state.month),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                s.tr("Total spent"),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f),
                style = MaterialTheme.typography.labelMedium
            )
            Spacer(Modifier.height(2.dp))
            Text(
                s.money(state.totalMinor, symbol),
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
                HeroMetric(
                    label = s.tr("Income"),
                    value = "+${s.money(state.incomeMinor, symbol)}",
                    modifier = Modifier.weight(1f)
                )
                HeroMetric(
                    label = s.tr("Balance"),
                    value = s.moneySigned(state.netMinor, symbol),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroMetric(
                    label = s.tr("Entries"),
                    value = s.num(state.count),
                    modifier = Modifier.weight(1f)
                )
                HeroMetric(
                    label = s.tr("Avg/active day"),
                    value = s.money(state.averagePerActiveDayMinor, symbol),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

@Composable
private fun HeroMetric(label: String, value: String, modifier: Modifier = Modifier) {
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
private fun CategoryDonutCard(
    items: List<CategoryTotal>,
    totalMinor: Long,
    symbol: String
) {
    val s = LocalStrings.current
    val top = items.take(6)
    val rest = items.drop(6)
    val restTotal = rest.sumOf { it.totalMinor }

    val slices = buildList {
        top.forEach { add(DonutSlice(it.totalMinor.toFloat(), Color(it.category.colorArgb))) }
        if (restTotal > 0L) add(DonutSlice(restTotal.toFloat(), MaterialTheme.colorScheme.outline))
    }

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            DonutChart(
                slices = slices,
                centerTitle = s.tr("spent"),
                centerValue = s.money(totalMinor, symbol),
                diameter = 128.dp,
                stroke = 20.dp
            )
            Spacer(Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                top.take(5).forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(item.category.colorArgb))
                        )
                        Text(
                            text = item.category.name,
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = s.percent(
                                ((item.totalMinor.toFloat() / totalMinor.coerceAtLeast(1L)) * 100).toInt()
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (restTotal > 0L) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.outline)
                        )
                        Text(
                            text = s.tr("Others"),
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                            style = MaterialTheme.typography.bodySmall,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrendCard(
    trend: List<MonthTotals>,
    yearTrend: List<MonthTotals>,
    year: Int
) {
    val s = LocalStrings.current
    var yearly by remember { mutableStateOf(false) }
    val data = if (yearly) yearTrend else trend
    val max = data.maxOfOrNull { maxOf(it.incomeMinor, it.expenseMinor) } ?: 0L
    val compact = data.size > 6
    val incomeColor = AppStatus.income
    val expenseColor = AppStatus.expense
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            s.tr(if (yearly) "Yearly trend" else "6-month trend"),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = !yearly,
                onClick = { yearly = false },
                label = { Text(s.tr("6 months")) }
            )
            FilterChip(
                selected = yearly,
                onClick = { yearly = true },
                label = { Text(s.tr("This year")) }
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
            horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            data.forEach { item ->
                val incomeFraction = if (max > 0L) item.incomeMinor.toFloat() / max else 0f
                val expenseFraction = if (max > 0L) item.expenseMinor.toFloat() / max else 0f
                val animatedIncome by animateFloatAsState(
                    targetValue = incomeFraction,
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "incomeBar"
                )
                val animatedExpense by animateFloatAsState(
                    targetValue = expenseFraction,
                    animationSpec = tween(550, easing = FastOutSlowInEasing),
                    label = "expenseBar"
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.height(96.dp),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(if (compact) 4.dp else 10.dp)
                                .height((3f + animatedIncome * 88f).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(incomeColor)
                        )
                        Box(
                            modifier = Modifier
                                .width(if (compact) 4.dp else 10.dp)
                                .height((3f + animatedExpense * 88f).dp)
                                .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                .background(expenseColor)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (compact) {
                            s.num(item.month.monthValue)
                        } else {
                            s.monthShort(item.month)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = if (compact) 10.sp else 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(incomeColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(s.tr("Income"), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.width(16.dp))
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(expenseColor)
            )
            Spacer(Modifier.width(6.dp))
            Text(s.tr("Expense"), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.weight(1f))
            Text(
                if (yearly) s.num(year) else s.tr("Last 6 months"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private data class InsightLine(val icon: ImageVector, val text: String)

@Composable
private fun InsightsCard(state: StatsUiState, symbol: String) {
    val s = LocalStrings.current
    val insights = buildList {
        if (state.totalMinor > 0L) {
            if (state.previousExpenseMinor > 0L) {
                val delta = state.totalMinor - state.previousExpenseMinor
                val pct = kotlin.math.round(
                    kotlin.math.abs(delta).toDouble() * 100.0 / state.previousExpenseMinor
                ).toInt()
                add(InsightLine(Icons.Default.ShowChart, s.insightChange(pct, delta >= 0L)))
            } else {
                add(InsightLine(Icons.Default.ShowChart, s.insightNoPrevSpending()))
            }
        } else {
            add(InsightLine(Icons.Default.ShowChart, s.insightNoSpending()))
        }
        if (state.incomeMinor > 0L) {
            val rate = kotlin.math.round(
                (state.incomeMinor - state.totalMinor).toDouble() * 100.0 / state.incomeMinor
            ).toInt()
            add(
                InsightLine(
                    Icons.Default.Savings,
                    if (rate >= 0) s.insightSavingsRate(rate) else s.insightOverspent(-rate)
                )
            )
        } else if (state.totalMinor > 0L) {
            add(InsightLine(Icons.Default.Savings, s.insightNoIncome()))
        }
        state.byCategory.firstOrNull()?.let { top ->
            if (state.totalMinor > 0L) {
                val pct = ((top.totalMinor.toDouble() / state.totalMinor) * 100).toInt()
                add(
                    InsightLine(
                        Icons.Default.EmojiEvents,
                        s.insightTopCategory("${top.category.emoji} ${top.category.name}", pct)
                    )
                )
            }
        }
        if (state.periodDays > 0) {
            add(
                InsightLine(
                    Icons.Default.WbSunny,
                    s.insightNoSpendDays(state.noSpendDays, state.periodDays)
                )
            )
        }
        if (state.totalMinor > 0L) {
            add(
                InsightLine(
                    Icons.AutoMirrored.Filled.TrendingUp,
                    s.insightProjected(s.money(state.projectedExpenseMinor, symbol))
                )
            )
        }
    }
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            s.tr("Smart insights"),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            insights.forEach { line ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(icon = line.icon, size = 30.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        line.text,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun SpendingHeatmapCard(
    month: YearMonth,
    dailyTotals: List<Pair<Int, Long>>,
    symbol: String
) {
    val s = LocalStrings.current
    val totalsByDay = remember(dailyTotals) { dailyTotals.toMap() }
    val maxTotal = remember(dailyTotals) { dailyTotals.maxOfOrNull { it.second } ?: 0L }
    var selectedDay by remember(month) { mutableStateOf<Int?>(null) }
    val leadingBlanks = month.atDay(1).dayOfWeek.value - 1
    val cells: List<Int?> = List(leadingBlanks) { null } +
        (1..month.lengthOfMonth()).toList()

    AppCard(modifier = Modifier.fillMaxWidth()) {
        Text(
            s.tr("Spending calendar"),
            style = MaterialTheme.typography.titleSmall
        )
        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            for (dow in 1..7) {
                Text(
                    s.weekdayShort(dow),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        cells.chunked(7).forEach { week ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        )
                    } else {
                        val total = totalsByDay[day] ?: 0L
                        val fraction = if (maxTotal > 0L) {
                            (total.toFloat() / maxTotal).coerceIn(0f, 1f)
                        } else 0f
                        val background = if (total <= 0L) {
                            MaterialTheme.colorScheme.surface
                        } else {
                            MaterialTheme.colorScheme.primary.copy(
                                alpha = 0.18f + 0.82f * fraction
                            )
                        }
                        val foreground = if (fraction > 0.55f) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(background)
                                .then(
                                    if (selectedDay == day) {
                                        Modifier.border(
                                            2.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(9.dp)
                                        )
                                    } else Modifier
                                )
                                .clickable {
                                    selectedDay = if (selectedDay == day) null else day
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                s.num(day),
                                style = MaterialTheme.typography.labelSmall,
                                color = foreground
                            )
                        }
                    }
                }
                repeat(7 - week.size) {
                    Spacer(
                        modifier = Modifier
                            .weight(1f)
                            .height(38.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        val selected = selectedDay
        if (selected != null) {
            val date = month.atDay(selected)
            val total = totalsByDay[selected] ?: 0L
            Text(
                text = if (total > 0L) {
                    "${s.dateMedium(date)} \u2022 ${s.money(total, symbol)}"
                } else {
                    "${s.dateMedium(date)} \u2022 ${s.tr("No spending")}"
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
        } else {
            Text(
                s.tr("Tap a day to see its total"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun HighestDayCard(value: String, subtitle: String) {
    val s = LocalStrings.current
    AppCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon = Icons.Default.CalendarMonth, size = 40.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.tr("Highest spending day"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun DailyBars(daily: List<Pair<Int, Long>>) {
    val max = daily.maxOfOrNull { it.second } ?: 0L
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(110.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        daily.forEach { (_, total) ->
            val fraction = if (max > 0) total.toFloat() / max else 0f
            val animated by animateFloatAsState(
                targetValue = fraction,
                animationSpec = tween(550, easing = FastOutSlowInEasing),
                label = "dailyBar"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .height((4f + animated * 92f).dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(
                        if (total > 0L) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    )
            )
        }
    }
}

@Composable
private fun CategoryStatRow(
    name: String,
    emoji: String,
    color: Color,
    totalMinor: Long,
    total: Long,
    symbol: String
) {
    val s = LocalStrings.current
    val fraction = if (total > 0) totalMinor.toFloat() / total else 0f
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CategoryAvatar(emoji = emoji, color = color, size = 36.dp)
        Spacer(Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    name,
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    s.money(totalMinor, symbol),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                AnimatedProgressBar(
                    progress = fraction,
                    color = color,
                    modifier = Modifier.weight(1f),
                    height = 6.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    s.percent((fraction * 100).toInt()),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(40.dp)
                )
            }
        }
    }
}
