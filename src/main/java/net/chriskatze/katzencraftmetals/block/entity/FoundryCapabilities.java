package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.items.IItemHandler;

/**
 * Registers NeoForge block capabilities for Foundry blocks:
 * - Casting Basin/Table output handlers so hoppers simulate extraction cleanly.
 * - Controller insert-only handler exposing unlocked input and fuel slots for automation.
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
        event.registerBlockEntity(
                Capabilities.ItemHandler.BLOCK,
                ModBlockEntities.FOUNDRY_CONTROLLER.get(),
                (controller, side) -> itemHandler(controller)
        );
    }

    static IItemHandler itemHandler(FoundryBasinBlockEntity basin) {
        return new OutputOnlyItemHandler(basin);
    }

    static IItemHandler itemHandler(FoundryControllerBlockEntity controller) {
        return new ControllerItemHandler(controller);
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

    private record ControllerItemHandler(FoundryControllerBlockEntity controller) implements IItemHandler {

        private record SlotBinding(SimpleContainer container, int localSlot) {
        }

        private SlotBinding resolve(int slot) {
            if (slot < 0 || slot >= FoundryControllerBlockEntity.SLOT_COUNT) {
                return null;
            }
            if (slot < FoundryControllerBlockEntity.INPUT_SLOT_COUNT) {
                return new SlotBinding(controller.getInputInventory(), slot);
            }
            return new SlotBinding(
                    controller.getFuelInventory(),
                    slot - FoundryControllerBlockEntity.INPUT_SLOT_COUNT
            );
        }

        @Override
        public int getSlots() {
            return FoundryControllerBlockEntity.SLOT_COUNT;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            SlotBinding binding = resolve(slot);
            return binding == null ? ItemStack.EMPTY : binding.container().getItem(binding.localSlot());
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            if (stack.isEmpty() || !isItemValid(slot, stack)) {
                return stack;
            }

            SlotBinding binding = resolve(slot);
            if (binding == null) {
                return stack;
            }

            SimpleContainer container = binding.container();
            int localSlot = binding.localSlot();
            int limit = Math.min(container.getMaxStackSize(), stack.getMaxStackSize());
            ItemStack existing = container.getItem(localSlot);

            if (existing.isEmpty()) {
                int toInsert = Math.min(stack.getCount(), limit);
                if (toInsert <= 0) {
                    return stack;
                }
                if (!simulate) {
                    container.setItem(localSlot, stack.copyWithCount(toInsert));
                }
                return toInsert >= stack.getCount()
                        ? ItemStack.EMPTY
                        : stack.copyWithCount(stack.getCount() - toInsert);
            }

            if (!ItemStack.isSameItemSameComponents(existing, stack)) {
                return stack;
            }

            int space = limit - existing.getCount();
            if (space <= 0) {
                return stack;
            }

            int toInsert = Math.min(stack.getCount(), space);
            if (!simulate) {
                existing.grow(toInsert);
                container.setChanged();
            }
            return toInsert >= stack.getCount()
                    ? ItemStack.EMPTY
                    : stack.copyWithCount(stack.getCount() - toInsert);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            SlotBinding binding = resolve(slot);
            return binding == null ? 0 : binding.container().getMaxStackSize();
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            if (stack.isEmpty()) {
                return false;
            }
            SlotBinding binding = resolve(slot);
            return binding != null && binding.container().canPlaceItem(binding.localSlot(), stack);
        }
    }
}
