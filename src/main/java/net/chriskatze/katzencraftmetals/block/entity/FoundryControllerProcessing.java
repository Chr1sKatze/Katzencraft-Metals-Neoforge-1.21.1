package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.recipe.FoundryMeltingRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;

/**
 * Recipe progress and output-selection behavior for one Foundry Controller.
 */
final class FoundryControllerProcessing {

    static final int STATUS_READY = 0;
    static final int STATUS_NO_TANKS = 1;
    static final int STATUS_TANK_FULL = 2;
    static final int STATUS_MISSING_FUEL = 3;
    static final int STATUS_MELTING = 4;
    static final int STATUS_ALLOYING = 5;

    private static final int BASE_SPEED_PERCENT = 100;
    private static final int PROCESSING_SPEED_PERCENT = 175;

    private final FoundryControllerBlockEntity controller;

    private final FoundryMeltingJobState job =
            new FoundryMeltingJobState();

    private long lastLegacyFuelMigrationStructure = Long.MIN_VALUE;

    FoundryControllerProcessing(
            FoundryControllerBlockEntity controller
    ) {
        this.controller = controller;
    }

    boolean canMelt(
            ItemStack stack
    ) {
        return FoundryMeltingRecipes.canMelt(
                controller.getLevel(),
                stack
        );
    }

    @Nullable
    ResourceLocation getSelectedOutputMetal() {
        return FoundryOutputSelection.get(
                job
        );
    }

    boolean setSelectedOutputMetal(
            ResourceLocation metal
    ) {
        return FoundryOutputSelection.set(
                controller,
                job,
                metal
        );
    }

    @Nullable
    ResourceLocation getSelectedOutputMetalOrDefault(
            FoundryTankNetwork network
    ) {
        return FoundryOutputSelection.getOrDefault(
                controller,
                job,
                network
        );
    }

    private void normalizeSelectedOutputMetal(
            FoundryTankNetwork network
    ) {
        if (
                FoundryOutputSelection.normalize(
                        controller,
                        job,
                        network
                )
        ) {
            controller.setChanged();
        }
    }

    void tick(
            Level level,
            BlockPos pos
    ) {
        if (level.isClientSide()) {
            return;
        }

        FoundryControllerFuelSystem fuel =
                controller.getFuelSystem();

        /*
         * Existing burn time keeps ticking down even if melting cannot currently
         * continue. Starting a new burn cycle still only happens later after a
         * valid input and enough tank space have been found.
         */
        fuel.tickBurnTime();

        if (!controller.ensureTankNetwork()) {
            job.statusCode = STATUS_NO_TANKS;
            clearActiveRecipe();
            return;
        }

        FoundryTankNetwork network =
                controller.getOwnedTankNetwork();

        if (network == null) {
            job.statusCode = STATUS_NO_TANKS;
            clearActiveRecipe();
            return;
        }

        network.ensureMoltenContentsMigrated();
        normalizeSelectedOutputMetal(network);

        if (lastLegacyFuelMigrationStructure != network.getStructureRevision()
                || level.getGameTime() % 200L == 0L) {
            lastLegacyFuelMigrationStructure = network.getStructureRevision();
            controller.getFuelSystem()
                    .migrateNearbyLegacyFuelChambers(network);
        }

        int inputSlot =
                findNextInputSlot();

        if (inputSlot < 0) {
            job.statusCode = STATUS_READY;
            clearActiveRecipe();
            return;
        }

        ItemStack inputStack =
                controller.getInputInventory()
                        .getItem(inputSlot);

        Optional<FoundryMeltingRecipe> recipeOptional =
                FoundryMeltingRecipes.find(
                        controller.getLevel(),
                        inputStack
                );

        if (recipeOptional.isEmpty()) {
            job.statusCode = STATUS_READY;
            clearActiveRecipe();
            return;
        }

        FoundryMeltingRecipe recipe =
                recipeOptional.get();

        selectActiveRecipe(
                inputSlot,
                recipe,
                inputStack
        );

        if (
                !network.canAccept(
                        recipe.moltenMetal(),
                        recipe.moltenAmount()
                )
        ) {
            job.statusCode = STATUS_TANK_FULL;
            return;
        }

        if (!fuel.isBurning()) {
            if (!fuel.hasAvailableFuel()) {
                job.statusCode = STATUS_MISSING_FUEL;
                clearActiveRecipe();
                return;
            }

            if (!fuel.tryStartBurnCycle()) {
                job.statusCode = STATUS_MISSING_FUEL;
                clearActiveRecipe();
                return;
            }
        }

        job.statusCode = STATUS_MELTING;
        job.progress++;

        if (job.progress >= job.maxProgress) {
            finishMelting(
                    network,
                    inputSlot,
                    recipe
            );
        }

        controller.markDataDirty();
    }

