package com.fintracker.app.domain.networth

interface NetWorthRepository {
    fun load(): NetWorthSnapshot
    fun addAsset(
        category: NetWorthCategory,
        name: String,
        purpose: String,
        amountInPaise: Long,
        startDate: String? = null,
        tenureMonths: Int? = null,
        monthlyContributionInPaise: Long? = null,
    )
    fun updateAsset(asset: NetWorthAsset)
    fun deleteAsset(assetId: String)
}
