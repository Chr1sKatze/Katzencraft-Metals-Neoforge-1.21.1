package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Registers NeoForge block capabilities for Foundry casting destinations so
 * hoppers and modded pipes simulate extraction before clearing cooled results.
 */
@EventBusSubscriber(modid = KatzencraftMetalsMod.MODID, bus = EventBusSubscriber.Bus.MOD)
public final class FoundryCapabilities {

    private FoundryCapabilities() {
    }

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.FOUNDRY_BASIN.get(),
                (basin, side) -> itemHandler(basin)
        );
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.FOUNDRY_TABLE.get(),
                (table, side) -> itemHandler(table)
        );
    }

    static IItemHandler itemHandler(FoundryBasinBlockEntity basin) {
        return new OutputOnlyItemHandler(basin);
    }

    private record OutputOnlyItemHandler(FoundryBasinBlockEntity basin) implements IItemHandler {

        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot == 0 ? basin.getResultCopy() : ItemStack.EMPTY;
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            if (slot != 0 || amount <= 0) {
                return ItemStack.EMPTY;
            }
            ItemStack result = basin.getResultCopy();
            if (result.isEmpty() || amount < result.getCount()) {
                return ItemStack.EMPTY;
            }
            if (simulate) {
                return result;
            }
            return basin.takeResult();
        }

        @Override
        public int getSlotLimit(int slot) {
            return 64;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return false;
        }
    }
}
