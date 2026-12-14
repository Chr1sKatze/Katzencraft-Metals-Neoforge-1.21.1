package net.chriskatze.katzencraftmetals.worldgen;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.gem.GemType;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.data.worldgen.placement.PlacementUtils;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.placement.RarityFilter;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.world.BiomeModifier;
import net.neoforged.neoforge.common.world.BiomeModifiers;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.List;

/** Datagen worldgen registration for all 11 gemstone crystals and 11 wild gemstone flowers. */
public final class ModGemWorldgen {

    private ModGemWorldgen() {}

    public static ResourceKey<ConfiguredFeature<?, ?>> crystalConfiguredKey(GemType gem) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, gem.id() + "_crystal"));
    }

    public static ResourceKey<PlacedFeature> crystalPlacedKey(GemType gem) {
        return ResourceKey.create(Registries.PLACED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, gem.id() + "_crystal_placed"));
    }

    public static ResourceKey<ConfiguredFeature<?, ?>> flowerConfiguredKey(GemType gem) {
        return ResourceKey.create(Registries.CONFIGURED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "wild_" + gem.id() + "_flower"));
    }

    public static ResourceKey<PlacedFeature> flowerPlacedKey(GemType gem) {
        return ResourceKey.create(Registries.PLACED_FEATURE,
                ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "wild_" + gem.id() + "_flower_placed"));
    }

    public static final ResourceKey<BiomeModifier> ADD_GEM_CRYSTALS = ResourceKey.create(
            NeoForgeRegistries.Keys.BIOME_MODIFIERS,
            ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "add_gem_crystals"));

    public static final ResourceKey<BiomeModifier> ADD_WILD_GEM_FLOWERS = ResourceKey.create(
            NeoForgeRegistries.Keys.BIOME_MODIFIERS,
            ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "add_wild_gem_flowers"));

    public static void configured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        for (GemType gem : GemType.values()) {
            context.register(crystalConfiguredKey(gem), new ConfiguredFeature<>(
                    ModFeatures.GEM_CRYSTAL_CLUSTER.get(),
                    new GemCrystalFeatureConfig(
                            ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, gem.id() + "_crystal"),
                            0.18F,
                            2
                    )
            ));
            context.register(flowerConfiguredKey(gem), new ConfiguredFeature<>(
                    ModFeatures.WILD_GEM_FLOWER.get(),
                    new WildGemFlowerFeatureConfig(
                            ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "wild_" + gem.id() + "_flower"),
                            6,
                            3
                    )
            ));
        }
    }

    public static void placed(BootstrapContext<PlacedFeature> context) {
        HolderGetter<ConfiguredFeature<?, ?>> configuredFeatures = context.lookup(Registries.CONFIGURED_FEATURE);
        for (GemType gem : GemType.values()) {
            int crystalCount = switch (gem) {
                case DIAMOND -> 3;
                case TOPAZ, SAPPHIRE -> 4;
                default -> 5;
            };
            context.register(crystalPlacedKey(gem), new PlacedFeature(
                    configuredFeatures.getOrThrow(crystalConfiguredKey(gem)),
                    List.of(
                            CountPlacement.of(crystalCount),
                            InSquarePlacement.spread(),
                            HeightRangePlacement.uniform(VerticalAnchor.absolute(-58), VerticalAnchor.absolute(16)),
                            BiomeFilter.biome()
                    )
            ));
            context.register(flowerPlacedKey(gem), new PlacedFeature(
                    configuredFeatures.getOrThrow(flowerConfiguredKey(gem)),
                    List.of(
                            RarityFilter.onAverageOnceEvery(48),
                            InSquarePlacement.spread(),
                            PlacementUtils.HEIGHTMAP_WORLD_SURFACE,
                            BiomeFilter.biome()
                    )
            ));
        }
    }

    public static void biome(BootstrapContext<BiomeModifier> context) {
        HolderGetter<Biome> biomes = context.lookup(Registries.BIOME);
        HolderGetter<PlacedFeature> placed = context.lookup(Registries.PLACED_FEATURE);

        List<net.minecraft.core.Holder<PlacedFeature>> crystalHolders = java.util.Arrays.stream(GemType.values())
                .<net.minecraft.core.Holder<PlacedFeature>>map(gem -> placed.getOrThrow(crystalPlacedKey(gem)))
                .toList();
        context.register(ADD_GEM_CRYSTALS, new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(Tags.Biomes.IS_OVERWORLD),
                HolderSet.direct(crystalHolders),
                GenerationStep.Decoration.UNDERGROUND_DECORATION
        ));

        List<net.minecraft.core.Holder<PlacedFeature>> flowerHolders = java.util.Arrays.stream(GemType.values())
                .<net.minecraft.core.Holder<PlacedFeature>>map(gem -> placed.getOrThrow(flowerPlacedKey(gem)))
                .toList();
        context.register(ADD_WILD_GEM_FLOWERS, new BiomeModifiers.AddFeaturesBiomeModifier(
                biomes.getOrThrow(Tags.Biomes.IS_OVERWORLD),
                HolderSet.direct(flowerHolders),
                GenerationStep.Decoration.VEGETAL_DECORATION
        ));
    }
}
