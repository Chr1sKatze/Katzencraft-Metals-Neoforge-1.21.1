package net.chriskatze.katzencraftmetals.worldgen;

import com.mojang.serialization.Codec;
import net.chriskatze.katzencraftmetals.gem.GemCrystalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Places a 3D gemstone crystal formation on an exposed side, top, or bottom of an
 * underground stone-family host block, with a small chance to also bud onto other
 * free faces of the same host block.
 */
public class GemCrystalClusterFeature extends Feature<GemCrystalFeatureConfig> {

    public GemCrystalClusterFeature(Codec<GemCrystalFeatureConfig> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<GemCrystalFeatureConfig> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        GemCrystalFeatureConfig config = context.config();
        Block block = BuiltInRegistries.BLOCK.getOptional(config.crystalBlock()).orElse(null);
        if (!(block instanceof GemCrystalBlock crystalBlock)) {
            return false;
        }

        BlockPos origin = context.origin();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    cursor.set(origin.getX() + dx, origin.getY() + dy, origin.getZ() + dz);
                    if (level.isOutsideBuildHeight(cursor)) continue;
                    BlockState host = level.getBlockState(cursor);
                    if (!isValidHost(host)) continue;

                    List<Direction> validDirs = new ArrayList<>(6);
                    for (Direction dir : Direction.values()) {
                        BlockPos targetPos = cursor.relative(dir);
                        if (level.isOutsideBuildHeight(targetPos) || !level.isEmptyBlock(targetPos)) continue;
                        BlockState candidate = crystalBlock.defaultBlockState().setValue(GemCrystalBlock.FACING, dir);
                        if (candidate.canSurvive(level, targetPos)) {
                            validDirs.add(dir);
                        }
                    }
                    if (validDirs.isEmpty()) continue;

                    shuffle(validDirs, random);
                    boolean placed = false;
                    int extraPlaced = 0;
                    for (Direction dir : validDirs) {
                        if (placed) {
                            if (extraPlaced >= config.maxExtraFaces() || random.nextFloat() >= config.multiFaceChance()) {
                                continue;
                            }
                            extraPlaced++;
                        }
                        BlockPos targetPos = cursor.relative(dir);
                        BlockState candidate = crystalBlock.defaultBlockState()
                                .setValue(GemCrystalBlock.FACING, dir)
                                .setValue(GemCrystalBlock.VARIANT, random.nextInt(5));
                        level.setBlock(targetPos, candidate, Block.UPDATE_CLIENTS);
                        placed = true;
                    }
                    if (placed) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean isValidHost(BlockState host) {
        return host.is(BlockTags.BASE_STONE_OVERWORLD) || host.is(Blocks.CALCITE);
    }

    private static void shuffle(List<Direction> dirs, RandomSource random) {
        for (int i = dirs.size() - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            Collections.swap(dirs, i, j);
        }
    }
}
