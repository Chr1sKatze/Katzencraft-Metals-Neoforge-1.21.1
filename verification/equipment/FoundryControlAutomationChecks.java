package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.*;
import java.util.*;

/** Real Faucet ticks and casting/storage callbacks. No fake transfer implementation. */
public final class FoundryControlAutomationChecks {
    private static final ResourceLocation IRON=ResourceLocation.withDefaultNamespace("iron"),GOLD=ResourceLocation.withDefaultNamespace("gold");
    private static void check(boolean value,String message){if(!value)throw new AssertionError(message);}
    private static final class Fixture {
        final FoundryDismantlingChecks.World world;
        final FoundryDismantlingChecks.Controller owner;
        final List<FoundryFaucetBlockEntity> faucets=new ArrayList<>();
        final List<FoundryBasinBlockEntity> targets=new ArrayList<>();
        Fixture(HolderLookup.Provider lookup,int iron,int gold) throws Exception {
            world=FoundryDismantlingChecks.world(lookup);FoundryDismantlingChecks.tanks(world,Set.of(BlockPos.ZERO));owner=FoundryDismantlingChecks.controller(world);
            owner.getOwnedTankNetwork().insert(IRON,iron);owner.getOwnedTankNetwork().insert(GOLD,gold);owner.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();
        }
        FoundryFaucetBlockEntity faucet(Direction facing,ResourceLocation lock,boolean table) {return faucet(BlockPos.ZERO,facing,lock,table);}
        FoundryFaucetBlockEntity faucet(BlockPos tank,Direction facing,ResourceLocation lock,boolean table) {
            var pos=tank.relative(facing);var state=ModBlocks.FOUNDRY_FAUCET.get().defaultBlockState().setValue(FoundryFaucetBlock.FACING,facing);
            var faucet=new FoundryFaucetBlockEntity(pos,state);faucet.setLevel(world);world.blocks.put(pos,state);world.entities.put(pos,faucet);
            if(lock!=null)faucet.setSelectedOutputMetal(lock);
            var targetPos=pos.below();var targetState=(table?ModBlocks.FOUNDRY_TABLE.get():ModBlocks.FOUNDRY_BASIN.get()).defaultBlockState();
            FoundryBasinBlockEntity target=table?new FoundryTableBlockEntity(targetPos,targetState):new FoundryBasinBlockEntity(targetPos,targetState);
            target.setLevel(world);world.blocks.put(targetPos,targetState);world.entities.put(targetPos,target);
            faucets.add(faucet);targets.add(target);return faucet;
        }
        void fiveFaucets() {
            FoundryDismantlingChecks.tanks(world,Set.of(BlockPos.ZERO,BlockPos.ZERO.east()));
            FoundryTankNetwork.handleTankPlaced(world,BlockPos.ZERO.east(),BlockPos.ZERO);
            faucet(Direction.NORTH,IRON,true);faucet(Direction.SOUTH,IRON,true);
            faucet(BlockPos.ZERO.east(),Direction.NORTH,IRON,true);
            faucet(BlockPos.ZERO.east(),Direction.SOUTH,IRON,true);
            faucet(BlockPos.ZERO.east(),Direction.EAST,IRON,true);
        }
        FoundryControlBlockEntity control(boolean lever,String choice,boolean full,boolean complete,int reserve,boolean autoOff,BlockPos pos) {
            var state=(lever?ModBlocks.FOUNDRY_LEVER.get():ModBlocks.FOUNDRY_BUTTON.get()).defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,AttachFace.FLOOR);
            world.blocks.put(pos.below(),pos.below().equals(BlockPos.ZERO)?world.getBlockState(BlockPos.ZERO):Blocks.STONE.defaultBlockState());
            world.blocks.put(pos,state);var c=new FoundryControlBlockEntity(pos,state);c.setLevel(world);world.entities.put(pos,c);c.refresh();
            check(c.select(choice),"Select discovered control choice "+choice);c.update(new FoundryControlSettings(choice,full,complete,reserve,autoOff));return c;
        }
        void powered(FoundryControlBlockEntity c,boolean value) {
            world.setBlock(c.getBlockPos(),c.getBlockState().setValue(BlockStateProperties.POWERED,value),3);FoundryControlAutomation.changed(world);
        }
        void press(FoundryControlBlockEntity c) {
            // Exercise the native Button press callback, not a tick-level synthetic pulse/job queue.
            powered(c,false);((net.chriskatze.katzencraftmetals.block.custom.FoundryButtonBlock)c.getBlockState().getBlock()).press(c.getBlockState(),world,c.getBlockPos(),null);
        }
        void tick(int count) {
            for(int i=0;i<count;i++) {
                world.time++;
                for(var c:world.entities.values().toArray(net.minecraft.world.level.block.entity.BlockEntity[]::new))
                    if(c instanceof FoundryControlBlockEntity control)FoundryControlBlockEntity.tick(world,c.getBlockPos(),c.getBlockState(),control);
                for(var f:List.copyOf(faucets))if(world.entities.get(f.getBlockPos())==f)FoundryFaucetBlockEntity.serverTick(world,f.getBlockPos(),f.getBlockState(),f);
            }
        }
        int amount(ResourceLocation metal){return owner.getOwnedTankNetwork().getMoltenAmount(metal);}
        void collect(int index) throws Exception {
            var target=targets.get(index);var cool=FoundryBasinBlockEntity.class.getDeclaredMethod("advanceCooling");cool.setAccessible(true);
            for(int i=0;i<target.getCoolingDuration()+1;i++)cool.invoke(target);check(!target.takeResult().isEmpty(),"Collect completed cast");
        }
    }
    private static final BlockPos CONTROL=new BlockPos(0,1,0),OTHER=new BlockPos(1,1,0);
    private static void sharedReserves(HolderLookup.Provider lookup) throws Exception {
        var f=new Fixture(lookup,0,0);
        FoundryDismantlingChecks.tanks(f.world,Set.of(BlockPos.ZERO,BlockPos.ZERO.east()));
        FoundryTankNetwork.handleTankPlaced(f.world,BlockPos.ZERO.east(),BlockPos.ZERO);
        f.owner.getOwnedTankNetwork().insert(GOLD,132);f.owner.getOwnedTankNetwork().insert(IRON,12);
        f.owner.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();
        f.faucet(Direction.NORTH,GOLD,true);f.faucet(BlockPos.ZERO.east(),Direction.EAST,IRON,true);
        var protection=f.control(true,"minecraft:gold",false,true,20,false,new BlockPos(0,1,1));
        var all=f.control(true,"all",false,true,0,false,CONTROL);f.powered(all,true);
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),GOLD)==120,"OFF Gold Lever protects twenty displayed units");
        f.tick(45);f.collect(0);f.tick(45);f.collect(0);f.tick(45);
        check(f.amount(GOLD)==120&&f.targets.get(0).isEmpty()&&f.amount(IRON)==6,"ON All cannot consume OFF Gold reserve but may pour other metals");
        all.update(new FoundryControlSettings("all",false,true,21,false));
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),GOLD)==126
                &&FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==126,"Higher All reserve wins for every metal, without summing");
        all.update(new FoundryControlSettings("all",false,true,3,false));
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),GOLD)==120
                &&FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==18,"Higher specific reserve wins only for its metal; edits invalidate cached rules immediately");
        all.update(new FoundryControlSettings("all",false,true,0,false));
        check(protection.select("minecraft:iron"),"Reassign reserve owner");
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),GOLD)==0
                &&FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==120,"Reassignment immediately moves protection");
        f.tick(45);check(f.amount(GOLD)==114,"Released Gold reserve is immediately pourable");
        f.world.destroyBlock(protection.getBlockPos(),false,null,512);
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==0,"Physical removal releases protection immediately");

        f=new Fixture(lookup,30,0);f.faucet(Direction.NORTH,IRON,false);
        protection=f.control(true,"minecraft:iron",false,false,1,false,OTHER);
        var button=f.control(false,"all",false,false,0,false,CONTROL);button.setPourLimit(9);f.press(button);f.tick(20);
        check(f.amount(IRON)==24,"Initial automatic batch above reserve");
        protection.update(new FoundryControlSettings("minecraft:iron",false,false,4,false));f.tick(40);
        check(f.amount(IRON)==24&&button.pourRemaining()==48&&!f.faucets.getFirst().isPouring(),"Live reserve increase protects actual transfer and does not charge unused Pour Limit");

        f=new Fixture(lookup,24,0);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,IRON,true);
        protection=f.control(true,"minecraft:iron",false,true,2,false,OTHER);
        button=f.control(false,"all",false,true,0,false,CONTROL);button.setPourLimit(2);f.press(button);f.tick(45);
        check(f.targets.stream().allMatch(FoundryBasinBlockEntity::isFull)&&f.amount(IRON)==12&&button.pourRemaining()==0,"Concurrent Button jobs respect shared floor and finite allowance");

        f=new Fixture(lookup,18,18);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,GOLD,true);
        all=f.control(true,"all",false,true,1,false,OTHER);
        button=f.control(false,"all",false,true,2,false,CONTROL);f.press(button);f.tick(45);
        check(f.amount(IRON)==12&&f.amount(GOLD)==12,"Button own reserve combines with OFF All reserve independently per metal");
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==6
                &&FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),GOLD)==6,"Button does not establish a shared reserve claim");
        // Durable metadata survives unloaded Lever entities and native ledger save/load.
        var ledger=FoundryControlClaims.get(f.world);var tags=ledger.save(new CompoundTag(),lookup);
        var reloadedLedger=FoundryControlClaims.load(tags,lookup);
        check(reloadedLedger.reserveRules(f.owner.getOwnedTankNetwork().getTankPositions()).get("all")==6,"OFF All protection persists in dimension metadata");
        f.collect(0);f.collect(1);f.world.entities.remove(all.getBlockPos());f.world.unloaded=new HashSet<>(Set.of(all.getBlockPos()));
        button.update(new FoundryControlSettings("all",false,true,0,false));f.press(button);f.tick(45);
        check(f.amount(IRON)==6&&f.amount(GOLD)==6,"Unloaded protecting Lever cannot be bypassed by a Button");
        f.world.unloaded.clear();f.world.entities.put(all.getBlockPos(),all);all.onLoad();
        check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==6,"Lever reload preserves protection");
        // Cache identity is stable for unchanged control/layout state.
        var topology=FoundryControlAutomation.class.getDeclaredMethod("topology",net.minecraft.world.level.Level.class,FoundryTankNetwork.class);topology.setAccessible(true);
        var cached=topology.invoke(null,f.world,f.owner.getOwnedTankNetwork());var rulesField=cached.getClass().getDeclaredField("reserveRules");rulesField.setAccessible(true);
        var rules=rulesField.get(cached);long revision=ledger.revision();
        for(int i=0;i<1000;i++)check(FoundryControlAutomation.sharedReserve(f.world,f.owner.getOwnedTankNetwork(),IRON)==6,"Stable shared reserve lookup");
        check(rulesField.get(cached)==rules&&ledger.revision()==revision,"1000 stable lookups reuse resolved rules without metadata rewrites");

        f.collect(0);f.collect(1);f.world.destroyBlock(f.owner.getBlockPos(),false,null,512);f.tick(25);
        var reconnected=FoundryDismantlingChecks.controller(f.world);f.press(button);f.tick(45);
        check(FoundryControlAutomation.sharedReserve(f.world,reconnected.getOwnedTankNetwork(),IRON)==6
                &&reconnected.getOwnedTankNetwork().getMoltenAmount(IRON)==6&&reconnected.getOwnedTankNetwork().getMoltenAmount(GOLD)==6,"Controller detachment/reconnection preserves shared rules without spending protected metal");
        f=new Fixture(lookup,18,0);f.faucet(Direction.NORTH,IRON,false);
        protection=f.control(true,"minecraft:iron",false,true,3,false,OTHER);
        f.faucets.getFirst().startPouring(IRON);f.tick(100);
        check(f.amount(IRON)==0&&f.targets.getFirst().getMoltenAmount()==18,"Manual pouring bypasses Foundry-wide reserves");
        f=new Fixture(lookup,18,0);f.faucet(Direction.NORTH,IRON,true);
        f.control(false,"all",false,true,999,false,OTHER);all=f.control(true,"all",false,true,0,false,CONTROL);f.powered(all,true);f.tick(45);
        check(f.amount(IRON)==12,"Idle Button cannot protect metal from another control");
        f=new Fixture(lookup,30,0);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,IRON,false);
        button=f.control(false,"minecraft:iron",false,false,4,false,OTHER);f.press(button);
        all=f.control(true,"all",false,false,0,false,CONTROL);f.powered(all,true);f.tick(1);
        check(f.faucets.stream().allMatch(FoundryFaucetBlockEntity::isPouring),"Active Button's private reserve does not block another control's job admission");
        f.tick(100);check(f.amount(IRON)==0&&f.targets.get(0).getMoltenAmount()==6&&f.targets.get(1).getMoltenAmount()==24,"Each actual transfer uses its own Button reserve plus shared Lever rules only");
        f=new Fixture(lookup,12,0);f.faucet(Direction.NORTH,IRON,true);
        f.control(true,"",false,true,999,false,OTHER);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(45);
        check(f.amount(IRON)==6,"Unassigned Lever contributes no protection");
        System.out.println("PASS: shared OFF/All/specific Lever reserves, actual transfer guards, concurrent Buttons, metadata reload/unload, immediate release, manual bypass and cached rules.");
    }
    private static void pourLimits(HolderLookup.Provider lookup) throws Exception {
        var budget=new FoundryControlPourBudget();
        check(budget.remaining()==-1,"New controls are unlimited, not exhausted");
        budget.setRemaining(11);var id=UUID.randomUUID();
        check(budget.claim(id,BlockPos.ZERO,54,false)==11&&budget.spend(id,6)&&budget.remaining()==5,"Fractional ingot allowance preserves every internal molten unit");
        var copy=new FoundryControlPourBudget();copy.load(budget.save());
        check(copy.remaining()==5&&!copy.canSpend(id,6),"Fractional allowance/claim survives reload without rounding or overspending");
        budget.setRemaining(12);budget.release(id);
        var first=UUID.randomUUID();var second=UUID.randomUUID();var third=UUID.randomUUID();
        check(budget.claim(first,BlockPos.ZERO,6,true)==6&&budget.claim(second,BlockPos.ZERO.east(),6,true)==6
                &&budget.claim(third,BlockPos.ZERO.west(),6,true)==0,"Shared admission reserves two castings, never three");
        budget.release(first);check(budget.available()==6&&budget.remaining()==12,"Interrupted claim returns allowance without spending it");
        budget.setRemaining(0);check(budget.remaining()==0&&budget.available()==0,"Exhausted zero never means unlimited");
        copy.load(new CompoundTag());check(copy.remaining()==-1,"Older controls without allowance data migrate to unlimited");

        for(boolean isLever:new boolean[]{true,false}) {
            var f=new Fixture(lookup,108,0);
            f.fiveFaucets();
            var c=f.control(isLever,"all",false,true,0,false,CONTROL);c.setPourLimit(2);
            if(isLever)f.powered(c,true);else f.press(c);
            f.tick(1);
            check(f.faucets.stream().filter(FoundryFaucetBlockEntity::isPouring).count()==2,"Exactly two of five Faucets admitted from a shared two-unit budget; lever="+isLever+" active="+f.faucets.stream().filter(FoundryFaucetBlockEntity::isPouring).count()+" remaining="+c.pourRemaining()+" claims="+c.pourBudget.reservations());
            var chosen=f.faucets.stream().filter(FoundryFaucetBlockEntity::isPouring).map(FoundryFaucetBlockEntity::getBlockPos).toList();
            var sorted=f.faucets.stream().map(FoundryFaucetBlockEntity::getBlockPos).sorted(FoundryVesselSnapshot.ORDER).limit(2).toList();
            check(new HashSet<>(chosen).equals(new HashSet<>(sorted)),"Admission follows deterministic physical Faucet order");
            f.tick(50);
            check(f.targets.stream().filter(FoundryBasinBlockEntity::isFull).count()==2&&c.pourRemaining()==0&&f.amount(IRON)==96,"Combined successful transfers consume exactly twelve units");
            check(f.faucets.stream().noneMatch(FoundryFaucetBlockEntity::isPouring),"Exhaustion stops every stream using native residual animation");
            if(isLever)check(!c.getBlockState().getValue(BlockStateProperties.POWERED),"Allowance exhaustion physically turns Lever OFF even without depletion auto-off");
            var tag=c.getUpdateTag(lookup);var restored=new FoundryControlBlockEntity(c.getBlockPos(),c.getBlockState());restored.handleUpdateTag(tag,lookup);
            check(restored.pourRemaining()==0,"Exhausted countdown persists independently of unlimited default");
            if(!isLever){f.collect(f.targets.indexOf(f.targets.stream().filter(FoundryBasinBlockEntity::isFull).findFirst().orElseThrow()));f.press(c);f.tick(40);check(f.amount(IRON)==96,"Repeated Button press cannot reset an exhausted allowance");}
        }
        var f=new Fixture(lookup,108,0);f.faucet(Direction.NORTH,IRON,false);f.faucet(Direction.SOUTH,IRON,true);
        var c=f.control(true,"all",false,true,0,false,CONTROL);c.setPourLimit(2);f.powered(c,true);f.tick(45);
        check(f.targets.get(0).isEmpty()&&f.targets.get(1).isFull()&&c.pourRemaining()==6,"Nine-unit Basin skipped while smaller Table fits shared allowance");
        check(c.getBlockState().getValue(BlockStateProperties.POWERED),"Lever stays ON with insufficient allowance for another complete casting");
        f=new Fixture(lookup,108,0);f.faucet(Direction.NORTH,IRON,false);f.faucet(Direction.SOUTH,IRON,true);
        c=f.control(false,"all",false,true,0,false,CONTROL);c.setPourLimit(10);f.press(c);f.tick(160);
        check(f.targets.stream().allMatch(FoundryBasinBlockEntity::isFull)&&c.pourRemaining()==0&&f.amount(IRON)==48,"Mixed Basin/Table costs share exact sixty-unit allowance");

        f=new Fixture(lookup,30,0);f.faucet(Direction.NORTH,IRON,false);
        c=f.control(true,"all",false,false,1,false,CONTROL);c.setPourLimit(2);f.powered(c,true);f.tick(90);
        check(f.targets.getFirst().getMoltenAmount()==12&&f.amount(IRON)==18&&c.pourRemaining()==0,"Partial casting stops at allowance without consuming reserve");
        f=new Fixture(lookup,18,18);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,GOLD,true);
        c=f.control(false,"all",false,true,2,false,CONTROL);c.setPourLimit(2);f.press(c);f.tick(50);
        check(f.amount(IRON)==12&&f.amount(GOLD)==12&&c.pourRemaining()==0,"All independently protects each metal's reserve while sharing one budget");

        f=new Fixture(lookup,108,0);
        f.fiveFaucets();
        c=f.control(false,"all",false,true,0,false,CONTROL);c.update(new FoundryControlSettings("all",false,true,0,false,true));c.setPourLimit(2);
        f.press(c);check(f.faucets.stream().noneMatch(FoundryFaucetBlockEntity::isPouring),"Coordinated batch waits when entire group cannot fit allowance");
        c.setPourLimit(5);f.press(c);check(f.faucets.stream().allMatch(FoundryFaucetBlockEntity::isPouring),"Coordinated Button admits all five together once budget fits");
        f.tick(50);check(c.pourRemaining()==0&&f.amount(IRON)==78,"Coordinated transfers remain within exact shared budget");
        for(boolean isLever:new boolean[]{true,false}) {
            f=new Fixture(lookup,30,0);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,IRON,true);
            c=f.control(isLever,"all",false,true,0,false,CONTROL);c.update(new FoundryControlSettings("all",false,true,0,false,true));c.setPourLimit(2);
            f.targets.get(0).insert(IRON,6);
            if(isLever)f.powered(c,true);else f.press(c);
            f.tick(30);check(f.targets.get(1).isEmpty()&&c.pourRemaining()==12,"Coordinated control waits for occupied matching target");
            f.collect(0);
            if(!isLever) {f.tick(30);check(f.targets.stream().allMatch(FoundryBasinBlockEntity::isEmpty),"Button does not queue a later coordinated retry");f.press(c);}
            f.tick(1);check(f.faucets.stream().allMatch(FoundryFaucetBlockEntity::isPouring),"Ready coordinated group starts in same server tick");
            f.tick(50);check(c.pourRemaining()==0&&f.targets.stream().allMatch(FoundryBasinBlockEntity::isFull),"Coordinated ready targets complete normally");
        }
        f=new Fixture(lookup,18,0);f.faucet(Direction.NORTH,IRON,true);
        f.faucet(new BlockPos(2,0,0),Direction.WEST,IRON,true); // Adjacent but facing away from this Foundry.
        c=f.control(false,"all",false,true,0,false,CONTROL);c.update(new FoundryControlSettings("all",false,true,0,false,true));c.setPourLimit(1);f.press(c);
        check(f.faucets.get(0).isPouring()&&!f.faucets.get(1).isPouring(),"Coordinated cohort excludes nearby Faucets attached outside this network");
        // Persist control allowance and Faucet job together during an in-progress Basin casting.
        f=new Fixture(lookup,108,0);var faucet=f.faucet(Direction.NORTH,IRON,false);
        c=f.control(true,"all",false,true,0,false,CONTROL);c.setPourLimit(9);f.powered(c,true);f.tick(25);
        int remaining=c.pourRemaining(),stored=f.amount(IRON);
        var controlTag=c.getUpdateTag(lookup);var faucetTag=faucet.saveWithoutMetadata(lookup);
        var restoredControl=new FoundryControlBlockEntity(c.getBlockPos(),c.getBlockState());restoredControl.handleUpdateTag(controlTag,lookup);restoredControl.setLevel(f.world);f.world.entities.put(c.getBlockPos(),restoredControl);restoredControl.onLoad();
        var restoredFaucet=new FoundryFaucetBlockEntity(faucet.getBlockPos(),faucet.getBlockState());restoredFaucet.loadWithComponents(faucetTag,lookup);restoredFaucet.setLevel(f.world);f.world.entities.put(faucet.getBlockPos(),restoredFaucet);f.faucets.set(0,restoredFaucet);
        check(restoredControl.pourRemaining()==remaining,"Mid-cast exact allowance survives reload");
        f.tick(160);check(restoredControl.pourRemaining()==0&&f.targets.getFirst().isFull()&&f.amount(IRON)==54,"Restored job resumes its existing claim without duplicated allowance");
        check(stored>=f.amount(IRON),"Reload never creates molten inventory");
        // Cancellation releases commitments but never refunds transfers that actually happened.
        f=new Fixture(lookup,108,0);faucet=f.faucet(Direction.NORTH,IRON,false);
        c=f.control(true,"all",false,true,0,false,CONTROL);c.setPourLimit(9);f.powered(c,true);f.tick(5);
        f.powered(c,false);f.tick(25);
        check(c.pourRemaining()==54&&c.pourBudget.available()==54&&f.amount(IRON)==108,"Interrupted warmup releases claim without spending allowance");
        f.powered(c,true);f.tick(25);int beforeUnload=c.pourRemaining();
        var savedControl=c.getUpdateTag(lookup);f.world.entities.remove(c.getBlockPos());f.world.unloaded=new HashSet<>(Set.of(c.getBlockPos()));f.tick(5);
        check(!faucet.isPouring()&&c.pourRemaining()==beforeUnload,"Unloaded source stops safely without consuming allowance");
        f.world.unloaded.clear();restoredControl=new FoundryControlBlockEntity(c.getBlockPos(),c.getBlockState());restoredControl.handleUpdateTag(savedControl,lookup);restoredControl.setLevel(f.world);f.world.entities.put(c.getBlockPos(),restoredControl);restoredControl.onLoad();
        f.tick(170);check(f.targets.getFirst().isFull()&&restoredControl.pourRemaining()==0&&f.amount(IRON)==54,"Reload reconciles cancelled claim and Lever resumes exact remaining casting");
        f=new Fixture(lookup,18,18);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,GOLD,true);
        var ironControl=f.control(true,"minecraft:iron",false,true,0,false,CONTROL);
        var goldControl=f.control(true,"minecraft:gold",false,true,0,false,OTHER);
        ironControl.setPourLimit(1);goldControl.setPourLimit(1);f.powered(ironControl,true);f.powered(goldControl,true);f.tick(50);
        check(ironControl.pourRemaining()==0&&goldControl.pourRemaining()==0&&f.amount(IRON)==12&&f.amount(GOLD)==12,"Independent controls have independent shared budgets");
        f=new Fixture(lookup,12,0);f.faucet(Direction.NORTH,IRON,true);c=f.control(true,"",false,true,0,false,CONTROL);c.setPourLimit(2);f.powered(c,true);f.tick(40);
        check(c.pourRemaining()==12&&f.amount(IRON)==12,"Unassigned control neither pours nor consumes allowance");
        // Select unlimited after finite exhaustion; only the user reactivates an OFF Lever.
        for(boolean isLever:new boolean[]{true,false}) {
            f=new Fixture(lookup,30,0);f.faucet(Direction.NORTH,IRON,true);
            c=f.control(isLever,"all",false,true,0,false,CONTROL);c.setPourLimit(1);
            if(isLever)f.powered(c,true);else f.press(c);
            f.tick(45);check(c.pourRemaining()==0&&f.amount(IRON)==24,"Finite countdown exhausts exactly once");
            if(isLever)check(!c.getBlockState().getValue(BlockStateProperties.POWERED),"Finite exhaustion physically switches Lever off");
            f.collect(0);c.setPourLimit(-1);
            check(c.pourRemaining()==-1,"Unlimited remains selectable after exhaustion");
            var unlimitedTag=c.getUpdateTag(lookup);
            var reloaded=new FoundryControlBlockEntity(c.getBlockPos(),c.getBlockState());reloaded.handleUpdateTag(unlimitedTag,lookup);
            check(reloaded.pourRemaining()==-1,"Reselected unlimited persists distinctly from zero");
            if(isLever)f.powered(c,true);else f.press(c);
            f.tick(45);check(f.targets.getFirst().isFull()&&c.pourRemaining()==-1&&f.amount(IRON)==18,"All pours again with no countdown after selecting unlimited");
            f.collect(0);f.tick(45);
            if(isLever)check(f.targets.getFirst().isFull()&&f.amount(IRON)==12&&c.getBlockState().getValue(BlockStateProperties.POWERED),"Unlimited Lever continues casting without Pour Limit shutoff");
            else {
                check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==18,"Unlimited Button retains one-shot behavior");
                f.press(c);f.tick(45);check(f.targets.getFirst().isFull()&&f.amount(IRON)==12&&c.pourRemaining()==-1,"Unlimited Button accepts subsequent manual press");
            }
        }
        System.out.println("PASS: shared pour budgets, five-Faucet deterministic admission, fractional persistence, mixed casts, reserves, physical OFF, coordinated starts and no Button retry.");
    }
    public static void run(HolderLookup.Provider lookup) throws Exception {
        sharedReserves(lookup);
        pourLimits(lookup);
        var f=new Fixture(lookup,24,0);var faucet=f.faucet(Direction.NORTH,IRON,true);var lever=f.control(true,"minecraft:iron",false,true,0,false,CONTROL);f.powered(lever,true);
        f.tick(40);check(f.targets.getFirst().isFull()&&f.amount(IRON)==18,"Continuous Lever fills first casting through native six-unit transfer");
        f.collect(0);f.tick(40);check(f.targets.getFirst().isFull()&&f.amount(IRON)==12,"Continuous Lever starts next available casting");
        f.collect(0);f.powered(lever,false);f.tick(40);check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==12,"OFF stops only its automation requests");
        f=new Fixture(lookup,24,0);faucet=f.faucet(Direction.NORTH,IRON,true);var button=f.control(false,"minecraft:iron",false,true,0,false,CONTROL);
        f.press(button);f.tick(40);check(f.targets.getFirst().isFull()&&f.amount(IRON)==18,"Button casts once");
        f.collect(0);f.tick(100);check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==18,"Held pulse never schedules a second casting or future retry");
        f.press(button);f.tick(40);check(f.targets.getFirst().isFull()&&f.amount(IRON)==12,"A later press starts a new completed job");
        f=new Fixture(lookup,12,12);var ironF=f.faucet(Direction.NORTH,IRON,true);var goldF=f.faucet(Direction.SOUTH,GOLD,true);
        lever=f.control(true,"minecraft:iron",false,true,0,false,CONTROL);f.powered(lever,true);f.tick(40);
        check(f.targets.get(0).isFull()&&f.targets.get(1).isEmpty()&&f.amount(IRON)==6&&f.amount(GOLD)==12,"Specific controls match only explicit Faucet locks");
        var all=f.control(true,"all",false,true,2,false,OTHER);f.powered(all,true);f.collect(0);f.tick(40);
        check(f.targets.get(0).isEmpty()&&f.targets.get(1).isEmpty(),"Active All takes priority even when its reserves reject pours; no specific fallback");
        f.powered(all,false);f.tick(40);check(f.targets.get(0).isEmpty()&&f.amount(IRON)==6,"OFF All still protects its configured reserve");
        all.update(new FoundryControlSettings("all",false,true,0,false));f.tick(40);check(f.targets.get(0).isFull()&&f.amount(IRON)==0,"Specific resumes once shared All reserve is cleared");
        f=new Fixture(lookup,12,12);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,GOLD,true);button=f.control(false,"all",false,true,0,false,CONTROL);
        f.press(button);check(f.faucets.stream().allMatch(FoundryFaucetBlockEntity::isPouring),"All Button starts independent metals simultaneously");f.tick(40);
        check(f.targets.stream().allMatch(FoundryBasinBlockEntity::isFull)&&f.amount(IRON)==6&&f.amount(GOLD)==6,"One casting per Faucet with exact separate metal quantities");
        f=new Fixture(lookup,12,0);f.faucet(Direction.NORTH,null,true);lever=f.control(true,"minecraft:iron",false,false,0,false,CONTROL);f.powered(lever,true);f.tick(30);
        check(f.targets.getFirst().isEmpty(),"Specific control does not adopt an unlocked Faucet");check(lever.select("all"),"Reassign All");f.tick(35);check(f.targets.getFirst().isFull(),"All respects unlocked Controller-default metal selection");
        f=new Fixture(lookup,102,0);f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",true,true,0,false,CONTROL);f.press(button);f.tick(30);check(f.targets.getFirst().isEmpty(),"Full-Foundry gate rejects partial inventory");
        f.owner.getOwnedTankNetwork().insert(IRON,6);f.press(button);f.tick(40);check(f.targets.getFirst().isFull()&&f.amount(IRON)==102,"Full admission stays latched after initial transfer lowers volume");
        f=new Fixture(lookup,18,0);f.faucet(Direction.NORTH,IRON,true);f.faucet(Direction.SOUTH,IRON,true);button=f.control(false,"all",false,true,1,false,CONTROL);f.press(button);f.tick(40);
        check(f.amount(IRON)==6&&f.targets.stream().allMatch(FoundryBasinBlockEntity::isFull),"Concurrent casts never consume six-unit minimum reserve");
        f=new Fixture(lookup,12,0);f.faucet(Direction.NORTH,IRON,false);button=f.control(false,"minecraft:iron",false,true,0,false,CONTROL);f.press(button);f.tick(80);check(f.targets.getFirst().isEmpty(),"Complete-cast requirement rejects insufficient Basin amount");
        button.update(new FoundryControlSettings("minecraft:iron",false,false,0,false));f.press(button);f.tick(100);check(f.targets.getFirst().getMoltenAmount()==12&&f.amount(IRON)==0&&!f.faucets.getFirst().isPouring(),"Partial Button start stops at depletion without retry");
        f.owner.getOwnedTankNetwork().insert(IRON,54);f.tick(80);check(f.targets.getFirst().getMoltenAmount()==12,"Refill does not resurrect an exhausted Button job");f.press(button);f.tick(40);check(f.targets.getFirst().getMoltenAmount()==12,"Button skips occupied partial targets");
        f=new Fixture(lookup,6,0);f.faucet(Direction.NORTH,IRON,true);lever=f.control(true,"minecraft:iron",false,true,0,true,CONTROL);f.powered(lever,true);f.tick(60);
        check(!lever.getBlockState().getValue(BlockStateProperties.POWERED)&&f.amount(IRON)==0,"Depletion auto-off uses native Lever power update");
        f=new Fixture(lookup,18,0);faucet=f.faucet(Direction.NORTH,IRON,false);lever=f.control(true,"all",false,false,0,false,CONTROL);f.powered(lever,true);f.tick(5);f.powered(lever,false);f.tick(25);
        check(!faucet.isPouring()&&f.targets.getFirst().isEmpty()&&f.amount(IRON)==18,"Early OFF preserves warmup/drain and transfers nothing");
        // Manual starts are not stopped by inactive custom controls or their reserve settings.
        f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);lever=f.control(true,"all",false,true,99,false,CONTROL);faucet.startPouring(IRON);f.tick(40);
        check(f.targets.getFirst().isFull()&&f.amount(IRON)==6,"Manual Faucet pouring remains independent");
        // Bound job identity and native NBT prevent replacement/reload duplication.
        f=new Fixture(lookup,54,0);faucet=f.faucet(Direction.NORTH,IRON,false);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(20);
        int inserted=f.targets.getFirst().getMoltenAmount();check(inserted>0&&inserted<54,"In-progress Basin cast");
        check(!faucet.getUpdateTag(lookup).contains("ControlJob")&&faucet.saveWithoutMetadata(lookup).contains("ControlJob"),"Job metadata is persisted server-side without bloating stream synchronization packets");
        var faucetTag=faucet.saveWithoutMetadata(lookup);var target=f.targets.getFirst();var targetTag=target.saveWithoutMetadata(lookup);
        var reloadedTarget=new FoundryBasinBlockEntity(target.getBlockPos(),target.getBlockState());reloadedTarget.handleUpdateTag(targetTag,lookup);reloadedTarget.setLevel(f.world);f.world.entities.put(target.getBlockPos(),reloadedTarget);f.targets.set(0,reloadedTarget);
        var reloadedFaucet=new FoundryFaucetBlockEntity(faucet.getBlockPos(),faucet.getBlockState());reloadedFaucet.handleUpdateTag(faucetTag,lookup);reloadedFaucet.setLevel(f.world);f.world.entities.put(faucet.getBlockPos(),reloadedFaucet);f.faucets.set(0,reloadedFaucet);
        f.tick(160);check(reloadedTarget.isFull()&&f.amount(IRON)==0,"Persisted one-shot resumes only its remaining amount, no duplication");
        f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(2);
        target=f.targets.getFirst();var replacement=new FoundryTableBlockEntity(target.getBlockPos(),target.getBlockState());replacement.setLevel(f.world);f.world.entities.put(target.getBlockPos(),replacement);f.tick(30);
        check(replacement.isEmpty()&&f.amount(IRON)==12,"Destroy/replace target cancels job before first transfer");
        f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(2);
        f.world.destroyBlock(f.owner.getBlockPos(),false,null,512);f.tick(30);
        check(!faucet.isPouring()&&f.targets.getFirst().isEmpty()&&FoundryDetachedVessels.get(f.world).snapshots().values().iterator().next().contents().get(IRON)==12,"Controller removal cancels jobs without losing detached metal");
        f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.world.unloaded=new HashSet<>(Set.of(button.getBlockPos()));f.tick(30);
        check(!faucet.isPouring()&&f.amount(IRON)==12,"Unloaded source cancels safely without forcing chunks");
        f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(1);
        var newControl=new FoundryControlBlockEntity(button.getBlockPos(),button.getBlockState());newControl.setLevel(f.world);f.world.entities.put(button.getBlockPos(),newControl);newControl.refresh();f.tick(35);
        check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==12,"A replacement Button at the same coordinates cannot inherit a prior press");
        // Powered ordinary controls never initiate Foundry pouring.
        for(var ordinary:List.of(Blocks.LEVER,Blocks.STONE_BUTTON,ModBlocks.STEEL_LEVER.get(),Blocks.REDSTONE_BLOCK)) {
            f=new Fixture(lookup,12,0);faucet=f.faucet(Direction.NORTH,IRON,true);
            var powered=ordinary.defaultBlockState();
            if(powered.hasProperty(BlockStateProperties.POWERED))powered=powered.setValue(BlockStateProperties.POWERED,true);
            f.world.blocks.put(CONTROL,powered);
            f.tick(40);check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==12&&!faucet.isPouring(),"Ordinary redstone cannot initiate auto-pour: "+ordinary);
        }
        // Configuration and native activation with no assignment never request a pour.
        f=new Fixture(lookup,12,0);f.faucet(Direction.NORTH,IRON,true);lever=f.control(true,"",false,false,0,false,CONTROL);f.powered(lever,true);f.tick(30);
        check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==12,"Unassigned powered Lever does nothing");
        // Button rising edge is not replayed by a still-powered press call.
        button=f.control(false,"all",false,true,0,false,OTHER);f.press(button);f.tick(40);f.collect(0);
        ((net.chriskatze.katzencraftmetals.block.custom.FoundryButtonBlock)button.getBlockState().getBlock()).press(button.getBlockState(),f.world,button.getBlockPos(),null);
        f.tick(40);check(f.targets.getFirst().isEmpty()&&f.amount(IRON)==6,"High pulse/repeated callback does not duplicate one-shot job");
        // Warmup jobs persist the identity of an EMPTY receiver as well as their bound metal.
        f=new Fixture(lookup,6,0);faucet=f.faucet(Direction.NORTH,IRON,true);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(1);
        target=f.targets.getFirst();targetTag=target.saveWithoutMetadata(lookup);faucetTag=faucet.saveWithoutMetadata(lookup);
        var sourceTag=button.saveWithoutMetadata(lookup);var reloadedSource=new FoundryControlBlockEntity(button.getBlockPos(),button.getBlockState());
        reloadedSource.handleUpdateTag(sourceTag,lookup);reloadedSource.setLevel(f.world);f.world.entities.put(button.getBlockPos(),reloadedSource);reloadedSource.onLoad();
        var warmTarget=new FoundryTableBlockEntity(target.getBlockPos(),target.getBlockState());warmTarget.handleUpdateTag(targetTag,lookup);warmTarget.setLevel(f.world);f.world.entities.put(target.getBlockPos(),warmTarget);f.targets.set(0,warmTarget);
        var warmFaucet=new FoundryFaucetBlockEntity(faucet.getBlockPos(),faucet.getBlockState());warmFaucet.handleUpdateTag(faucetTag,lookup);warmFaucet.setLevel(f.world);f.world.entities.put(faucet.getBlockPos(),warmFaucet);f.faucets.set(0,warmFaucet);
        f.tick(40);check(warmTarget.isFull()&&f.amount(IRON)==0,"Save/reload during stream warmup resumes original empty target once");
        // Rebuild ownership/candidate caches after valid Tank expansion without cancelling a bound casting.
        f=new Fixture(lookup,54,0);faucet=f.faucet(Direction.NORTH,IRON,false);button=f.control(false,"all",false,true,0,false,CONTROL);f.press(button);f.tick(10);
        FoundryDismantlingChecks.tanks(f.world,Set.of(BlockPos.ZERO,BlockPos.ZERO.east()));
        FoundryTankNetwork.handleTankPlaced(f.world,BlockPos.ZERO.east(),BlockPos.ZERO);
        f.tick(160);check(f.targets.getFirst().isFull()&&f.amount(IRON)==0,"Tank expansion preserves bound job, exact quantity and cache invalidation");
        // Saved state drives the same rendering predicates seen by each multiplayer client.
        var client=new FoundryFaucetBlockEntity(faucet.getBlockPos(),faucet.getBlockState());client.handleUpdateTag(faucet.getUpdateTag(lookup),lookup);
        check(client.isPouring()==faucet.isPouring()&&Objects.equals(client.getPouringMetal(),faucet.getPouringMetal())&&client.getStreamAnimationStep()==faucet.getStreamAnimationStep(),"Native Faucet update tag carries unchanged client-visible stream state");
        // Identical control positions in independent dimensions/worlds do not share requests or quantities.
        var separate=new Fixture(lookup,12,0);separate.faucet(Direction.NORTH,IRON,true);var independent=separate.control(true,"all",false,true,0,false,CONTROL);separate.powered(independent,true);separate.tick(40);
        check(separate.amount(IRON)==6&&f.amount(IRON)==0,"Independent worlds keep control requests/storage isolated");
        System.out.println("PASS: real control-driven Faucet transfers, continuous/repeated/one-shot/All/locks/full/reserve/partial/depletion/manual, native NBT resume, target identity, detached storage and unload safety.");
    }
}
