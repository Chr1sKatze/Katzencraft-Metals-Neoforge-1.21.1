package net.chriskatze.katzencraftmetals.gem;

import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/**
 * 3D directional crystal formation block attachable to any solid face.
 * Drops configurable gemstone counts + optional Crystal Core; ignores Fortune and Silk Touch.
 */
public class GemCrystalBlock extends Block implements SimpleWaterloggedBlock {

    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 4);
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

    private static final VoxelShape SHAPE_UP = Block.box(3.0D, 0.0D, 3.0D, 13.0D, 12.0D, 13.0D);
    private static final VoxelShape SHAPE_DOWN = Block.box(3.0D, 4.0D, 3.0D, 13.0D, 16.0D, 13.0D);
    private static final VoxelShape SHAPE_NORTH = Block.box(3.0D, 3.0D, 4.0D, 13.0D, 13.0D, 16.0D);
    private static final VoxelShape SHAPE_SOUTH = Block.box(3.0D, 3.0D, 0.0D, 13.0D, 13.0D, 12.0D);
    private static final VoxelShape SHAPE_EAST = Block.box(0.0D, 3.0D, 3.0D, 12.0D, 13.0D, 13.0D);
    private static final VoxelShape SHAPE_WEST = Block.box(4.0D, 3.0D, 3.0D, 16.0D, 13.0D, 13.0D);

    private final GemType gem;

    public GemCrystalBlock(GemType gem, Properties properties) {
        super(properties);
        this.gem = gem;
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.UP)
                .setValue(VARIANT, 0)
                .setValue(WATERLOGGED, false));
    }

    public GemType gem() {
        return gem;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, VARIANT, WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case DOWN -> SHAPE_DOWN;
            case NORTH -> SHAPE_NORTH;
            case SOUTH -> SHAPE_SOUTH;
            case EAST -> SHAPE_EAST;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_UP;
        };
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        FluidState fluid = context.getLevel().getFluidState(context.getClickedPos());
        return defaultBlockState()
                .setValue(FACING, context.getClickedFace())
                .setValue(VARIANT, context.getLevel().getRandom().nextInt(5))
                .setValue(WATERLOGGED, fluid.getType() == Fluids.WATER);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction direction,
            BlockState neighborState,
            LevelAccessor level,
            BlockPos pos,
            BlockPos neighborPos
    ) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        if (direction == state.getValue(FACING).getOpposite() && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, direction, neighborState, level, pos, neighborPos);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        ItemStack tool = params.getOptionalParameter(LootContextParams.TOOL);
        if (tool == null || tool.isEmpty()
                || !tool.isCorrectToolForDrops(state)
                || !net.chriskatze.katzencraftmetals.config.ToolLevels.satisfies(
                        tool, state, net.chriskatze.katzencraftmetals.config.MiningLevels.STONE)) {
            return List.of();
        }
        ServerLevel level = params.getLevel();
        RandomSource random = level.getRandom();
        List<ItemStack> drops = new ArrayList<>(2);
        int min = KatzencraftCommonConfig.crystalMinDrops(gem.id());
        int max = KatzencraftCommonConfig.crystalMaxDrops(gem.id());
        int count = max <= min ? min : min + random.nextInt(max - min + 1);
        if (count > 0) {
            drops.add(new ItemStack(gem.gemItem(), count));
        }
        if (random.nextDouble() < KatzencraftCommonConfig.crystalCoreDropChance()) {
            drops.add(new ItemStack(ModGems.crystalCore(gem), 1));
        }
        return drops;
    }
}
