package com.robin.daytoday.ui.debts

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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.Debt
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebtsScreen(
    symbol: String,
    viewModel: DebtsViewModel,
    onBack: () -> Unit,
    onOpenEmi: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val s = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    var showSettled by remember { mutableStateOf(false) }
    var showAddDebt by remember { mutableStateOf(false) }
    var editingDebt by remember { mutableStateOf<Debt?>(null) }
    var deletingDebt by remember { mutableStateOf<Debt?>(null) }
    var payingDebt by remember { mutableStateOf<DebtRow?>(null) }

    LaunchedEffect(message) {
        message?.let { code ->
            val text = when (code) {
                "DEBT_ADDED" -> s.tr("Debt added")
                "DEBT_UPDATED" -> s.tr("Debt updated")
                "DEBT_DELETED" -> s.tr("Debt deleted")
                "PAYMENT_ADDED" -> s.tr("Payment recorded")
                "PAYMENT_REJECTED" -> s.tr("Payment could not be recorded")
                else -> code
            }
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    val visibleRows = state.rows.filter { it.settled == showSettled }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Debts & lending"), fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = s.tr("Back")
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onOpenEmi) {
                        Text(s.tr("EMI"))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDebt = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add debt"))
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
                        Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.tr("To receive"),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    s.money(state.receivableMinor, symbol),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    s.tr("To repay"),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                Text(
                                    s.money(state.payableMinor, symbol),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            s.tr("Lending and borrowing do not count as income or expense."),
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showSettled,
                        onClick = { showSettled = false },
                        label = { Text(s.tr("Open debts")) }
                    )
                    FilterChip(
                        selected = showSettled,
                        onClick = { showSettled = true },
                        label = { Text(s.tr("Settled")) }
                    )
                }
            }

            if (visibleRows.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("\uD83E\uDD1D", fontSize = 40.sp)
                        Text(
                            s.tr(
                                if (showSettled) "No settled debts yet" else "No open debts"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            s.tr("Tap + to record money you lent or borrowed."),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(visibleRows, key = { it.debt.id }) { row ->
                    DebtCard(
                        row = row,
                        symbol = symbol,
                        onClick = { editingDebt = row.debt },
                        onPay = { payingDebt = row }
                    )
                }
            }
        }
    }

    if (showAddDebt) {
        DebtEditorDialog(
            debt = null,
            symbol = symbol,
            onDismiss = { showAddDebt = false },
            onSave = { debt -> viewModel.saveDebt(debt) { showAddDebt = false } }
        )
    }

    editingDebt?.let { debt ->
        DebtEditorDialog(
            debt = debt,
            symbol = symbol,
            onDismiss = { editingDebt = null },
            onSave = { updated -> viewModel.saveDebt(updated) { editingDebt = null } },
            onDelete = {
                editingDebt = null
                deletingDebt = debt
            }
        )
    }

    deletingDebt?.let { debt ->
        AlertDialog(
            onDismissRequest = { deletingDebt = null },
            title = { Text(s.tr("Delete debt?")) },
            text = {
                Text(
                    "${debt.person}\n\n" + s.tr(
                        "All payment records will also be deleted. " +
                            "Account balances are not affected."
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDebt(debt)
                    deletingDebt = null
                }) { Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { deletingDebt = null }) { Text(s.tr("Cancel")) }
            }
        )
    }

    payingDebt?.let { row ->
        PaymentDialog(
            row = row,
            symbol = symbol,
            onDismiss = { payingDebt = null },
            onConfirm = { amountMinor, note ->
                viewModel.addPayment(row.debt.id, amountMinor, note) { payingDebt = null }
            }
        )
    }
}

