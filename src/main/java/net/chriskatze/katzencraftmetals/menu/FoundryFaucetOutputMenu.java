package net.chriskatze.katzencraftmetals.menu;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.entity.FoundryFaucetBlockEntity;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class FoundryFaucetOutputMenu extends AbstractContainerMenu {

    public static final int CLEAR_SELECTION_BUTTON = 0;
    public static final int SELECT_METAL_BUTTON_BASE = 1;

    private static final int SELECTED_METAL_DATA_INDEX =
            ModMoltenMetals.values().size();

    private static final int DATA_COUNT =
            SELECTED_METAL_DATA_INDEX + 1;

    @Nullable
    private final FoundryFaucetBlockEntity faucet;
    private final ContainerLevelAccess access;
    private final ContainerData data;

    public FoundryFaucetOutputMenu(
            int containerId,
            Inventory playerInventory,
            FriendlyByteBuf extraData
    ) {
        this(
                containerId,
                playerInventory,
                consumeBlockPos(extraData),
                ContainerLevelAccess.NULL,
                new SimpleContainerData(DATA_COUNT)
        );
    }

    public FoundryFaucetOutputMenu(
            int containerId,
            Inventory playerInventory,
            FoundryFaucetBlockEntity faucet
    ) {
        this(
                containerId,
                playerInventory,
                faucet,
                ContainerLevelAccess.create(
                        faucet.getLevel(),
                        faucet.getBlockPos()
                ),
                createData(faucet)
        );
    }

    private FoundryFaucetOutputMenu(
            int containerId,
            Inventory playerInventory,
            @Nullable FoundryFaucetBlockEntity faucet,
            ContainerLevelAccess access,
            ContainerData data
    ) {
        super(
                ModMenuTypes.FOUNDRY_FAUCET_OUTPUT_MENU.get(),
                containerId
        );

        this.faucet = faucet;
        this.access = access;
        this.data = data;

        checkContainerDataCount(
                data,
                DATA_COUNT
        );

        addDataSlots(data);
    }

    @Nullable
    private static FoundryFaucetBlockEntity consumeBlockPos(FriendlyByteBuf extraData) {
        extraData.readBlockPos();
        return null;
    }

    private static ContainerData createData(
            FoundryFaucetBlockEntity faucet
    ) {
        return new ContainerData() {
            private long cachedTick = Long.MIN_VALUE;
            private boolean[] cachedDiscovered;

            @Override
            public int get(
                    int index
            ) {
                if (index == SELECTED_METAL_DATA_INDEX) {
                    return faucet.getSelectedOutputMetalId()
                            .map(ModMoltenMetals::getSyncId)
                            .map(id -> id >= 0 ? id + 1 : 0)
                            .orElse(0);
                }

                var level = faucet.getLevel();
                long tick = level == null ? Long.MIN_VALUE : level.getGameTime();
                if (cachedDiscovered == null || tick != cachedTick || level == null) {
                    cachedTick = tick;
                    if (cachedDiscovered == null) {
                        cachedDiscovered = new boolean[SELECTED_METAL_DATA_INDEX];
                    } else {
                        Arrays.fill(cachedDiscovered, false);
                    }
                    for (MoltenMetalDefinition definition : faucet.getDiscoveredLockableMetals()) {
                        int syncId = ModMoltenMetals.getSyncId(definition.id());
                        if (syncId >= 0 && syncId < cachedDiscovered.length) {
                            cachedDiscovered[syncId] = true;
                        }
                    }
                }

                return index >= 0 && index < cachedDiscovered.length && cachedDiscovered[index]
                        ? 1
                        : 0;
            }

            @Override
            public void set(
                    int index,
                    int value
            ) {
                /* Server-owned data. */
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    public List<MoltenMetalDefinition> getMetals() {
        List<MoltenMetalDefinition> metals =
                new ArrayList<>();

        for (MoltenMetalDefinition definition : ModMoltenMetals.heaviestFirst()) {
            int syncId =
                    ModMoltenMetals.getSyncId(
                            definition.id()
                    );

            if (
                    syncId >= 0
                            && data.get(syncId) != 0
            ) {
                metals.add(definition);
            }
        }

        return metals;
    }

    public Optional<ResourceLocation> getSelectedMetalId() {
        if (faucet != null) {
            return faucet.getSelectedOutputMetalId();
        }
        int encoded = data.get(SELECTED_METAL_DATA_INDEX);
        return encoded <= 0
                ? Optional.empty()
                : ModMoltenMetals.bySyncId(encoded - 1).map(MoltenMetalDefinition::id);
    }

    public boolean isAutomaticSelected() {
        return getSelectedMetalId().isEmpty();
    }

    public boolean isSelected(
            MoltenMetalDefinition definition
    ) {
        return getSelectedMetalId()
                .map(id -> id.equals(definition.id()))
                .orElse(false);
    }

    public int getButtonForMetal(
            MoltenMetalDefinition definition
    ) {
        if (definition == null) {
            return -1;
        }
        int syncId = ModMoltenMetals.getSyncId(definition.id());
        return syncId < 0
                ? -1
                : SELECT_METAL_BUTTON_BASE + syncId;
    }

    @Override
    public boolean clickMenuButton(
            Player player,
            int buttonId
    ) {
        if (faucet == null || player.isSpectator() || !stillValid(player)) return false;

        if (buttonId == CLEAR_SELECTION_BUTTON) {

            faucet.clearSelectedOutputMetal();
            return true;
        }

        int syncId =
                buttonId - SELECT_METAL_BUTTON_BASE;

        Optional<MoltenMetalDefinition> metal =
                ModMoltenMetals.bySyncId(syncId);

        if (
                metal.isEmpty()
                        || !faucet.hasDiscoveredLockableMetal(metal.get().id())
        ) {
            return false;
        }

        faucet.setSelectedOutputMetal(
                metal.get().id()
        );

        return true;
    }

    @Override
    public boolean stillValid(
            Player player
    ) {
        if (player.isSpectator()) return false;

        if (faucet != null && (faucet.isRemoved()
                || faucet.getLevel() != player.level()
                || player.level().getBlockEntity(faucet.getBlockPos()) != faucet)) {
            return false;
        }

        return stillValid(
                access,
                player,
                ModBlocks.FOUNDRY_FAUCET.get()
        );
    }

    @Override
    public ItemStack quickMoveStack(
            Player player,
            int index
    ) {
        if (player.isSpectator()) return ItemStack.EMPTY;

        return ItemStack.EMPTY;
    }
}
