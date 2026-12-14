package net.chriskatze.katzencraftmetals.menu;

import net.chriskatze.katzencraftmetals.block.entity.*;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;
import java.util.*;

/** Uses vanilla container-button packets and data slots, as Faucet Lock does. Stable catalog IDs avoid stale-card edits. */
public final class FoundryControlMenu extends AbstractContainerMenu {
    public static final int FULL=100, COMPLETE=101, AUTO_OFF=102, TOGETHER=103, UNLIMITED=104, RESERVE_BASE=1000, LIMIT_BASE=3000;
    public static final int DATA_FIELDS=8;
    private static final int METALS=DATA_FIELDS, COUNT=METALS+ModMoltenMetals.values().size();
    private final FoundryControlBlockEntity control;
    private final ContainerData data;
    public FoundryControlMenu(int id,Inventory inventory,FriendlyByteBuf buffer) {
        this(id,inventory,getBlockEntity(inventory,buffer),new SimpleContainerData(COUNT));
    }
    private static FoundryControlBlockEntity getBlockEntity(Inventory inventory,FriendlyByteBuf buffer) {
        var pos=buffer.readBlockPos();
        if(inventory.player.level().getBlockEntity(pos) instanceof FoundryControlBlockEntity control)return control;
        throw new IllegalStateException("FoundryControlBlockEntity missing at "+pos);
    }
    public FoundryControlMenu(int id,Inventory inventory,FoundryControlBlockEntity control) {
        this(id,inventory,control,serverData(control));
    }
    private FoundryControlMenu(int id,Inventory inventory,FoundryControlBlockEntity control,ContainerData data) {
        super(ModMenuTypes.FOUNDRY_CONTROL_MENU.get(),id);this.control=control;this.data=data;checkContainerDataCount(data,COUNT);addDataSlots(data);
    }
    public static int choiceId(String choice) {
        if(choice.isEmpty())return 0;if(choice.equals(FoundryControlSettings.ALL))return 1;
        int sync=ModMoltenMetals.getSyncId(net.minecraft.resources.ResourceLocation.parse(choice));return sync<0?0:sync+2;
    }
    public static String choice(int id) {
        if(id==0)return "";if(id==1)return FoundryControlSettings.ALL;
        return ModMoltenMetals.bySyncId(id-2).map(m->m.id().toString()).orElse("");
    }
    private static ContainerData serverData(FoundryControlBlockEntity control) {
        return new ContainerData() {
            public int getCount(){return COUNT;}
            public void set(int index,int value){} // Server-owned; data slots are outbound only.
            public int get(int index) {
                var s=control.settings();
                return switch(index) {
                    case 0->choiceId(s.choice());case 1->(s.onlyFull()?1:0)|(s.completeCast()?2:0)|(s.autoOff()?4:0)|(s.together()?16:0)|(control.available(FoundryControlSettings.ALL)?8:0);
                    case 2->s.reserve()&65535;case 3->s.reserve()>>>16;case 4->control.isLever()?1:0;case 5->control.associated()?1:0;case 6->control.pourRemaining()+1;case 7->control.limitEditRevision();
                    default->{var metal=ModMoltenMetals.bySyncId(index-METALS);yield metal.map(m->
                            ((control.discovered().contains(m.id())||s.choice().equals(m.id().toString()))?1:0)
                                    |(control.available(m.id().toString())?2:0)).orElse(0);}
                };
            }
        };
    }
    @Override public void broadcastChanges(){control.refresh();super.broadcastChanges();}
    public int limitEditRevision(){return data.get(7);}
    public int pourRemaining(){return data.get(6)-1;}
    public boolean lever(){return data.get(4)!=0;}
    public boolean associated(){return data.get(5)!=0;}
    public int selected(){return data.get(0);}
    public boolean flag(int bit){return (data.get(1)&bit)!=0;}
    public int reserve(){return (data.get(2)&65535)|((data.get(3)&65535)<<16);}
    /** One presentation/edit policy for synchronized clients and authoritative server handlers. */
    public static boolean canEdit(int action,int selected,boolean lever,int remaining) {
        if(selected<=0)return false;
        if(action==FULL||action==COMPLETE||action==TOGETHER)return true;
        if(action==AUTO_OFF)return lever&&selected>=2&&remaining==FoundryControlPourBudget.UNLIMITED;
        if(action==UNLIMITED||action>=LIMIT_BASE&&action<=LIMIT_BASE+999)return true;
        return action>=RESERVE_BASE&&action<=RESERVE_BASE+999&&selected>=2;
    }
    public boolean canEdit(int action){return canEdit(action,selected(),lever(),pourRemaining());}
    public boolean available(int id) {
        if(id==0||id==selected())return true;
        if(!associated())return false;
        if(id==1)return allAvailable();
        return id>=2&&id-2<ModMoltenMetals.values().size()&&(data.get(METALS+id-2)&2)!=0;
    }
    // ALL availability uses a dedicated bit alongside the flags, synchronized with the other choices.
    private boolean allAvailable(){return (data.get(1)&8)!=0;}
    public List<Integer> choices() {
        var list=new ArrayList<Integer>();list.add(0);list.add(1);
        for(var metal:ModMoltenMetals.heaviestFirst()) {int id=ModMoltenMetals.getSyncId(metal.id());if((data.get(METALS+id)&1)!=0)list.add(id+2);}
        return list;
    }
    @Override public boolean clickMenuButton(Player player,int id) {
        if(!stillValid(player)||player.level().isClientSide)return false;
        if(id>=0&&id<ModMoltenMetals.values().size()+2)return control.select(choice(id));
        control.refresh();
        var s=control.settings();
        if(!canEdit(id,choiceId(s.choice()),control.isLever(),control.pourRemaining()))return false;
        if(id==FULL)control.update(new FoundryControlSettings(s.choice(),!s.onlyFull(),s.completeCast(),s.reserve(),s.autoOff(),s.together()));
        else if(id==COMPLETE)control.update(new FoundryControlSettings(s.choice(),s.onlyFull(),!s.completeCast(),s.reserve(),s.autoOff(),s.together()));
        else if(id==AUTO_OFF&&control.isLever())control.update(new FoundryControlSettings(s.choice(),s.onlyFull(),s.completeCast(),s.reserve(),!s.autoOff(),s.together()));
        else if(id==TOGETHER)control.update(new FoundryControlSettings(s.choice(),s.onlyFull(),s.completeCast(),s.reserve(),s.autoOff(),!s.together()));
        else if(id==UNLIMITED)control.setPourLimit(-1);
        else if(id>=LIMIT_BASE&&id<=LIMIT_BASE+999)control.setPourLimit(id-LIMIT_BASE);
        else if(id>=RESERVE_BASE&&id<=RESERVE_BASE+FoundryControlSettings.MAX_RESERVE)
            control.update(new FoundryControlSettings(s.choice(),s.onlyFull(),s.completeCast(),id-RESERVE_BASE,s.autoOff(),s.together()));
        else return false;
        return true;
    }
    @Override public boolean stillValid(Player player) {
        return !player.isSpectator()&&!control.isRemoved()&&player.level()==control.getLevel()
                &&player.distanceToSqr(control.getBlockPos().getX()+.5,control.getBlockPos().getY()+.5,control.getBlockPos().getZ()+.5)<=64
                &&player.level().getBlockEntity(control.getBlockPos())==control;
    }
    @Override public ItemStack quickMoveStack(Player player,int index){return ItemStack.EMPTY;}
}
