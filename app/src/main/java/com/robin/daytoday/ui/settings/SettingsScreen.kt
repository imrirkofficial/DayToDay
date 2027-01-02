package com.robin.daytoday.ui.settings

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Process
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.MainActivity
import com.robin.daytoday.ThemeMode
import com.robin.daytoday.data.Category
import com.robin.daytoday.util.AppLanguage
import com.robin.daytoday.util.AutoBackupManager
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.LockManager
import com.robin.daytoday.util.Money
import com.robin.daytoday.util.PinStore
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    viewModel: SettingsViewModel,
    onOpenRecurring: () -> Unit,
    onOpenTrash: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenAccounts: () -> Unit,
    onOpenGoals: () -> Unit,
    onOpenDebts: () -> Unit,
    onOpenEmi: () -> Unit
) {
    val context = LocalContext.current
    val s = LocalStrings.current
    val scope = rememberCoroutineScope()
    val categories by viewModel.categories.collectAsState()
    val symbol by viewModel.currencySymbol.collectAsState()
    val budget by viewModel.monthlyBudget.collectAsState()
    val language by viewModel.language.collectAsState()
    val trashCount by viewModel.trashCount.collectAsState()
    val exportIntent by viewModel.exportIntent.collectAsState()
    val message by viewModel.message.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val restartRequired by viewModel.restartRequired.collectAsState()
    val autoBackupEnabled by viewModel.autoBackupEnabled.collectAsState()
    val autoBackupInterval by viewModel.autoBackupIntervalHours.collectAsState()
    val biometricEnabled by viewModel.biometricEnabled.collectAsState()
    val themeMode by viewModel.themeMode.collectAsState()
    val lockTimeoutMs by viewModel.lockTimeoutMs.collectAsState()
    val smsAutoEntryEnabled by viewModel.smsAutoEntryEnabled.collectAsState()
    val backupTick by viewModel.backupTick.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }

    val smsPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.setSmsAutoEntryEnabled(true)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar(s.tr("SMS permission is required for auto entry"))
            }
        }
    }

    var showAddCategory by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var deletingCategory by remember { mutableStateOf<Category?>(null) }
    var mergingCategory by remember { mutableStateOf<Category?>(null) }
    var showBudgetDialog by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var hasPin by remember { mutableStateOf(PinStore.hasPin(context)) }
    var showPinDialog by remember { mutableStateOf(false) }
    val canBiometric = remember { PinStore.canUseBiometricHardware(context) }
    val lastAutoBackup = remember(backupTick) { AutoBackupManager.lastBackupTime(context) }
    val autoBackupCount = remember(backupTick) { AutoBackupManager.backups(context).size }

    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) viewModel.backup(context, uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.restore(context, uri)
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importCsv(context, uri)
    }

    val backupFileName = remember {
        "daytoday-backup-" + LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".zip"
    }

    LaunchedEffect(exportIntent) {
        exportIntent?.let { intent ->
            context.startActivity(intent)
            viewModel.consumeExport()
        }
    }

    LaunchedEffect(message) {
        message?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.consumeMessage()
        }
    }

    LaunchedEffect(restartRequired) {
        if (restartRequired) {
            val intent = Intent(context, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            }
            context.startActivity(intent)
            Process.killProcess(Process.myPid())
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("Settings"), fontWeight = FontWeight.SemiBold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

                SectionTitle(s.tr("Budget"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Savings, contentDescription = null)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(s.tr("Monthly budget"), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                if (budget > 0L) s.perMonth(s.money(budget, symbol))
                                else s.tr("Not set"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { showBudgetDialog = true }) {
                            Text(s.tr(if (budget > 0L) "Change" else "Set"))
                        }
                    }
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenBudgets),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.PieChart, contentDescription = null)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(s.tr("Category budgets"), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                s.tr("Set monthly limits per category"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("Category budgets")
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Currency"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Money.supportedSymbols.forEach { option ->
                        FilterChip(
                            selected = option == symbol,
                            onClick = { viewModel.setCurrency(option) },
                            label = { Text(option) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Language"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = language == AppLanguage.BENGALI,
                        onClick = {
                            if (language != AppLanguage.BENGALI) {
                                viewModel.setLanguage(AppLanguage.BENGALI)
                                (context as? Activity)?.recreate()
                            }
                        },
                        label = { Text("\u09AC\u09BE\u0982\u09B2\u09BE") }
                    )
                    FilterChip(
                        selected = language == AppLanguage.ENGLISH,
                        onClick = {
                            if (language != AppLanguage.ENGLISH) {
                                viewModel.setLanguage(AppLanguage.ENGLISH)
                                (context as? Activity)?.recreate()
                            }
                        },
                        label = { Text("English") }
                    )
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Appearance"))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark"
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { viewModel.setThemeMode(mode) },
                            label = { Text(s.tr(label)) }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Security"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column {
                        SettingRow(
                            icon = { Icon(Icons.Default.Lock, contentDescription = null) },
                            title = s.tr("App lock"),
                            subtitle = if (hasPin) {
                                s.tr("PIN protects the app when opened")
                            } else {
                                s.tr("Off")
                            },
                            actionLabel = s.tr(if (hasPin) "Change" else "Set PIN"),
                            onAction = { showPinDialog = true }
                        )
                        if (canBiometric) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 16.dp, top = 8.dp, bottom = 12.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        s.tr("Fingerprint unlock"),
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    Text(
                                        s.tr("Use fingerprint instead of typing the PIN"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Switch(
                                    checked = hasPin && biometricEnabled,
                                    enabled = hasPin,
                                    onCheckedChange = { viewModel.setBiometricEnabled(it) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 10.dp, end = 16.dp, bottom = 2.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Timer, contentDescription = null)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {
                                Text(
                                    s.tr("Lock after background"),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    s.tr("Time in background before the app locks again"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        FlowRow(
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                30_000L to "30 sec",
                                60_000L to "1 min",
                                300_000L to "5 min",
                                0L to "Immediately"
                            ).forEach { (timeout, label) ->
                                FilterChip(
                                    selected = lockTimeoutMs == timeout,
                                    onClick = { viewModel.setLockTimeoutMs(timeout) },
                                    label = { Text(s.tr(label)) }
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Accounts"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenAccounts)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.AccountBalanceWallet, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.tr("Accounts & transfers"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Balances, transfers between accounts"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("Accounts & transfers")
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Planning"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenGoals)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Flag, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.tr("Savings goals"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Track progress toward your targets"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("Savings goals")
                        )
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenDebts)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.AccountBalance, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.tr("Debts & lending"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Money you lent or borrowed"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("Debts & lending")
                        )
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenEmi)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Calculate, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.tr("EMI calculator"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Monthly installment and repayment schedule"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("EMI calculator")
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Automation"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenRecurring)
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Default.Repeat, contentDescription = null)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                s.tr("Recurring transactions"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Bills, rent, salary and subscriptions"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = s.tr("Open recurring transactions")
                        )
                    }
                }

                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Sms, contentDescription = null)
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 12.dp)
                        ) {
                            Text(
                                s.tr("SMS auto entry"),
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Text(
                                s.tr("Bank & mobile banking alerts become entries; everything stays on this phone"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = smsAutoEntryEnabled,
                            onCheckedChange = { enabled ->
                                if (!enabled) {
                                    viewModel.setSmsAutoEntryEnabled(false)
                                } else if (
                                    ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECEIVE_SMS
                                    ) == PackageManager.PERMISSION_GRANTED
                                ) {
                                    viewModel.setSmsAutoEntryEnabled(true)
                                } else {
                                    smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                                }
                            }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Data"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column {
                        SettingRow(
                            icon = { Icon(Icons.Default.UploadFile, contentDescription = null) },
                            title = s.tr("Import Day to Day Expenses CSV"),
                            subtitle = s.tr(
                                "Categories auto-created; re-importing same file is skipped"
                            ),
                            actionLabel = s.tr("Import"),
                            onAction = { importLauncher.launch(arrayOf("*/*")) }
                        )
                        SettingRow(
                            icon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                            title = s.tr("Export transactions as CSV"),
                            actionLabel = s.tr("Export"),
                            onAction = { viewModel.exportCsv(context) }
                        )
                        SettingRow(
                            icon = { Icon(Icons.Default.CloudUpload, contentDescription = null) },
                            title = s.tr("Backup database"),
                            subtitle = s.tr("Save to Drive, SD card or storage"),
                            actionLabel = s.tr("Backup"),
                            onAction = { backupLauncher.launch(backupFileName) }
                        )
                        SettingRow(
                            icon = { Icon(Icons.Default.Restore, contentDescription = null) },
                            title = s.tr("Restore from backup"),
                            subtitle = s.tr("App restarts after restoring"),
                            actionLabel = s.tr("Restore"),
                            onAction = {
                                restoreLauncher.launch(
                                    arrayOf("application/zip", "application/octet-stream")
                                )
                            }
                        )
                        SettingRow(
                            icon = { Icon(Icons.Default.DeleteSweep, contentDescription = null) },
                            title = s.tr("Recently deleted"),
                            subtitle = if (trashCount > 0) {
                                "${s.entriesCount(trashCount)} \u2022 ${s.tr("Keep entries for 7 days")}"
                            } else {
                                s.tr("Keep entries for 7 days")
                            },
                            actionLabel = if (trashCount > 0) {
                                "${s.tr("Open")} (${s.num(trashCount)})"
                            } else {
                                s.tr("Open")
                            },
                            onAction = onOpenTrash
                        )
                        SettingRow(
                            icon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            },
                            title = s.tr("Delete all transactions"),
                            titleColor = MaterialTheme.colorScheme.error,
                            actionLabel = s.tr("Delete"),
                            actionColor = MaterialTheme.colorScheme.error,
                            onAction = { showClearConfirm = true }
                        )
                    }
                }

                Spacer(Modifier.height(2.dp))
                SectionTitle(s.tr("Auto backup"))
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, top = 12.dp, bottom = 8.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Backup, contentDescription = null)
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(start = 12.dp)
                            ) {
                                Text(
                                    s.tr("Automatic backup"),
                                    style = MaterialTheme.typography.bodyLarge
                                )
                                Text(
                                    s.tr("Daily local copy, newest 7 kept"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = autoBackupEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.setAutoBackupEnabled(enabled)
                                    // Make the first copy right away when switched on.
                                    if (enabled) viewModel.autoBackupNow(context)
                                }
                            )
                        }
                        if (autoBackupEnabled) {
                            Row(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = autoBackupInterval == AutoBackupManager.INTERVAL_DAILY,
                                    onClick = {
                                        viewModel.setAutoBackupIntervalHours(
                                            AutoBackupManager.INTERVAL_DAILY
                                        )
                                    },
                                    label = { Text(s.tr("Daily")) }
                                )
                                FilterChip(
                                    selected = autoBackupInterval == AutoBackupManager.INTERVAL_WEEKLY,
                                    onClick = {
                                        viewModel.setAutoBackupIntervalHours(
                                            AutoBackupManager.INTERVAL_WEEKLY
                                        )
                                    },
                                    label = { Text(s.tr("Weekly")) }
                                )
                            }
                            Text(
                                text = if (lastAutoBackup > 0L) {
                                    s.format(
                                        "Last backup: %s",
                                        SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.US)
                                            .format(Date(lastAutoBackup))
                                    ) + " \u2022 " + s.format("%s backups kept", s.num(autoBackupCount))
                                } else {
                                    s.tr("No backups yet")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 4.dp)
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 8.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { viewModel.autoBackupNow(context) }) {
                                    Text(s.tr("Backup now"))
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        SectionTitle(s.tr("Categories"))
                    }
                    TextButton(onClick = { showAddCategory = true }) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(2.dp))
                        Text(s.tr("Add category"))
                    }
                }
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column {
                        categories.forEach { category ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingCategory = category }
                                    .padding(start = 16.dp, top = 8.dp, bottom = 8.dp, end = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(Color(category.colorArgb).copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(category.emoji, fontSize = 16.sp)
                                }
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(start = 12.dp)
                                ) {
                                    Text(
                                        text = category.name,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                    if (category.isDefault) {
                                        Text(
                                            s.tr("default"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    Icons.Default.Edit,
                                    contentDescription = s.tr("Edit"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Text(
                    "Day to Day \u2022 v2.1.0",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(80.dp))
            }

            if (busy) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }
    }

    if (showAddCategory) {
        CategoryEditorDialog(
            category = null,
            categories = categories,
            onDismiss = { showAddCategory = false },
            onSave = { name, emoji, color ->
                viewModel.addCategory(name, emoji, color)
                showAddCategory = false
            }
        )
    }

    editingCategory?.let { category ->
        CategoryEditorDialog(
            category = category,
            categories = categories,
            onDismiss = { editingCategory = null },
            onSave = { name, emoji, color ->
                viewModel.updateCategory(
                    category.copy(name = name, emoji = emoji, colorArgb = color)
                )
                editingCategory = null
            },
            onDelete = if (category.isDefault) null else ({
                editingCategory = null
                deletingCategory = category
            }),
            onMerge = if (category.isDefault) null else ({
                editingCategory = null
                mergingCategory = category
            })
        )
    }

    deletingCategory?.let { category ->
        val target = categories.firstOrNull {
            it.id != category.id && it.name.equals("Other", ignoreCase = true)
        } ?: categories.firstOrNull { it.id != category.id }
        AlertDialog(
            onDismissRequest = { deletingCategory = null },
            title = { Text(s.deleteCategoryQuestion(category.name)) },
            text = {
                Text(target?.let { s.deleteCategoryWarning(category.name, it.name) } ?: "")
            },
            confirmButton = {
                TextButton(onClick = {
                    deletingCategory = null
                    viewModel.deleteCategory(category)
                }) {
                    Text(s.tr("Delete"), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingCategory = null }) { Text(s.tr("Cancel")) }
            }
        )
    }

    mergingCategory?.let { source ->
        MergeCategoryDialog(
            source = source,
            categories = categories,
            onDismiss = { mergingCategory = null },
            onConfirm = { target ->
                mergingCategory = null
                viewModel.mergeCategory(source, target)
            }
        )
    }

    if (showBudgetDialog) {
        var value by remember {
            mutableStateOf(if (budget > 0L) Money.formatPlain(budget) else "")
        }
        AlertDialog(
            onDismissRequest = { showBudgetDialog = false },
            title = { Text(s.tr("Monthly budget")) },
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
                        s.tr("Leave empty to remove the budget."),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setBudget(Money.parseToMinor(value))
                    showBudgetDialog = false
                }) { Text(s.tr("Save")) }
            },
            dismissButton = {
                TextButton(onClick = { showBudgetDialog = false }) { Text(s.tr("Cancel")) }
            }
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(s.tr("Delete all transactions?")) },
            text = {
                Text(
                    s.tr("Every expense and income entry will move to Trash. Categories stay.")
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.clearAllData()
                    showClearConfirm = false
                }) { Text(s.tr("Delete all"), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(s.tr("Cancel")) }
            }
        )
    }

    if (showPinDialog) {
        PinSettingsDialog(
            hasPin = hasPin,
            onDismiss = { showPinDialog = false },
            onSave = { current, newPin ->
                when {
                    hasPin && !PinStore.verify(context, current) -> s.tr("Wrong current PIN")
                    else -> {
                        val wasSet = hasPin
                        PinStore.setPin(context, newPin)
                        hasPin = true
                        showPinDialog = false
                        scope.launch {
                            snackbarHostState.showSnackbar(
                                s.tr(if (wasSet) "PIN changed" else "App lock enabled")
                            )
                        }
                        null
                    }
                }
            },
            onRemove = { current ->
                if (!PinStore.verify(context, current)) {
                    s.tr("Wrong current PIN")
                } else {
                    PinStore.clear(context)
                    LockManager.unlock()
                    hasPin = false
                    showPinDialog = false
                    scope.launch {
                        snackbarHostState.showSnackbar(s.tr("App lock removed"))
                    }
                    null
                }
            }
        )
    }
}

