package net.chriskatze.katzencraftmetals.block.entity;

import com.mojang.authlib.GameProfile;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.menu.FoundryControlMenu;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.*;
import java.util.*;
import java.nio.file.*;

/** Registry-loaded native blocks/menu edits, durable claims and real Foundry ownership/support paths. */
public final class FoundryControlChecks {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    static class ControlPlayer extends Player {
        Level world;boolean spectator,shift;double distance;
        private ControlPlayer(){super(null,BlockPos.ZERO,0,new GameProfile(UUID.randomUUID(),"control-test"));}
        @Override public Level level(){return world;}
        @Override public boolean isCreative(){return false;}
        @Override public boolean isSpectator(){return spectator;}
        @Override public boolean isShiftKeyDown(){return shift;}
        @Override public double distanceToSqr(double x,double y,double z){return distance;}
    }
    private static FoundryControlBlockEntity control(FoundryDismantlingChecks.World w,BlockPos pos,boolean lever,Direction facing) {
        var state=(lever?ModBlocks.FOUNDRY_LEVER.get():ModBlocks.FOUNDRY_BUTTON.get()).defaultBlockState()
                .setValue(BlockStateProperties.ATTACH_FACE,AttachFace.WALL).setValue(BlockStateProperties.HORIZONTAL_FACING,facing);
        w.blocks.put(pos,state);var be=new FoundryControlBlockEntity(pos,state);be.setLevel(w);w.entities.put(pos,be);be.refresh();return be;
    }
    private static void availabilityChecks(HolderLookup.Provider lookup) throws Exception {
        var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);var unsafe=(sun.misc.Unsafe)field.get(null);
        var player=(ControlPlayer)unsafe.allocateInstance(ControlPlayer.class);
        for(boolean lever:new boolean[]{true,false}) {
            var w=FoundryDismantlingChecks.world(lookup);FoundryDismantlingChecks.tanks(w,Set.of(BlockPos.ZERO));
            var owner=FoundryDismantlingChecks.controller(w);owner.getOwnedTankNetwork().insert(net.minecraft.resources.ResourceLocation.withDefaultNamespace("iron"),6);owner.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();
            var c=control(w,BlockPos.ZERO.north(),lever,Direction.NORTH);player.world=w;
            var menu=new FoundryControlMenu(10,new Inventory(player),c);
            var clientData=new net.minecraft.world.inventory.SimpleContainerData(FoundryControlMenu.DATA_FIELDS+ModMoltenMetals.values().size());
            var ctor=FoundryControlMenu.class.getDeclaredConstructor(int.class,Inventory.class,FoundryControlBlockEntity.class,net.minecraft.world.inventory.ContainerData.class);ctor.setAccessible(true);
            var client=ctor.newInstance(10,new Inventory(player),c,clientData);
            for(String choice:List.of("","all","minecraft:iron"))for(int remaining:List.of(-1,0,6)) {
                check(menu.clickMenuButton(player,FoundryControlMenu.choiceId(choice)),"Selection remains usable regardless of setting availability");
                var saved=new FoundryControlSettings(choice,true,true,7,lever,true);c.update(saved);c.setPourLimit(remaining<0?-1:remaining/6);
                client.setData(0,FoundryControlMenu.choiceId(choice));client.setData(4,lever?1:0);client.setData(6,remaining+1);
                for(int action:List.of(FoundryControlMenu.FULL,FoundryControlMenu.COMPLETE,FoundryControlMenu.TOGETHER,FoundryControlMenu.AUTO_OFF,
                        FoundryControlMenu.RESERVE_BASE+8,FoundryControlMenu.LIMIT_BASE+2,FoundryControlMenu.UNLIMITED)) {
                    c.update(saved);c.setPourLimit(remaining<0?-1:remaining/6);
                    boolean expected=!choice.isEmpty()&&(action!=FoundryControlMenu.AUTO_OFF||lever&&!choice.equals("all")&&remaining==-1)
                            &&(!(action>=FoundryControlMenu.RESERVE_BASE&&action<=FoundryControlMenu.RESERVE_BASE+999)||!choice.equals("all"));
                    check(menu.canEdit(action)==expected&&client.canEdit(action)==expected,"Client/server availability matrix "+lever+"/"+choice+"/"+remaining+"/"+action);
                    int revision=c.limitEditRevision();
                    check(menu.clickMenuButton(player,action)==expected,"Forged disabled edit rejected on authoritative server "+action);
                    if(!expected)check(c.settings().equals(saved)&&c.pourRemaining()==remaining&&c.limitEditRevision()==revision,"Rejected edits preserve all saved values and countdown");
                }
                c.update(saved);c.setPourLimit(remaining<0?-1:remaining/6);
                var restored=new FoundryControlBlockEntity(c.getBlockPos(),c.getBlockState());restored.handleUpdateTag(c.getUpdateTag(lookup),lookup);
                check(restored.settings().equals(saved)&&restored.pourRemaining()==remaining,"Disabled settings survive save/load intact");
            }
            // Two open client menus refresh their policy directly from incoming selection/limit data.
            client.setData(0,0);check(!client.canEdit(FoundryControlMenu.FULL),"Unassigned disables immediately on data update");
            client.setData(0,1);check(client.canEdit(FoundryControlMenu.FULL)&&!client.canEdit(FoundryControlMenu.RESERVE_BASE),"All enables toggles but not reserve");
            client.setData(0,FoundryControlMenu.choiceId("minecraft:iron"));client.setData(6,1);
            check(!client.canEdit(FoundryControlMenu.AUTO_OFF),"Finite zero disables auto-off");
            client.setData(6,0);check(client.canEdit(FoundryControlMenu.AUTO_OFF)==lever,"Unlimited restores only metal-specific Lever auto-off");
            check(c.settings().reserve()==7&&c.settings().autoOff()==lever,"Availability changes never clear stored reserve or auto-off");
            var other=(ControlPlayer)unsafe.allocateInstance(ControlPlayer.class);other.world=w;
            var remoteMenu=new FoundryControlMenu(11,new Inventory(other),c);
            c.setPourLimit(-1);client.setData(6,0);
            check(remoteMenu.clickMenuButton(other,FoundryControlMenu.LIMIT_BASE+1),"Other player may select finite limit");
            check(!menu.clickMenuButton(player,FoundryControlMenu.AUTO_OFF)&&c.settings().autoOff()==lever,"Stale unlimited client cannot bypass finite-limit auto-off restriction");
            check(remoteMenu.clickMenuButton(other,1),"Other player selects All");
            check(client.canEdit(FoundryControlMenu.RESERVE_BASE),"Simulate stale metal-specific client view");
            check(!menu.clickMenuButton(player,FoundryControlMenu.RESERVE_BASE+9)&&c.settings().reserve()==7,"Server rejects stale-client reserve packet after All selection");
            check(remoteMenu.clickMenuButton(other,0),"Other player selects Unassigned");
            int retained=c.pourRemaining();
            check(!menu.clickMenuButton(player,FoundryControlMenu.UNLIMITED)&&!menu.clickMenuButton(player,FoundryControlMenu.FULL)&&c.pourRemaining()==retained,"Unassigned server state overrides stale client availability");
            client.setData(0,0);check(!client.canEdit(FoundryControlMenu.UNLIMITED)&&!client.canEdit(FoundryControlMenu.FULL),"Incoming selection immediately disables stale client controls");
        }
        System.out.println("PASS: all 126 native menu actions across selection/limit/Lever/Button contexts; client data refresh, server rejection and unchanged persistence.");
    }
    public static void run(HolderLookup.Provider lookup) throws Exception {
        net.chriskatze.katzencraftmetals.screen.FoundryControlQuantityInputChecks.run();
        FoundryControlInteractionChecks.run(lookup);
        availabilityChecks(lookup);
        FoundryControlAutomationChecks.run(lookup);
        var unsafeField=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");unsafeField.setAccessible(true);var unsafe=(sun.misc.Unsafe)unsafeField.get(null);
        var player=(ControlPlayer)unsafe.allocateInstance(ControlPlayer.class);
        check(ModBlocks.FOUNDRY_LEVER.get() instanceof LeverBlock&&ModBlocks.FOUNDRY_BUTTON.get() instanceof ButtonBlock,"Native redstone block inheritance");
        for(var block:List.of(ModBlocks.FOUNDRY_LEVER.get(),ModBlocks.FOUNDRY_BUTTON.get())) {
            check(block.asItem()!=net.minecraft.world.item.Items.AIR,"Registered block item");
            for(var face:AttachFace.values())for(var facing:Direction.Plane.HORIZONTAL)for(boolean powered:new boolean[]{true,false}) {
                var state=block.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,face).setValue(BlockStateProperties.HORIZONTAL_FACING,facing).setValue(BlockStateProperties.POWERED,powered);
                check(state.getSignal(null,BlockPos.ZERO,Direction.UP)==(powered?15:0),"Native directional placement and redstone output");
            }
        }
        var settings=new FoundryControlSettings("minecraft:iron",true,true,123,true);
        check(FoundryControlSettings.load(settings.save()).equals(settings)&&settings.reserveMoltenUnits()==738,"Persistent flags and six-unit reserve conversion");
        for(int invalid:List.of(-1,Integer.MIN_VALUE,1000,1_000_000,Integer.MAX_VALUE)) {
            var legacy=new CompoundTag();legacy.putInt("Reserve",invalid);
            int expected=invalid<0?0:999;
            check(FoundryControlSettings.load(legacy).reserve()==expected,"Saved reserve clamps "+invalid);
        }
        check(FoundryControlSettings.DEFAULT.choice().isEmpty()&&FoundryControlSettings.DEFAULT.reserve()==0,"Unassigned and zero reserve defaults");
        check(FoundryControlSettings.load(new CompoundTag()).equals(FoundryControlSettings.DEFAULT),"Old/missing tags default safely");
        check(new FoundryControlSettings("bad:unknown",false,false,Integer.MAX_VALUE,false).reserveMoltenUnits()==5994,"Unknown choices and overflow-safe reserve clamp");
        var a=BlockPos.ZERO;var b=a.east(10);var one=Set.of(new BlockPos(0,10,0));var two=Set.of(new BlockPos(10,10,0));var merged=new HashSet<BlockPos>(one);merged.addAll(two);
        for(boolean reverse:new boolean[]{false,true}) {
            var claims=new FoundryControlClaims();
            if(reverse){claims.register(b,two,"all");claims.register(a,one,"all");}else{claims.register(a,one,"all");claims.register(b,two,"all");}
            claims.register(b,merged,"all");
            check(claims.choice(a).equals("all")&&claims.choice(b).isEmpty(),"Merge conflict resolves by coordinate, not load order");
            var loaded=FoundryControlClaims.load(claims.save(new CompoundTag(),lookup),lookup);
            check(loaded.register(b,merged,"all").isEmpty(),"Cleared stale block NBT cannot resurrect a duplicate after reload");
            check(!loaded.assign(b,merged,"all"),"Server rejects duplicate All claim, including unloaded owner");
            check(loaded.assign(b,merged,"minecraft:iron"),"All and per-metal claims are independent");
            loaded.remove(a);check(loaded.assign(b,merged,"all"),"Removal releases old assignment");
            check(loaded.available(a,merged,"minecraft:iron"),"Reassignment releases prior metal");
        }
        var reserves=new FoundryControlClaims();
        reserves.register(a,one,"minecraft:iron",3,one);reserves.register(b,two,"all",5,two);
        check(reserves.reserveRules(one).get("minecraft:iron")==18&&!reserves.reserveRules(one).containsKey("all"),"Separate structures isolate reserves");
        reserves.register(a,merged,"minecraft:iron",3,one);reserves.register(b,merged,"all",5,two);
        var mergedRules=reserves.reserveRules(merged);
        check(Math.max(mergedRules.get("minecraft:iron"),mergedRules.get("all"))==30,"Highest All/specific reserve wins after merge, never sums");
        reserves.register(a,one,"minecraft:iron",3,one);reserves.register(b,two,"all",5,two);
        check(!reserves.reserveRules(one).containsKey("all")&&!reserves.reserveRules(two).containsKey("minecraft:iron"),"Split uses actual local anchors, not old whole-structure snapshots");
        var savedReserves=FoundryControlClaims.load(reserves.save(new CompoundTag(),lookup),lookup);
        check(savedReserves.reserveRules(one).get("minecraft:iron")==18&&savedReserves.reserveRules(two).get("all")==30,"Reserve anchors and values survive native SavedData reload");
        savedReserves.assign(b,two,"minecraft:gold");check(!savedReserves.reserveRules(two).containsKey("all")&&savedReserves.reserveRules(two).get("minecraft:gold")==30,"Reassignment releases All claim immediately");
        savedReserves.remove(b);check(savedReserves.reserveRules(two).isEmpty(),"Removal releases durable reserve metadata");
        var bridgeClaims=new FoundryControlClaims();
        bridgeClaims.register(a,one,"all");bridgeClaims.register(b,two,"all");
        bridgeClaims.register(new BlockPos(5,0,0),merged,"");
        check(bridgeClaims.choice(a).equals("all")&&bridgeClaims.choice(b).isEmpty(),"Unassigned bridge reconciles disjoint old snapshots of unloaded owners");
        check(!bridgeClaims.assign(b,two,"all"),"Transitive merged group cannot reclaim a duplicate through stale layout");
        var w=FoundryDismantlingChecks.world(lookup);FoundryDismantlingChecks.tanks(w,Set.of(BlockPos.ZERO));
        var owner=FoundryDismantlingChecks.controller(w);var iron=net.minecraft.resources.ResourceLocation.withDefaultNamespace("iron");
        owner.getOwnedTankNetwork().insert(iron,6);owner.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();
        var first=control(w,new BlockPos(0,0,-1),true,Direction.NORTH);
        var second=control(w,new BlockPos(0,0,1),true,Direction.SOUTH);
        var button=control(w,new BlockPos(1,0,0),false,Direction.EAST);
        check(first.associated()&&second.associated()&&button.associated(),"Existing attachment paths resolve one Controller-owned tank network");
        check(first.select("minecraft:iron")&&!second.select("minecraft:iron")&&button.select("minecraft:iron"),"Lever exclusivity and non-reserving Button");
        check(first.available("minecraft:iron"),"Own current choice stays selectable");
        player.world=w;var inventory=new Inventory(player);var menu=new FoundryControlMenu(7,inventory,second);menu.broadcastChanges();
        var firstMenu=new FoundryControlMenu(8,inventory,first);firstMenu.broadcastChanges();
        var buttonMenu=new FoundryControlMenu(9,inventory,button);buttonMenu.broadcastChanges();
        int ironId=FoundryControlMenu.choiceId("minecraft:iron");
        check(menu.choices().get(0)==0&&menu.choices().get(1)==1&&menu.choices().contains(ironId),"Unassigned/All precede catalog-density discovered cards");
        check(!menu.available(ironId)&&firstMenu.available(ironId)&&buttonMenu.available(ironId),"Live claimed/own/Button card availability");
        check(!menu.clickMenuButton(player,ironId),"Forged disabled-card request rejected");
        check(firstMenu.clickMenuButton(player,0)&&menu.clickMenuButton(player,ironId),"Concurrent reassignment releases old claim atomically");
        firstMenu.broadcastChanges();check(!firstMenu.available(ironId),"Other player's open menu sees new claim");
        check(menu.clickMenuButton(player,FoundryControlMenu.RESERVE_BASE+123)&&menu.reserve()==123&&second.settings().reserveMoltenUnits()==738,"Numeric menu reserve conversion and data slots");
        var packetBuffer=new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            var packet=new net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket(7,FoundryControlMenu.RESERVE_BASE+999);
            net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket.STREAM_CODEC.encode(packetBuffer,packet);
            check(net.minecraft.network.protocol.game.ServerboundContainerButtonClickPacket.STREAM_CODEC.decode(packetBuffer).equals(packet),"Native packet preserves large reserve IDs");
        } finally {packetBuffer.release();}
        var clientData=new net.minecraft.world.inventory.SimpleContainerData(FoundryControlMenu.DATA_FIELDS+ModMoltenMetals.values().size());
        var clientConstructor=FoundryControlMenu.class.getDeclaredConstructor(int.class,Inventory.class,FoundryControlBlockEntity.class,net.minecraft.world.inventory.ContainerData.class);clientConstructor.setAccessible(true);
        var clientMenu=clientConstructor.newInstance(7,inventory,second,clientData);
        for(int reserve:List.of(0,1,9,10,99,100,998,999)) {
            check(menu.clickMenuButton(player,FoundryControlMenu.RESERVE_BASE+reserve),"Reserve edit accepted");
            clientMenu.setData(2,(short)(reserve&65535));clientMenu.setData(3,(short)(reserve>>>16));
            check(clientMenu.reserve()==reserve,"Native signed-short data slot reconstruction "+reserve);
        }
        for(int invalid:List.of(1000,1001,1_000_000,Integer.MAX_VALUE-FoundryControlMenu.RESERVE_BASE)) {
            int before=second.settings().reserve();
            check(!menu.clickMenuButton(player,FoundryControlMenu.RESERVE_BASE+invalid)&&second.settings().reserve()==before,"Out-of-range edit rejected without changing saved reserve");
        }
        check(menu.clickMenuButton(player,FoundryControlMenu.FULL)&&menu.clickMenuButton(player,FoundryControlMenu.COMPLETE)&&menu.clickMenuButton(player,FoundryControlMenu.AUTO_OFF),"Server toggles stored settings");
        check(!buttonMenu.clickMenuButton(player,FoundryControlMenu.AUTO_OFF),"Buttons reject forged Lever-only setting");
        check(!menu.clickMenuButton(player,-1)&&!menu.clickMenuButton(player,Integer.MAX_VALUE)&&!menu.clickMenuButton(player,FoundryControlMenu.RESERVE_BASE+FoundryControlSettings.MAX_RESERVE+1),"Invalid numeric/button requests rejected");
        player.spectator=true;check(!menu.clickMenuButton(player,0),"Spectators cannot edit");player.spectator=false;
        player.distance=65;check(!menu.clickMenuButton(player,0),"Remote edits rejected");player.distance=0;
        var saved=second.getUpdateTag(lookup);var restored=new FoundryControlBlockEntity(second.getBlockPos(),second.getBlockState());restored.handleUpdateTag(saved,lookup);
        check(restored.settings().equals(second.settings()),"Block data/update tag preserves complete settings");
        // Native redstone interaction must neither reserve choices nor trigger legacy global auto-pour.
        var nativeUse=ModBlocks.FOUNDRY_LEVER.get().getClass().getDeclaredMethod("useWithoutItem",net.minecraft.world.level.block.state.BlockState.class,Level.class,BlockPos.class,Player.class,BlockHitResult.class);nativeUse.setAccessible(true);
        nativeUse.invoke(ModBlocks.FOUNDRY_LEVER.get(),first.getBlockState(),w,first.getBlockPos(),player,new BlockHitResult(Vec3.atCenterOf(first.getBlockPos()),Direction.NORTH,first.getBlockPos(),false));
        check(w.getBlockState(first.getBlockPos()).getValue(BlockStateProperties.POWERED),"Normal click toggles native Lever power");
        var buttonUse=ModBlocks.FOUNDRY_BUTTON.get().getClass().getDeclaredMethod("useWithoutItem",net.minecraft.world.level.block.state.BlockState.class,Level.class,BlockPos.class,Player.class,BlockHitResult.class);buttonUse.setAccessible(true);
        buttonUse.invoke(ModBlocks.FOUNDRY_BUTTON.get(),button.getBlockState(),w,button.getBlockPos(),player,new BlockHitResult(Vec3.atCenterOf(button.getBlockPos()),Direction.EAST,button.getBlockPos(),false));
        check(w.getBlockState(button.getBlockPos()).getValue(BlockStateProperties.POWERED)&&w.lastBlockDelay==20,"Native Button press/pulse duration preserved");
        var release=ButtonBlock.class.getDeclaredMethod("tick",net.minecraft.world.level.block.state.BlockState.class,net.minecraft.server.level.ServerLevel.class,BlockPos.class,net.minecraft.util.RandomSource.class);release.setAccessible(true);
        release.invoke(ModBlocks.FOUNDRY_BUTTON.get(),w.getBlockState(button.getBlockPos()),w,button.getBlockPos(),w.random);
        check(!w.getBlockState(button.getBlockPos()).getValue(BlockStateProperties.POWERED),"Native Button release preserved");
        player.shift=true;boolean beforePower=w.getBlockState(first.getBlockPos()).getValue(BlockStateProperties.POWERED);
        nativeUse.invoke(ModBlocks.FOUNDRY_LEVER.get(),first.getBlockState(),w,first.getBlockPos(),player,new BlockHitResult(Vec3.atCenterOf(first.getBlockPos()),Direction.NORTH,first.getBlockPos(),false));
        check(w.getBlockState(first.getBlockPos()).getValue(BlockStateProperties.POWERED)==beforePower,"Configuration gesture does not toggle redstone");player.shift=false;
        check(owner.getOwnedTankNetwork().getMoltenAmount(iron)==6,"Configuration/native activation never consumes molten metal");
        // Discovery/selection survive Controller removal and durable escrow without a second inventory.
        w.destroyBlock(owner.getBlockPos(),false,null,512);w.time+=21;second.refresh();
        check(second.associated()&&second.settings().choice().equals("minecraft:iron"),"Detached layout preserves assignment");
        var replacement=FoundryDismantlingChecks.controller(w);w.time+=21;second.refresh();
        check(second.associated()&&replacement.getOwnedTankNetwork().getMoltenAmount(iron)==6,"Reconnect preserves ownership/quantities");
        var availableBefore=second.settings().choice();w.entities.remove(second.getBlockPos());w.time+=21;
        check(!menu.stillValid(player),"Removed/replaced menu target invalidates edits");w.entities.put(second.getBlockPos(),second);
        // Loaded data uses durable claim snapshots even if the owner's chunk is temporarily unavailable.
        var data=FoundryControlClaims.get(w);var durable=FoundryControlClaims.load(data.save(new CompoundTag(),lookup),lookup);
        check(!durable.available(first.getBlockPos(),Set.of(BlockPos.ZERO),availableBefore),"Unloaded claim retained through world-data reload");
        var ambiguous=FoundryDismantlingChecks.world(lookup);
        FoundryDismantlingChecks.tanks(ambiguous,Set.of(BlockPos.ZERO,new BlockPos(2,0,0)));
        ambiguous.blocks.put(new BlockPos(1,0,0),Blocks.STONE.defaultBlockState());
        var ambiguousPos=new BlockPos(1,1,0);
        var floor=ModBlocks.FOUNDRY_LEVER.get().defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR);
        check(FoundryControlAssociation.resolve(ambiguous,ambiguousPos,floor).tanks().isEmpty(),"Two eligible networks fail closed");
        var partial=FoundryDismantlingChecks.world(lookup);FoundryDismantlingChecks.tanks(partial,Set.of(BlockPos.ZERO));
        partial.unloaded=new HashSet<>(Set.of(BlockPos.ZERO.east()));
        check(FoundryControllerTankStructure.collectLogicalComponent(partial,BlockPos.ZERO,true).isEmpty(),"Unloaded boundary never produces partial duplicate ownership");
        // Shared presentation and both independent numeric sources retain native menu validation.
        var root=Path.of(System.getProperty("katzencraft.equipment.root"));
        String screen=Files.readString(root.resolve("src/main/java/net/chriskatze/katzencraftmetals/screen/FoundryControlScreen.java"));
        String cards=Files.readString(root.resolve("src/main/java/net/chriskatze/katzencraftmetals/screen/FoundryMetalCardsScreen.java"));
        String faucet=Files.readString(root.resolve("src/main/java/net/chriskatze/katzencraftmetals/screen/FoundryFaucetOutputScreen.java"));
        check(screen.contains("extends FoundryMetalCardsScreen<FoundryControlMenu>")&&faucet.contains("extends FoundryMetalCardsScreen<FoundryFaucetOutputMenu>"),"Actual shared Faucet presentation");
        for(String contract:List.of("imageWidth = 110", "ROW_X = 8", "ROW_Y = 28", "ROW_WIDTH = 86", "ROW_HEIGHT = 19", "ROW_STRIDE = 21", "SCROLL_X = 96", "THUMB_HEIGHT = 17", "thumbGrabOffset"))check(cards.contains(contract),"Native card layout "+contract);
        for(String contract:List.of("limit=new Quantity(true);reserve=new Quantity(false)", "new FoundryQuantityEditBox", "FoundryQuantityDrawing.field", "quantity.blur()", "pending==current()", "FoundryControlQuantityInput.adjusted", "menu.flag(16)", "FoundryControlMenu.TOGETHER", "FoundryControlMenu.UNLIMITED"))check(screen.contains(contract),"Two-editor GUI contract "+contract);
        for(String contract:List.of("menu.lever()?\"FOUNDRY LEVER\":\"FOUNDRY BUTTON\"", "Set pour amount until deactivation", "minimum ore amount to reserve", "editor.setCentered(true)", "editor.setX(x)", "input.changed(value)"))
            check(screen.contains(contract),"Compact control GUI contract: "+contract);
        check(!screen.contains("Integer.parseInt")&&!screen.contains("limit_label")&&!screen.contains("reserve_label"),"No unsafe display parsing or visible numeric labels");
        check(buttonMenu.clickMenuButton(player,FoundryControlMenu.UNLIMITED)&&buttonMenu.pourRemaining()==-1,"Button menu unlimited edit");
        for(int amount:List.of(0,1,999)) {
            check(buttonMenu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE+amount)&&buttonMenu.pourRemaining()==amount*6,"Button limit editing "+amount);
            check(menu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE+amount)&&menu.pourRemaining()==amount*6,"Lever limit editing "+amount);
        }
        menu.clickMenuButton(player,FoundryControlMenu.UNLIMITED);
        check(!screen.contains("reserveLeftSlot")&&!screen.contains("reserved=addRenderableWidget"),"Three obsolete placeholder buttons removed");
        check(menu.pourRemaining()==-1,"New menu synchronizes unlimited independently of zero");
        check(menu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE+999)&&menu.pourRemaining()==5994,"Server accepts maximum shared allowance");
        int editRevision=menu.limitEditRevision();
        second.pourBudget.setRemaining(5994-6);
        check(menu.pourRemaining()==5988&&menu.limitEditRevision()==editRevision,"Countdown synchronization does not masquerade as a configuration edit");
        check(menu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE+999)&&menu.limitEditRevision()!=editRevision,"Client receives explicit acknowledgement even if pouring begins before next menu broadcast");
        check(!menu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE+1000)&&menu.pourRemaining()==5994,"Forged oversized allowance rejected");
        clientMenu.setData(6,5+1);check(clientMenu.pourRemaining()==5,"Exact fractional internal countdown synchronized");
        check(menu.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE)&&menu.pourRemaining()==0,"Explicit zero is exhausted");
        check(menu.clickMenuButton(player,FoundryControlMenu.UNLIMITED)&&menu.pourRemaining()==-1,"Explicit unlimited restores sentinel");
        for(var edited:List.of(menu,buttonMenu)) {
            check(edited.clickMenuButton(player,FoundryControlMenu.LIMIT_BASE)&&edited.pourRemaining()==0,"Both controls accept explicit exhausted zero");
            clientMenu.setData(6,edited.pourRemaining()+1);check(clientMenu.pourRemaining()==0,"Exhausted zero survives menu synchronization");
            check(edited.clickMenuButton(player,FoundryControlMenu.UNLIMITED)&&edited.pourRemaining()==-1,"Both controls can reselect unlimited");
            clientMenu.setData(6,edited.pourRemaining()+1);check(clientMenu.pourRemaining()==-1,"Unlimited survives menu synchronization distinctly from zero");
        }
        check(menu.clickMenuButton(player,FoundryControlMenu.TOGETHER)&&second.settings().together(),"Fourth toggle is validated and saved");
        check(FoundryControlSettings.load(second.settings().save()).together(),"Coordinated flag persists");
        for(String contract:List.of("updateAvailability()", "editor.active=enabled", "editor.setEditable(enabled)", "minus.active=enabled;plus.active=enabled", "if(!enabled())return", "quantity.editor.active&&quantity.contains", "editor.setDimWhenDisabled(true)"))
            check(screen.contains(contract),"Disabled widget input/render guard "+contract);
        for(String art:List.of("foundry_controller_alloy_editbar", "foundry_controller_minus_button",
                "foundry_controller_minus_button_hover", "foundry_controller_plus_button", "foundry_controller_plus_button_hover"))
            check(Files.exists(root.resolve("src/main/resources/assets/katzencraftmetals/textures/gui/"+art+".png")),"Existing Controller artwork "+art);

        for(String name:List.of("foundry_lever","foundry_button"))for(String folder:List.of("assets/katzencraftmetals/blockstates/","assets/katzencraftmetals/models/item/","data/katzencraftmetals/recipe/","data/katzencraftmetals/loot_table/blocks/"))
            check(Files.isRegularFile(root.resolve("src/generated/resources/"+folder+name+".json")),"Generated resource "+folder+name);
        System.out.println("PASS: Foundry Stage 1 native controls, orientation/redstone, real menu authority/claims, numeric reserve, NBT/client data, merge/load determinism, detached/reconnect and inert Faucet behavior.");
    }
}
