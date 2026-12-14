package net.chriskatze.katzencraftmetals.gem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;

import java.util.ArrayList;
import java.util.List;

/**
 * Rare wild crystal flower found in the Overworld.
 * Breaks when harvested at stage 3 to drop 1 gemstone and a configurable chance for its wild seed.
 */
public class WildGemFlowerBlock extends AbstractGemFlowerBlock {

    public static final MapCodec<WildGemFlowerBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.xmap(name -> GemType.valueOf(name.toUpperCase()), GemType::id)
                    .fieldOf("gem").forGetter(AbstractGemFlowerBlock::gem),
            propertiesCodec()
    ).apply(instance, WildGemFlowerBlock::new));

    public WildGemFlowerBlock(GemType gem, Properties properties) {
        super(gem, properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected Item seedItem() {
        return ModGems.wildSeed(gem);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER || state.getValue(AGE) < MAX_AGE) {
            return List.of();
        }
        ServerLevel level = params.getLevel();
        RandomSource random = level.getRandom();
        List<ItemStack> drops = new ArrayList<>(2);
        drops.add(new ItemStack(gem.gemItem(), 1));
        if (random.nextDouble() < KatzencraftCommonConfig.wildFlowerSeedDropChance()) {
            drops.add(new ItemStack(ModGems.wildSeed(gem), 1));
        }
        return drops;
    }
}