@Composable
private fun PinSettingsDialog(
    hasPin: Boolean,
    onDismiss: () -> Unit,
    onSave: (currentPin: String, newPin: String) -> String?,
    onRemove: (currentPin: String) -> String?
) {
    val s = LocalStrings.current
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun digits(value: String): String =
        Money.toAsciiDigits(value).filter { it.isDigit() }.take(PinStore.MAX_PIN)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(s.tr(if (hasPin) "Change PIN" else "Set PIN")) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (hasPin) {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = digits(it); error = null },
                        label = { Text(s.tr("Current PIN")) },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = digits(it); error = null },
                    label = { Text(s.tr("New PIN (4-6 digits)")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                OutlinedTextField(
                    value = confirm,
                    onValueChange = { confirm = digits(it); error = null },
                    label = { Text(s.tr("Confirm new PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true
                )
                Text(
                    s.tr("A new PIN is required when the app is opened again."),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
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
                error = when {
                    hasPin && current.isBlank() -> s.tr("Enter current PIN")
                    !PinStore.isValidPin(newPin) -> s.tr("PIN must be 4 to 6 digits")
                    newPin != confirm -> s.tr("PINs do not match")
                    else -> onSave(current, newPin)
                }
            }) { Text(s.tr("Save")) }
        },
        dismissButton = {
            Row {
                if (hasPin) {
                    TextButton(onClick = {
                        error = if (current.isBlank()) {
                            s.tr("Enter current PIN")
                        } else {
                            onRemove(current)
                        }
                    }) {
                        Text(s.tr("Remove lock"), color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) { Text(s.tr("Cancel")) }
            }
        }
    )
}

@Composable
private fun SettingRow(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String? = null,
    titleColor: Color = MaterialTheme.colorScheme.onSurface,
    actionLabel: String,
    actionColor: Color = MaterialTheme.colorScheme.primary,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, top = 14.dp, bottom = 14.dp, end = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        icon()
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(start = 12.dp)
        ) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = titleColor)
            subtitle?.let {
                Text(
                    it,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        TextButton(onClick = onAction) {
            Text(actionLabel, color = actionColor)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 6.dp)
    )
}
