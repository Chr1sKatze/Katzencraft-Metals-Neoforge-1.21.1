package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.menu.*;
import net.minecraft.core.*;
import net.minecraft.network.*;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.level.*;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.network.payload.AdvancedOpenScreenPayload;
import java.util.*;

/** Uses real ServerPlayerGameMode dispatch, the real event bus and ServerPlayer.openMenu packet creation. */
public final class FoundryControlInteractionChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static final class Connection extends ServerGamePacketListenerImpl {
        List<Packet<?>> packets;
        private Connection(){super(null,null,null,null);}
        @Override public void send(Packet<?> packet){packets.add(packet);}
    }
    static final class TestPlayer extends ServerPlayer {
        Level world;Inventory inventory;Abilities abilities;ItemCooldowns cooldowns;
        ItemStack main,off;boolean shift,creative,spectator;
        private TestPlayer(){super(null,null,null,null);}
        @Override public Level level(){return world;}
        @Override public boolean isShiftKeyDown(){return shift;}
        @Override public boolean isSecondaryUseActive(){return shift;}
        @Override public boolean isSpectator(){return spectator;}
        @Override public boolean isCreative(){return creative;}
        @Override public Inventory getInventory(){return inventory;}
        @Override public Abilities getAbilities(){return abilities;}
        @Override public ItemCooldowns getCooldowns(){return cooldowns;}
        @Override public ItemStack getMainHandItem(){return main;}
        @Override public ItemStack getOffhandItem(){return off;}
        @Override public ItemStack getItemInHand(InteractionHand hand){return hand==InteractionHand.MAIN_HAND?main:off;}
        @Override public double distanceToSqr(double x,double y,double z){return 0;}
    }
    public static void run(HolderLookup.Provider lookup) throws Exception {
        var f=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");f.setAccessible(true);var unsafe=(sun.misc.Unsafe)f.get(null);
        // Datagen registers subscribers but starts the GAME bus shut down.
        // Exercise the real registered dispatch, then restore its previous lifecycle state.
        var bus=net.neoforged.neoforge.common.NeoForge.EVENT_BUS;
        var shutdown=bus.getClass().getDeclaredField("shutdown");shutdown.setAccessible(true);boolean wasShutdown=shutdown.getBoolean(bus);bus.start();
        try {
        var access=RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        var server=unsafe.allocateInstance(net.minecraft.server.dedicated.DedicatedServer.class);
        var managers=(net.minecraft.server.ReloadableServerResources)unsafe.allocateInstance(net.minecraft.server.ReloadableServerResources.class);
        var holder=net.minecraft.server.ReloadableServerResources.class.getDeclaredField("fullRegistryHolder");holder.setAccessible(true);
        holder.set(managers,new net.minecraft.server.ReloadableServerRegistries.Holder(access));
        var resources=net.minecraft.server.MinecraftServer.class.getDeclaredField("resources");resources.setAccessible(true);
        resources.set(server,new net.minecraft.server.MinecraftServer.ReloadableResources(null,managers));
        int cases=0;
        for(boolean lever:new boolean[]{true,false})for(boolean shift:new boolean[]{true,false})
            for(int carried=0;carried<4;carried++)for(boolean creative:new boolean[]{true,false})
            for(int support=0;support<3;support++)for(var hand:InteractionHand.values()) {
                var w=FoundryDismantlingChecks.world(lookup);w.capturedBlockSnapshots=new ArrayList<>();
                var registries=Level.class.getDeclaredField("registryAccess");registries.setAccessible(true);
                registries.set(w,access);
                var serverField=ServerLevel.class.getDeclaredField("server");serverField.setAccessible(true);serverField.set(w,server);
                var pos=new BlockPos(0,1,0);
                if(support==1)FoundryDismantlingChecks.tanks(w,Set.of(BlockPos.ZERO));
                else if(support==2) {
                    FoundryDismantlingChecks.tanks(w,Set.of(BlockPos.ZERO.east()));
                    var owner=new FoundryDismantlingChecks.Controller(BlockPos.ZERO);owner.setLevel(w);w.blocks.put(BlockPos.ZERO,owner.getBlockState());w.entities.put(BlockPos.ZERO,owner);
                    check(owner.ensureTankNetwork(),"Controller support owns empty Tanks");
                } else w.blocks.put(BlockPos.ZERO,Blocks.STONE.defaultBlockState());
                var state=(lever?ModBlocks.FOUNDRY_LEVER.get():ModBlocks.FOUNDRY_BUTTON.get()).defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR);
                w.blocks.put(pos,state);var control=new FoundryControlBlockEntity(pos,state);control.setLevel(w);w.entities.put(pos,control);control.refresh();
                var player=(TestPlayer)unsafe.allocateInstance(TestPlayer.class);player.world=w;player.shift=shift;player.creative=creative;
                player.inventory=new Inventory(player);player.abilities=new Abilities();player.abilities.instabuild=creative;player.cooldowns=new ItemCooldowns();
                player.main=(carried&1)!=0?new ItemStack(shift?Items.STONE:Items.STICK,3):ItemStack.EMPTY;player.off=(carried&2)!=0?new ItemStack(shift?Items.DIRT:Items.PAPER,2):ItemStack.EMPTY;
                var connection=(Connection)unsafe.allocateInstance(Connection.class);connection.packets=new ArrayList<>();player.connection=connection;
                var listener=ServerPlayer.class.getDeclaredField("containerListener");listener.setAccessible(true);listener.set(player,new net.minecraft.world.inventory.ContainerListener(){
                    public void slotChanged(AbstractContainerMenu menu,int slot,ItemStack stack){}public void dataChanged(AbstractContainerMenu menu,int index,int value){}
                });
                var synchronizer=ServerPlayer.class.getDeclaredField("containerSynchronizer");synchronizer.setAccessible(true);synchronizer.set(player,new ContainerSynchronizer(){
                    public void sendInitialData(AbstractContainerMenu menu,NonNullList<ItemStack> items,ItemStack carried,int[] data){}
                    public void sendSlotChange(AbstractContainerMenu menu,int slot,ItemStack item){}public void sendCarriedChange(AbstractContainerMenu menu,ItemStack item){}
                    public void sendDataChange(AbstractContainerMenu menu,int slot,int value){}
                });
                var gameMode=new ServerPlayerGameMode(player);var gameField=ServerPlayer.class.getDeclaredField("gameMode");gameField.setAccessible(true);gameField.set(player,gameMode);
                var mode=ServerPlayerGameMode.class.getDeclaredField("gameModeForPlayer");mode.setAccessible(true);mode.set(gameMode,creative?GameType.CREATIVE:GameType.SURVIVAL);
                var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.UP,pos,false);
                if(cases==0) {
                    // Disable only this subscriber to reproduce the old routing, not a direct helper call.
                    var hook=net.chriskatze.katzencraftmetals.event.FoundryControlInteractionEvents.class;
                    var originalMain=player.main;var originalOff=player.off;
                    bus.unregister(hook);
                    try {
                        player.main=new ItemStack(Items.STICK,3);player.off=new ItemStack(Items.PAPER,2);
                        check(gameMode.useItemOn(player,w,player.getItemInHand(hand),hand,hit)==InteractionResult.PASS&&connection.packets.isEmpty(),
                                "Without early hook, real sneaking dispatch bypasses block menu handler");
                    } finally {bus.register(hook);player.main=originalMain;player.off=originalOff;}
                }
                if(shift) {
                    var clientSide=Level.class.getDeclaredField("isClientSide");clientSide.setAccessible(true);clientSide.setBoolean(w,true);
                    try {
                        var clientEvent=net.neoforged.neoforge.common.CommonHooks.onRightClickBlock(player,hand,pos,hit);
                        check(clientEvent.isCanceled()&&clientEvent.getCancellationResult()==InteractionResult.SUCCESS&&connection.packets.isEmpty(),
                                "Client dispatch consumes either hand without local menu opening or hand fallback");
                    } finally {clientSide.setBoolean(w,false);}
                }
                var result=gameMode.useItemOn(player,w,player.getItemInHand(hand),hand,hit);
                var opens=connection.packets.stream().filter(p->p instanceof ClientboundCustomPayloadPacket cp&&cp.payload() instanceof AdvancedOpenScreenPayload).toList();
                if(shift) {
                    check(result.consumesAction()&&opens.size()==1,"Real dispatch must open exactly once: lever="+lever+", hand="+hand+", carried="+carried+", creative="+creative+", support="+support+"; result="+result+", opens="+opens.size());
                    check(!w.getBlockState(pos).getValue(BlockStateProperties.POWERED),"Shift dispatch never activates native redstone");
                    check(player.containerMenu instanceof FoundryControlMenu&&player.containerMenu.stillValid(player),"Actual server menu created and valid without molten/assignment");
                    var payload=(AdvancedOpenScreenPayload)((ClientboundCustomPayloadPacket)opens.getFirst()).payload();
                    check(payload.menuType()==ModMenuTypes.FOUNDRY_CONTROL_MENU.get()&&payload.name().equals(net.minecraft.network.chat.Component.translatable("gui.katzencraftmetals.foundry_control")),"Correct menu type/title in native opening packet");
                    var wire=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(),w.registryAccess());
                    try {
                        AdvancedOpenScreenPayload.STREAM_CODEC.encode(wire,payload);
                        var decoded=AdvancedOpenScreenPayload.STREAM_CODEC.decode(wire);
                        check(decoded.windowId()==payload.windowId()&&decoded.menuType()==payload.menuType()&&decoded.name().equals(payload.name())
                                &&Arrays.equals(decoded.additionalData(),payload.additionalData()),"Native open-screen payload codec round-trip");
                    } finally {wire.release();}
                    var buf=new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.wrappedBuffer(payload.additionalData()),w.registryAccess());
                    try {
                        check(buf.readBlockPos().equals(pos)&&!buf.isReadable(),"Exactly the control position reaches the client menu factory");buf.readerIndex(0);
                        var clientMenu=ModMenuTypes.FOUNDRY_CONTROL_MENU.get().create(payload.windowId(),player.inventory,buf);check(clientMenu.containerId==player.containerMenu.containerId,"Opening payload constructs registered client menu");
                    }finally{buf.release();}
                    check((player.main.isEmpty()||player.main.getCount()==3)&&(player.off.isEmpty()||player.off.getCount()==2),"Configuration never places/consumes held items");
                } else {
                    check(opens.isEmpty(),"Normal dispatch never opens configuration");
                    // Native useWithoutItem fallback is main-hand only; offhand activation remains vanilla.
                    check(w.getBlockState(pos).getValue(BlockStateProperties.POWERED)==(hand==InteractionHand.MAIN_HAND),"Normal activation follows native hand dispatch");
                }
                cases++;
            }
        System.out.println("PASS: "+cases+" real control interaction dispatch cases, Survival/Creative, both hands, held/empty, sneak/normal, Tank/Controller/unattached; native menu packet and client factory.");
        } finally {shutdown.setBoolean(bus,wasShutdown);}
    }
}
