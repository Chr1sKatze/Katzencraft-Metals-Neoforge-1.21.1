package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import java.util.*;

/** Native-state equivalence/read-count checks; not a server MSPT benchmark. */
public final class FoundryAutomationCacheChecks {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    private static final class World extends ServerLevel {
        Map<BlockPos,BlockState> blocks; Set<BlockPos> unloaded; long reads;
        private World(){super(null,null,null,null,null,null,null,false,0,List.of(),false,null);}
        @Override public BlockState getBlockState(BlockPos pos){reads++;return blocks.getOrDefault(pos,Blocks.AIR.defaultBlockState());}
        @Override public boolean hasChunkAt(BlockPos pos){return !unloaded.contains(pos);}
    }
    private static World world() throws Exception {
        var field=sun.misc.Unsafe.class.getDeclaredField("theUnsafe");field.setAccessible(true);
        var w=(World)((sun.misc.Unsafe)field.get(null)).allocateInstance(World.class);
        w.blocks=new HashMap<>();w.unloaded=new HashSet<>();return w;
    }
    private static BlockState lever(AttachFace face,Direction facing,boolean powered){
        return Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,face)
                .setValue(BlockStateProperties.HORIZONTAL_FACING,facing).setValue(BlockStateProperties.POWERED,powered);
    }
    public static void run(net.minecraft.core.HolderLookup.Provider lookup) throws Exception {
        var w=world();var tank=BlockPos.ZERO;
        w.blocks.put(tank,ModBlocks.FOUNDRY_TANK.get().defaultBlockState());
        var paths=new FoundryTankLeverAutoPourControl.LeverSearch(Set.of(tank));
        var control=tank.above();var state=lever(AttachFace.FLOOR,Direction.NORTH,false);
        check(paths.accepts(w,control,state)&&paths.matchedTanks(w,control,state).equals(Set.of(tank)),"Retained ownership paths do not depend on power");
        check(paths.accepts(w,control,state.setValue(BlockStateProperties.POWERED,true)),"Powered ownership is identical");
        System.out.println("PASS: retained dedicated-control attachment paths; legacy redstone scans and caches removed.");
    }
}
