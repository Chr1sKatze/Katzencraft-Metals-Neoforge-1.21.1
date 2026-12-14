package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyIngredient;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * JEI category displaying molten-to-molten Foundry alloying ratios and timing.
 */
public final class FoundryAlloyCategory implements IRecipeCategory<FoundryAlloyRecipe> {

    private static final int WIDTH = 174;
    private static final int HEIGHT = 54;

    private final IDrawable icon;
    private final IDrawableStatic emptyArrow;
    private final IDrawableAnimated animatedArrow;

    public FoundryAlloyCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.FOUNDRY_CONTROLLER.get()));
        this.emptyArrow = guiHelper.getRecipeArrow();
        this.animatedArrow = guiHelper.createAnimatedRecipeArrow(100);
    }

    @Override
    public RecipeType<FoundryAlloyRecipe> getRecipeType() {
        return FoundryJeiTypes.ALLOYING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.katzencraftmetals.category.alloying");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, FoundryAlloyRecipe recipe, IFocusGroup focuses) {
        List<FoundryAlloyIngredient> ingredients = recipe.ingredients();
        for (int i = 0; i < ingredients.size(); i++) {
            FoundryAlloyIngredient ing = ingredients.get(i);
            builder.addSlot(RecipeIngredientRole.INPUT, 10 + i * 20, 16)
                    .setStandardSlotBackground()
                    .addIngredient(
                            MoltenMetalIngredientType.TYPE,
                            new MoltenMetalStack(ing.metal(), ing.amount())
                    );
        }

        builder.addSlot(RecipeIngredientRole.OUTPUT, 140, 16)
                .setOutputSlotBackground()
                .addIngredient(
                        MoltenMetalIngredientType.TYPE,
                        new MoltenMetalStack(recipe.outputMetal(), recipe.outputAmount())
                );
    }

    @Override
    public void draw(FoundryAlloyRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        emptyArrow.draw(guiGraphics, 86, 16);
        animatedArrow.draw(guiGraphics, 86, 16);

        Font font = Minecraft.getInstance().font;
        int unitsPerOre = ModMoltenMetals.get(recipe.outputMetal())
                .map(MoltenMetalDefinition::unitsPerOre).orElse(6);
        String yieldText = MoltenMetalStack.formatOreAmount(recipe.outputAmount(), unitsPerOre);
        String timeText = MoltenMetalStack.formatTicks(recipe.processingTime());

        guiGraphics.drawString(font, yieldText, (WIDTH - font.width(yieldText)) / 2, 3, 0xFF404040, false);
        guiGraphics.drawString(font, timeText, 98 - font.width(timeText) / 2, 41, 0xFF606060, false);
    }
}
