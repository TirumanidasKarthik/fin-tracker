package com.fintracker.app.data.repository

import android.content.ContentValues
import com.fintracker.app.data.local.BudgetDatabase
import com.fintracker.app.domain.networth.NetWorthAsset
import com.fintracker.app.domain.networth.NetWorthCategory
import com.fintracker.app.domain.networth.NetWorthRepository
import com.fintracker.app.domain.networth.NetWorthSnapshot
import java.util.UUID

class SqliteNetWorthRepository(private val database: BudgetDatabase) : NetWorthRepository {
    override fun load(): NetWorthSnapshot {
        val assets = database.readableDatabase.query(
            BudgetDatabase.TABLE_NETWORTH_ASSET,
            arrayOf("id", "category", "name", "purpose", "amount_paise", "start_date", "tenure_months", "monthly_contribution_paise"),
            null, null, null, null, "sort_order ASC, name COLLATE NOCASE ASC",
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(
                    NetWorthAsset(
                        cursor.getString(0),
                        NetWorthCategory.fromStorageKey(cursor.getString(1)),
                        cursor.getString(2),
                        cursor.getString(3),
                        cursor.getLong(4),
                        cursor.getString(5),
                        if (cursor.isNull(6)) null else cursor.getInt(6),
                        if (cursor.isNull(7)) null else cursor.getLong(7),
                    ),
                )
            }
        }
        return NetWorthSnapshot(assets)
    }

    override fun addAsset(
        category: NetWorthCategory,
        name: String,
        purpose: String,
        amountInPaise: Long,
        startDate: String?,
        tenureMonths: Int?,
        monthlyContributionInPaise: Long?,
    ) {
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Asset name is required." }
        require(amountInPaise >= 0) { "Amount cannot be negative." }
        validateSchedule(category, startDate, tenureMonths, monthlyContributionInPaise)
        val db = database.writableDatabase
        val nextOrder = db.rawQuery("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM ${BudgetDatabase.TABLE_NETWORTH_ASSET}", null)
            .use { it.moveToFirst(); it.getInt(0) }
        db.insertOrThrow(BudgetDatabase.TABLE_NETWORTH_ASSET, null, ContentValues().apply {
            put("id", UUID.randomUUID().toString())
            put("category", category.storageKey)
            put("name", cleanName)
            put("purpose", purpose.trim())
            put("amount_paise", amountInPaise)
            putOptionalSchedule(startDate, tenureMonths, monthlyContributionInPaise)
            put("sort_order", nextOrder)
        })
    }

    override fun updateAsset(asset: NetWorthAsset) {
        val cleanName = asset.name.trim()
        require(cleanName.isNotEmpty()) { "Asset name is required." }
        require(asset.amountInPaise >= 0) { "Amount cannot be negative." }
        validateSchedule(asset.category, asset.startDate, asset.tenureMonths, asset.monthlyContributionInPaise)
        val count = database.writableDatabase.update(BudgetDatabase.TABLE_NETWORTH_ASSET, ContentValues().apply {
            put("category", asset.category.storageKey)
            put("name", cleanName)
            put("purpose", asset.purpose.trim())
            put("amount_paise", asset.amountInPaise)
            putOptionalSchedule(asset.startDate, asset.tenureMonths, asset.monthlyContributionInPaise)
        }, "id = ?", arrayOf(asset.id))
        check(count == 1) { "Asset was not found." }
    }

    override fun deleteAsset(assetId: String) {
        val count = database.writableDatabase.delete(BudgetDatabase.TABLE_NETWORTH_ASSET, "id = ?", arrayOf(assetId))
        check(count == 1) { "Asset was not found." }
    }

    private fun validateSchedule(
        category: NetWorthCategory,
        startDate: String?,
        tenureMonths: Int?,
        monthlyContributionInPaise: Long?,
    ) {
        when (category) {
            NetWorthCategory.FIXED_DEPOSITS -> {
                require(startDate != null && tenureMonths != null) { "Choose a start date and tenure." }
                require(monthlyContributionInPaise == null) { "Fixed deposits do not use monthly contributions." }
            }
            NetWorthCategory.RECURRING_DEPOSITS -> {
                require(startDate != null && tenureMonths != null) { "Choose a start date and tenure." }
                require(monthlyContributionInPaise != null) { "Enter the monthly deposit amount." }
            }
            else -> require(startDate == null && tenureMonths == null && monthlyContributionInPaise == null) {
                "Deposit schedules only apply to fixed and recurring deposits."
            }
        }
        NetWorthAsset("validation", category, "validation", amountInPaise = 0L,
            startDate = startDate, tenureMonths = tenureMonths, monthlyContributionInPaise = monthlyContributionInPaise)
    }

    private fun ContentValues.putOptionalSchedule(startDate: String?, tenureMonths: Int?, monthlyContributionInPaise: Long?) {
        if (startDate == null) putNull("start_date") else put("start_date", startDate)
        if (tenureMonths == null) putNull("tenure_months") else put("tenure_months", tenureMonths)
        if (monthlyContributionInPaise == null) putNull("monthly_contribution_paise")
        else put("monthly_contribution_paise", monthlyContributionInPaise)
    }
}
