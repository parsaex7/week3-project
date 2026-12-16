package com.mse.expensesplit.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.mse.expensesplit.data.Expense
import com.mse.expensesplit.data.GroupStore
import com.mse.expensesplit.data.Member
import com.mse.expensesplit.ui.components.NumberInput
import com.mse.expensesplit.ui.components.PrimaryButton
import com.mse.expensesplit.ui.components.SecondaryButton
import com.mse.expensesplit.ui.components.SelectInput
import com.mse.expensesplit.ui.components.TextInput
import com.mse.expensesplit.ui.theme.Dimens
import com.mse.expensesplit.ui.theme.ExpenseSplitTheme

/**
 * Expense entry for one group. Members are added here (the design has no
 * separate member screen), a payer is chosen independently of the split, the
 * draft is validated on submit, and one [Expense] is written to [GroupStore].
 * The receipt screen then reads that expense back through the store.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseScreen(
    groupId: String,
    onBack: () -> Unit
) {
    val group = GroupStore.groupById(groupId)

    if (group == null) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Add expense") },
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

    AddExpenseForm(
        groupName = group.name,
        members = group.members,
        onAddMember = { name -> GroupStore.addMember(groupId, name) },
        onSave = { title, amount, payerId, participantIds ->
            GroupStore.addExpense(
                groupId = groupId,
                expense = Expense(
                    title = title,
                    amount = amount,
                    paidById = payerId,
                    participantIds = participantIds
                )
            )
            onBack()
        },
        onBack = onBack
    )
}

/**
 * The form itself, without the store. [onAddMember] returns the new member so
 * the caller can select it as a participant; it returns null for a blank or
 * duplicate name. [onSave] is only called with a validated draft.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddExpenseForm(
    groupName: String,
    members: List<Member>,
    onAddMember: (String) -> Member?,
    onSave: (title: String, amount: Long, payerId: String, participantIds: List<String>) -> Unit,
    onBack: () -> Unit
) {
    var title by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var payerId by rememberSaveable { mutableStateOf<String?>(null) }
    var selectedIds by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var memberName by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var memberError by rememberSaveable { mutableStateOf(false) }

    val amountValue = amount.toLongOrNull() ?: 0L
    val titleInvalid = title.isBlank()
    val amountInvalid = amountValue <= 0L
    val payerInvalid = payerId == null || members.none { it.id == payerId }
    val participantsInvalid = selectedIds.isEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add expense") },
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
                    text = "Save expense",
                    onClick = {
                        showErrors = true
                        if (!titleInvalid && !amountInvalid && !payerInvalid && !participantsInvalid) {
                            onSave(
                                title.trim(),
                                amountValue,
                                payerId!!,
                                members.filter { it.id in selectedIds }.map { it.id }
                            )
                        }
                    },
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
            Text(groupName, style = MaterialTheme.typography.titleMedium)

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                TextInput(
                    label = "Expense title",
                    value = title,
                    onValueChange = { title = it }
                )
                if (showErrors && titleInvalid) {
                    FieldError("Enter an expense title.")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                NumberInput(
                    label = "Amount (tomans)",
                    value = amount,
                    onValueChange = { amount = it }
                )
                if (showErrors && amountInvalid) {
                    FieldError("Enter a whole amount greater than zero.")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                SelectInput(
                    label = "Payer",
                    options = members.map { it.name },
                    selectedOption = members.firstOrNull { it.id == payerId }?.name,
                    onOptionSelected = { name ->
                        payerId = members.firstOrNull { it.name == name }?.id
                    }
                )
                if (showErrors && payerInvalid) {
                    FieldError("Select who paid.")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                Text("Split among", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Split equally among selected members.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                members.forEach { member ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Dimens.ButtonHeight),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = member.id in selectedIds,
                            onCheckedChange = { checked ->
                                selectedIds = if (checked) {
                                    selectedIds + member.id
                                } else {
                                    selectedIds - member.id
                                }
                            }
                        )
                        Text(
                            text = member.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.padding(start = Dimens.spacingSm)
                        )
                    }
                }
                if (showErrors && participantsInvalid) {
                    FieldError("Select at least one participant.")
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(Dimens.spacingXs)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(Dimens.spacingSm),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextInput(
                        label = "Member name",
                        value = memberName,
                        onValueChange = {
                            memberName = it
                            memberError = false
                        },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "Add member",
                        onClick = {
                            val name = memberName.trim()
                            val duplicate = members.any { it.name.equals(name, ignoreCase = true) }
                            val added = if (name.isEmpty() || duplicate) null else onAddMember(name)
                            if (added == null) {
                                memberError = true
                            } else {
                                selectedIds = selectedIds + added.id
                                memberName = ""
                                memberError = false
                            }
                        }
                    )
                }
                if (memberError) {
                    FieldError("Enter a name to add a member.")
                }
            }
        }
    }
}

@Composable
private fun BackButton(onBack: () -> Unit) {
    IconButton(onClick = onBack) {
        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
    }
}

@Composable
private fun FieldError(message: String) {
    Text(
        text = message,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(start = Dimens.spacingMd)
    )
}

@Preview(name = "Add expense form", showBackground = true)
@Composable
private fun AddExpenseFormPreview() {
    ExpenseSplitTheme {
        AddExpenseForm(
            groupName = "Northern trip",
            members = listOf(
                Member(id = "1", name = "Sara"),
                Member(id = "2", name = "Ali"),
                Member(id = "3", name = "Nima")
            ),
            onAddMember = { Member(name = it) },
            onSave = { _, _, _, _ -> },
            onBack = {}
        )
    }
}
