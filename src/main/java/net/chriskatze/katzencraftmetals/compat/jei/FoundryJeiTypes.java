package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.recipe.RecipeType;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.entity.FoundryBasinBlockEntity;
import net.chriskatze.katzencraftmetals.block.entity.FoundryControllerBlockEntity;
import net.chriskatze.katzencraftmetals.block.entity.FoundryTableBlockEntity;
import net.chriskatze.katzencraftmetals.fuel.FoundryFuelCatalog;
import net.chriskatze.katzencraftmetals.fuel.FoundryFuelDefinition;
import net.chriskatze.katzencraftmetals.metal.MetalCatalog;
import net.chriskatze.katzencraftmetals.metal.MetalDefinition;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyRecipe;
import net.chriskatze.katzencraftmetals.recipe.FoundryMeltingRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Shared JEI RecipeTypes and catalog-derived display records for Katzencraft Metals.
 */
public final class FoundryJeiTypes {

    public static final RecipeType<FoundryMeltingRecipe> MELTING =
            RecipeType.create(KatzencraftMetalsMod.MODID, "foundry_melting", FoundryMeltingRecipe.class);

    public static final RecipeType<FoundryMeltingRecipe> RECYCLING =
            RecipeType.create(KatzencraftMetalsMod.MODID, "foundry_recycling", FoundryMeltingRecipe.class);

    public static final RecipeType<FoundryAlloyRecipe> ALLOYING =
            RecipeType.create(KatzencraftMetalsMod.MODID, "foundry_alloying", FoundryAlloyRecipe.class);

    public static final RecipeType<FoundryCastingDisplay> CASTING =
            RecipeType.create(KatzencraftMetalsMod.MODID, "foundry_casting", FoundryCastingDisplay.class);

    public static final RecipeType<FoundryFuelDisplay> FUELS =
            RecipeType.create(KatzencraftMetalsMod.MODID, "foundry_fuels", FoundryFuelDisplay.class);

    public record FoundryCastingDisplay(
            ResourceLocation metalId,
            int moltenUnits,
            ItemStack output,
            ItemStack workstation,
            int coolingTicks
    ) {}

    public record FoundryFuelDisplay(ItemStack fuel, int burnTicks) {}

    private FoundryJeiTypes() {
    }

    public static int effectiveMeltingTicks(int baseTicks) {
        return FoundryControllerBlockEntity.effectiveMeltingTicks(baseTicks);
    }

    public static List<FoundryCastingDisplay> buildCastingDisplays() {
        List<FoundryCastingDisplay> displays = new ArrayList<>();
        ItemStack tableStack = new ItemStack(ModBlocks.FOUNDRY_TABLE.get());
        ItemStack basinStack = new ItemStack(ModBlocks.FOUNDRY_BASIN.get());

        for (MoltenMetalDefinition molten : ModMoltenMetals.values()) {
            MetalDefinition metalDef = MetalCatalog.get(molten.id()).orElse(null);

            ItemStack ingot = molten.createIngotResult();
            if (!ingot.isEmpty()) {
                int ingotCooling = metalDef != null
                        ? metalDef.ingotCoolingTime()
                        : FoundryBasinBlockEntity.MAX_COOLING_PROGRESS;
                displays.add(new FoundryCastingDisplay(
                        molten.id(),
                        FoundryTableBlockEntity.MOLTEN_PER_INGOT,
                        ingot,
                        tableStack.copy(),
                        ingotCooling
                ));
            }

            ItemStack block = molten.createCastResult();
            if (!block.isEmpty()) {
                int blockCooling = metalDef != null
                        ? metalDef.blockCoolingTime()
                        : FoundryBasinBlockEntity.MAX_COOLING_PROGRESS;
                displays.add(new FoundryCastingDisplay(
                        molten.id(),
                        FoundryBasinBlockEntity.REQUIRED_MOLTEN_AMOUNT,
                        block,
                        basinStack.copy(),
                        blockCooling
                ));
            }
        }
        return List.copyOf(displays);
    }

    public static List<FoundryFuelDisplay> buildFuelDisplays() {
        List<FoundryFuelDisplay> displays = new ArrayList<>();
        for (FoundryFuelDefinition def : FoundryFuelCatalog.values()) {
            BuiltInRegistries.ITEM.getOptional(def.item())
                    .filter(item -> item != Items.AIR)
                    .ifPresent(item -> displays.add(new FoundryFuelDisplay(new ItemStack(item), def.burnTime())));
        }
        return List.copyOf(displays);
    }
}
