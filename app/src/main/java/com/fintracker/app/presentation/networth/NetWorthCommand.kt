package com.fintracker.app.presentation.networth

import com.fintracker.app.domain.networth.NetWorthCategory

sealed interface NetWorthCommand {
    data class AddAsset(
        val category: NetWorthCategory,
        val name: String,
        val purpose: String,
        val amountInPaise: Long,
        val startDate: String? = null,
        val tenureMonths: Int? = null,
        val monthlyContributionInPaise: Long? = null,
    ) : NetWorthCommand

    data class UpdateAsset(
        val assetId: String,
        val name: String,
        val purpose: String,
        val amountInPaise: Long,
        val startDate: String? = null,
        val tenureMonths: Int? = null,
        val monthlyContributionInPaise: Long? = null,
    ) : NetWorthCommand

    data class DeleteAsset(val assetId: String) : NetWorthCommand
}
