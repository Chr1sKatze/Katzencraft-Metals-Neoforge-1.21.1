package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Bounded attachment paths retained for dedicated Foundry control ownership only.
 * No redstone polling or automatic-pour trigger lives here.
 */
final class FoundryTankLeverAutoPourControl {
    private FoundryTankLeverAutoPourControl() {}

    /** Bounded geometry only. Read faucet attachment and support sturdiness live.
     * No world-state result is retained across ticks; levers/support edits need no event hooks.
     */
    static final class LeverSearch {
        private record Origin(BlockPos pos, Direction faucetFacing) {
            boolean active(Level level) {
                if (faucetFacing == null) return true;
                if (!level.hasChunkAt(pos)) return false;
                BlockState state = level.getBlockState(pos);
                return state.getBlock() instanceof FoundryFaucetBlock
                        && state.hasProperty(FoundryFaucetBlock.FACING)
                        && state.getValue(FoundryFaucetBlock.FACING) == faucetFacing;
            }
        }
        private record Path(Origin origin, BlockPos support) {}
        private final Map<BlockPos, List<Path>> anchors = new java.util.LinkedHashMap<>();

        LeverSearch(Set<BlockPos> tanks) {
            for (BlockPos tank : tanks) {
                addOrigin(new Origin(tank.immutable(), null));
                for (Direction facing : FoundryFaucetBlock.FACING.getPossibleValues())
                    addOrigin(new Origin(tank.relative(facing), facing));
            }
        }

        private void add(BlockPos anchor, Origin origin, BlockPos support) {
            anchors.computeIfAbsent(anchor, ignored -> new ArrayList<>()).add(new Path(origin, support));
        }
        private void addOrigin(Origin origin) {
            add(origin.pos(), origin, null);
            for (Direction direction : DIRECTIONS) {
                BlockPos direct = origin.pos().relative(direction);
                add(direct, origin, null);
                for (Direction extension : DIRECTIONS) add(direct.relative(extension), origin, direct);
            }
        }
        boolean accepts(Level level, BlockPos control, BlockState state) {
            var paths=anchors.get(getLeverAttachedBlockPos(control,state));
            if(paths==null)return false;
            for(Path path:paths)if(path.origin().active(level)
                    &&(path.support()==null||canExtendLeverAnchorsThroughSupportBlock(level,path.support())))return true;
            return false;
        }
        /** Actual accepted Tank origins, reused as durable reserve ownership anchors. */
        Set<BlockPos> matchedTanks(Level level,BlockPos control,BlockState state) {
            var result=new java.util.HashSet<BlockPos>();
            var paths=anchors.get(getLeverAttachedBlockPos(control,state));
            if(paths!=null)for(Path path:paths)if(path.origin().active(level)
                    &&(path.support()==null||canExtendLeverAnchorsThroughSupportBlock(level,path.support()))) {
                var origin=path.origin();
                result.add(origin.faucetFacing()==null?origin.pos():origin.pos().relative(origin.faucetFacing().getOpposite()));
            }
            return Set.copyOf(result);
        }
    }

    private static final Direction[] DIRECTIONS = Direction.values();

    private static boolean canExtendLeverAnchorsThroughSupportBlock(
            Level level,
            BlockPos supportPos
    ) {
        if (!level.hasChunkAt(supportPos)) return false;
        BlockState state =
                level.getBlockState(
                        supportPos
                );

        if (
                state.isAir()
                        || !state.getFluidState()
                        .isEmpty()
        ) {
            return false;
        }

        for (Direction direction : DIRECTIONS) {
            if (state.isFaceSturdy(
                    level,
                    supportPos,
                    direction
            )) {
                return true;
            }
        }

        return false;
    }

    @Nullable
    private static BlockPos getLeverAttachedBlockPos(
            BlockPos leverPos,
            BlockState leverState
    ) {
        if (!leverState.hasProperty(
                BlockStateProperties.ATTACH_FACE
        )) {
            return null;
        }

        AttachFace face =
                leverState.getValue(
                        BlockStateProperties.ATTACH_FACE
                );

        Direction attachedBlockDirection =
                switch (face) {
                    case FLOOR -> Direction.DOWN;
                    case CEILING -> Direction.UP;
                    case WALL -> {
                        if (!leverState.hasProperty(
                                BlockStateProperties.HORIZONTAL_FACING
                        )) {
                            yield null;
                        }

                        yield leverState.getValue(
                                BlockStateProperties.HORIZONTAL_FACING
                        ).getOpposite();
                    }
                };

        if (attachedBlockDirection == null) {
            return null;
        }

        return leverPos.relative(
                attachedBlockDirection
        );
    }

}
