package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Bounded support/Faucet attachment paths for dedicated controls; ambiguous ownership is rejected. */
final class FoundryControlAssociation {
    record View(Set<BlockPos> tanks,Set<ResourceLocation> discovered,Set<BlockPos> anchors) {
        View { tanks=Set.copyOf(tanks);discovered=Set.copyOf(discovered);anchors=Set.copyOf(anchors); }
    }
    static final View NONE=new View(Set.of(),Set.of(),Set.of());
    static View resolve(ServerLevel level,BlockPos pos,BlockState state) {
        var seen=new HashSet<BlockPos>();var matches=new ArrayList<View>();
        for(var candidate:BlockPos.betweenClosed(pos.offset(-4,-4,-4),pos.offset(4,4,4))) {
            if(!level.hasChunkAt(candidate)||seen.contains(candidate)||!level.getBlockState(candidate).is(ModBlocks.FOUNDRY_TANK.get()))continue;
            var cells=FoundryControllerTankStructure.collectLogicalComponent(level,candidate,true);seen.addAll(cells);
            if(!FoundryTankStructureValidation.validate(cells).valid())continue;
            var search=new FoundryTankLeverAutoPourControl.LeverSearch(cells);
            if(!search.accepts(level,pos,state))continue;
            var metals=new HashSet<ResourceLocation>();var owner=FoundryControllerTankStructure.findControllerForTank(level,candidate,true);
            var network=owner==null?null:owner.getOwnedTankNetwork();
            if(network!=null) {
                if(!network.getTankPositions().equals(cells))continue;
                var controller=network.getAttachedController();
                for(var metal:ModMoltenMetals.heaviestFirst())if(controller.hasDiscoveredMoltenMetal(metal.id()))metals.add(metal.id());
            } else for(var snapshot:FoundryDetachedVessels.get(level).snapshots().values())
                if(snapshot.positions().equals(cells))metals.addAll(snapshot.contents().keySet());
            matches.add(new View(cells,metals,search.matchedTanks(level,pos,state)));
        }
        return matches.size()==1?matches.getFirst():NONE;
    }
}
