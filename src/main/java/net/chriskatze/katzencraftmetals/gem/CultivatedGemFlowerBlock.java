package net.chriskatze.katzencraftmetals.gem;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Cultivated crystal flower crafted from a Wild Seed + Crystal Core.
 * Right-click harvesting at maturity drops 1 gem + configurable extra seed chance and resets to stage 0.
 * Breaking at any stage always returns its cultivated seed (plus 1 gem if mature).
 */
public class CultivatedGemFlowerBlock extends AbstractGemFlowerBlock {

    public static final MapCodec<CultivatedGemFlowerBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.xmap(name -> GemType.valueOf(name.toUpperCase()), GemType::id)
                    .fieldOf("gem").forGetter(AbstractGemFlowerBlock::gem),
            propertiesCodec()
    ).apply(instance, CultivatedGemFlowerBlock::new));

    public CultivatedGemFlowerBlock(GemType gem, Properties properties) {
        super(gem, properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected Item seedItem() {
        return ModGems.cultivatedSeed(gem);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state,
            Level level,
            BlockPos pos,
            Player player,
            BlockHitResult hitResult
    ) {
        if (state.getValue(AGE) < MAX_AGE) {
            return InteractionResult.PASS;
        }
        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        BlockState lowerState = level.getBlockState(lowerPos);
        if (!lowerState.is(this) || lowerState.getValue(HALF) != DoubleBlockHalf.LOWER || lowerState.getValue(AGE) < MAX_AGE) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            popResource(level, pos, new ItemStack(gem.gemItem(), 1));
            if (level.random.nextDouble() < KatzencraftCommonConfig.cultivatedFlowerExtraSeedChance()) {
                popResource(level, pos, new ItemStack(ModGems.cultivatedSeed(gem), 1));
            }
            BlockPos upperPos = lowerPos.above();
            if (level.getBlockState(upperPos).is(this)) {
                level.setBlock(upperPos, Blocks.AIR.defaultBlockState(),
                        Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS | Block.UPDATE_KNOWN_SHAPE);
            }
            level.setBlock(lowerPos, defaultBlockState(), Block.UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 0.9F, 1.0F);
            level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.5F, 1.3F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        if (state.getValue(HALF) != DoubleBlockHalf.LOWER) {
            return List.of();
        }
        List<ItemStack> drops = new ArrayList<>(2);
        drops.add(new ItemStack(ModGems.cultivatedSeed(gem), 1));
        if (state.getValue(AGE) >= MAX_AGE) {
            drops.add(new ItemStack(gem.gemItem(), 1));
        }
        return drops;
    }
}
