package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.chriskatze.katzencraftmetals.menu.FoundryFaucetOutputMenu;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class FoundryFaucetBlockEntity
        extends BlockEntity
        implements MenuProvider {

    /*
     * Pour one clean ore/ingot step at a time.
     *
     * Every currently registered molten metal uses 6 molten units per ore/ingot.
     * Keeping the transfer atomic prevents stopped pours from leaving decimal
     * displayed ore amounts such as 8.33 or 8.5.
     */
    public static final int TRANSFER_INTERVAL = 12;
    public static final int TRANSFER_AMOUNT = 6;

    public static final int MAX_BASIN_DISTANCE = 4;

    public static final int STREAM_ANIMATION_INTERVAL = 2;
    public static final int STREAM_ANIMATION_STEPS = 8;

    private boolean pouring;
    private boolean automaticPouring;
    FoundryControlAutomation.Job controlJob;
    private int transferTimer;
    private int streamAnimationStep;
    private int streamAnimationTimer;

    /*
     * Per-Faucet output selection. Null means unlocked: follow the Controller's
     * selected/default pouring output. Non-null means this Faucet is locked to
     * that exact metal.
     */
    @Nullable
    private ResourceLocation selectedOutputMetal;

    /*
     * Locked when pouring starts. The Faucet never silently changes to another
     * metal while its channel or stream is active.
     */
    @Nullable
    private ResourceLocation pouringMetal;

    /*
     * Hot-path controller lookup cache. A Faucet ticks every server tick, so a
     * broad Tank-to-Controller search here would defeat the event-driven Tank
     * rewrite. The cached position is revalidated against the Controller's
     * immutable structure set before every use and is rediscovered only after
     * a real structure/controller change.
     */
    private long lastFailedControllerLookupTick = Long.MIN_VALUE;
    private static final int FAILED_CONTROLLER_LOOKUP_COOLDOWN = 20;

    @Nullable
    private BlockPos cachedControllerPos;

    public FoundryFaucetBlockEntity(
            BlockPos pos,
            BlockState state
    ) {
        super(
                ModBlockEntities.FOUNDRY_FAUCET.get(),
                pos,
                state
        );
    }

    // =========================
    // MENU PROVIDER
    // =========================

    @Override
    public Component getDisplayName() {
        return Component.literal("Faucet Output");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(
            int containerId,
            Inventory playerInventory,
            Player player
    ) {
        if (player.isSpectator()) return null;

        return new FoundryFaucetOutputMenu(
                containerId,
                playerInventory,
                this
        );
    }

    // =========================
    // SERVER TICK
    // =========================

    public static void clientTick(
            Level level,
            BlockPos pos,
            BlockState state,
            FoundryFaucetBlockEntity faucet
    ) {
        if (!level.isClientSide()) {
            return;
        }

        if (faucet.pouring) {
            if (faucet.streamAnimationStep < STREAM_ANIMATION_STEPS) {
                faucet.streamAnimationTimer++;
                if (faucet.streamAnimationTimer >= STREAM_ANIMATION_INTERVAL) {
                    faucet.streamAnimationTimer = 0;
                    faucet.streamAnimationStep++;
                }
            }
            return;
        }

        if (faucet.streamAnimationStep > 0) {
            faucet.streamAnimationTimer++;
            if (faucet.streamAnimationTimer >= STREAM_ANIMATION_INTERVAL) {
                faucet.streamAnimationTimer = 0;
                faucet.streamAnimationStep--;
                if (faucet.streamAnimationStep <= 0) {
                    faucet.streamAnimationStep = 0;
                    faucet.pouringMetal = null;
                }
            }
        }
    }

    public static void serverTick(
            Level level,
            BlockPos pos,
            BlockState state,
            FoundryFaucetBlockEntity faucet
    ) {
        if (level.isClientSide()) {
            return;
        }

        // Also validate underside attachments after loading, even while idle.
        if (state.getValue(FoundryFaucetBlock.FACING) == Direction.DOWN
                && !state.canSurvive(level, pos)) {
            level.destroyBlock(pos, true);
            return;
        }

        FoundryControlAutomation.tick(faucet);

        // Retire an in-flight legacy automatic pour loaded from an older save.
        if (faucet.automaticPouring) {
            faucet.stopPouring();
            return;
        }

        if (!faucet.pouring) {
            if (faucet.streamAnimationStep > 0) {
                faucet.streamAnimationTimer++;

                if (
                        faucet.streamAnimationTimer
                                >= STREAM_ANIMATION_INTERVAL
                ) {
                    faucet.streamAnimationTimer = 0;
                    faucet.streamAnimationStep--;

                    if (faucet.streamAnimationStep <= 0) {
                        faucet.streamAnimationStep = 0;
                        faucet.pouringMetal = null;
                        faucet.setChanged();
                        faucet.syncToClient();
                    }
                }

                return;
            } else if (faucet.pouringMetal != null) {
                faucet.pouringMetal = null;
                faucet.setChanged();
                faucet.syncToClient();
            }

            return;
        }

        PouringContext context =
                resolvePouringContext(
                        level,
                        pos,
                        state,
                        faucet
                );

        if (context == null) {
            faucet.stopPouring();
            return;
        }

        if (!FoundryControlAutomation.valid(faucet,context.network(),context.basin(),context.metal())) {
            faucet.stopPouring();return;
        }

        /*
         * The first valid server tick after activation permanently locks the
         * output metal for this pour.
         */
        if (faucet.pouringMetal == null) {
            faucet.pouringMetal =
                    context.metal();

            faucet.setChanged();
            faucet.syncToClient();
        }

        if (faucet.streamAnimationStep < STREAM_ANIMATION_STEPS) {
            faucet.streamAnimationTimer++;

            if (
                    faucet.streamAnimationTimer
                            >= STREAM_ANIMATION_INTERVAL
            ) {
                faucet.streamAnimationTimer = 0;
                faucet.streamAnimationStep++;

                if (faucet.streamAnimationStep >= STREAM_ANIMATION_STEPS) {
                    faucet.setChanged();
                    faucet.syncToClient();
                }
            }

            if (faucet.streamAnimationStep < STREAM_ANIMATION_STEPS) {
                return;
            }

            // The stream has reached the basin. Transfer its first batch now;
            // subsequent batches still use the normal interval below.
            faucet.transferTimer = TRANSFER_INTERVAL - 1;
        }

        faucet.transferTimer++;

        if (faucet.transferTimer < TRANSFER_INTERVAL) {
            return;
        }

        faucet.transferTimer = 0;

        if (!FoundryControlAutomation.canTransfer(faucet,context.network(),context.metal())) {
            faucet.stopPouring();return;
        }

        int extracted =
                context.network()
                        .extract(
                                context.metal(),
                                TRANSFER_AMOUNT
                        );

        if (extracted != TRANSFER_AMOUNT) {
            if (extracted > 0) {
                context.network()
                        .insert(
                                context.metal(),
                                extracted
                        );
            }

            faucet.stopPouring();
            return;
        }

        int inserted =
                context.basin()
                        .insert(
                                context.metal(),
                                extracted
                        );

        if (inserted != extracted) {
            int remainder = extracted - inserted;
            if (remainder > 0) {
                context.network()
                        .insert(
                                context.metal(),
                                remainder
                        );
            }

            faucet.stopPouring();
            return;
        }

        FoundryControlAutomation.transferred(faucet,inserted);

        /*
         * A Faucet draws the selected metal from the complete connected Tank
         * network. The active pour still remains locked to one metal. It stops
         * when that exact metal is gone rather than silently switching to
         * another metal.
         */
        if (
                context.basin().isFull()
                        || !hasMoltenReachedFaucetHeight(
                        context.tankPos(),
                        context.network()
                )
                        || context.network()
                        .getMoltenAmount(
                                context.metal()
                        ) < TRANSFER_AMOUNT
        ) {
            faucet.stopPouring();
        }
    }

    // =========================
    // PER-FAUCET OUTPUT SELECTION
    // =========================

    public Optional<ResourceLocation> getSelectedOutputMetalId() {
        return Optional.ofNullable(
                selectedOutputMetal
        );
    }

    public void clearSelectedOutputMetal() {
        setSelectedOutputMetal(null);
    }

    public void setSelectedOutputMetal(
            @Nullable ResourceLocation metal
    ) {
        ResourceLocation normalized =
                metal != null
                        && ModMoltenMetals.contains(metal)
                        ? metal
                        : null;

        if (Objects.equals(
                selectedOutputMetal,
                normalized
        )) {
            return;
        }

        selectedOutputMetal =
                normalized;

        /*
         * If the player changes this Faucet to a different explicit metal while
         * it is already pouring, stop the current pour instead of silently
         * switching the active stream.
         */
        if (
                pouring
                        && pouringMetal != null
                        && selectedOutputMetal != null
                        && !selectedOutputMetal.equals(
                        pouringMetal
                )
        ) {
            stopPouring();
        }

        setChanged();
        syncToClient();
    }

    public boolean hasDiscoveredLockableMetal(
            ResourceLocation metal
    ) {
        if (
                metal == null
                        || !ModMoltenMetals.contains(metal)
        ) {
            return false;
        }

        FoundryControllerBlockEntity controller =
                getAttachedControllerForLockMenu();

        return controller != null
                && controller.hasDiscoveredMoltenMetal(metal);
    }

    public List<MoltenMetalDefinition> getDiscoveredLockableMetals() {
        FoundryControllerBlockEntity controller =
                getAttachedControllerForLockMenu();

        if (controller == null) {
            return List.of();
        }

        List<MoltenMetalDefinition> result =
                new ArrayList<>();

        for (MoltenMetalDefinition definition : ModMoltenMetals.heaviestFirst()) {
            if (controller.hasDiscoveredMoltenMetal(definition.id())) {
                result.add(definition);
            }
        }

        return result;
    }

    @Nullable
    private FoundryControllerBlockEntity getAttachedControllerForLockMenu() {
        if (level == null) {
            return null;
        }

        BlockPos tankPos =
                getAttachedTankPosition();

        if (tankPos == null) {
            return null;
        }

        FoundryTankNetwork network =
                resolveOwnedNetworkForTank(
                        tankPos
                );

        return network != null
                && network.isActive()
                ? network.getAttachedController()
                : null;
    }

    @Nullable
    private BlockPos getAttachedTankPosition() {
        if (level == null) {
            return null;
        }

        BlockState state = getBlockState();

        if (!state.hasProperty(FoundryFaucetBlock.FACING)) {
            return null;
        }

        Direction facing =
                state.getValue(
                        FoundryFaucetBlock.FACING
                );

        BlockPos tankPos =
                worldPosition.relative(
                        facing.getOpposite()
                );

        if (!level.hasChunkAt(tankPos)) {
            return null;
        }

        return level.getBlockState(tankPos)
                .is(ModBlocks.FOUNDRY_TANK.get())
                ? tankPos.immutable()
                : null;
    }

    @Nullable
    FoundryTankNetwork resolveOwnedNetworkForTank(
            BlockPos tankPos
    ) {
        return resolveOwnedNetworkForTank(tankPos, false);
    }

    @Nullable
    FoundryTankNetwork resolveOwnedNetworkForTank(
            BlockPos tankPos,
            boolean allowCooldown
    ) {
        if (
                level == null
                        || tankPos == null
                        || !level.hasChunkAt(tankPos)
        ) {
            cachedControllerPos = null;
            return null;
        }

        if (cachedControllerPos != null) {
            if (!level.hasChunkAt(cachedControllerPos)) {
                return null;
            }

            BlockEntity cachedBlockEntity =
                    level.getBlockEntity(
                            cachedControllerPos
                    );

            if (
                    cachedBlockEntity instanceof FoundryControllerBlockEntity cachedController
            ) {
                FoundryTankNetwork cachedNetwork =
                        cachedController.getOwnedTankNetwork();

                if (
                        cachedNetwork != null
                                && cachedNetwork.getTankPositions()
                                .contains(tankPos)
                ) {
                    lastFailedControllerLookupTick = Long.MIN_VALUE;
                    return cachedNetwork;
                }
            }

            cachedControllerPos = null;
        }

        if (allowCooldown && lastFailedControllerLookupTick != Long.MIN_VALUE) {
            long now = level.getGameTime();
            if (now >= lastFailedControllerLookupTick && now - lastFailedControllerLookupTick < FAILED_CONTROLLER_LOOKUP_COOLDOWN) {
                return null;
            }
        }

        FoundryControllerBlockEntity foundController =
                FoundryControllerTankStructure.findControllerForTank(
                        level,
                        tankPos,
                        true
                );

        if (foundController == null) {
            lastFailedControllerLookupTick = level.getGameTime();
            return null;
        }

        FoundryTankNetwork network =
                foundController.getOwnedTankNetwork();

        if (
                network == null
                        || !network.getTankPositions()
                        .contains(tankPos)
        ) {
            lastFailedControllerLookupTick = level.getGameTime();
            return null;
        }

        lastFailedControllerLookupTick = Long.MIN_VALUE;
        cachedControllerPos =
                foundController.getBlockPos()
                        .immutable();

        return network;
    }

    public Optional<ResourceLocation> resolveOutputMetal(
            BlockPos tankPos
    ) {
        if (
                level == null
                        || tankPos == null
                        || !level.hasChunkAt(tankPos)
                        || !level.getBlockState(tankPos)
                        .is(ModBlocks.FOUNDRY_TANK.get())
        ) {
            return Optional.empty();
        }

        FoundryTankNetwork network =
                resolveOwnedNetworkForTank(
                        tankPos
                );

        if (
                network == null
                        || !network.isActive()
        ) {
            return Optional.empty();
        }

        network.ensureMoltenContentsMigrated();

        if (!hasMoltenReachedFaucetHeight(tankPos, network)) {
            return Optional.empty();
        }

        if (selectedOutputMetal != null) {
            return network.getMoltenAmount(
                    selectedOutputMetal
            ) >= TRANSFER_AMOUNT
                    ? Optional.of(selectedOutputMetal)
                    : Optional.empty();
        }

        FoundryControllerBlockEntity controller =
                network.getAttachedController();

        ResourceLocation automaticMetal =
                controller.getSelectedOutputMetalOrDefault(
                        network
                );

        if (
                automaticMetal != null
                        && network.getMoltenAmount(
                        automaticMetal
                ) >= TRANSFER_AMOUNT
        ) {
            return Optional.of(automaticMetal);
        }

        for (MoltenMetalDefinition definition : ModMoltenMetals.heaviestFirst()) {
            if (
                    network.getMoltenAmount(
                            definition.id()
                    ) >= TRANSFER_AMOUNT
            ) {
                return Optional.of(
                        definition.id()
                );
            }
        }

        return Optional.empty();
    }

    // =========================
    // SMART SOURCE / TARGET LOOKUP
    // =========================

    /** New dumb-Tank position-based height query. */
    public static boolean hasMoltenAtFaucetHeight(
            Level level,
            BlockPos tankPos
    ) {
        if (
                level == null
                        || tankPos == null
        ) {
            return false;
        }

        FoundryTankNetwork network =
                FoundryTankNetwork.find(
                        level,
                        tankPos
                );

        if (
                network == null
                        || !network.isActive()
        ) {
            return false;
        }

        network.ensureMoltenContentsMigrated();
        return hasMoltenReachedFaucetHeight(
                tankPos,
                network
        );
    }

    public static boolean hasMoltenAtFaucetHeight(
            Level level,
            BlockPos tankPos,
            ResourceLocation metal
    ) {
        if (
                level == null
                        || tankPos == null
                        || metal == null
        ) {
            return false;
        }

        FoundryTankNetwork network =
                FoundryTankNetwork.find(
                        level,
                        tankPos
                );

        if (
                network == null
                        || !network.isActive()
        ) {
            return false;
        }

        network.ensureMoltenContentsMigrated();

        return hasMoltenReachedFaucetHeight(
                tankPos,
                network
        )
                && network.getMoltenAmount(metal)
                >= TRANSFER_AMOUNT;
    }

    private static boolean hasMoltenReachedFaucetHeight(
            BlockPos tankPos,
            FoundryTankNetwork network
    ) {
        return tankPos != null
                && network != null
                && network.getLocalVisualMoltenAmount(
                tankPos
        ) > 0.0f;
    }

    @Nullable
    public static BasinTarget findBasinTarget(
            Level level,
            BlockPos faucetPos
    ) {
        for (
                int distance = 1;
                distance <= MAX_BASIN_DISTANCE;
                distance++
        ) {
            BlockPos checkedPos =
                    faucetPos.below(distance);

            BlockEntity blockEntity =
                    level.getBlockEntity(
                            checkedPos
                    );

            if (
                    blockEntity
                            instanceof FoundryBasinBlockEntity basin
            ) {
                return new BasinTarget(
                        basin,
                        distance
                );
            }

            if (!level.getBlockState(
                    checkedPos
            ).getCollisionShape(
                    level,
                    checkedPos
            ).isEmpty()) {
                return null;
            }
        }

        return null;
    }

    @Nullable
    private static PouringContext resolvePouringContext(
            Level level,
            BlockPos faucetPos,
            BlockState faucetState,
            FoundryFaucetBlockEntity faucet
    ) {
        Direction facing =
                faucetState.getValue(
                        FoundryFaucetBlock.FACING
                );

        BlockPos tankPosition =
                faucetPos.relative(
                        facing.getOpposite()
                );

        if (!level.hasChunkAt(tankPosition)
                || !level.getBlockState(tankPosition)
                .is(ModBlocks.FOUNDRY_TANK.get())) {
            return null;
        }

        FoundryTankNetwork network =
                faucet.resolveOwnedNetworkForTank(
                        tankPosition
                );

        if (
                network == null
                        || !network.isActive()
        ) {
            return null;
        }

        network.ensureMoltenContentsMigrated();

        if (!hasMoltenReachedFaucetHeight(tankPosition, network)) {
            return null;
        }

        ResourceLocation outputMetal =
                faucet.pouringMetal != null
                        ? faucet.pouringMetal
                        : faucet.resolveOutputMetal(
                        tankPosition
                ).orElse(null);

        if (
                outputMetal == null
                        || network.getMoltenAmount(
                        outputMetal
                ) < TRANSFER_AMOUNT
        ) {
            return null;
        }

        BasinTarget target =
                findBasinTarget(
                        level,
                        faucetPos
                );

        if (target == null) {
            return null;
        }

        FoundryBasinBlockEntity basin =
                target.basin();

        if (
                basin.isFull()
                        || !basin.canAccept(
                        outputMetal,
                        TRANSFER_AMOUNT
                )
        ) {
            return null;
        }

        return new PouringContext(
                network,
                tankPosition.immutable(),
                basin,
                outputMetal
        );
    }

    public record BasinTarget(
            FoundryBasinBlockEntity basin,
            int distance
    ) {
    }

    private record PouringContext(
            FoundryTankNetwork network,
            BlockPos tankPos,
            FoundryBasinBlockEntity basin,
            ResourceLocation metal
    ) {
    }

    // =========================
    // POURING STATE
    // =========================

    public void startPouring(
            ResourceLocation metal
    ) {
        if (
                level == null
                        || level.isClientSide()
                        || metal == null
                        || !ModMoltenMetals.contains(
                        metal
                )
        ) {
            return;
        }

        clearControlJob();
        automaticPouring = false;
        pouringMetal =
                metal;

        setPouring(true);
    }

    public void startPouring() {
        if (
                level == null
                        || level.isClientSide()
        ) {
            return;
        }

        PouringContext context =
                resolvePouringContext(
                        level,
                        worldPosition,
                        getBlockState(),
                        this
                );

        if (context == null) {
            return;
        }

        clearControlJob();
        automaticPouring = false;
        pouringMetal =
                context.metal();

        setPouring(true);
    }

    private void clearControlJob() {
        if(controlJob!=null){FoundryControlAutomation.released(this);controlJob=null;setChanged();FoundryControlAutomation.changed(level);}
    }

    public void stopPouring() {
        setPouring(false);
    }

    public void setPouring(
            boolean pouring
    ) {
        if (this.pouring == pouring) {
            return;
        }

        this.pouring = pouring;

        if (!pouring) {
            clearControlJob();
            this.automaticPouring = false;
        }

        this.transferTimer = 0;
        this.streamAnimationTimer = 0;

        setChanged();
        syncToClient();
    }

    public boolean isPouring() {
        return pouring;
    }

    public boolean isDraining() {
        return !pouring
                && streamAnimationStep > 0;
    }

    public int getStreamAnimationStep() {
        return streamAnimationStep;
    }

    @Nullable
    public ResourceLocation getPouringMetal() {
        return pouringMetal;
    }

    // =========================
    // CLIENT SYNCHRONIZATION
    // =========================

    @Override
    public CompoundTag getUpdateTag(
            HolderLookup.Provider registries
    ) {
        CompoundTag tag =
                new CompoundTag();

        saveAdditional(
                tag,
                registries
        );

        // Jobs are server-only persistence; animation clients need only the existing visual state.
        tag.remove("ControlJob");
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    private void syncToClient() {
        if (
                level == null
                        || level.isClientSide()
        ) {
            return;
        }

        BlockState state =
                getBlockState();

        level.sendBlockUpdated(
                worldPosition,
                state,
                state,
                Block.UPDATE_CLIENTS
        );
    }

    // =========================
    // SAVE / LOAD
    // =========================

    @Override
    protected void saveAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.saveAdditional(
                tag,
                registries
        );

        if(controlJob!=null)tag.put("ControlJob",controlJob.save());

        tag.putBoolean(
                "Pouring",
                pouring
        );

        tag.putBoolean(
                "AutomaticPouring",
                automaticPouring
        );

        tag.putInt(
                "StreamAnimationStep",
                streamAnimationStep
        );

        if (selectedOutputMetal != null) {
            tag.putString(
                    "SelectedOutputMetal",
                    selectedOutputMetal.toString()
            );
        }

        if (pouringMetal != null) {
            tag.putString(
                    "PouringMetal",
                    pouringMetal.toString()
            );
        }
    }

    @Override
    protected void loadAdditional(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        super.loadAdditional(
                tag,
                registries
        );

        pouring =
                tag.getBoolean(
                        "Pouring"
                );

        automaticPouring =
                tag.getBoolean(
                        "AutomaticPouring"
                );

        controlJob=pouring&&tag.contains("ControlJob")?FoundryControlAutomation.Job.load(tag.getCompound("ControlJob")):null;
        if(pouring&&tag.contains("ControlJob")&&controlJob==null){pouring=false;automaticPouring=false;}

        transferTimer = 0;

        streamAnimationStep =
                Math.max(
                        0,
                        Math.min(
                                STREAM_ANIMATION_STEPS,
                                tag.getInt(
                                        "StreamAnimationStep"
                                )
                        )
                );

        streamAnimationTimer = 0;

        selectedOutputMetal =
                null;

        if (tag.contains("SelectedOutputMetal")) {
            selectedOutputMetal =
                    ResourceLocation.tryParse(
                            tag.getString(
                                    "SelectedOutputMetal"
                            )
                    );
        }

        if (
                selectedOutputMetal != null
                        && !ModMoltenMetals.contains(
                        selectedOutputMetal
                )
        ) {
            selectedOutputMetal = null;
        }

        pouringMetal =
                null;

        if (tag.contains("PouringMetal")) {
            pouringMetal =
                    ResourceLocation.tryParse(
                            tag.getString(
                                    "PouringMetal"
                            )
                    );
        }

        if (
                pouringMetal != null
                        && !ModMoltenMetals.contains(
                        pouringMetal
                )
        ) {
            pouringMetal = null;
        }

        if (
                pouringMetal == null
        ) {
            pouring = false;
            streamAnimationStep = 0;
        }

        if (!pouring) {
            controlJob = null;
            automaticPouring = false;
        }
    }
}