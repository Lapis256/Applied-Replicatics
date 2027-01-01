package dev.lapis256.apprep.integration.replicatemekanism.common

import com.mojang.logging.LogUtils
import dev.lapis256.apprep.api.AppliedReplicaticsAPI
import dev.lapis256.apprep.api.connector.ReplicatorCapacities
import dev.lapis256.apprep.api.connector.ReplicatorCapacityProvider
import net.minecraft.world.level.block.entity.BlockEntity
import net.neoforged.fml.ModList
import net.neoforged.fml.common.Mod
import java.lang.reflect.Field
import java.lang.reflect.Method


@Mod(AppliedReplicaticsAPI.MOD_ID)
class ReplicateMekanismIntegration {
    init {
        if (ModList.get().isLoaded(MOD_ID)) {
            ImaginatorCapacityProvider.create()?.let(ReplicatorCapacities::register)
        }
    }

    private class ImaginatorCapacityProvider(
        private val imaginatorClass: Class<*>,
        private val getTierMethod: Method,
        private val getSlotCountMethod: Method,
        private val canFunctionMethod: Method,
        private val sortingField: Field,
    ) : ReplicatorCapacityProvider {
        override fun getCapacity(blockEntity: BlockEntity): Int? {
            if (!imaginatorClass.isInstance(blockEntity)) {
                return null
            }

            return try {
                val active = canFunctionMethod.invoke(blockEntity) as? Boolean ?: true
                if (!active) {
                    return 0
                }

                // When task sharing (sorting) is enabled, ImaginatorBlockEntity only pulls a single task
                // into slot 0 and shares it across slots 1..N-1 based on task totalAmount.
                // Since ME Replication Connector dispatches SINGLE tasks (totalAmount = 1),
                // only independent multi-task mode (sorting == false) can process multiple slots in parallel.
                val sorting = sortingField.getBoolean(blockEntity)
                if (sorting) {
                    return 1
                }

                val tier = getTierMethod.invoke(blockEntity) ?: return 1
                val slots = (getSlotCountMethod.invoke(tier) as? Number)?.toInt() ?: 1
                slots.coerceAtLeast(1)
            } catch (e: ReflectiveOperationException) {
                LOGGER.debug("Failed to query ReplicateMekanism Imaginator capacity", e)
                1
            }
        }

        companion object {
            private const val IMAGINATOR_CLASS = "com.github.mochi7054.imaginator.ImaginatorBlockEntity"
            private const val TIER_CLASS = "com.github.mochi7054.block.ReplicaTier"

            fun create(): ImaginatorCapacityProvider? {
                return try {
                    val imaginatorClass = Class.forName(IMAGINATOR_CLASS)
                    val tierClass = Class.forName(TIER_CLASS)
                    ImaginatorCapacityProvider(
                        imaginatorClass = imaginatorClass,
                        getTierMethod = imaginatorClass.getMethod("getTier"),
                        getSlotCountMethod = tierClass.getMethod("getSlotCount"),
                        canFunctionMethod = imaginatorClass.getMethod("canFunction"),
                        sortingField = imaginatorClass.getField("sorting"),
                    )
                } catch (e: ReflectiveOperationException) {
                    LOGGER.warn("Failed to initialize ReplicateMekanism capacity integration", e)
                    null
                } catch (e: LinkageError) {
                    LOGGER.warn("Failed to link ReplicateMekanism capacity integration", e)
                    null
                }
            }
        }
    }

    companion object {
        const val MOD_ID = "replicatemekanism"
        private val LOGGER = LogUtils.getLogger()
    }
}
