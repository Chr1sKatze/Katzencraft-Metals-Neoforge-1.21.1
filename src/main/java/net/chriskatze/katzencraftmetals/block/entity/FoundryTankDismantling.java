package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Server-only edit transaction. Read old storage before any Controller cache is resolved. */
public final class FoundryTankDismantling {
    private FoundryTankDismantling() {}
    private static final ThreadLocal<Set<Level>> ACTIVE = ThreadLocal.withInitial(HashSet::new);
    /** One-shot placement refresh after connection BlockStates have settled. */
    public static void placed(Level level, BlockPos pos) {
        if (!(level instanceof ServerLevel server) || ACTIVE.get().contains(level)
                || !(level.getBlockState(pos).getBlock() instanceof FoundryTankBlock)) return;
        refreshDetached(server,pos,level.getBlockState(pos));
    }

    private static void refreshDetached(ServerLevel level, BlockPos pos, BlockState state) {
        FoundryDetachedVessels.get(level).expand(logicalComponent(level,pos,state));
    }
    public static void removed(Level level,BlockPos removed,BlockState oldState) {
        if(!(level instanceof ServerLevel server)||!ACTIVE.get().add(level))return;
        try {
            // Include any additions whose one-shot tick has not run yet. The old
            // state restores the removed cell for this pre-edit component read.
            var preEditPositions=logicalComponent(server,removed,oldState);
            FoundryDetachedVessels.get(server).expand(preEditPositions);
            var sortedControllers=nearby(server,preEditPositions);
            FoundryControllerBlockEntity owner=null;
            for(var c:sortedControllers)if(c.getTankStorage().getBoundTankPositions().contains(removed)){owner=c;break;}
            if(owner==null)for(var c:sortedControllers)if(!Collections.disjoint(c.getTankStorage().getBoundTankPositions(),preEditPositions)){owner=c;break;}
            var data=FoundryDetachedVessels.get(server);
            UUID orphanId=null;FoundryVesselSnapshot snapshot=null;
            if(owner!=null){
                var base=owner.getTankStorage().snapshot();
                var combined=new HashSet<>(base.positions());combined.addAll(preEditPositions);
                snapshot=new FoundryVesselSnapshot(base.anchor(),combined,base.contents(),base.renderOrigin());
            } else {
                for(var entry:data.snapshots().entrySet())if(entry.getValue().positions().contains(removed)){orphanId=entry.getKey();snapshot=entry.getValue();break;}
                if(snapshot==null)for(var entry:data.snapshots().entrySet())if(!Collections.disjoint(entry.getValue().positions(),preEditPositions)){orphanId=entry.getKey();snapshot=entry.getValue();break;}
            }
            if(snapshot==null) {
                snapshot=new FoundryVesselSnapshot(preEditPositions.stream().min(FoundryVesselSnapshot.ORDER).orElse(removed),preEditPositions,Map.of());
            }
            var available=new HashSet<>(snapshot.positions());available.remove(removed);
            available.removeIf(p->!(server.getBlockState(p).getBlock() instanceof FoundryTankBlock));
            List<BlockPos> preferred=owner==null?List.of():owner.getValidTankAttachmentPositions();
            var survivors=FoundryVesselSnapshot.survivors(available,preferred,snapshot.anchor(),(a,b)->connected(server,a,b));
            var retained=snapshot.retain(survivors);
            // Commit contents first. Recursive callbacks see the guard and cannot charge/drop twice.
            if(owner!=null)owner.getTankStorage().replace(retained);
            else if(orphanId!=null)data.put(orphanId,retained);
            else if(!retained.contents().isEmpty())data.put(UUID.randomUUID(),retained);
            for(var p:snapshot.positions().stream().sorted(FoundryVesselSnapshot.ORDER).toList()) {
                if(!p.equals(removed)&&!survivors.contains(p)&&server.getBlockState(p).getBlock() instanceof FoundryTankBlock)
                    server.destroyBlock(p,true); // Vanilla dropSelf + block removal; no manual duplicate item spawn.
            }
            var affected=new HashSet<FoundryControllerBlockEntity>(sortedControllers);
            affected.addAll(nearby(server,snapshot.positions()));
            for(var c:affected)c.markTankStructureDirty();
            for(var c:affected) {
                long beforeRev=c.getTankStructure().getRevision();
                c.ensureTankNetwork();
                if(c==owner&&c.getTankStructure().getRevision()==beforeRev)c.syncToClient();
            }
        }finally{ACTIVE.get().remove(level);if(ACTIVE.get().isEmpty())ACTIVE.remove();}
    }
    private static List<FoundryControllerBlockEntity> nearby(ServerLevel level,Collection<BlockPos> positions) {
        if(positions.isEmpty())return List.of();
        int minX=Integer.MAX_VALUE,minY=Integer.MAX_VALUE,minZ=Integer.MAX_VALUE;
        int maxX=Integer.MIN_VALUE,maxY=Integer.MIN_VALUE,maxZ=Integer.MIN_VALUE;
        for(var pos:positions) {
            if(pos.getX()<minX)minX=pos.getX();if(pos.getY()<minY)minY=pos.getY();if(pos.getZ()<minZ)minZ=pos.getZ();
            if(pos.getX()>maxX)maxX=pos.getX();if(pos.getY()>maxY)maxY=pos.getY();if(pos.getZ()>maxZ)maxZ=pos.getZ();
        }
        var result=new ArrayList<FoundryControllerBlockEntity>();
        var cursor=new BlockPos.MutableBlockPos();
        for(int y=minY-4;y<=maxY+4;y++)for(int x=minX-5;x<=maxX+5;x++)for(int z=minZ-5;z<=maxZ+5;z++) {
            cursor.set(x,y,z);
            if(level.hasChunkAt(cursor)&&level.getBlockEntity(cursor) instanceof FoundryControllerBlockEntity c)result.add(c);
        }
        result.sort(Comparator.comparing(FoundryControllerBlockEntity::getBlockPos,FoundryVesselSnapshot.ORDER));return result;
    }
    static boolean connected(Level level,BlockPos a,BlockPos b) {
        Direction direction=Direction.fromDelta(b.getX()-a.getX(),b.getY()-a.getY(),b.getZ()-a.getZ());
        if(direction==null)return false;
        var first=level.getBlockState(a);var second=level.getBlockState(b);
        return first.getBlock() instanceof FoundryTankBlock && second.getBlock() instanceof FoundryTankBlock
                && first.getValue(FoundryTankBlock.connectionProperty(direction))
                && second.getValue(FoundryTankBlock.connectionProperty(direction.getOpposite()));
    }
    private static Set<BlockPos> logicalComponent(ServerLevel level,BlockPos removed,BlockState old) {
        var result=new HashSet<BlockPos>();var queue=new ArrayDeque<BlockPos>();result.add(removed.immutable());queue.add(removed.immutable());
        while(!queue.isEmpty()&&result.size()<=FoundryTankNetwork.MAX_TANK_COUNT) {
            var p=queue.remove();var state=p.equals(removed)?old:level.getBlockState(p);
            for(var d:Direction.values()) {
                var n=p.relative(d);
                if(!n.equals(removed)&&!level.hasChunkAt(n))continue;
                var next=n.equals(removed)?old:level.getBlockState(n);
                if(result.contains(n)||!(next.getBlock() instanceof FoundryTankBlock))continue;
                if(state.getValue(FoundryTankBlock.connectionProperty(d))&&next.getValue(FoundryTankBlock.connectionProperty(d.getOpposite()))){result.add(n);queue.add(n);}
            }
        }return Set.copyOf(result);
    }
}
