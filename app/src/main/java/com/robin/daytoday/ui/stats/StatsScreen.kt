package com.robin.daytoday.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.ui.components.DonutChart
import com.robin.daytoday.ui.components.DonutSlice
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
            TopAppBar(
                title = { Text(s.tr("Statistics"), fontWeight = FontWeight.SemiBold) },
                actions = {
                    TextButton(onClick = onOpenReport) {
                        Text(s.tr("Report"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = viewModel::previousMonth) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                        contentDescription = s.tr("Previous month")
                    )
                }
                Text(
                    text = s.monthYear(state.month),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium
                )
                IconButton(onClick = viewModel::nextMonth) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = s.tr("Next month")
                    )
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(22.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        s.tr("Total spent"),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f),
                        style = MaterialTheme.typography.labelMedium
                    )
                    Text(
                        s.money(state.totalMinor, symbol),
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 32.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        MiniStat(s.tr("Income"), "+${s.money(state.incomeMinor, symbol)}")
                        MiniStat(s.tr("Balance"), s.moneySigned(state.netMinor, symbol))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        MiniStat(s.tr("Entries"), s.num(state.count))
                        MiniStat(
                            s.tr("Avg/active day"),
                            s.money(state.averagePerActiveDayMinor, symbol)
                        )
                    }
                }
            }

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
                InfoCard(
                    title = s.tr("Highest spending day"),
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
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            s.tr("Daily trend"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(10.dp))
                        DailyBars(state.dailyTotals)
                    }
                }
            }

            if (state.byCategory.isNotEmpty()) {
                Text(
                    s.tr("By category"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
                state.byCategory.forEach { item ->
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

            Spacer(Modifier.height(80.dp))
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

    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                verticalArrangement = Arrangement.spacedBy(6.dp)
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
                            maxLines = 1
                        )
                        Text(
                            text = s.percent(
                                ((item.totalMinor.toFloat() / totalMinor) * 100).toInt()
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
                            style = MaterialTheme.typography.bodySmall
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
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                s.tr(if (yearly) "Yearly trend" else "6-month trend"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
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
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 2.dp else 6.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                data.forEach { item ->
                    val incomeFraction = if (max > 0L) item.incomeMinor.toFloat() / max else 0f
                    val expenseFraction = if (max > 0L) item.expenseMinor.toFloat() / max else 0f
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
                                    .height((4f + incomeFraction * 88f).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Box(
                                modifier = Modifier
                                    .width(if (compact) 4.dp else 10.dp)
                                    .height((4f + expenseFraction * 88f).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(MaterialTheme.colorScheme.error)
                            )
                        }
                        Spacer(Modifier.height(5.dp))
                        Text(
                            text = if (compact) {
                                s.num(item.month.monthValue)
                            } else {
                                s.monthShort(item.month)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = if (compact) 9.sp else 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                )
                Spacer(Modifier.width(5.dp))
                Text(s.tr("Income"), style = MaterialTheme.typography.labelSmall)
                Spacer(Modifier.width(14.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error)
                )
                Spacer(Modifier.width(5.dp))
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
}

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
                add("\uD83D\uDCCA " + s.insightChange(pct, delta >= 0L))
            } else {
                add("\uD83D\uDCCA " + s.insightNoPrevSpending())
            }
        } else {
            add("\uD83D\uDCCA " + s.insightNoSpending())
        }
        if (state.incomeMinor > 0L) {
            val rate = kotlin.math.round(
                (state.incomeMinor - state.totalMinor).toDouble() * 100.0 / state.incomeMinor
            ).toInt()
            add(
                "\uD83D\uDCB0 " + if (rate >= 0) s.insightSavingsRate(rate)
                else s.insightOverspent(-rate)
            )
        } else if (state.totalMinor > 0L) {
            add("\uD83D\uDCB0 " + s.insightNoIncome())
        }
        state.byCategory.firstOrNull()?.let { top ->
            if (state.totalMinor > 0L) {
                val pct = ((top.totalMinor.toDouble() / state.totalMinor) * 100).toInt()
                add(
                    "\uD83C\uDFC6 " + s.insightTopCategory(
                        "${top.category.emoji} ${top.category.name}",
                        pct
                    )
                )
            }
        }
        if (state.periodDays > 0) {
            add("\uD83C\uDF3F " + s.insightNoSpendDays(state.noSpendDays, state.periodDays))
        }
        if (state.totalMinor > 0L) {
            add(
                "\uD83D\uDCC8 " + s.insightProjected(
                    s.money(state.projectedExpenseMinor, symbol)
                )
            )
        }
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                s.tr("Smart insights"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            insights.forEach { line ->
                Text(line, style = MaterialTheme.typography.bodyMedium)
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

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                s.tr("Spending calendar"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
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
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(background)
                                    .then(
                                        if (selectedDay == day) {
                                            Modifier.border(
                                                2.dp,
                                                MaterialTheme.colorScheme.primary,
                                                RoundedCornerShape(8.dp)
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
}

@Composable
private fun MiniStat(label: String, value: String) {
    Column {
        Text(
            label,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.7f),
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            value,
            color = MaterialTheme.colorScheme.onPrimary,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun InfoCard(title: String, value: String, subtitle: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .height((12f + fraction * 90f).dp)
                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                    .background(MaterialTheme.colorScheme.primary)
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
    Card(shape = RoundedCornerShape(16.dp)) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$emoji  $name", modifier = Modifier.weight(1f))
                Text(
                    s.money(totalMinor, symbol),
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    s.percent((fraction * 100).toInt()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.coerceIn(0.01f, 1f))
                        .height(7.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(color)
                )
            }
        }
    }
}
