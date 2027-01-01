package dev.lapis256.apprep.api.connector

import com.buuz135.replication.network.MatterNetwork
import com.hrznstudio.titanium.block_network.element.NetworkElement
import net.minecraft.world.level.block.entity.BlockEntity


/**
 * Registry of [ReplicatorCapacityProvider]s used by the ME Replication Connector
 * to compute the total parallel crafting capacity of a [MatterNetwork].
 */
object ReplicatorCapacities {
    private val providers = mutableListOf<ReplicatorCapacityProvider>()

    @Volatile
    private var snapshot: List<ReplicatorCapacityProvider> = emptyList()
    private var frozen = false

    @Synchronized
    fun register(provider: ReplicatorCapacityProvider) {
        check(!frozen) { "Replicator capacity providers have already been frozen" }
        providers += provider
        snapshot = providers.toList()
    }

    @Synchronized
    fun freeze() {
        frozen = true
    }

    fun getTotalCapacity(matterNetwork: MatterNetwork): Int {
        val replicators = matterNetwork.replicators
        if (replicators.isEmpty()) {
            return 0
        }

        val currentProviders = snapshot
        // Fast path: avoid per-element BlockEntity lookups when no addon providers are registered.
        if (currentProviders.isEmpty()) {
            return replicators.size
        }

        return replicators.sumOf { getElementCapacity(it, currentProviders) }
    }

    fun getCapacity(blockEntity: BlockEntity): Int = resolveCapacity(blockEntity, snapshot)

    fun resolveCapacity(
        blockEntity: BlockEntity,
        providers: Iterable<ReplicatorCapacityProvider>,
    ): Int {
        for (provider in providers) {
            val capacity = provider.getCapacity(blockEntity)
            if (capacity != null) {
                return capacity.coerceAtLeast(0)
            }
        }
        return 1
    }

    private fun getElementCapacity(
        element: NetworkElement,
        providers: List<ReplicatorCapacityProvider>,
    ): Int {
        val level = element.level ?: return 1
        val pos = element.pos ?: return 1
        if (!level.isLoaded(pos)) {
            return 1
        }

        val blockEntity = level.getBlockEntity(pos) ?: return 1
        return resolveCapacity(blockEntity, providers)
    }
}
