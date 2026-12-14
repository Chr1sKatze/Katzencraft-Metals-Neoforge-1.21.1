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
import net.chriskatze.katzencraftmetals.recipe.FoundryMeltingRecipe;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category displaying durability-scaled Foundry recycling recipes for tools and armor.
 */
public final class FoundryRecyclingCategory implements IRecipeCategory<FoundryMeltingRecipe> {

    private static final int WIDTH = 168;
    private static final int HEIGHT = 58;

    private final IDrawable icon;
    private final IDrawableStatic emptyArrow;
    private final IDrawableAnimated animatedArrow;

    public FoundryRecyclingCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.FOUNDRY_TANK.get()));
        this.emptyArrow = guiHelper.getRecipeArrow();
        this.animatedArrow = guiHelper.createAnimatedRecipeArrow(FoundryJeiTypes.effectiveMeltingTicks(FoundryMeltingRecipe.DEFAULT_PROCESSING_TIME));
    }

    @Override
    public RecipeType<FoundryMeltingRecipe> getRecipeType() {
        return FoundryJeiTypes.RECYCLING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.katzencraftmetals.category.recycling");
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
    public void setRecipe(IRecipeLayoutBuilder builder, FoundryMeltingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 16)
                .setStandardSlotBackground()
                .addIngredients(recipe.ingredient());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 132, 16)
                .setOutputSlotBackground()
                .addIngredient(
                        MoltenMetalIngredientType.TYPE,
                        new MoltenMetalStack(recipe.moltenMetal(), recipe.moltenAmount())
                );
    }

    @Override
    public void draw(FoundryMeltingRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        emptyArrow.draw(guiGraphics, 66, 16);
        animatedArrow.draw(guiGraphics, 66, 16);

        Font font = Minecraft.getInstance().font;
        String timeText = MoltenMetalStack.formatTicks(FoundryJeiTypes.effectiveMeltingTicks(recipe.processingTime()));
        guiGraphics.drawString(font, timeText, 78 - font.width(timeText) / 2, 4, 0xFF606060, false);

        int unitsPerOre = ModMoltenMetals.get(recipe.moltenMetal())
                .map(MoltenMetalDefinition::unitsPerOre).orElse(6);
        int maxOre = Math.max(1, recipe.moltenAmount() / Math.max(1, unitsPerOre));
        int minOre = recipe.recycling().map(FoundryMeltingRecipe.Recovery::minimumOre).orElse(maxOre);
        Component rangeText = Component.translatable("jei.katzencraftmetals.tooltip.durability_scaled", minOre, maxOre);
        guiGraphics.drawString(font, rangeText, (WIDTH - font.width(rangeText)) / 2, 45, 0xFF404040, false);
    }
}
