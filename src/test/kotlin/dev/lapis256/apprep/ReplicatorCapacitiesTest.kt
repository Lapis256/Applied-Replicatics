package dev.lapis256.apprep

import dev.lapis256.apprep.api.connector.ReplicatorCapacities
import dev.lapis256.apprep.api.connector.ReplicatorCapacityProvider
import net.minecraft.core.BlockPos
import net.minecraft.world.level.block.Blocks
import net.minecraft.world.level.block.entity.BlockEntity
import net.minecraft.world.level.block.entity.BlockEntityType
import net.neoforged.testframework.junit.EphemeralTestServerProvider
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith


@ExtendWith(EphemeralTestServerProvider::class)
class ReplicatorCapacitiesTest {
    private class DummyBlockEntity : BlockEntity(
        BlockEntityType.CHEST,
        BlockPos.ZERO,
        Blocks.CHEST.defaultBlockState(),
    )

    @Test
    fun defaultsToOneWhenNoProviderMatches() {
        val be = DummyBlockEntity()
        assertEquals(1, ReplicatorCapacities.resolveCapacity(be, emptyList()))
        assertEquals(1, ReplicatorCapacities.resolveCapacity(be, listOf(ReplicatorCapacityProvider { null })))
    }

    @Test
    fun usesFirstMatchingProviderCapacity() {
        val be = DummyBlockEntity()
        val providers = listOf(
            ReplicatorCapacityProvider { null },
            ReplicatorCapacityProvider { 9 },
            ReplicatorCapacityProvider { 3 },
        )
        assertEquals(9, ReplicatorCapacities.resolveCapacity(be, providers))
    }

    @Test
    fun allowsZeroAndClampsNegativeCapacityToZero() {
        val be = DummyBlockEntity()
        assertEquals(0, ReplicatorCapacities.resolveCapacity(be, listOf(ReplicatorCapacityProvider { 0 })))
        assertEquals(0, ReplicatorCapacities.resolveCapacity(be, listOf(ReplicatorCapacityProvider { -5 })))
    }
}
