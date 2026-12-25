package com.digirevlabs.splitzero

import java.util.Locale
import java.util.UUID
import kotlin.math.abs
import kotlin.math.min

enum class ExpenseCategory(val label: String) {
    FOOD("Food & Drinks"),
    STAY("Stay & Hotel"),
    TRAVEL("Travel & Gas"),
    GROCERIES("Groceries"),
    ACTIVITIES("Activities"),
    SETTLEMENT("Settlement"),
    OTHER("Other")
}

enum class SplitMode(val label: String) {
    EQUAL("Equal"),
    SHARES("Shares"),
    EXACT("Exact")
}

data class Member(
    val id: String = UUID.randomUUID().toString(),
    val name: String
)

data class Expense(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val amountCents: Long,
    val paidByMemberId: String,
    val splitMode: SplitMode = SplitMode.EQUAL,
    val participantIds: List<String>,
    val sharesByMember: Map<String, Int> = emptyMap(),
    val exactCentsByMember: Map<String, Long> = emptyMap(),
    val category: ExpenseCategory = ExpenseCategory.OTHER,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class ExpenseGroup(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val currencySymbol: String = "$",
    val members: List<Member>,
    val expenses: List<Expense> = emptyList(),
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class MemberBalance(
    val member: Member,
    val paidCents: Long,
    val owedCents: Long
) {
    val netCents: Long get() = paidCents - owedCents
}

data class SettlementTransfer(
    val from: Member,
    val to: Member,
    val amountCents: Long
)

object SettlementEngine {

    /**
     * Computes exact integer-cent obligations for each participant in an expense.
     * Guarantees sum(allocations) == expense.amountCents with zero floating-point drift.
     */
    fun allocateExpense(expense: Expense): Map<String, Long> {
        if (expense.amountCents <= 0L || expense.participantIds.isEmpty()) {
            return emptyMap()
        }

        return when (expense.splitMode) {
            SplitMode.EQUAL -> {
                val n = expense.participantIds.size
                val base = expense.amountCents / n
                val remainder = (expense.amountCents % n).toInt()
                val result = LinkedHashMap<String, Long>(n)
                expense.participantIds.forEachIndexed { idx, memberId ->
                    result[memberId] = base + if (idx < remainder) 1L else 0L
                }
                result
            }

            SplitMode.SHARES -> {
                val weights = expense.participantIds.map { id ->
                    id to (expense.sharesByMember[id]?.coerceAtLeast(1) ?: 1)
                }
                val totalShares = weights.sumOf { it.second }.toLong().coerceAtLeast(1L)
                val result = LinkedHashMap<String, Long>(weights.size)
                var assigned = 0L
                weights.forEach { (id, weight) ->
                    val shareCents = (expense.amountCents * weight) / totalShares
                    result[id] = shareCents
                    assigned += shareCents
                }
                var leftover = expense.amountCents - assigned
                var idx = 0
                while (leftover > 0L && weights.isNotEmpty()) {
                    val id = weights[idx % weights.size].first
                    result[id] = (result[id] ?: 0L) + 1L
                    leftover -= 1L
                    idx += 1
                }
                result
            }

            SplitMode.EXACT -> {
                val result = LinkedHashMap<String, Long>(expense.participantIds.size)
                var sum = 0L
                for (id in expense.participantIds) {
                    val cents = (expense.exactCentsByMember[id] ?: 0L).coerceAtLeast(0L)
                    result[id] = cents
                    sum += cents
                }
                // Fallback safely to equal split if user left exact inputs empty/mismatched
                if (sum != expense.amountCents) {
                    return allocateExpense(expense.copy(splitMode = SplitMode.EQUAL))
                }
                result
            }
        }
    }

    fun calculateBalances(group: ExpenseGroup): List<MemberBalance> {
        val paidMap = HashMap<String, Long>()
        val owedMap = HashMap<String, Long>()

        for (member in group.members) {
            paidMap[member.id] = 0L
            owedMap[member.id] = 0L
        }

        for (expense in group.expenses) {
            if (paidMap.containsKey(expense.paidByMemberId)) {
                paidMap[expense.paidByMemberId] = (paidMap[expense.paidByMemberId] ?: 0L) + expense.amountCents
            }
            val validParticipants = expense.participantIds.filter { owedMap.containsKey(it) }
            if (validParticipants.isEmpty()) continue
            val allocated = allocateExpense(expense.copy(participantIds = validParticipants))
            for ((memberId, cents) in allocated) {
                owedMap[memberId] = (owedMap[memberId] ?: 0L) + cents
            }
        }

        return group.members.map { member ->
            MemberBalance(
                member = member,
                paidCents = paidMap[member.id] ?: 0L,
                owedCents = owedMap[member.id] ?: 0L
            )
        }
    }

    /**
     * Simplifies group balances into the minimal set of transfers required to settle all debts.
     */
    fun simplifyDebts(group: ExpenseGroup): List<SettlementTransfer> {
        val balances = calculateBalances(group)
        val debtors = balances
            .filter { it.netCents < 0L }
            .map { it.member to abs(it.netCents) }
            .sortedByDescending { it.second }
            .toMutableList()
        val creditors = balances
            .filter { it.netCents > 0L }
            .map { it.member to it.netCents }
            .sortedByDescending { it.second }
            .toMutableList()

        val transfers = mutableListOf<SettlementTransfer>()
        var dIdx = 0
        var cIdx = 0

        while (dIdx < debtors.size && cIdx < creditors.size) {
            val (debtor, owes) = debtors[dIdx]
            val (creditor, gets) = creditors[cIdx]
            val amount = min(owes, gets)

            if (amount > 0L) {
                transfers.add(SettlementTransfer(from = debtor, to = creditor, amountCents = amount))
            }

            val remOwes = owes - amount
            val remGets = gets - amount
            if (remOwes == 0L) dIdx++ else debtors[dIdx] = debtor to remOwes
            if (remGets == 0L) cIdx++ else creditors[cIdx] = creditor to remGets
        }

        return transfers
    }

    fun totalSpendCents(group: ExpenseGroup): Long {
        return group.expenses
            .filter { it.category != ExpenseCategory.SETTLEMENT }
            .sumOf { it.amountCents }
    }

    fun formatMoney(cents: Long, symbol: String = "$"): String {
        val sign = if (cents < 0) "-" else ""
        val absCents = abs(cents)
        val whole = absCents / 100
        val frac = absCents % 100
        return String.format(Locale.US, "%s%s%d.%02d", sign, symbol, whole, frac)
    }

    fun parseCurrencyToCents(input: String): Long? {
        val cleaned = input.trim().replace(",", ".").replace(Regex("[^0-9.]"), "")
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        if (value <= 0.0) return null
        return Math.round(value * 100.0)
    }

    /**
     * Generates a crisp WhatsApp / SMS / Email-ready settlement summary.
     */
    fun buildShareSummary(group: ExpenseGroup): String {
        val sym = group.currencySymbol
        val total = totalSpendCents(group)
        val balances = calculateBalances(group)
        val transfers = simplifyDebts(group)
        val memberById = group.members.associateBy { it.id }

        return buildString {
            appendLine("*${group.name} — SplitZero Summary*")
            appendLine("Total Group Spend: ${formatMoney(total, sym)} (${group.members.size} people)")
            appendLine()

            appendLine("*Settle Up:*")
            if (transfers.isEmpty()) {
                appendLine("Everyone is all settled up!")
            } else {
                for (t in transfers) {
                    appendLine("• ${t.from.name} → ${t.to.name}: *${formatMoney(t.amountCents, sym)}*")
                }
            }

            appendLine()
            appendLine("*Net Balances:*")
            for (b in balances) {
                val status = when {
                    b.netCents > 0L -> "+${formatMoney(b.netCents, sym)} (gets back)"
                    b.netCents < 0L -> "${formatMoney(b.netCents, sym)} (owes)"
                    else -> "${formatMoney(0L, sym)} (settled)"
                }
                appendLine("• ${b.member.name}: $status")
            }

            val realExpenses = group.expenses.filter { it.category != ExpenseCategory.SETTLEMENT }
            if (realExpenses.isNotEmpty()) {
                appendLine()
                appendLine("*Expenses (${realExpenses.size}):*")
                for (e in realExpenses.take(25)) {
                    val payer = memberById[e.paidByMemberId]?.name ?: "Someone"
                    appendLine("• ${e.title}: ${formatMoney(e.amountCents, sym)} (paid by $payer)")
                }
            }

            appendLine()
            append("Split offline with SplitZero by DigiRevLabs (digirevlabs.com)")
        }
    }
}
