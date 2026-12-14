package net.chriskatze.katzencraftmetals.gem;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Shared 4-stage (age 0..3) base for Wild and Cultivated gemstone flowers.
 * Ages 0..1 occupy 1 block; ages 2..3 grow to 2 blocks high (LOWER + UPPER).
 * Explicitly does not implement BonemealableBlock so Bone Meal cannot accelerate growth.
 */
public abstract class AbstractGemFlowerBlock extends BushBlock {

    public static final int MAX_AGE = 3;
    public static final IntegerProperty AGE = BlockStateProperties.AGE_3;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;

    private static final VoxelShape[] LOWER_SHAPES = {
            Block.box(5.0D, 0.0D, 5.0D, 11.0D, 5.0D, 11.0D),
            Block.box(3.5D, 0.0D, 3.5D, 12.5D, 12.0D, 12.5D),
            Block.box(2.5D, 0.0D, 2.5D, 13.5D, 16.0D, 13.5D),
            Block.box(2.0D, 0.0D, 2.0D, 14.0D, 16.0D, 14.0D)
    };

    private static final VoxelShape UPPER_SHAPE_STAGE2 = Block.box(3.5D, 0.0D, 3.5D, 12.5D, 9.0D, 12.5D);
    private static final VoxelShape UPPER_SHAPE_STAGE3 = Block.box(2.5D, 0.0D, 2.5D, 13.5D, 14.0D, 13.5D);

    protected final GemType gem;

    protected AbstractGemFlowerBlock(GemType gem, Properties properties) {
        super(properties);
        this.gem = gem;
        registerDefaultState(stateDefinition.any()
                .setValue(AGE, 0)
                .setValue(HALF, DoubleBlockHalf.LOWER));
    }

    public static boolean isDouble(int age) {
        return age >= 2;
    }

    public GemType gem() {
        return gem;
    }

    protected abstract Item seedItem();

    @Override
    protected abstract MapCodec<? extends BushBlock> codec();

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE, HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        int age = state.getValue(AGE);
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            return age >= MAX_AGE ? UPPER_SHAPE_STAGE3 : UPPER_SHAPE_STAGE2;
        }
        return LOWER_SHAPES[age];
    }

    @Override
    protected boolean mayPlaceOn(BlockState floor, BlockGetter level, BlockPos pos) {
        return floor.is(BlockTags.DIRT) || floor.is(Blocks.FARMLAND);
    }

    private boolean isUpperHalf(BlockState candidate) {
        return candidate.is(this) && candidate.getValue(HALF) == DoubleBlockHalf.UPPER;
    }

    private boolean isDoubleLowerHalf(BlockState candidate) {
        return candidate.is(this)
                && candidate.getValue(HALF) == DoubleBlockHalf.LOWER
                && isDouble(candidate.getValue(AGE));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        int age = state.getValue(AGE);
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            return isDouble(age) && isDoubleLowerHalf(level.getBlockState(pos.below()));
        }
        return super.canSurvive(state, level, pos);
    }

    @Override
    protected BlockState updateShape(
            BlockState state,
            Direction facing,
            BlockState facingState,
            LevelAccessor level,
            BlockPos currentPos,
            BlockPos facingPos
    ) {
        int age = state.getValue(AGE);
        DoubleBlockHalf half = state.getValue(HALF);
        if (half == DoubleBlockHalf.LOWER && facing == Direction.UP && isDouble(age)) {
            if (!isUpperHalf(facingState)) {
                return Blocks.AIR.defaultBlockState();
            }
        } else if (half == DoubleBlockHalf.UPPER && facing == Direction.DOWN) {
            if (!isDoubleLowerHalf(facingState)) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        return super.updateShape(state, facing, facingState, level, currentPos, facingPos);
    }

    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos belowPos = pos.below();
            BlockState belowState = level.getBlockState(belowPos);
            if (belowState.is(this) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(belowPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                level.levelEvent(player, 2001, belowPos, Block.getId(belowState));
            }
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected long getSeed(BlockState state, BlockPos pos) {
        return Mth.getSeed(pos.getX(), pos.below(state.getValue(HALF) == DoubleBlockHalf.LOWER ? 0 : 1).getY(), pos.getZ());
    }

    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER && state.getValue(AGE) < MAX_AGE;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int age = state.getValue(AGE);
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER || age >= MAX_AGE) {
            return;
        }
        // Roll growth RNG before light/soil queries so 80% of ticks exit with zero world lookups.
        // Matches 1/7 (5/35) on normal soil and 1/5 (7/35) on hydrated farmland.
        int roll = random.nextInt(35);
        if (roll >= 7) {
            return;
        }
        if (roll >= 5) {
            BlockState below = level.getBlockState(pos.below());
            if (!below.is(Blocks.FARMLAND) || below.getValue(FarmBlock.MOISTURE) <= 0) {
                return;
            }
        }
        if (level.getRawBrightness(pos, 0) < 9) {
            return;
        }
        int nextAge = age + 1;
        BlockState nextLower = state.setValue(AGE, nextAge);
        if (isDouble(nextAge)) {
            BlockPos abovePos = pos.above();
            if (level.isOutsideBuildHeight(abovePos)) {
                return;
            }
            BlockState aboveState = level.getBlockState(abovePos);
            boolean canOccupyAbove = isDouble(age)
                    ? (aboveState.isAir() || (aboveState.is(this) && aboveState.getValue(HALF) == DoubleBlockHalf.UPPER))
                    : aboveState.isAir();
            if (!canOccupyAbove) {
                return;
            }
            level.setBlock(pos, nextLower, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.setBlock(abovePos, nextLower.setValue(HALF, DoubleBlockHalf.UPPER), Block.UPDATE_ALL);
        } else {
            level.setBlock(pos, nextLower, Block.UPDATE_CLIENTS);
        }
    }

    /** Places both halves of a mature (stage 3) double-tall flower cleanly. */
    public void placeMature(LevelAccessor level, BlockPos lowerPos, int flags) {
        BlockState base = defaultBlockState().setValue(AGE, MAX_AGE);
        level.setBlock(lowerPos, base.setValue(HALF, DoubleBlockHalf.LOWER), flags | Block.UPDATE_KNOWN_SHAPE);
        level.setBlock(lowerPos.above(), base.setValue(HALF, DoubleBlockHalf.UPPER), flags);
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(seedItem());
    }
}
