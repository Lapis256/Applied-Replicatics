package dev.lapis256.apprep.api.connector

import net.minecraft.world.level.block.entity.BlockEntity


/**
 * Provides the number of concurrent single-item replication tasks a replicator [BlockEntity] can handle.
 *
 * Register implementations with [ReplicatorCapacities.register] before common setup completes.
 */
fun interface ReplicatorCapacityProvider {
    /**
     * Returns the concurrent task capacity for [blockEntity], or `null` if this provider
     * does not recognize [blockEntity].
     *
     * Returning `0` indicates the machine is currently unable to accept tasks (for example,
     * disabled by redstone).
     */
    fun getCapacity(blockEntity: BlockEntity): Int?
}
