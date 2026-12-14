package net.chriskatze.katzencraftmetals.screen;

import net.chriskatze.katzencraftmetals.block.entity.FoundryControlSettings;
import net.chriskatze.katzencraftmetals.menu.FoundryControlMenu;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import java.util.List;
import java.util.function.BooleanSupplier;

/** Faucet Lock's exact presentation plus a native-size control footer. */
public final class FoundryControlScreen extends FoundryMetalCardsScreen<FoundryControlMenu> {
    private Quantity reserve, limit;
    private Button full, complete, autoOff, together;
    private int reserveWidth;
    private static final int GRID_SIZE=17, GRID_STRIDE=19, PENDING_TIMEOUT_TICKS=30;
    private static ResourceLocation texture(String name) { return FoundryQuantityDrawing.texture(name); }
    private net.minecraft.network.chat.MutableComponent text(String key) {
        return key.startsWith("reserved")?Component.literal("Reserved"):Component.translatable("gui.katzencraftmetals.control."+key);
    }
    private final class ControlButton extends Button {
        private final BooleanSupplier selected;
        private final ResourceLocation off, on;
        private final String placeholder;
        private final boolean hasOff, hasOn;
        ControlButton(int x, int width, String key, String placeholder, BooleanSupplier selected, OnPress action) {
            super(leftPos+x, footerTop()+2, width, width==11?15:GRID_SIZE, text(key), action, DEFAULT_NARRATION);
            this.selected=selected;
            this.placeholder=placeholder;
            off=texture("foundry_control_"+key+"_off");
            on=texture("foundry_control_"+key+"_on");
            hasOff=minecraft.getResourceManager().getResource(off).isPresent();
            hasOn=minecraft.getResourceManager().getResource(on).isPresent();
            setTooltip(Tooltip.create(text(key)));
        }
        @Override public void renderWidget(GuiGraphics g, int mx, int my, float partial) {
            boolean enabled=active, checked=selected.getAsBoolean();
            if(width==11) {
                FoundryQuantityDrawing.step(g,getX(),getY(),placeholder.equals("+"),enabled,isHoveredOrFocused());
                return;
            }
            g.fill(getX(),getY(),getX()+width,getY()+height,checked&&enabled?0xFF4C5668:0xFF353535);
            FoundryControllerUiDrawing.drawControlFrame(g,getX(),getY(),width,height,enabled,isHoveredOrFocused(),false,false);
            ResourceLocation icon=checked?on:off;
            if(checked?hasOn:hasOff)
                {g.blit(icon,getX()+2,getY()+2,0,0,13,13,13,13);
                if(!enabled)g.fill(getX()+2,getY()+2,getX()+15,getY()+15,0x66000000);}
            else g.drawCenteredString(font,placeholder,getX()+width/2,getY()+5,enabled?(checked?0xFFFFBD65:0xFFBBBBBB):0xFF666666);
        }
    }

