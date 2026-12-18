package com.fintracker.app.presentation.networth

import com.fintracker.app.domain.networth.NetWorthRepository
import com.fintracker.app.domain.networth.NetWorthSnapshot

class NetWorthController(private val repository: NetWorthRepository) {
    fun load(): NetWorthSnapshot = repository.load()

    fun execute(command: NetWorthCommand): NetWorthSnapshot {
        when (command) {
            is NetWorthCommand.AddAsset -> repository.addAsset(
                command.category,
                command.name,
                command.purpose,
                command.amountInPaise,
                command.startDate,
                command.tenureMonths,
                command.monthlyContributionInPaise,
            )
            is NetWorthCommand.UpdateAsset -> repository.updateAsset(
                com.fintracker.app.domain.networth.NetWorthAsset(
                    id = command.assetId,
                    category = repository.load().assets.firstOrNull { it.id == command.assetId }?.category
                        ?: error("Asset was not found."),
                    name = command.name,
                    purpose = command.purpose,
                    amountInPaise = command.amountInPaise,
                    startDate = command.startDate,
                    tenureMonths = command.tenureMonths,
                    monthlyContributionInPaise = command.monthlyContributionInPaise,
                ),
            )
            is NetWorthCommand.DeleteAsset -> repository.deleteAsset(command.assetId)
        }
        return repository.load()
    }
}
