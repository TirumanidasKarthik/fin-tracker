package com.fintracker.app.domain.networth

enum class NetWorthCategory(val storageKey: String, val displayName: String) {
    FIXED_DEPOSITS("fixed_deposits", "Fixed deposits"),
    RECURRING_DEPOSITS("recurring_deposits", "Recurring deposits"),
    MUTUAL_FUNDS("mutual_funds", "Mutual funds"),
    STOCKS_ETFS("stocks_etfs", "Stocks / ETFs"),
    OTHERS("others", "Others");

    companion object {
        fun fromStorageKey(key: String): NetWorthCategory =
            entries.firstOrNull { it.storageKey == key }
                ?: throw IllegalArgumentException("Unknown net-worth category.")
    }
}

data class NetWorthAsset(
    val id: String,
    val category: NetWorthCategory,
    val name: String,
    val purpose: String = "",
    val amountInPaise: Long,
    val startDate: String? = null,
    val tenureMonths: Int? = null,
    val monthlyContributionInPaise: Long? = null,
) {
    init {
        require(id.isNotBlank()) { "Asset id must not be blank." }
        require(name.isNotBlank()) { "Asset name must not be blank." }
        require(amountInPaise >= 0) { "Asset amount cannot be negative." }
        require(startDate == null || NetWorthSchedule.isValidDate(startDate)) { "Enter a valid start date." }
        require(tenureMonths == null || tenureMonths in 1..NetWorthSchedule.MAX_TENURE_MONTHS) {
            "Tenure must be between 1 and ${NetWorthSchedule.MAX_TENURE_MONTHS} months."
        }
        require((startDate == null) == (tenureMonths == null)) { "Start date and tenure must be set together." }
        require(monthlyContributionInPaise == null || category == NetWorthCategory.RECURRING_DEPOSITS) {
            "Monthly contributions only apply to recurring deposits."
        }
        require(monthlyContributionInPaise == null || monthlyContributionInPaise >= 0) {
            "Monthly contribution cannot be negative."
        }
    }

    val maturityDate: String?
        get() = startDate?.let { start -> tenureMonths?.let { NetWorthSchedule.addMonths(start, it) } }

    fun isMatured(asOfDate: String = NetWorthSchedule.today()): Boolean =
        maturityDate?.let { it <= asOfDate } == true

    fun installmentCount(asOfDate: String = NetWorthSchedule.today()): Int =
        if (category != NetWorthCategory.RECURRING_DEPOSITS || startDate == null || tenureMonths == null) 0
        else NetWorthSchedule.installmentCount(startDate, tenureMonths, asOfDate)

    fun currentValueInPaise(asOfDate: String = NetWorthSchedule.today()): Long {
        val contribution = monthlyContributionInPaise ?: return amountInPaise
        val count = installmentCount(asOfDate).toLong()
        val recurringTotal = if (count == 0L || contribution == 0L) 0L
            else if (contribution > Long.MAX_VALUE / count) Long.MAX_VALUE
            else contribution * count
        return if (amountInPaise > Long.MAX_VALUE - recurringTotal) Long.MAX_VALUE else amountInPaise + recurringTotal
    }
}

data class NetWorthSnapshot(val assets: List<NetWorthAsset>) {
    init {
        require(assets.map(NetWorthAsset::id).distinct().size == assets.size) {
            "Asset ids must be unique."
        }
    }

    val totalInPaise: Long
        get() = assets.sumOf(NetWorthAsset::currentValueInPaise)

    fun totalFor(category: NetWorthCategory): Long =
        assets.asSequence()
            .filter { it.category == category }
            .sumOf(NetWorthAsset::currentValueInPaise)

    fun assetsIn(category: NetWorthCategory): List<NetWorthAsset> =
        assets.filter { it.category == category }
}
