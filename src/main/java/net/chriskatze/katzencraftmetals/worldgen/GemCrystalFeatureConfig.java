package net.chriskatze.katzencraftmetals.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

public record GemCrystalFeatureConfig(
        ResourceLocation crystalBlock,
        float multiFaceChance,
        int maxExtraFaces
) implements FeatureConfiguration {

    public static final Codec<GemCrystalFeatureConfig> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("crystal_block").forGetter(GemCrystalFeatureConfig::crystalBlock),
            Codec.FLOAT.optionalFieldOf("multi_face_chance", 0.18F).forGetter(GemCrystalFeatureConfig::multiFaceChance),
            Codec.INT.optionalFieldOf("max_extra_faces", 2).forGetter(GemCrystalFeatureConfig::maxExtraFaces)
    ).apply(instance, GemCrystalFeatureConfig::new));
}
