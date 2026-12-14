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
        var acceptedAnchors=FoundryTankLeverAutoPourControl.findAcceptedTankAnchors(level,pos,state);
        if(acceptedAnchors.isEmpty())return NONE;
        var seen=new HashSet<BlockPos>();var matches=new ArrayList<View>();
        for(var candidate:acceptedAnchors) {
            if(seen.contains(candidate)||!level.hasChunkAt(candidate)||!level.getBlockState(candidate).is(ModBlocks.FOUNDRY_TANK.get()))continue;
            var cells=FoundryControllerTankStructure.collectLogicalComponent(level,candidate,true);seen.addAll(cells);
            if(!FoundryTankStructureValidation.validate(cells).valid())continue;
            var metals=new HashSet<ResourceLocation>();var owner=FoundryControllerTankStructure.findControllerForTank(level,candidate,true);
            var network=owner==null?null:owner.getOwnedTankNetwork();
            if(network!=null) {
                if(!network.getTankPositions().equals(cells))continue;
                var controller=network.getAttachedController();
                for(var metal:ModMoltenMetals.heaviestFirst())if(controller.hasDiscoveredMoltenMetal(metal.id()))metals.add(metal.id());
            } else for(var snapshot:FoundryDetachedVessels.get(level).snapshots().values())
                if(snapshot.positions().equals(cells))metals.addAll(snapshot.contents().keySet());
            var anchors=new HashSet<BlockPos>();
            for(var anchor:acceptedAnchors)if(cells.contains(anchor))anchors.add(anchor);
            if(anchors.isEmpty())continue;
            matches.add(new View(cells,metals,anchors));
        }
        return matches.size()==1?matches.getFirst():NONE;
    }
}
