package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.Group
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.data.SettlementCalculator
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme
import java.util.Locale

/**
 * One open group, shown as a receipt: total spent, the recorded expenses, and
 * the payments that settle every balance. Opened by tapping a group row.
 *
 * Split math is never done here. Balances and payments come from
 * [SettlementCalculator]; this file only formats amounts and maps member ids
 * back to names.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GroupScreen(
    groupId: String,
    onBack: () -> Unit = {},
    onAddExpense: () -> Unit = {}
) {
    val group = GroupStore.groupById(groupId)

    if (group == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Receipt") },
                    navigationIcon = { BackButton(onBack) }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Group not found", style = MaterialTheme.typography.bodyLarge)
            }
        }
        return
    }

    ReceiptContent(
        group = group,
        onBack = onBack,
        onAddExpense = onAddExpense
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptContent(
    group: Group,
    onBack: () -> Unit,
    onAddExpense: () -> Unit
) {
    val nameById = group.members.associate { it.id to it.name }
    val transfers = SettlementCalculator.calculateTransfers(group.members, group.expenses)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Receipt") },
                navigationIcon = { BackButton(onBack) }
            )
        },
        bottomBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(Dimens.ScreenPadding)
            ) {
                PrimaryButton(
                    text = "Add expense",
                    onClick = onAddExpense,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = Dimens.ScreenPadding)
                .padding(top = Dimens.spacingSm, bottom = Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd)
        ) {
            SummaryCard(group)

            if (group.expenses.isEmpty()) {
                Text(
                    "No expenses yet.",
                    style = MaterialTheme.typography.bodyLarge
                )
                Text(
                    "Add one to see who pays whom.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Text("Expenses", style = MaterialTheme.typography.titleMedium)
                group.expenses.forEach { expense ->
                    ExpenseRow(
                        expense = expense,
                        payerName = nameById[expense.paidById] ?: "Unknown"
                    )
                }

                Text("Who pays whom", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Payments that settle all balances.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (transfers.isEmpty()) {
                    Text("Everything is settled.", style = MaterialTheme.typography.bodyLarge)
                } else {
                    transfers.forEach { transfer ->
                        TransferRow(
                            text = "${nameById[transfer.fromId] ?: "Unknown"} pays " +
                                (nameById[transfer.toId] ?: "Unknown"),
                            amount = transfer.amount
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryCard(group: Group) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(Dimens.spacingMd),
            verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)
        ) {
            Text(group.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "Total spent",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                formatTomans(group.expenses.sumOf { it.amount }),
                style = MaterialTheme.typography.titleLarge
            )
        }
    }
}

@Composable
private fun ExpenseRow(expense: Expense, payerName: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.spacedBy(Dimens.spacingMd),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.title, style = MaterialTheme.typography.titleMedium)
                Text(
                    "Paid by $payerName · ${expense.participantIds.size} participants",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                formatTomans(expense.amount),
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

@Composable
private fun TransferRow(text: String, amount: Long) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(Dimens.spacingMd),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            Text(
                formatTomans(amount),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

private fun formatTomans(amount: Long): String = "%,d tomans".format(Locale.US, amount)

@Preview(name = "Receipt with expenses", showBackground = true)
@Composable
private fun ReceiptPreview() {
    val sara = Member(id = "sara", name = "Sara")
    val ali = Member(id = "ali", name = "Ali")
    val nima = Member(id = "nima", name = "Nima")
    val members = listOf(sara, ali, nima)
    ExpenseSplitTheme {
        ReceiptContent(
            group = Group(
                id = "preview",
                name = "Northern trip",
                members = members,
                expenses = listOf(
                    Expense(
                        id = "taxi",
                        title = "Taxi fare",
                        amount = 90_000L,
                        paidById = sara.id,
                        participantIds = members.map { it.id }
                    ),
                    Expense(
                        id = "lunch",
                        title = "Lunch",
                        amount = 60_000L,
                        paidById = ali.id,
                        participantIds = members.map { it.id }
                    )
                )
            ),
            onBack = {},
            onAddExpense = {}
        )
    }
}

@Preview(name = "Receipt empty", showBackground = true)
@Composable
private fun ReceiptEmptyPreview() {
    ExpenseSplitTheme {
        ReceiptContent(
            group = Group(
                id = "preview-empty",
                name = "Northern trip",
                members = emptyList(),
                expenses = emptyList()
            ),
            onBack = {},
            onAddExpense = {}
        )
    }
}
