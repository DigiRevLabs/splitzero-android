package com.digirevlabs.splitzero

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SplitZeroViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = SplitZeroRepository(application)
    private val _groups = MutableStateFlow(repo.loadGroups())
    val groups: StateFlow<List<ExpenseGroup>> = _groups.asStateFlow()

    private fun updateAndPersist(next: List<ExpenseGroup>) {
        _groups.value = next
        repo.saveGroups(next)
    }

    fun createGroup(name: String, currencySymbol: String, memberNames: List<String>) {
        val cleanMembers = memberNames
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .map { Member(name = it) }
        if (name.isBlank() || cleanMembers.size < 2) return

        val group = ExpenseGroup(
            name = name.trim(),
            currencySymbol = currencySymbol.ifBlank { "$" },
            members = cleanMembers
        )
        updateAndPersist(listOf(group) + _groups.value)
    }

    fun seedDemoTrip() {
        val demo = SplitZeroRepository.sampleTripGroup()
        updateAndPersist(listOf(demo) + _groups.value)
    }

    fun deleteGroup(groupId: String) {
        updateAndPersist(_groups.value.filterNot { it.id == groupId })
    }

    fun addExpense(
        groupId: String,
        title: String,
        amountCents: Long,
        paidByMemberId: String,
        participantIds: List<String>,
        splitMode: SplitMode,
        sharesByMember: Map<String, Int>,
        exactCentsByMember: Map<String, Long>,
        category: ExpenseCategory
    ) {
        if (title.isBlank() || amountCents <= 0L || participantIds.isEmpty()) return
        val expense = Expense(
            title = title.trim(),
            amountCents = amountCents,
            paidByMemberId = paidByMemberId,
            splitMode = splitMode,
            participantIds = participantIds,
            sharesByMember = sharesByMember,
            exactCentsByMember = exactCentsByMember,
            category = category
        )
        val updated = _groups.value.map { g ->
            if (g.id == groupId) g.copy(expenses = listOf(expense) + g.expenses) else g
        }
        updateAndPersist(updated)
    }

    fun deleteExpense(groupId: String, expenseId: String) {
        val updated = _groups.value.map { g ->
            if (g.id == groupId) g.copy(expenses = g.expenses.filterNot { it.id == expenseId }) else g
        }
        updateAndPersist(updated)
    }

    fun markTransferSettled(groupId: String, transfer: SettlementTransfer) {
        val settlement = Expense(
            title = "${transfer.from.name} paid ${transfer.to.name}",
            amountCents = transfer.amountCents,
            paidByMemberId = transfer.from.id,
            splitMode = SplitMode.EQUAL,
            participantIds = listOf(transfer.to.id),
            category = ExpenseCategory.SETTLEMENT
        )
        val updated = _groups.value.map { g ->
            if (g.id == groupId) g.copy(expenses = listOf(settlement) + g.expenses) else g
        }
        updateAndPersist(updated)
    }
}
