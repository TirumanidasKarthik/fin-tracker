package com.fintracker.app.domain.networth

import org.junit.Assert.assertEquals
import org.junit.Test

class NetWorthSnapshotTest {
    @Test
    fun totalsAssetsByCategoryAndOverall() {
        val snapshot = NetWorthSnapshot(
            listOf(
                NetWorthAsset("fd-1", NetWorthCategory.FIXED_DEPOSITS, "Deposit", amountInPaise = 125_000),
                NetWorthAsset("mf-1", NetWorthCategory.MUTUAL_FUNDS, "Fund", amountInPaise = 275_000),
                NetWorthAsset("fd-2", NetWorthCategory.FIXED_DEPOSITS, "Second deposit", amountInPaise = 50_000),
            ),
        )

        assertEquals(450_000L, snapshot.totalInPaise)
        assertEquals(175_000L, snapshot.totalFor(NetWorthCategory.FIXED_DEPOSITS))
        assertEquals(2, snapshot.assetsIn(NetWorthCategory.FIXED_DEPOSITS).size)
        assertEquals(0L, snapshot.totalFor(NetWorthCategory.OTHERS))
    }
}
