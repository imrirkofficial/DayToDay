package com.robin.daytoday.ui.accounts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.data.Account
import com.robin.daytoday.data.Transfer
import com.robin.daytoday.ui.settings.CategoryPalette
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money
import java.time.LocalDate

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    symbol: String,
    viewModel: AccountsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val message by viewModel.message.collectAsState()
    val s = LocalStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var showAddAccount by remember { mutableStateOf(false) }
    var deletingAccount by remember { mutableStateOf<Account?>(null) }
    var showTransfer by remember { mutableStateOf(false) }
    var deletingTransfer by remember { mutableStateOf<Transfer?>(null) }

    LaunchedEffect(message) {
        message?.let { code ->
            val text = when (code) {
                "PRIMARY" -> s.tr("Primary account cannot be deleted")
                "DELETED" -> s.tr("Account deleted")
                "IN_USE" -> s.tr("Cannot delete: account has entries or transfers")
                "TRANSFER_SAVED" -> s.tr("Transfer saved")
                "TRANSFER_DELETED" -> s.tr("Transfer deleted")
                "DUPLICATE" -> s.tr("An account with this name already exists")
                "NAME_REQUIRED" -> s.tr("Account name is required")
                else -> code
            }
            snackbarHostState.showSnackbar(text)
            viewModel.consumeMessage()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Accounts"), fontWeight = FontWeight.SemiBold) },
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
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddAccount = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = s.tr("Add account"))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp
            ),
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
                            s.tr("Total balance"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            balanceText(state.totalBalanceMinor, symbol, s),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.displaySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "${s.tr("Accounts")}: ${s.num(state.accounts.size)}",
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(12.dp))
                        OutlinedButton(
                            onClick = { showTransfer = true },
                            enabled = state.accounts.size >= 2
                        ) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(s.tr("Transfer money"))
                        }
                    }
                }
            }

            item {
                Text(
                    s.tr("Accounts"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold
                )
            }

            // Prefix keys: accounts and transfers live in one LazyColumn and
            // their auto-increment ids can collide (e.g. both starting at 1).
            items(state.accounts, key = { "account-${it.account.id}" }) { row ->
                val account = row.account
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { editingAccount = account },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(account.colorArgb).copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(accountTypeEmoji(account.type), fontSize = 18.sp)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                account.name,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "${s.accountType(account.type)} \u2022 ${s.entriesCount(row.entryCount)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            balanceText(row.balanceMinor, symbol, s),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = if (row.balanceMinor < 0) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            Icons.Default.Edit,
                            contentDescription = s.tr("Edit"),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            item {
                Text(
                    s.tr("Recent transfers"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            if (state.transfers.isEmpty()) {
                item {
                    Text(
                        s.tr("No transfers yet"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(state.transfers, key = { "transfer-${it.id}" }) { transfer ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.SwapHoriz,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${transfer.fromAccount} \u2192 ${transfer.toAccount}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    listOf(
                                        s.dateMedium(LocalDate.ofEpochDay(transfer.dateEpochDay)),
                                        transfer.note
                                    ).filter { it.isNotBlank() }.joinToString(" \u2022 "),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                s.money(transfer.amountMinor, symbol),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            IconButton(onClick = { deletingTransfer = transfer }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = s.tr("Delete"),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAccount) {
        AccountEditorDialog(
            account = null,
            symbol = symbol,
            onDismiss = { showAddAccount = false },
            onSave = { account ->
                viewModel.saveAccount(account) { showAddAccount = false }
            }
        )
    }

    editingAccount?.let { account ->
        AccountEditorDialog(
            account = account,
            symbol = symbol,
            onDismiss = { editingAccount = null },
            onSave = { updated ->
                viewModel.saveAccount(updated) { editingAccount = null }
            },
            onDelete = if (account.name == Account.DEFAULT_NAME || state.accounts.size <= 1) null else ({
                editingAccount = null
                deletingAccount = account
            })
        )
    }

    deletingAccount?.let { account ->
        AlertDialog(
            onDismissRequest = { deletingAccount = null },
            title = { Text(s.tr("Delete account?")) },
            text = { Text(s.tr("Only accounts without entries or transfers can be deleted.")) },
            confirmButton = {
                TextButton(onClick = {
                    val target = account
                    deletingAccount = null
                    viewModel.deleteAccount(target) { }
                }) {
                    Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingAccount = null }) { Text(s.tr("Cancel")) }
            }
        )
    }

    if (showTransfer) {
        TransferDialog(
            accounts = state.accounts.map { it.account },
            symbol = symbol,
            onDismiss = { showTransfer = false },
            onSave = { transfer ->
                // The dialog closes through onDone after the insert completes.
            },
            viewModel = viewModel,
            onDone = { showTransfer = false }
        )
    }

    deletingTransfer?.let { transfer ->
        AlertDialog(
            onDismissRequest = { deletingTransfer = null },
            title = { Text(s.tr("Delete transfer?")) },
            text = { Text(s.tr("This transfer will be permanently deleted.")) },
            confirmButton = {
                TextButton(onClick = {
                    deletingTransfer = null
                    viewModel.deleteTransfer(transfer)
                }) {
                    Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingTransfer = null }) { Text(s.tr("Cancel")) }
            }
        )
    }
}

private fun balanceText(minor: Long, symbol: String, s: com.robin.daytoday.util.AppStrings): String =
    if (minor < 0) "-${s.money(-minor, symbol)}" else s.money(minor, symbol)

private fun accountTypeEmoji(type: String): String = when (type) {
    Account.TYPE_CASH -> "\uD83D\uDCB5"
    Account.TYPE_BANK -> "\uD83C\uDFE6"
    Account.TYPE_MOBILE -> "\uD83D\uDCF1"
    Account.TYPE_CARD -> "\uD83D\uDCB3"
    else -> "\uD83D\uDC5B"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AccountEditorDialog(
    account: Account?,
    symbol: String,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
    onDelete: (() -> Unit)? = null
) {
    val s = LocalStrings.current
    var name by remember { mutableStateOf(account?.name ?: "") }
    var type by remember { mutableStateOf(account?.type ?: Account.TYPE_CASH) }
    var opening by remember {
        mutableStateOf(
            account?.let { if (it.openingBalanceMinor != 0L) Money.formatPlain(it.openingBalanceMinor) else "" } ?: ""
        )
    }
    var color by remember { mutableStateOf(account?.colorArgb ?: CategoryPalette.first()) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr(if (account == null) "New account" else "Edit account")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40); error = null },
                    label = { Text(s.tr("Account name")) },
                    singleLine = true
                )
                Text(s.tr("Account type"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Account.types.forEach { option ->
                        FilterChip(
                            selected = type == option,
                            onClick = { type = option },
                            label = { Text(s.accountType(option)) }
                        )
                    }
                }
                OutlinedTextField(
                    value = opening,
                    onValueChange = { value ->
                        val normalized = Money.toAsciiDigits(value)
                        if (normalized.isEmpty() ||
                            normalized.matches(Regex("^\\d{0,9}(\\.\\d{0,2})?$"))
                        ) {
                            opening = normalized
                        }
                    },
                    label = { Text(s.format("Opening balance (%s)", symbol)) },
                    supportingText = { Text(s.tr("Opening balance is included in the total.")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true
                )
                Text(s.tr("Color"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CategoryPalette.forEach { option ->
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color(option))
                                .then(
                                    if (option == color) Modifier.border(
                                        2.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        CircleShape
                                    ) else Modifier
                                )
                                .clickable { color = option }
                        )
                    }
                }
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
                if (name.isBlank()) {
                    error = s.tr("Account name is required")
                } else {
                    onSave(
                        Account(
                            id = account?.id ?: 0L,
                            name = name.trim(),
                            type = type,
                            openingBalanceMinor = Money.parseToMinor(opening),
                            colorArgb = color,
                            archived = account?.archived ?: false,
                            createdAt = account?.createdAt ?: System.currentTimeMillis()
                        )
                    )
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            Row {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TransferDialog(
    accounts: List<Account>,
    symbol: String,
    onDismiss: () -> Unit,
    onSave: (Transfer) -> Unit,
    viewModel: AccountsViewModel,
    onDone: () -> Unit
) {
    val s = LocalStrings.current
    var from by remember { mutableStateOf(accounts.firstOrNull()?.name ?: "") }
    var to by remember { mutableStateOf(accounts.firstOrNull { it.name != from }?.name ?: "") }
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr("Transfer money")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(s.tr("From account"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = from == acc.name,
                            onClick = { from = acc.name },
                            label = { Text(acc.name) }
                        )
                    }
                }
                Text(s.tr("To account"), style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = to == acc.name,
                            onClick = { to = acc.name },
                            label = { Text(acc.name) }
                        )
                    }
                }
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
                when {
                    from.isBlank() || to.isBlank() -> error = s.tr("Pick an account")
                    from == to -> error = s.tr("Same account selected twice")
                    minor <= 0L -> error = s.tr("Enter an amount")
                    else -> {
                        val transfer = Transfer(
                            fromAccount = from,
                            toAccount = to,
                            amountMinor = minor,
                            note = note.trim(),
                            dateEpochDay = LocalDate.now().toEpochDay()
                        )
                        viewModel.addTransfer(transfer, onDone)
                    }
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
        }
    )
}
