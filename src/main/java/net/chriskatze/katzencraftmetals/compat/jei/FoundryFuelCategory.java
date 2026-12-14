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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * JEI category displaying valid Foundry Controller fuels and their burn durations.
 */
public final class FoundryFuelCategory implements IRecipeCategory<FoundryJeiTypes.FoundryFuelDisplay> {

    private static final int WIDTH = 148;
    private static final int HEIGHT = 42;

    private final IDrawable icon;
    private final IDrawableStatic emptyFlame;
    private final IDrawableAnimated animatedFlame;

    public FoundryFuelCategory(IGuiHelper guiHelper) {
        this.icon = guiHelper.createDrawableItemStack(new ItemStack(Items.COAL));
        this.emptyFlame = guiHelper.getRecipeFlameEmpty();
        this.animatedFlame = guiHelper.createAnimatedRecipeFlame(200);
    }

    @Override
    public RecipeType<FoundryJeiTypes.FoundryFuelDisplay> getRecipeType() {
        return FoundryJeiTypes.FUELS;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("jei.katzencraftmetals.category.fuels");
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
    public void setRecipe(IRecipeLayoutBuilder builder, FoundryJeiTypes.FoundryFuelDisplay display, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 14, 13)
                .setStandardSlotBackground()
                .addItemStack(display.fuel());
    }

    @Override
    public void draw(FoundryJeiTypes.FoundryFuelDisplay display, IRecipeSlotsView recipeSlotsView,
                     GuiGraphics guiGraphics, double mouseX, double mouseY) {
        emptyFlame.draw(guiGraphics, 40, 14);
        animatedFlame.draw(guiGraphics, 40, 14);

        Font font = Minecraft.getInstance().font;
        String burnText = MoltenMetalStack.formatTicks(display.burnTicks());
        guiGraphics.drawString(font, burnText, 64, 17, 0xFF404040, false);
    }
}
