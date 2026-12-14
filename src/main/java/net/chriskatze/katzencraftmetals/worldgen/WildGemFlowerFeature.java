package net.chriskatze.katzencraftmetals.worldgen;

import com.mojang.serialization.Codec;
import net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock;
import net.chriskatze.katzencraftmetals.gem.WildGemFlowerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

/** Places small rare Overworld patches of mature (stage 3) wild crystal flowers. */
public class WildGemFlowerFeature extends Feature<WildGemFlowerFeatureConfig> {

    public WildGemFlowerFeature(Codec<WildGemFlowerFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<WildGemFlowerFeatureConfig> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        WildGemFlowerFeatureConfig config = context.config();
        Block block = BuiltInRegistries.BLOCK.getOptional(config.flowerBlock()).orElse(null);
        if (!(block instanceof WildGemFlowerBlock flowerBlock)) {
            return false;
        }
        BlockPos origin = context.origin();
        BlockState defaultState = flowerBlock.defaultBlockState();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos above = new BlockPos.MutableBlockPos();
        int tries = config.tries();
        int xzSpread = config.xzSpread();
        int span = xzSpread * 2 + 1;
        int placed = 0;
        for (int i = 0; i < tries && placed < 2; i++) {
            int dx = random.nextInt(span) - xzSpread;
            int dz = random.nextInt(span) - xzSpread;
            int dy = random.nextInt(5) - 2;
            pos.setWithOffset(origin, dx, dy, dz);
            if (!level.isEmptyBlock(pos)) {
                continue;
            }
            above.setWithOffset(pos, 0, 1, 0);
            if (!level.isOutsideBuildHeight(above) && level.isEmptyBlock(above)
                    && defaultState.canSurvive(level, pos)) {
                flowerBlock.placeMature(level, pos.immutable(), Block.UPDATE_CLIENTS);
                placed++;
            }
        }
        return placed > 0;
    }
}