    private int findNextInputSlot() {
        for (
                int slot = 0;
                slot < controller.getUnlockedInputSlotCount();
                slot++
        ) {
            ItemStack stack =
                    controller.getInputInventory()
                            .getItem(slot);

            if (
                    !stack.isEmpty()
                            && FoundryMeltingRecipes.canMelt(
                            controller.getLevel(),
                            stack
                    )
            ) {
                return slot;
            }
        }

        return -1;
    }

    private boolean matchesActiveRecipe(
            int inputSlot,
            FoundryMeltingRecipe recipe,
            ItemStack inputStack
    ) {
        return job.matches(
                inputSlot,
                recipe,
                getProcessingTime(
                        recipe.processingTime()
                ), inputStack
        );
    }

    private void selectActiveRecipe(
            int inputSlot,
            FoundryMeltingRecipe recipe,
            ItemStack inputStack
    ) {
        if (job.select(
                inputSlot,
                recipe,
                getProcessingTime(
                        recipe.processingTime()
                ), inputStack
        )) {
            controller.setChanged();
        }
    }

    static int getProcessingTime(
            int baseTicks
    ) {
        int speedPercent = PROCESSING_SPEED_PERCENT;

        long scaledProcessingTime =
                (long) baseTicks
                        * BASE_SPEED_PERCENT;

        // Permanent full-speed operation: ceil(base ticks / 1.75).
        return Math.max(
                1,
                (int) (
                        (
                                scaledProcessingTime
                                        + speedPercent
                                        - 1L
                        )
                                / speedPercent
                )
        );
    }

    private void clearActiveRecipe() {
        if (job.clearActiveRecipe()) {
            controller.setChanged();
        }
    }

    private void finishMelting(
            FoundryTankNetwork network,
            int expectedInputSlot,
            FoundryMeltingRecipe expectedRecipe
    ) {
        if (
                !controller.isInputSlotUnlocked(
                        expectedInputSlot
                )
        ) {
            clearActiveRecipe();
            return;
        }

        ItemStack inputStack =
                controller.getInputInventory()
                        .getItem(expectedInputSlot);

        Optional<FoundryMeltingRecipe> currentRecipeOptional =
                FoundryMeltingRecipes.find(
                        controller.getLevel(),
                        inputStack
                );

        if (currentRecipeOptional.isEmpty()) {
            clearActiveRecipe();
            return;
        }

        FoundryMeltingRecipe currentRecipe =
                currentRecipeOptional.get();

        if (
                !matchesActiveRecipe(
                        expectedInputSlot,
                        currentRecipe,
                        inputStack
                )
                        || !FoundryMeltingRecipes.sameResult(
                        expectedRecipe,
                        currentRecipe
                )
        ) {
            selectActiveRecipe(
                    expectedInputSlot,
                    currentRecipe,
                    inputStack
            );
            return;
        }

        if (controller.getLevel() == null || !commitMelting(network, inputStack, currentRecipe)) return;

        if (job.selectedOutputMetal == null) {
            job.selectedOutputMetal =
                    currentRecipe.moltenMetal();
        }

        job.progress = 0;


        controller.getInputInventory()
                .setChanged();

        controller.setChanged();
    }

    /** Called only after active input/component validation, on the server thread. */
    static boolean commitMelting(FoundryTankNetwork network, ItemStack input, FoundryMeltingRecipe recipe) {
        if (input.isEmpty() || !network.canAccept(recipe.moltenMetal(), recipe.moltenAmount())) return false;
        int inserted = network.insert(recipe.moltenMetal(), recipe.moltenAmount());
        if (inserted != recipe.moltenAmount()) {
            // Defensive rollback: a failed completion must never leave unconsumed metal behind.
            if (inserted > 0) network.extract(recipe.moltenMetal(), inserted);
            return false;
        }
        input.shrink(1);
        return true;
    }

    int getProgress() {
        return job.progress;
    }

    int getMaxProgress() {
        return job.maxProgress;
    }

    void setProgressFromMenuData(
            int value
    ) {
        job.setProgressFromMenuData(
                value
        );
    }

    void setMaxProgressFromMenuData(
            int value
    ) {
        job.setMaxProgressFromMenuData(
                value
        );
    }

    @Nullable
    ResourceLocation getActiveMoltenMetal() {
        return job.activeMoltenMetal;
    }

    int getActiveMoltenAmount() {
        return job.activeMoltenAmount;
    }

    int getActiveInputSlot() {
        return job.activeInputSlot;
    }

    int getStatusCode() {
        return job.statusCode;
    }

    void save(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        job.save(
                tag,
                registries
        );
    }

    void load(
            CompoundTag tag,
            HolderLookup.Provider registries
    ) {
        job.load(
                tag,
                registries
        );
    }
}
