package com.digirevlabs.splitzero

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettlementEngineTest {

    @Test
    fun equalSplitDistributesRemainderCentsWithoutDrift() {
        val expense = Expense(
            title = "Coffee",
            amountCents = 1000L, // $10.00 / 3
            paidByMemberId = "a",
            splitMode = SplitMode.EQUAL,
            participantIds = listOf("a", "b", "c")
        )
        val alloc = SettlementEngine.allocateExpense(expense)
        assertEquals(334L, alloc["a"])
        assertEquals(333L, alloc["b"])
        assertEquals(333L, alloc["c"])
        assertEquals(1000L, alloc.values.sum())
    }

    @Test
    fun sharesSplitAllocatesProportionallyAndExactTotal() {
        val expense = Expense(
            title = "Cabin",
            amountCents = 10000L,
            paidByMemberId = "a",
            splitMode = SplitMode.SHARES,
            participantIds = listOf("a", "b"),
            sharesByMember = mapOf("a" to 3, "b" to 1)
        )
        val alloc = SettlementEngine.allocateExpense(expense)
        assertEquals(7500L, alloc["a"])
        assertEquals(2500L, alloc["b"])
    }

    @Test
    fun simplifiesMultiPersonDebtsToMinimumTransfers() {
        val a = Member(id = "a", name = "Alice")
        val b = Member(id = "b", name = "Bob")
        val c = Member(id = "c", name = "Cara")

        val group = ExpenseGroup(
            name = "Dinner",
            currencySymbol = "$",
            members = listOf(a, b, c),
            expenses = listOf(
                Expense(
                    title = "Main Course",
                    amountCents = 9000L, // $30 each, Alice paid $90 -> Alice +60, Bob -30, Cara -30
                    paidByMemberId = a.id,
                    participantIds = listOf(a.id, b.id, c.id)
                ),
                Expense(
                    title = "Dessert",
                    amountCents = 3000L, // $10 each, Bob paid $30 -> Alice +50, Bob -10, Cara -40
                    paidByMemberId = b.id,
                    participantIds = listOf(a.id, b.id, c.id)
                )
            )
        )

        val transfers = SettlementEngine.simplifyDebts(group)
        assertEquals(2, transfers.size)
        assertEquals("Cara", transfers[0].from.name)
        assertEquals("Alice", transfers[0].to.name)
        assertEquals(4000L, transfers[0].amountCents)
        assertEquals("Bob", transfers[1].from.name)
        assertEquals("Alice", transfers[1].to.name)
        assertEquals(1000L, transfers[1].amountCents)

        val summary = SettlementEngine.buildShareSummary(group)
        assertTrue(summary.contains("Cara → Alice: *$40.00*"))
        assertTrue(summary.contains("Bob → Alice: *$10.00*"))
        assertTrue(summary.contains("Total Group Spend: $120.00"))
    }
}
