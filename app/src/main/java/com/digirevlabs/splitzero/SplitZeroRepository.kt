package com.digirevlabs.splitzero

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class SplitZeroRepository(private val context: Context) {
    private val storageFile: File
        get() = File(context.filesDir, "splitzero_groups.json")

    fun loadGroups(): List<ExpenseGroup> {
        val file = storageFile
        if (!file.exists()) return emptyList()
        return try {
            val root = JSONArray(file.readText())
            List(root.length()) { idx -> decodeGroup(root.getJSONObject(idx)) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveGroups(groups: List<ExpenseGroup>) {
        val arr = JSONArray()
        groups.forEach { arr.put(encodeGroup(it)) }
        val tmp = File(context.filesDir, "splitzero_groups.tmp")
        tmp.writeText(arr.toString())
        if (!tmp.renameTo(storageFile)) {
            storageFile.writeText(arr.toString())
            tmp.delete()
        }
    }

    private fun encodeGroup(group: ExpenseGroup): JSONObject {
        val obj = JSONObject()
        obj.put("id", group.id)
        obj.put("name", group.name)
        obj.put("currencySymbol", group.currencySymbol)
        obj.put("createdAtMillis", group.createdAtMillis)

        val membersArr = JSONArray()
        group.members.forEach { m ->
            membersArr.put(JSONObject().put("id", m.id).put("name", m.name))
        }
        obj.put("members", membersArr)

        val expArr = JSONArray()
        group.expenses.forEach { e ->
            val eo = JSONObject()
            eo.put("id", e.id)
            eo.put("title", e.title)
            eo.put("amountCents", e.amountCents)
            eo.put("paidByMemberId", e.paidByMemberId)
            eo.put("splitMode", e.splitMode.name)
            eo.put("category", e.category.name)
            eo.put("createdAtMillis", e.createdAtMillis)

            val pArr = JSONArray()
            e.participantIds.forEach { pArr.put(it) }
            eo.put("participantIds", pArr)

            val sharesObj = JSONObject()
            e.sharesByMember.forEach { (k, v) -> sharesObj.put(k, v) }
            eo.put("sharesByMember", sharesObj)

            val exactObj = JSONObject()
            e.exactCentsByMember.forEach { (k, v) -> exactObj.put(k, v) }
            eo.put("exactCentsByMember", exactObj)

            expArr.put(eo)
        }
        obj.put("expenses", expArr)
        return obj
    }

    private fun decodeGroup(obj: JSONObject): ExpenseGroup {
        val mArr = obj.optJSONArray("members") ?: JSONArray()
        val members = List(mArr.length()) { i ->
            val mo = mArr.getJSONObject(i)
            Member(id = mo.getString("id"), name = mo.getString("name"))
        }

        val eArr = obj.optJSONArray("expenses") ?: JSONArray()
        val expenses = List(eArr.length()) { i ->
            val eo = eArr.getJSONObject(i)
            val pArr = eo.optJSONArray("participantIds") ?: JSONArray()
            val participants = List(pArr.length()) { pIdx -> pArr.getString(pIdx) }

            val sharesMap = HashMap<String, Int>()
            val sharesObj = eo.optJSONObject("sharesByMember")
            sharesObj?.keys()?.forEach { k -> sharesMap[k] = sharesObj.optInt(k, 1) }

            val exactMap = HashMap<String, Long>()
            val exactObj = eo.optJSONObject("exactCentsByMember")
            exactObj?.keys()?.forEach { k -> exactMap[k] = exactObj.optLong(k, 0L) }

            Expense(
                id = eo.getString("id"),
                title = eo.getString("title"),
                amountCents = eo.getLong("amountCents"),
                paidByMemberId = eo.getString("paidByMemberId"),
                splitMode = runCatching { SplitMode.valueOf(eo.optString("splitMode", "EQUAL")) }.getOrDefault(SplitMode.EQUAL),
                participantIds = participants,
                sharesByMember = sharesMap,
                exactCentsByMember = exactMap,
                category = runCatching { ExpenseCategory.valueOf(eo.optString("category", "OTHER")) }.getOrDefault(ExpenseCategory.OTHER),
                createdAtMillis = eo.optLong("createdAtMillis", System.currentTimeMillis())
            )
        }

        return ExpenseGroup(
            id = obj.getString("id"),
            name = obj.getString("name"),
            currencySymbol = obj.optString("currencySymbol", "$"),
            members = members,
            expenses = expenses,
            createdAtMillis = obj.optLong("createdAtMillis", System.currentTimeMillis())
        )
    }

    companion object {
        fun sampleTripGroup(): ExpenseGroup {
            val alex = Member(name = "Alex")
            val sam = Member(name = "Sam")
            val priya = Member(name = "Priya")
            val jordan = Member(name = "Jordan")
            val all = listOf(alex.id, sam.id, priya.id, jordan.id)
            return ExpenseGroup(
                name = "Banff Weekend Trip",
                currencySymbol = "$",
                members = listOf(alex, sam, priya, jordan),
                expenses = listOf(
                    Expense(
                        title = "Mountain Cabin Airbnb",
                        amountCents = 48000,
                        paidByMemberId = alex.id,
                        participantIds = all,
                        category = ExpenseCategory.STAY
                    ),
                    Expense(
                        title = "Groceries & Coffee",
                        amountCents = 11640,
                        paidByMemberId = priya.id,
                        participantIds = all,
                        category = ExpenseCategory.GROCERIES
                    ),
                    Expense(
                        title = "SUV Fuel & Park Pass",
                        amountCents = 8400,
                        paidByMemberId = sam.id,
                        participantIds = all,
                        category = ExpenseCategory.TRAVEL
                    ),
                    Expense(
                        title = "Woodfire Pizza Night",
                        amountCents = 13200,
                        paidByMemberId = jordan.id,
                        participantIds = listOf(alex.id, sam.id, jordan.id),
                        category = ExpenseCategory.FOOD
                    )
                )
            )
        }
    }
}