@Composable
private fun DebtCard(
    row: DebtRow,
    symbol: String,
    onClick: () -> Unit,
    onPay: () -> Unit
) {
    val s = LocalStrings.current
    val debt = row.debt
    val accent = if (debt.isLent) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.tertiary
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
                        .background(accent.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        debt.person.trim().take(1).uppercase(),
                        color = accent,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        debt.person,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        s.tr(if (debt.isLent) "Lent" else "Borrowed") + " \u2022 " +
                            s.dateShort(LocalDate.ofEpochDay(debt.dateEpochDay)),
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                    if (debt.note.isNotBlank()) {
                        Text(
                            debt.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    debt.dueEpochDay?.let { epochDay ->
                        val due = LocalDate.ofEpochDay(epochDay)
                        val overdue = !row.settled && due.isBefore(LocalDate.now())
                        Text(
                            s.format("Due %s", s.dateMedium(due)),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (overdue) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        s.money(row.outstandingMinor, symbol),
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (row.settled) MaterialTheme.colorScheme.onSurfaceVariant
                        else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        if (row.settled) s.tr("Settled")
                        else s.format("%s left", s.money(row.outstandingMinor, symbol)),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Default.Edit,
                    contentDescription = s.tr("Edit"),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { row.progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = MaterialTheme.colorScheme.surface
            )
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    s.format("%s of %s paid", s.money(row.paidMinor, symbol), s.money(debt.amountMinor, symbol)),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.weight(1f))
                if (!row.settled) {
                    OutlinedButton(onClick = onPay) {
                        Text(s.tr(if (debt.isLent) "Received money" else "Paid money"))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DebtEditorDialog(
    debt: Debt?,
    symbol: String,
    onDismiss: () -> Unit,
    onSave: (Debt) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    var person by remember(debt) { mutableStateOf(debt?.person ?: "") }
    var type by remember(debt) { mutableStateOf(debt?.type ?: Debt.TYPE_LENT) }
    var amount by remember(debt) {
        mutableStateOf(debt?.let { Money.formatPlain(it.amountMinor) } ?: "")
    }
    var note by remember(debt) { mutableStateOf(debt?.note ?: "") }
    var due by remember(debt) {
        mutableStateOf(debt?.dueEpochDay?.let { LocalDate.ofEpochDay(it) })
    }
    var error by remember(debt) { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr(if (debt == null) "New debt" else "Edit debt")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = person,
                    onValueChange = { person = it.take(50); error = null },
                    label = { Text(s.tr("Person name")) },
                    isError = error != null,
                    singleLine = true
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = type == Debt.TYPE_LENT,
                        onClick = { type = Debt.TYPE_LENT },
                        label = { Text(s.tr("I lent (to receive)")) }
                    )
                    FilterChip(
                        selected = type == Debt.TYPE_BORROWED,
                        onClick = { type = Debt.TYPE_BORROWED },
                        label = { Text(s.tr("I borrowed (to repay)")) }
                    )
                }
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
                    onValueChange = { note = it.take(140) },
                    label = { Text(s.tr("Note (optional)")) },
                    singleLine = false,
                    maxLines = 2
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(
                        onClick = { showPicker = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            due?.let { s.dateMedium(it) } ?: s.tr("Due date (optional)"),
                            maxLines = 1
                        )
                    }
                    if (due != null) {
                        TextButton(onClick = { due = null }) { Text(s.tr("Clear")) }
                    }
                }
                error?.let {
                    Text(
                        it,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (debt != null && onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(s.tr("Delete debt"), color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val minor = Money.parseToMinor(amount)
                error = when {
                    person.isBlank() -> s.tr("Person name is required")
                    minor <= 0L -> s.tr("Enter an amount greater than zero")
                    else -> null
                }
                if (error == null) {
                    onSave(
                        Debt(
                            id = debt?.id ?: 0L,
                            person = person.trim(),
                            amountMinor = minor,
                            type = type,
                            note = note.trim(),
                            dateEpochDay = debt?.dateEpochDay ?: LocalDate.now().toEpochDay(),
                            dueEpochDay = due?.toEpochDay(),
                            createdAt = debt?.createdAt ?: System.currentTimeMillis()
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
            initialSelectedDateMillis = (due ?: LocalDate.now())
                .atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        due = Instant.ofEpochMilli(millis)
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
private fun PaymentDialog(
    row: DebtRow,
    symbol: String,
    onDismiss: () -> Unit,
    onConfirm: (amountMinor: Long, note: String) -> Unit
) {
    val s = LocalStrings.current
    var amount by remember(row.debt.id) {
        mutableStateOf(Money.formatPlain(row.outstandingMinor))
    }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr("Record payment")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "${row.debt.person} \u2022 " + s.tr(if (row.debt.isLent) "Lent" else "Borrowed"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    s.format("Outstanding: %s", s.money(row.outstandingMinor, symbol)),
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
                    minor > row.outstandingMinor -> s.tr("Amount exceeds remaining")
                    else -> null
                }
                if (error == null) onConfirm(minor, note)
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )
}