    public FoundryControlScreen(FoundryControlMenu menu, Inventory inventory, Component title) { super(menu,inventory,title); }
    @Override protected Component cardTitle() { return Component.literal(menu.lever()?"FOUNDRY LEVER":"FOUNDRY BUTTON"); }
    @Override protected List<MoltenMetalDefinition> metals() {
        return menu.choices().stream().filter(id->id>=2).map(id->ModMoltenMetals.bySyncId(id-2).orElseThrow()).toList();
    }
    @Override protected boolean automaticSelected() { return menu.selected()==0; }
    @Override protected boolean metalSelected(MoltenMetalDefinition metal) { return false; }
    @Override protected int getTotalRows() { return menu.choices().size(); }
    @Override protected int footerHeight() { return 46; }
    @Override protected boolean isRowSelected(int row) { return menu.selected()==menu.choices().get(row); }
    @Override protected boolean rowAvailable(int row) { return menu.available(menu.choices().get(row)); }
    @Override protected void selectRow(int row) { if(rowAvailable(row))sendButton(menu.choices().get(row)); }
    @Override protected void renderCardContent(GuiGraphics g,int x,int y,int row) {
        int id=menu.choices().get(row);
        if(id<2) {
            Component label=text(id==0?"unassigned":"all");
            FoundryControllerMetalsRenderer.drawScaledListText(g,label,
                    x+Math.round((86-font.width(label)*FoundryControllerMetalsRenderer.LIST_TEXT_SCALE)/2),y+7,
                    rowAvailable(row)?FoundryControllerUiDrawing.TEXT:0xFF777777);
        } else renderMetalRow(g,x,y,row-2);
        if(!rowAvailable(row))g.fill(x+3,y+2,x+85,y+18,0x44000000);
    }
    @Override protected void renderRowTooltip(GuiGraphics g,int x,int y) {
        int visibleRow=getClickedRow(x,y);
        if(visibleRow<0)return;
        int row=scrollOffset+visibleRow;
        if(row>=0&&row<getTotalRows()) {
            int id=menu.choices().get(row);
            Component label=id<2?text(id==0?"unassigned":"all"):
                    Component.literal(FoundryControllerMetalsRenderer.displayName(ModMoltenMetals.bySyncId(id-2).orElseThrow().id()));
            g.renderTooltip(font,label,x,y);
        }
    }
    /** Both editors use the Controller field/buttons; only value source and validated menu ID differ. */
    private final class Quantity {
        final boolean pourLimit;
        final FoundryQuantityEditBox editor;
        final Button minus,plus;
        int x,y;
        Integer pending;
        Integer pendingRevision;
        int pendingTicks;
        boolean syncing;
        final FoundryControlQuantityInput input=new FoundryControlQuantityInput();
        Quantity(boolean pourLimit) {
            this.pourLimit=pourLimit;
            String key=pourLimit?"limit":"reserve";
            editor=new FoundryQuantityEditBox(font,0,0,reserveWidth,10,text(key));
            editor.setCentered(true);editor.setDimWhenDisabled(true);
            editor.setMaxLength(12); // Non-editing countdown may contain an exact fractional sixth.
            editor.setFilter(value->syncing||value.isEmpty()||value.matches("[0-9]{1,3}"));
            Tooltip tooltip=Tooltip.create(Component.literal(pourLimit?"Set pour amount until deactivation":"minimum ore amount to reserve"));
            editor.setTooltip(tooltip);
            editor.setResponder(value->{
                var changed=input.changed(value);
                if(!syncing&&editor.active&&enabled()&&changed.isPresent()) {
                    int amount=changed.getAsInt();pending=pourLimit?amount*6:amount;pendingTicks=0;
                    if(pourLimit)expectEdit();
                    sendButton((pourLimit?FoundryControlMenu.LIMIT_BASE:FoundryControlMenu.RESERVE_BASE)+amount);
                    updateAvailability();
                }
            });
            addRenderableWidget(editor);
            minus=addRenderableWidget(new ControlButton(0,11,key,"−",()->false,b->adjust(-1)));
            plus=addRenderableWidget(new ControlButton(0,11,key,"+",()->false,b->adjust(1)));
            minus.setTooltip(tooltip);plus.setTooltip(tooltip);
            sync();
        }
        boolean enabled(){return menu.canEdit(pourLimit?FoundryControlMenu.LIMIT_BASE:FoundryControlMenu.RESERVE_BASE);}
        void tickPending() {
            if (pending != null && ++pendingTicks >= PENDING_TIMEOUT_TICKS) {
                pending = null; pendingRevision = null; pendingTicks = 0;
            }
        }
        void availability() {
            boolean enabled=enabled();
            editor.active=enabled;editor.setEditable(enabled);minus.active=enabled;plus.active=enabled;
            if(!enabled) {
                // Context changes must not commit an empty draft or send a disabled edit.
                editor.setFocused(false);if(getFocused()==editor)setFocused(null);
                pending=null;pendingRevision=null;pendingTicks=0;
            }
        }
        void expectEdit(){pendingRevision=((pendingRevision==null?menu.limitEditRevision():pendingRevision)+1)&32767;}
        int current(){return pourLimit?menu.pourRemaining():menu.reserve();}
        void value(String value){syncing=true;input.displayed(value);try{editor.setValue(value);}finally{syncing=false;}}
        void sync() {
            if(pourLimit&&pendingRevision!=null&&((menu.limitEditRevision()-pendingRevision)&32767)<16384) {pending=null;pendingRevision=null;pendingTicks=0;}
            if(!pourLimit&&pending!=null&&pending==current()){pending=null;pendingTicks=0;}
            if(editor.isFocused()||pending!=null)return;
            int amount=current();
            String value;
            if(!pourLimit)value=Integer.toString(amount);
            else if(amount<0)value="∞";
            else if(amount%6==0)value=Integer.toString(amount/6);
            else value=amount/6+"+"+amount%6+"/6";
            if(!editor.getValue().equals(value))value(value);
        }
        void adjust(int delta) {
            if(!enabled())return;
            int next=FoundryControlQuantityInput.adjusted(editor.isFocused()?editor.getValue():null,
                    pending==null?current():pending,pourLimit,delta);
            // Explicit button edits replace the allowance; synchronization never resets it.
            pending=pourLimit?(next<0?-1:next*6):next;pendingTicks=0;
            if(pourLimit)expectEdit();
            if(pourLimit&&next<0)sendButton(FoundryControlMenu.UNLIMITED);
            else sendButton((pourLimit?FoundryControlMenu.LIMIT_BASE:FoundryControlMenu.RESERVE_BASE)+next);
            value(next<0?"∞":Integer.toString(next));
            updateAvailability();
        }
        boolean contains(double mx,double my){return mx>=x&&mx<x+reserveWidth&&my>=y&&my<y+15;}
        void blur() {
            if(!editor.isFocused())return;
            if(!enabled()){availability();return;}
            if(pourLimit&&editor.getValue().isEmpty()) {
                pending=-1;pendingTicks=0;expectEdit();sendButton(FoundryControlMenu.UNLIMITED);
                updateAvailability();
            }
            editor.setFocused(false);if(getFocused()==editor)setFocused(null);
            sync();
        }
        void focus(double mx,double my,int button) {
            if(!enabled())return;
            if(!editor.isFocused()) {
                int amount=pending==null?current():pending;
                value(pourLimit?(amount<0?"":Integer.toString((amount+5)/6)):Integer.toString(amount));
            }
            setFocused(editor);editor.setFocused(true);editor.mouseClicked(mx,my,button);
        }
        void draw(GuiGraphics g,int left,int top,int mx,int my) {
            x=left+13;y=top;
            minus.setX(left);minus.setY(y);plus.setX(x+reserveWidth+2);plus.setY(y);
            FoundryQuantityDrawing.field(g,x,y,reserveWidth,editor.active,contains(mx,my));
            // Keep native hit bounds on the field; center only the text, not the widget.
            editor.setX(x);editor.setY(y+4);
        }
    }
    @Override protected void init() {
        super.init();
        full=addRenderableWidget(new ControlButton(8,GRID_SIZE,"full","F",()->menu.flag(1),b->sendButton(FoundryControlMenu.FULL)));
        complete=addRenderableWidget(new ControlButton(27,GRID_SIZE,"complete","C",()->menu.flag(2),b->sendButton(FoundryControlMenu.COMPLETE)));
        autoOff=addRenderableWidget(new ControlButton(8,GRID_SIZE,"auto_off","O",()->menu.flag(4),b->sendButton(FoundryControlMenu.AUTO_OFF)));
        together=addRenderableWidget(new ControlButton(27,GRID_SIZE,"together","W",()->menu.flag(16),b->sendButton(FoundryControlMenu.TOGETHER)));
        autoOff.active=menu.lever();
        reserveWidth=FoundryControllerUiLayout.QUANTITY_EDITBAR_WIDTH+font.width("0");
        limit=new Quantity(true);reserve=new Quantity(false);updateAvailability();
    }
    private void updateAvailability() {
        if(limit==null||reserve==null)return;
        limit.sync();reserve.sync();
        full.active=menu.canEdit(FoundryControlMenu.FULL);
        complete.active=menu.canEdit(FoundryControlMenu.COMPLETE);
        together.active=menu.canEdit(FoundryControlMenu.TOGETHER);
        int remaining=limit.pending==null?menu.pourRemaining():limit.pending;
        autoOff.active=FoundryControlMenu.canEdit(FoundryControlMenu.AUTO_OFF,menu.selected(),menu.lever(),remaining);
        limit.availability();reserve.availability();
    }
    @Override protected void containerTick() {
        super.containerTick();
        if (limit != null) limit.tickPending();
        if (reserve != null) reserve.tickPending();
        updateAvailability();
    }
    @Override protected void renderFooter(GuiGraphics g,int mx,int my) {
        if(reserve==null)return;
        updateAvailability();
        int top=footerTop();
        drawInsetFrame(g,leftPos+2,top,44,44);
        drawInsetFrame(g,leftPos+48,top,60,44);
        int start=leftPos+6;
        full.setX(start);full.setY(top+4);
        complete.setX(start+GRID_STRIDE);complete.setY(top+4);
        autoOff.setX(start);autoOff.setY(top+4+GRID_STRIDE);
        together.setX(start+GRID_STRIDE);together.setY(top+4+GRID_STRIDE);
        int rowWidth=11+2+reserveWidth+2+11;
        int rowLeft=leftPos+48+(60-rowWidth)/2;
        limit.draw(g,rowLeft,top+5,mx,my);
        reserve.draw(g,rowLeft,top+24,mx,my);
    }
    @Override public boolean mouseClicked(double x,double y,int button) {
        updateAvailability();
        for(var quantity:List.of(limit,reserve))if(!quantity.contains(x,y))quantity.blur();
        if(button==0)for(var quantity:List.of(limit,reserve))if(quantity.editor.active&&quantity.contains(x,y)) {
            quantity.focus(x,y,button);return true;
        }
        return super.mouseClicked(x,y,button);
    }
    @Override public boolean charTyped(char character,int modifiers) {
        updateAvailability();return super.charTyped(character,modifiers);
    }
    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        updateAvailability();
        for(var quantity:List.of(limit,reserve))if(quantity.editor.active&&quantity.editor.isFocused()) {
            if(key==257||key==335){quantity.blur();return true;}
            if(key!=256)return quantity.editor.keyPressed(key,scan,modifiers);
        }
        return super.keyPressed(key,scan,modifiers);
    }
}
