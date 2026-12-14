package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.*;

/** Requests/reservations only. Actual animation, six-unit transfer, rollback and synchronization stay in the Faucet. */
public final class FoundryControlAutomation {
    private record Request(BlockPos source,UUID identity,boolean button,FoundryControlSettings settings) {}
    static final class Job {
        UUID jobId=UUID.randomUUID();
        BlockPos source;
        final BlockPos target,controller;
        final UUID owner,targetIdentity;
        UUID sourceIdentity;
        final boolean button;
        final int capacity;
        int remaining;
        FoundryControlSettings settings;
        Job(Request request,FoundryTankNetwork network,FoundryBasinBlockEntity basin) {
            source=request.source();sourceIdentity=request.identity();button=request.button();settings=request.settings();target=basin.getBlockPos();
            controller=network.getAttachedController().getBlockPos();owner=network.getOwnerId();capacity=basin.getRequiredMoltenAmount();
            remaining=basin.getRemainingCapacity();targetIdentity=basin.getCastingIdentity();
            // Also persist newly introduced identities in older empty-container/control saves.
            basin.setChanged();var sourceControl=control(basin.getLevel(),source);if(sourceControl!=null)sourceControl.setChanged();
        }
        Job(CompoundTag tag) {
            if(tag.hasUUID("JobIdentity"))jobId=tag.getUUID("JobIdentity");
            sourceIdentity=tag.getUUID("SourceIdentity");source=BlockPos.of(tag.getLong("Source"));target=BlockPos.of(tag.getLong("Target"));controller=BlockPos.of(tag.getLong("Controller"));owner=tag.getUUID("Owner");
            targetIdentity=tag.getUUID("TargetIdentity");button=tag.getBoolean("Button");capacity=tag.getInt("Capacity");remaining=tag.getInt("Remaining");settings=FoundryControlSettings.load(tag.getCompound("Settings"));
        }
        CompoundTag save() {
            var t=new CompoundTag();t.putUUID("JobIdentity",jobId);t.putUUID("SourceIdentity",sourceIdentity);t.putLong("Source",source.asLong());t.putLong("Target",target.asLong());t.putLong("Controller",controller.asLong());t.putUUID("Owner",owner);
            t.putUUID("TargetIdentity",targetIdentity);t.putBoolean("Button",button);t.putInt("Capacity",capacity);t.putInt("Remaining",remaining);t.put("Settings",settings.save());return t;
        }
        static Job load(CompoundTag tag) {
            if(!tag.hasUUID("Owner")||!tag.hasUUID("TargetIdentity")||!tag.hasUUID("SourceIdentity"))return null;
            var j=new Job(tag);return (j.capacity==6||j.capacity==54)&&j.remaining>0&&j.remaining<=j.capacity&&j.remaining%6==0&&!j.settings.choice().isEmpty()?j:null;
        }
    }
    private static final class State {
        final Set<BlockPos> controls=new HashSet<>();long revision,registration;
        final WeakHashMap<FoundryControllerBlockEntity,Topology> networks=new WeakHashMap<>();
    }
    private static final class Topology {
        long structure,registration,plannedTick=Long.MIN_VALUE,plannedStorage=-1,plannedRevision=-1;
        List<BlockPos> controls,candidates;
        Set<BlockPos> tanks;
        long reserveRevision=Long.MIN_VALUE,plannedClaims=Long.MIN_VALUE;
        Map<ResourceLocation,Integer> reserveRules=Map.of();
        int allReserve;
        Map<BlockPos,Request> starts=Map.of();
        final Map<BlockPos,Request> policies=new HashMap<>();
        long faucetsTick=Long.MIN_VALUE;
        List<FoundryFaucetBlockEntity> cachedFaucets=List.of();
    }
    private static final Map<Level,State> STATES=new WeakHashMap<>();
    private FoundryControlAutomation() {}
    public static void register(FoundryControlBlockEntity control) {
        var level=control.getLevel();if(level==null||level.isClientSide)return;
        var state=STATES.computeIfAbsent(level,ignored->new State());if(state.controls.add(control.getBlockPos())){state.revision++;state.registration++;}
    }
    static void loaded(FoundryControlBlockEntity c){register(c);var s=STATES.get(c.getLevel());if(s!=null){s.registration++;s.revision++;}}
    static long revision(Level level){var s=STATES.get(level);return s==null?0:s.revision;}
    public static void changed(Level level){var s=STATES.get(level);if(s!=null)s.revision++;}
    static void remove(Level level,BlockPos pos){var s=STATES.get(level);if(s!=null&&s.controls.remove(pos)){s.revision++;s.registration++;}}
    private static Topology topology(Level level,FoundryTankNetwork network) {
        var state=STATES.computeIfAbsent(level,ignored->new State());var owner=network.getAttachedController();
        var t=state.networks.get(owner);
        // Registration changes are infrequent; settings/power changes only invalidate the per-tick plan below.
        if(t==null||t.structure!=network.getStructureRevision()||t.registration!=state.registration) {
            t=new Topology();t.structure=network.getStructureRevision();t.registration=state.registration;
            var controls=new ArrayList<BlockPos>();var cells=network.getTankPositions();t.tanks=Set.copyOf(cells);
            for(var pos:state.controls) {
                if(!level.hasChunkAt(pos)||!(level.getBlockEntity(pos) instanceof FoundryControlBlockEntity c))continue;
                boolean near=cells.stream().anyMatch(p->Math.abs(p.getX()-pos.getX())<=4&&Math.abs(p.getY()-pos.getY())<=4&&Math.abs(p.getZ()-pos.getZ())<=4);
                if(!near)continue;
                if(!c.connectedTanks().equals(cells))c.refreshNow();
                if(c.connectedTanks().equals(cells))controls.add(pos);
            }
            controls.sort(FoundryVesselSnapshot.ORDER);t.controls=List.copyOf(controls);
            var candidates=new TreeSet<BlockPos>(FoundryVesselSnapshot.ORDER);
            for(var tank:cells)for(var d:Direction.values()){var p=tank.relative(d);if(!cells.contains(p))candidates.add(p);}
            t.candidates=List.copyOf(candidates);state.networks.put(owner,t);
        }
        return t;
    }
    private static FoundryControlBlockEntity control(Level level,BlockPos pos) {
        return level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof FoundryControlBlockEntity c&&!c.isRemoved()?c:null;
    }
    static int sharedReserve(Level level,FoundryTankNetwork network,ResourceLocation metal) {
        if(!(level instanceof ServerLevel server))return 0;
        var t=topology(level,network);var claims=FoundryControlClaims.get(server);
        claims.pruneLoadedInvalid(server);
        if(t.reserveRevision!=claims.revision()) {
            var rules=claims.reserveRules(t.tanks);t.allReserve=rules.getOrDefault(FoundryControlSettings.ALL,0);
            var metals=new HashMap<ResourceLocation,Integer>();
            rules.forEach((choice,units)->{if(!choice.equals(FoundryControlSettings.ALL))metals.put(ResourceLocation.parse(choice),units);});
            t.reserveRules=Map.copyOf(metals);t.reserveRevision=claims.revision();
        }
        return Math.max(t.allReserve,t.reserveRules.getOrDefault(metal,0));
    }
    private static Request leverRequest(Level level,FoundryTankNetwork network,FoundryFaucetBlockEntity faucet,Topology t) {
        Request specific=null;
        for(var pos:t.controls) {
            var c=control(level,pos);if(c==null||!c.isLever()||!level.getBlockState(pos).getValue(BlockStateProperties.POWERED))continue;
            var s=c.settings();if(s.choice().isEmpty())continue;
            if(s.choice().equals(FoundryControlSettings.ALL))return policy(t,c,s);
            if(faucet.getSelectedOutputMetalId().map(id->id.toString().equals(s.choice())).orElse(false))specific=policy(t,c,s);
        }
        return specific;
    }
    private static Request policy(Topology t,FoundryControlBlockEntity source,FoundryControlSettings settings) {
        var pos=source.getBlockPos();
        var existing=t.policies.get(pos);
        if(existing!=null&&existing.settings()==settings&&existing.identity().equals(source.identity()))return existing;
        var request=new Request(pos,source.identity(),false,settings);t.policies.put(pos,request);return request;
    }
    private static boolean matches(Request r,FoundryFaucetBlockEntity faucet) {
        return matches(r.settings(),faucet);
    }
    private static boolean matches(FoundryControlSettings settings,FoundryFaucetBlockEntity faucet) {
        return settings.choice().equals(FoundryControlSettings.ALL)
                ||faucet.getSelectedOutputMetalId().map(id->id.toString().equals(settings.choice())).orElse(false);
    }
    private static List<FoundryFaucetBlockEntity> faucets(Level level,Topology t) {
        long now=level.getGameTime();
        if(t.faucetsTick==now) {
            boolean valid=true;
            for(var f:t.cachedFaucets)if(f.isRemoved()||f.getLevel()!=level){valid=false;break;}
            if(valid)return t.cachedFaucets;
        }
        var result=new ArrayList<FoundryFaucetBlockEntity>();
        for(var pos:t.candidates)if(level.hasChunkAt(pos)&&level.getBlockEntity(pos) instanceof FoundryFaucetBlockEntity f&&!f.isRemoved()
                &&f.getBlockState().hasProperty(FoundryFaucetBlock.FACING)
                &&t.tanks.contains(pos.relative(f.getBlockState().getValue(FoundryFaucetBlock.FACING).getOpposite())))result.add(f);
        t.cachedFaucets=List.copyOf(result);
        t.faucetsTick=now;
        return t.cachedFaucets;
    }
    private static Map<BlockPos,Request> plan(Level level,FoundryTankNetwork network,Topology t,Request button) {
        var result=new LinkedHashMap<BlockPos,Request>();var available=new HashMap<>(network.getMoltenContents());
        var heights=FoundryTankAutoPourScheduler.createHeightAvailabilityMap(network);var busy=new HashSet<BlockPos>();
        var faucets=faucets(level,t);
        int maxCompleteCastY=Integer.MIN_VALUE;
        for(var f:faucets)if(f.isPouring()) {
            var candidate=FoundryTankAutoPourScheduler.createCandidate(level,network,f.getBlockPos(),f,true);
            if(candidate!=null) {
                boolean fullCast=f.controlJob==null||f.controlJob.settings.completeCast();
                if(f.controlJob!=null&&!f.controlJob.settings.completeCast())candidate=new FoundryTankAutoPourScheduler.FaucetPlanCandidate(candidate.faucetPos(),candidate.tankPos(),candidate.tankY(),candidate.metal(),6);
                FoundryTankAutoPourScheduler.reserveActivePour(candidate,available,heights);
                if(fullCast)maxCompleteCastY=Math.max(maxCompleteCastY,candidate.tankY());
            }
            var target=FoundryFaucetBlockEntity.findBasinTarget(level,f.getBlockPos());if(target!=null)busy.add(target.basin().getBlockPos());
        }
        // Group requests before admitting anything: coordinated starts are atomic per control.
        var groups=new LinkedHashMap<Request,List<FoundryFaucetBlockEntity>>();
        for(var f:faucets) {
            var request=button!=null?button:leverRequest(level,network,f,t);
            if(request!=null&&matches(request,f))groups.computeIfAbsent(request,ignored->new ArrayList<>()).add(f);
        }
        for(var group:groups.entrySet()) {
            var request=group.getKey();var source=control(level,request.source());
            if(source==null||source.pourRemaining()==0||request.settings().onlyFull()&&!network.isFull())continue;
            reconcile(source);
            int allowance=source.pourBudget.available();
            var beforeAvailable=request.settings().together()?new HashMap<>(available):null;
            var beforeHeights=request.settings().together()?new HashMap<>(heights):null;
            var beforeBusy=request.settings().together()?new HashSet<>(busy):null;
            int beforeMaxY=maxCompleteCastY;
            var admitted=new LinkedHashMap<BlockPos,Request>();
            for(var f:group.getValue()) {
                if(f.isPouring()||f.isDraining())continue;
                var candidate=FoundryTankAutoPourScheduler.createCandidate(level,network,f.getBlockPos(),f,false);
                var target=FoundryFaucetBlockEntity.findBasinTarget(level,f.getBlockPos());
                if(candidate==null||target==null||busy.contains(target.basin().getBlockPos())||button!=null&&!target.basin().isEmpty())continue;
                int cost=Math.min(candidate.requiredAmount(),allowance);
                if(cost<6||request.settings().completeCast()&&cost<candidate.requiredAmount())continue;
                int amount=request.settings().completeCast()?candidate.requiredAmount():FoundryFaucetBlockEntity.TRANSFER_AMOUNT;
                int reserve=Math.max(request.settings().reserveMoltenUnits(),sharedReserve(level,network,candidate.metal()));
                var reservation=new FoundryTankAutoPourScheduler.FaucetPlanCandidate(candidate.faucetPos(),candidate.tankPos(),candidate.tankY(),candidate.metal(),amount);
                if(available.getOrDefault(candidate.metal(),0)-reserve<amount||!FoundryTankAutoPourScheduler.canReserve(reservation,available,heights,maxCompleteCastY))continue;
                allowance-=cost;
                FoundryTankAutoPourScheduler.reserve(reservation,available,heights);
                if(request.settings().completeCast())maxCompleteCastY=Math.max(maxCompleteCastY,reservation.tankY());
                busy.add(target.basin().getBlockPos());admitted.put(f.getBlockPos(),request);
            }
            if(request.settings().together()&&admitted.size()!=group.getValue().size()) {
                available.clear();available.putAll(beforeAvailable);heights.clear();heights.putAll(beforeHeights);busy.clear();busy.addAll(beforeBusy);maxCompleteCastY=beforeMaxY;
            } else result.putAll(admitted);
        }
        return result;
    }
    private static FoundryTankNetwork network(FoundryFaucetBlockEntity f) {
        var state=f.getBlockState();if(!state.hasProperty(FoundryFaucetBlock.FACING))return null;
        var tank=f.getBlockPos().relative(state.getValue(FoundryFaucetBlock.FACING).getOpposite());
        return f.getLevel().hasChunkAt(tank)?f.resolveOwnedNetworkForTank(tank,true):null;
    }
    static void tick(FoundryFaucetBlockEntity f) {
        var level=f.getLevel();var state=STATES.get(level);if(state==null&&f.controlJob==null)return;
        var job=f.controlJob;
        if(job!=null&&(!level.hasChunkAt(job.source)||!level.hasChunkAt(job.target)||!level.hasChunkAt(job.controller))){f.stopPouring();return;}
        if(f.isPouring())return;
        if(f.isDraining()||state==null||state.controls.isEmpty())return;
        var network=network(f);if(network==null||!network.isActive())return;
        var t=topology(level,network);
        if(t.controls.isEmpty())return;
        var policy=leverRequest(level,network,f,t);
        if(policy==null||policy.settings().onlyFull()&&!network.isFull())return;
        var candidate=FoundryTankAutoPourScheduler.createCandidate(level,network,f.getBlockPos(),f,false);
        if(candidate==null||network.getMoltenAmount(candidate.metal())-Math.max(policy.settings().reserveMoltenUnits(),sharedReserve(level,network,candidate.metal()))
                <(policy.settings().completeCast()?candidate.requiredAmount():6))return;
        if(t.plannedTick!=level.getGameTime()||t.plannedStorage!=network.getStorageRevision()||t.plannedRevision!=state.revision||t.plannedClaims!=FoundryControlClaims.get((ServerLevel)level).revision()) {
            t.starts=plan(level,network,t,null);t.plannedTick=level.getGameTime();t.plannedStorage=network.getStorageRevision();t.plannedRevision=state.revision;t.plannedClaims=FoundryControlClaims.get((ServerLevel)level).revision();
        }
        var request=t.starts.get(f.getBlockPos());
        if(request!=null&&request.settings().together()) {
            for(var entry:t.starts.entrySet())if(entry.getValue().identity().equals(request.identity())
                    &&level.getBlockEntity(entry.getKey()) instanceof FoundryFaucetBlockEntity next)start(next,network,entry.getValue());
        } else if(request!=null)start(f,network,request);
    }
    private static void start(FoundryFaucetBlockEntity f,FoundryTankNetwork network,Request request) {
        if(f.isPouring()||f.isDraining())return;
        var target=FoundryFaucetBlockEntity.findBasinTarget(f.getLevel(),f.getBlockPos());if(target==null)return;
        var tank=f.getBlockPos().relative(f.getBlockState().getValue(FoundryFaucetBlock.FACING).getOpposite());
        var metal=f.resolveOutputMetal(tank);if(metal.isEmpty())return;
        var source=control(f.getLevel(),request.source());if(source==null||!source.identity().equals(request.identity()))return;
        var job=new Job(request,network,target.basin());
        if(source.pourBudget.claim(job.jobId,f.getBlockPos(),job.remaining,request.settings().completeCast())<6)return;
        source.budgetChanged();f.startPouring(metal.get());f.controlJob=job;f.setChanged();
    }
    public static void press(FoundryControlBlockEntity c) {
        if(!(c.getLevel() instanceof ServerLevel level)||c.settings().choice().isEmpty())return;c.refreshNow();var settings=c.settings();
        if(settings.choice().isEmpty()||!c.associated())return;
        var network=FoundryTankNetwork.findLoaded(level,c.connectedTanks().iterator().next());
        if(network==null||!network.isActive()||!network.getTankPositions().equals(c.connectedTanks()))return;
        var t=topology(level,network);var request=new Request(c.getBlockPos(),c.identity(),true,settings);
        var starts=plan(level,network,t,request);
        for(var e:starts.entrySet())if(level.getBlockEntity(e.getKey()) instanceof FoundryFaucetBlockEntity f)start(f,network,e.getValue());
    }
    static boolean valid(FoundryFaucetBlockEntity f,FoundryTankNetwork network,FoundryBasinBlockEntity target,ResourceLocation metal) {
        var j=f.controlJob;if(j==null)return true;var level=f.getLevel();
        if(!j.owner.equals(network.getOwnerId())||!target.getBlockPos().equals(j.target)||target.getRequiredMoltenAmount()!=j.capacity
                ||target.getMoltenAmount()!=j.capacity-j.remaining)return false;
        if(!j.targetIdentity.equals(target.getCastingIdentity()))return false;
        var source=control(level,j.source);if(source==null||!j.sourceIdentity.equals(source.identity()))return false;
        if(!source.connectedTanks().equals(network.getTankPositions()))source.refreshNow();
        if(!source.connectedTanks().equals(network.getTankPositions()))return false;
        if(source.pourRemaining()==0)return false;
        int availBefore=source.pourBudget.available();
        if(source.pourBudget.claim(j.jobId,f.getBlockPos(),j.remaining,source.settings().completeCast())<6)return false;
        if(source.pourBudget.available()!=availBefore)source.budgetChanged();
        if(j.button) {
            var current=source.settings();
            if(source.isLever()||!current.choice().equals(j.settings.choice()))return false;
            if(j.settings!=current){j.settings=current;f.setChanged();}
            return matches(j.settings,f);
        }
        var request=leverRequest(level,network,f,topology(level,network));
        if(request==null)return false;
        // Priority/settings may change without restarting the stream. Full is an admission gate only.
        if(!j.source.equals(request.source())||j.settings!=request.settings()) {
            var next=control(level,request.source());
            if(next==null||!next.identity().equals(request.identity()))return false;
            if(!j.sourceIdentity.equals(request.identity())) {
                if(next.pourBudget.claim(j.jobId,f.getBlockPos(),j.remaining,request.settings().completeCast())<6)return false;
                source.pourBudget.release(j.jobId);source.budgetChanged();next.budgetChanged();
            }
            j.source=request.source();j.sourceIdentity=request.identity();j.settings=request.settings();f.setChanged();
        }
        return matches(request,f);
    }
    static boolean canTransfer(FoundryFaucetBlockEntity f,FoundryTankNetwork network,ResourceLocation metal) {
        var j=f.controlJob;if(j==null)return true;
        var sourceControl=control(f.getLevel(),j.source);
        if(sourceControl==null||!sourceControl.identity().equals(j.sourceIdentity)||!sourceControl.pourBudget.canSpend(j.jobId,6))return false;
        int floor=Math.max(j.settings.reserveMoltenUnits(),sharedReserve(f.getLevel(),network,metal)),committed=0;
        var t=topology(f.getLevel(),network);
        for(var other:faucets(f.getLevel(),t)) {
            var job=other.controlJob;if(job==null||!other.isPouring()||!metal.equals(other.getPouringMetal()))continue;
            var source=control(f.getLevel(),job.source);
            if(source==null||!source.identity().equals(job.sourceIdentity))continue;
            FoundryControlSettings policy;
            if(job.button) {
                policy=source.settings();if(!policy.choice().equals(job.settings.choice()))continue;
            } else {
                var request=leverRequest(f.getLevel(),network,other,t);if(request==null)continue;
                policy=request.settings();
            }
            if(policy.completeCast()&&other!=f)committed+=job.remaining;
        }
        int own=j.settings.completeCast()?j.remaining:FoundryFaucetBlockEntity.TRANSFER_AMOUNT;
        return network.getMoltenAmount(metal)-floor>=committed+own;
    }
    static void transferred(FoundryFaucetBlockEntity f,int amount) {
        if(f.controlJob==null)return;var job=f.controlJob;
        var source=control(f.getLevel(),job.source);
        if(source==null||!source.identity().equals(job.sourceIdentity)||!source.pourBudget.spend(job.jobId,amount))throw new IllegalStateException("Unreserved Foundry transfer");
        source.budgetChanged();f.controlJob.remaining-=amount;f.setChanged();
        if(source.pourRemaining()==0){exhausted(source);return;}
        if(f.controlJob.remaining<=0)f.stopPouring();
    }
    static void released(FoundryFaucetBlockEntity f) {
        var job=f.controlJob;if(job==null||f.getLevel()==null)return;
        var source=control(f.getLevel(),job.source);
        if(source!=null&&source.identity().equals(job.sourceIdentity)){source.pourBudget.release(job.jobId);source.budgetChanged();}
    }
    private static void reconcile(FoundryControlBlockEntity c) {
        for(var claim:c.pourBudget.reservations().entrySet()) {
            if(!c.getLevel().hasChunkAt(claim.getValue()))continue;
            var be=c.getLevel().getBlockEntity(claim.getValue());
            if(be instanceof FoundryFaucetBlockEntity f&&f.isPouring()&&f.controlJob!=null
                    &&f.controlJob.jobId.equals(claim.getKey())&&f.controlJob.sourceIdentity.equals(c.identity()))continue;
            c.pourBudget.release(claim.getKey());c.budgetChanged();
        }
    }
    static void exhausted(FoundryControlBlockEntity c) {
        for(var pos:c.pourBudget.reservations().values()) {
            if(c.getLevel().hasChunkAt(pos)&&c.getLevel().getBlockEntity(pos) instanceof FoundryFaucetBlockEntity f
                    &&f.controlJob!=null&&f.controlJob.sourceIdentity.equals(c.identity()))f.stopPouring();
        }
        if(c.isLever()&&c.getBlockState().getValue(BlockStateProperties.POWERED)) {
            ((net.minecraft.world.level.block.LeverBlock)c.getBlockState().getBlock()).pull(c.getBlockState(),c.getLevel(),c.getBlockPos(),null);
            changed(c.getLevel());
        }
    }
    static void controlTick(FoundryControlBlockEntity c) {
        reconcile(c);if(c.pourRemaining()==0){exhausted(c);return;}
        if(!c.isLever()||!c.getBlockState().getValue(BlockStateProperties.POWERED))return;
        var s=c.settings();if(!s.autoOff()||s.choice().isEmpty()||!c.associated())return;
        var network=FoundryTankNetwork.findLoaded(c.getLevel(),c.connectedTanks().iterator().next());if(network==null||!network.isActive())return;
        boolean depleted=s.choice().equals(FoundryControlSettings.ALL)?network.isEmpty():network.getMoltenAmount(ResourceLocation.parse(s.choice()))==0;
        if(depleted){((net.minecraft.world.level.block.LeverBlock)c.getBlockState().getBlock()).pull(c.getBlockState(),c.getLevel(),c.getBlockPos(),null);changed(c.getLevel());}
    }
}
