package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.ingredients.IIngredientRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.MoltenIronAnimation;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.TooltipFlag;

import java.util.ArrayList;
import java.util.List;

/**
 * Renders animated 16x16 molten metal swatches and unit/density tooltips in JEI.
 */
public final class MoltenMetalIngredientRenderer implements IIngredientRenderer<MoltenMetalStack> {

    private static final int BORDER_DARK = 0xFF1A1B1D;
    private static final int BORDER_HIGHLIGHT = 0xFF3E4044;

    @Override
    public void render(GuiGraphics guiGraphics, MoltenMetalStack ingredient) {
        guiGraphics.fill(0, 0, 16, 16, BORDER_DARK);
        guiGraphics.fill(1, 1, 15, 2, BORDER_HIGHLIGHT);
        guiGraphics.fill(1, 1, 2, 15, BORDER_HIGHLIGHT);

        MoltenMetalDefinition def = ingredient.definition().orElse(null);
        if (def == null) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        long gameTime = mc.level != null ? mc.level.getGameTime() : System.currentTimeMillis() / 50L;
        MoltenIronAnimation.Frame frame = MoltenIronAnimation.getFrame(gameTime);

        guiGraphics.blit(
                def.animatedTexture(),
                1, 1,
                0.0f, frame.textureFrame() * 16.0f,
                14, 14,
                16, 16 * MoltenIronAnimation.TEXTURE_FRAME_COUNT
        );
    }

    @Override
    @SuppressWarnings("removal")
    public List<Component> getTooltip(MoltenMetalStack ingredient, TooltipFlag tooltipFlag) {
        List<Component> lines = new ArrayList<>();
        lines.add(ingredient.displayName().copy().withStyle(ChatFormatting.WHITE));
        lines.add(Component.literal(
                MoltenMetalStack.formatOreAmount(ingredient.amount(), ingredient.unitsPerOre())
        ).withStyle(ChatFormatting.GRAY));

        ingredient.definition().ifPresent(def -> lines.add(
                Component.translatable("jei.katzencraftmetals.tooltip.density", def.density())
                        .withStyle(ChatFormatting.DARK_GRAY)
        ));
        return lines;
    }
}
