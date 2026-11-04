package net.chriskatze.katzencraftmetals.screen;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** Native Controller quantity artwork and bevel, shared without rescaling. */
final class FoundryQuantityDrawing {
    private FoundryQuantityDrawing() { }
    static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/gui/"+name+".png");
    }
    static void button(GuiGraphics graphics, ResourceLocation normalTexture, ResourceLocation hoverTexture,
                       int x, int y, int width, int height, boolean enabled, boolean hovered) {
        ResourceLocation texture = hovered && enabled ? hoverTexture : normalTexture;

        int left = x;
        int top = y;

        graphics.blit(
                texture,
                left,
                top,
                0.0f,
                0.0f,
                width,
                height,
                width,
                height
        );

        if (!enabled) {
            graphics.fill(
                    left + 1,
                    top + 1,
                    left + width - 1,
                    top + height - 1,
                    0x66000000
            );
        }
        FoundryControllerUiDrawing.drawControlFrame(graphics, left, top, width, height,
                enabled, hovered && enabled, false, false);
    }
    static void field(GuiGraphics g,int x,int y,boolean enabled,boolean hovered) {
        int width=FoundryControllerUiLayout.QUANTITY_EDITBAR_WIDTH;
        int height=FoundryControllerUiLayout.QUANTITY_EDITBAR_HEIGHT;
        g.blit(texture("foundry_controller_alloy_editbar"),x,y,0,0,width,height,width,height);
        FoundryControllerUiDrawing.drawControlFrame(g,x,y,width,height,enabled,hovered,false,true);
    }
    /** Wider field retains native borders; only the plain center is stretched. */
    static void field(GuiGraphics g,int x,int y,int width,boolean enabled,boolean hovered) {
        int nativeWidth=FoundryControllerUiLayout.QUANTITY_EDITBAR_WIDTH;
        int height=FoundryControllerUiLayout.QUANTITY_EDITBAR_HEIGHT;
        g.blit(texture("foundry_controller_alloy_editbar"),x,y,0,0,2,height,nativeWidth,height);
        g.blit(texture("foundry_controller_alloy_editbar"),x+2,y,width-4,height,
                2,0,nativeWidth-4,height,nativeWidth,height);
        g.blit(texture("foundry_controller_alloy_editbar"),x+width-2,y,nativeWidth-2,0,2,height,nativeWidth,height);
        if(!enabled)g.fill(x+2,y+2,x+width-2,y+height-2,0x66000000);
        FoundryControllerUiDrawing.drawControlFrame(g,x,y,width,height,enabled,hovered&&enabled,false,true);
    }
    static void step(GuiGraphics g, int x, int y, boolean plus, boolean hovered) {
        step(g,x,y,plus,true,hovered);
    }
    static void step(GuiGraphics g,int x,int y,boolean plus,boolean enabled,boolean hovered) {
        String name="foundry_controller_"+(plus?"plus":"minus")+"_button";
        button(g,texture(name),texture(name+"_hover"),x,y,
                FoundryControllerUiLayout.QUANTITY_MINUS_WIDTH,
                FoundryControllerUiLayout.QUANTITY_BUTTON_HEIGHT,enabled,hovered);
    }
}
