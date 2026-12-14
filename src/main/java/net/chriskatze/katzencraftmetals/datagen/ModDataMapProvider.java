package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.data.DataMapProvider;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import net.neoforged.neoforge.registries.datamaps.builtin.Oxidizable;
import net.neoforged.neoforge.registries.datamaps.builtin.Waxable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Generates NeoForge OXIDIZABLES and WAXABLES data maps for Copper decorative block families.
 */
public class ModDataMapProvider extends DataMapProvider {

    public ModDataMapProvider(PackOutput packOutput, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(packOutput, lookupProvider);
    }

    @Override
    protected void gather(HolderLookup.Provider provider) {
        var oxidizables = builder(NeoForgeDataMaps.OXIDIZABLES);
        var waxables = builder(NeoForgeDataMaps.WAXABLES);

        for (var family : List.of(
                new CopperFamily(
                        ModBlocks.COPPER_CHAIN.get(), ModBlocks.EXPOSED_COPPER_CHAIN.get(),
                        ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.OXIDIZED_COPPER_CHAIN.get(),
                        ModBlocks.WAXED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(),
                        ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get()
                ),
                new CopperFamily(
                        ModBlocks.COPPER_BARS.get(), ModBlocks.EXPOSED_COPPER_BARS.get(),
                        ModBlocks.WEATHERED_COPPER_BARS.get(), ModBlocks.OXIDIZED_COPPER_BARS.get(),
                        ModBlocks.WAXED_COPPER_BARS.get(), ModBlocks.WAXED_EXPOSED_COPPER_BARS.get(),
                        ModBlocks.WAXED_WEATHERED_COPPER_BARS.get(), ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get()
                ),
                new CopperFamily(
                        ModBlocks.COPPER_LANTERN.get(), ModBlocks.EXPOSED_COPPER_LANTERN.get(),
                        ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.OXIDIZED_COPPER_LANTERN.get(),
                        ModBlocks.WAXED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(),
                        ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get()
                ),
                new CopperFamily(
                        ModBlocks.COPPER_LADDER.get(), ModBlocks.EXPOSED_COPPER_LADDER.get(),
                        ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.OXIDIZED_COPPER_LADDER.get(),
                        ModBlocks.WAXED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(),
                        ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get()
                )
        )) {
            addOxidationChain(oxidizables, family.unaffected(), family.exposed(), family.weathered(), family.oxidized());
            addWaxPair(waxables, family.unaffected(), family.waxedUnaffected());
            addWaxPair(waxables, family.exposed(), family.waxedExposed());
            addWaxPair(waxables, family.weathered(), family.waxedWeathered());
            addWaxPair(waxables, family.oxidized(), family.waxedOxidized());
        }
    }

    @SuppressWarnings("deprecation")
    private static void addOxidationChain(
            Builder<Oxidizable, Block> builder,
            Block unaffected,
            Block exposed,
            Block weathered,
            Block oxidized
    ) {
        builder.add(unaffected.builtInRegistryHolder(), new Oxidizable(exposed), false);
        builder.add(exposed.builtInRegistryHolder(), new Oxidizable(weathered), false);
        builder.add(weathered.builtInRegistryHolder(), new Oxidizable(oxidized), false);
    }

    @SuppressWarnings("deprecation")
    private static void addWaxPair(Builder<Waxable, Block> builder, Block unwaxed, Block waxed) {
        builder.add(unwaxed.builtInRegistryHolder(), new Waxable(waxed), false);
    }

    private record CopperFamily(
            Block unaffected, Block exposed, Block weathered, Block oxidized,
            Block waxedUnaffected, Block waxedExposed, Block waxedWeathered, Block waxedOxidized
    ) {}
}
