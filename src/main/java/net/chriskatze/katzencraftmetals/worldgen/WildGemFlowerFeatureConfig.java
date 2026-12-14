package net.chriskatze.katzencraftmetals.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record WildGemFlowerFeatureConfig(
        ResourceLocation flowerBlock,
        int tries,
        int xzSpread
) implements FeatureConfiguration {

    public static final Codec<WildGemFlowerFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("flower_block").forGetter(WildGemFlowerFeatureConfig::flowerBlock),
            Codec.INT.optionalFieldOf("tries", 6).forGetter(WildGemFlowerFeatureConfig::tries),
            Codec.INT.optionalFieldOf("xz_spread", 3).forGetter(WildGemFlowerFeatureConfig::xzSpread)
    ).apply(instance, WildGemFlowerFeatureConfig::new));
}
