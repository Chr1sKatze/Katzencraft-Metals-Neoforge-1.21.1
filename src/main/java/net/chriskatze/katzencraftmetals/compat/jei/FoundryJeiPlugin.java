package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyRecipe;
import net.chriskatze.katzencraftmetals.recipe.FoundryMeltingRecipe;
import net.chriskatze.katzencraftmetals.recipe.ModRecipes;
import net.chriskatze.katzencraftmetals.screen.FoundryControllerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Optional JEI integration plugin for Katzencraft Metals.
 */
@JeiPlugin
public final class FoundryJeiPlugin implements IModPlugin {

    private static final ResourceLocation UID =
            ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "jei_plugin");

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerIngredients(IModIngredientRegistration registration) {
        List<MoltenMetalStack> metals = ModMoltenMetals.values().stream()
                .map(def -> new MoltenMetalStack(def.id(), def.unitsPerOre()))
                .toList();

        registration.register(
                MoltenMetalIngredientType.TYPE,
                metals,
                new MoltenMetalIngredientHelper(),
                new MoltenMetalIngredientRenderer(),
                MoltenMetalStack.CODEC
        );
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new FoundryMeltingCategory(guiHelper),
                new FoundryRecyclingCategory(guiHelper),
                new FoundryAlloyCategory(guiHelper),
                new FoundryCastingCategory(guiHelper),
                new FoundryFuelCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            RecipeManager recipeManager = mc.level.getRecipeManager();

            List<FoundryMeltingRecipe> melting = new ArrayList<>();
            List<FoundryMeltingRecipe> recycling = new ArrayList<>();
            for (RecipeHolder<FoundryMeltingRecipe> holder :
                    recipeManager.getAllRecipesFor(ModRecipes.FOUNDRY_MELTING_TYPE.get())) {
                FoundryMeltingRecipe recipe = holder.value();
                if (recipe.recycling().isPresent()) {
                    recycling.add(recipe);
                } else {
                    melting.add(recipe);
                }
            }

            List<FoundryAlloyRecipe> alloys = recipeManager.getAllRecipesFor(ModRecipes.FOUNDRY_ALLOY_TYPE.get())
                    .stream()
                    .map(RecipeHolder::value)
                    .toList();

            registration.addRecipes(FoundryJeiTypes.MELTING, melting);
            registration.addRecipes(FoundryJeiTypes.RECYCLING, recycling);
            registration.addRecipes(FoundryJeiTypes.ALLOYING, alloys);
        }

        registration.addRecipes(FoundryJeiTypes.CASTING, FoundryJeiTypes.buildCastingDisplays());
        registration.addRecipes(FoundryJeiTypes.FUELS, FoundryJeiTypes.buildFuelDisplays());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        ItemStack controller = new ItemStack(ModBlocks.FOUNDRY_CONTROLLER.get());
        ItemStack tank = new ItemStack(ModBlocks.FOUNDRY_TANK.get());
        ItemStack table = new ItemStack(ModBlocks.FOUNDRY_TABLE.get());
        ItemStack basin = new ItemStack(ModBlocks.FOUNDRY_BASIN.get());
        ItemStack faucet = new ItemStack(ModBlocks.FOUNDRY_FAUCET.get());

        registration.addRecipeCatalyst(controller, FoundryJeiTypes.MELTING);
        registration.addRecipeCatalyst(tank, FoundryJeiTypes.MELTING);

        registration.addRecipeCatalyst(controller, FoundryJeiTypes.RECYCLING);
        registration.addRecipeCatalyst(tank, FoundryJeiTypes.RECYCLING);

        registration.addRecipeCatalyst(controller, FoundryJeiTypes.ALLOYING);
        registration.addRecipeCatalyst(tank, FoundryJeiTypes.ALLOYING);

        registration.addRecipeCatalyst(table, FoundryJeiTypes.CASTING);
        registration.addRecipeCatalyst(basin, FoundryJeiTypes.CASTING);
        registration.addRecipeCatalyst(faucet, FoundryJeiTypes.CASTING);

        registration.addRecipeCatalyst(controller, FoundryJeiTypes.FUELS);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addRecipeClickArea(
                FoundryControllerScreen.class,
                10, 25, 21, 74,
                FoundryJeiTypes.MELTING,
                FoundryJeiTypes.RECYCLING,
                FoundryJeiTypes.ALLOYING,
                FoundryJeiTypes.FUELS
        );
    }
}
