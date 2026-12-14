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
 * JEI category displaying item -> molten metal melting recipes in the Foundry.
 */
public final class FoundryMeltingCategory implements IRecipeCategory<FoundryMeltingRecipe> {

    private static final int WIDTH = 156;
    private static final int HEIGHT = 48;

    private final IDrawable icon;
    private final IDrawableStatic emptyArrow;
    private final IDrawableAnimated animatedArrow;

    public FoundryMeltingCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.FOUNDRY_CONTROLLER.get()));
        this.emptyArrow = guiHelper.getRecipeArrow();
        this.animatedArrow = guiHelper.createAnimatedRecipeArrow(FoundryJeiTypes.effectiveMeltingTicks(FoundryMeltingRecipe.DEFAULT_PROCESSING_TIME));
    }

    @Override
    public RecipeType<FoundryMeltingRecipe> getRecipeType() {
        return FoundryJeiTypes.MELTING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.katzencraftmetals.category.melting");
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
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 15)
                .setStandardSlotBackground()
                .addIngredients(recipe.ingredient());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 120, 15)
                .setOutputSlotBackground()
                .addIngredient(
                        MoltenMetalIngredientType.TYPE,
                        new MoltenMetalStack(recipe.moltenMetal(), recipe.moltenAmount())
                );
    }

    @Override
    public void draw(FoundryMeltingRecipe recipe, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        emptyArrow.draw(guiGraphics, 62, 15);
        animatedArrow.draw(guiGraphics, 62, 15);

        Font font = Minecraft.getInstance().font;
        int unitsPerOre = ModMoltenMetals.get(recipe.moltenMetal())
                .map(MoltenMetalDefinition::unitsPerOre).orElse(6);
        String yieldText = MoltenMetalStack.formatOreAmount(recipe.moltenAmount(), unitsPerOre);
        String timeText = MoltenMetalStack.formatTicks(FoundryJeiTypes.effectiveMeltingTicks(recipe.processingTime()));

        guiGraphics.drawString(font, yieldText, (WIDTH - font.width(yieldText)) / 2, 3, 0xFF404040, false);
        guiGraphics.drawString(font, timeText, 74 - font.width(timeText) / 2, 37, 0xFF606060, false);
    }
}
