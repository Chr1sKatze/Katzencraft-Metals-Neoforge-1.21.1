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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * JEI category displaying Foundry Table (ingot) and Foundry Basin (block) casting recipes.
 */
public final class FoundryCastingCategory implements IRecipeCategory<FoundryJeiTypes.FoundryCastingDisplay> {

    private static final int WIDTH = 162;
    private static final int HEIGHT = 54;

    private final IDrawable icon;
    private final IDrawableStatic emptyArrow;
    private final IDrawableAnimated animatedArrow;

    public FoundryCastingCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(ModBlocks.FOUNDRY_TABLE.get()));
        this.emptyArrow = guiHelper.getRecipeArrow();
        this.animatedArrow = guiHelper.createAnimatedRecipeArrow(100);
    }

    @Override
    public RecipeType<FoundryJeiTypes.FoundryCastingDisplay> getRecipeType() {
        return FoundryJeiTypes.CASTING;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.katzencraftmetals.category.casting");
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
    public void setRecipe(IRecipeLayoutBuilder builder, FoundryJeiTypes.FoundryCastingDisplay display, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 12, 16)
                .setStandardSlotBackground()
                .addIngredient(
                        MoltenMetalIngredientType.TYPE,
                        new MoltenMetalStack(display.metalId(), display.moltenUnits())
                );

        builder.addSlot(RecipeIngredientRole.CATALYST, 68, 16)
                .setStandardSlotBackground()
                .addItemStack(display.workstation());

        builder.addSlot(RecipeIngredientRole.OUTPUT, 132, 16)
                .setOutputSlotBackground()
                .addItemStack(display.output());
    }

    @Override
    public void draw(FoundryJeiTypes.FoundryCastingDisplay display, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        emptyArrow.draw(guiGraphics, 36, 16);
        animatedArrow.draw(guiGraphics, 36, 16);
        emptyArrow.draw(guiGraphics, 94, 16);
        animatedArrow.draw(guiGraphics, 94, 16);

        Font font = Minecraft.getInstance().font;
        int unitsPerOre = ModMoltenMetals.get(display.metalId())
                .map(MoltenMetalDefinition::unitsPerOre).orElse(6);
        String costText = MoltenMetalStack.formatOreAmount(display.moltenUnits(), unitsPerOre);
        String coolText = MoltenMetalStack.formatTicks(display.coolingTicks());

        guiGraphics.drawString(font, costText, (WIDTH - font.width(costText)) / 2, 3, 0xFF404040, false);
        guiGraphics.drawString(font, coolText, (WIDTH - font.width(coolText)) / 2, 41, 0xFF606060, false);
    }
}
