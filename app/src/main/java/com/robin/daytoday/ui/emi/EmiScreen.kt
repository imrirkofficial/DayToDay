package com.robin.daytoday.ui.emi

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.robin.daytoday.util.EmiCalculator
import com.robin.daytoday.util.EmiInstallment
import com.robin.daytoday.util.LocalStrings
import com.robin.daytoday.util.Money

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EmiScreen(
    symbol: String,
    onBack: () -> Unit
) {
    val s = LocalStrings.current
    var principalText by rememberSaveable { mutableStateOf("") }
    var rateText by rememberSaveable { mutableStateOf("") }
    var monthsText by rememberSaveable { mutableStateOf("12") }

    val principalMinor = Money.parseToMinor(principalText)
    val ratePercent = rateText.toDoubleOrNull() ?: 0.0
    val months = monthsText.toIntOrNull() ?: 0
    val result = remember(principalMinor, ratePercent, months) {
        EmiCalculator.calculate(principalMinor, ratePercent, months)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.tr("EMI calculator"), fontWeight = FontWeight.SemiBold) },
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
        containerColor = MaterialTheme.colorScheme.background
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 48.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ),
                    shape = MaterialTheme.shapes.extraLarge
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text(
                            s.tr("Monthly EMI"),
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                            style = MaterialTheme.typography.labelMedium
                        )
                        Text(
                            result?.let { s.money(it.monthlyEmiMinor, symbol) } ?: "\u2014",
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.displaySmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (result != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                                EmiStat(
                                    label = s.tr("Total interest"),
                                    value = s.money(result.totalInterestMinor, symbol)
                                )
                                EmiStat(
                                    label = s.tr("Total payable"),
                                    value = s.money(result.totalPayableMinor, symbol)
                                )
                            }
                        } else {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                if (principalText.isBlank() || monthsText.isBlank()) {
                                    s.tr("Enter loan amount and tenure")
                                } else {
                                    s.tr("Enter a valid loan amount, rate and tenure")
                                },
                                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = principalText,
                            onValueChange = { text ->
                                val normalized = Money.toAsciiDigits(text)
                                if (normalized.isEmpty() ||
                                    normalized.matches(Regex("^\\d{0,10}(\\.\\d{0,2})?$"))
                                ) {
                                    principalText = normalized
                                }
                            },
                            label = { Text(s.format("Loan amount (%s)", symbol)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = rateText,
                            onValueChange = { text ->
                                val normalized = Money.toAsciiDigits(text)
                                if (normalized.isEmpty() ||
                                    normalized.matches(Regex("^\\d{0,3}(\\.\\d{0,2})?$"))
                                ) {
                                    rateText = normalized
                                }
                            },
                            label = { Text(s.tr("Annual interest rate (%)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = monthsText,
                            onValueChange = { text ->
                                val normalized = Money.toAsciiDigits(text).filter { it.isDigit() }
                                monthsText = normalized.take(3)
                            },
                            label = { Text(s.tr("Tenure (months)")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            s.tr("Use 0% or leave empty for an interest-free loan."),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (result != null) {
                item {
                    Text(
                        s.tr("Amortization schedule"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(result.installments, key = { it.number }) { installment ->
                    InstallmentRow(installment, symbol)
                }
            }
        }
    }
}

@Composable
private fun EmiStat(label: String, value: String) {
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
private fun InstallmentRow(installment: EmiInstallment, symbol: String) {
    val s = LocalStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    s.format("Installment %s", s.num(installment.number)),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${s.tr("Principal")} ${s.money(installment.principalMinor, symbol)} \u2022 " +
                        "${s.tr("Interest")} ${s.money(installment.interestMinor, symbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${s.tr("Remaining")} ${s.money(installment.remainingMinor, symbol)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                s.money(installment.paymentMinor, symbol),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
