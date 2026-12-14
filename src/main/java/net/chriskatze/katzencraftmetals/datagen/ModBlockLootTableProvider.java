package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.metal.StandardMetalForms;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.BinomialDistributionGenerator;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;

import java.util.List;
import java.util.Set;

public class ModBlockLootTableProvider extends BlockLootSubProvider {

    public ModBlockLootTableProvider(HolderLookup.Provider lookupProvider) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), lookupProvider);
    }

    @Override
    protected void generate() {
        // Reuse weighted ore/Silk/Fortune conventions; no gemstone bonus for Netherite.
        add(net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS,
                block -> createWeightedOreDropsWithGemChance(block, net.minecraft.world.item.Items.NETHERITE_SCRAP,
                        2, 0.5f, net.minecraft.world.item.Items.NETHERITE_SCRAP, 0f));
        // machines
        dropSelf(ModBlocks.FUEL_CHAMBER.get());
        dropSelf(ModBlocks.FOUNDRY_CONTROLLER.get());
        dropSelf(ModBlocks.FOUNDRY_TANK.get());
        dropSelf(ModBlocks.FOUNDRY_BASIN.get());
        dropSelf(ModBlocks.FOUNDRY_TABLE.get());
        add(ModBlocks.FOUNDRY_FAUCET.get(), LootTable.lootTable());

        // blocks
        dropSelf(ModBlocks.STEEL_BARS.get());
        dropSelf(ModBlocks.STEEL_CHAIN.get());
        dropSelf(ModBlocks.STEEL_PRESSURE_PLATE.get());
        dropSelf(ModBlocks.STEEL_BUTTON.get());
        dropSelf(ModBlocks.STEEL_LEVER.get());
        dropSelf(ModBlocks.FOUNDRY_LEVER.get());
        dropSelf(ModBlocks.FOUNDRY_BUTTON.get());
        add(ModBlocks.STEEL_DOOR.get(), this::createDoorTable);
        dropSelf(ModBlocks.STEEL_TRAPDOOR.get());
        dropSelf(ModBlocks.STEEL_LADDER.get());
        dropSelf(ModBlocks.STEEL_LANTERN.get());

        for (var block : copperDecorativeBlocks()) {
            dropSelf(block);
        }

        for (var form : StandardMetalForms.entries()) if (form.form().block) dropSelf(form.block());


        // Cut steel building blocks
        dropSelf(ModBlocks.CUT_STEEL_BLOCK.get());
        dropSelf(ModBlocks.CUT_STEEL_STAIRS.get());
        add(ModBlocks.CUT_STEEL_SLAB.get(), block -> createSlabItemTable(block));

        metalDecorativeLoot(
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(),
                ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(), ModBlocks.GOLD_BUTTON.get(), ModBlocks.GOLD_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(),
                ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(), ModBlocks.PLATINUM_BUTTON.get(), ModBlocks.PLATINUM_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(),
                ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(), ModBlocks.NETHERITE_BUTTON.get(), ModBlocks.NETHERITE_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get(),
                ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(), ModBlocks.MYTHRIL_BUTTON.get(), ModBlocks.MYTHRIL_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_BRONZE_BLOCK.get(), ModBlocks.CUT_BRONZE_STAIRS.get(), ModBlocks.CUT_BRONZE_SLAB.get(),
                ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(), ModBlocks.BRONZE_BUTTON.get(), ModBlocks.BRONZE_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_ADAMANTIUM_BLOCK.get(), ModBlocks.CUT_ADAMANTIUM_STAIRS.get(), ModBlocks.CUT_ADAMANTIUM_SLAB.get(),
                ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(), ModBlocks.ADAMANTIUM_BUTTON.get(), ModBlocks.ADAMANTIUM_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_MANDERVILLIUM_BLOCK.get(), ModBlocks.CUT_MANDERVILLIUM_STAIRS.get(), ModBlocks.CUT_MANDERVILLIUM_SLAB.get(),
                ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(), ModBlocks.MANDERVILLIUM_BUTTON.get(), ModBlocks.MANDERVILLIUM_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_TIN_BLOCK.get(), ModBlocks.CUT_TIN_STAIRS.get(), ModBlocks.CUT_TIN_SLAB.get(),
                ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(), ModBlocks.TIN_BUTTON.get(), ModBlocks.TIN_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_SILVER_BLOCK.get(), ModBlocks.CUT_SILVER_STAIRS.get(), ModBlocks.CUT_SILVER_SLAB.get(),
                ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(), ModBlocks.SILVER_BUTTON.get(), ModBlocks.SILVER_LEVER.get()
        );
        metalDecorativeLoot(
                ModBlocks.CUT_WHITEGOLD_BLOCK.get(), ModBlocks.CUT_WHITEGOLD_STAIRS.get(), ModBlocks.CUT_WHITEGOLD_SLAB.get(),
                ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get(), ModBlocks.WHITEGOLD_BUTTON.get(), ModBlocks.WHITEGOLD_LEVER.get()
        );

        // simple raw ore drop + gemstone bonus chance
        var platinumGems = new java.util.LinkedHashMap<Item, Float>();
        platinumGems.put(ModItems.TOURMALINE_GEM.get(), 0.05f);
        platinumGems.put(net.minecraft.world.item.Items.AMETHYST_SHARD, 0.05f);
        add(ModBlocks.PLATINUM_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_PLATINUM.get(), 0, 0f, platinumGems));
        add(ModBlocks.DEEPSLATE_PLATINUM_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_PLATINUM.get(), 0, 0f, platinumGems));
        add(ModBlocks.NETHER_PLATINUM_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_PLATINUM.get(), 0, 0f, platinumGems));
        add(ModBlocks.END_PLATINUM_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_PLATINUM.get(), 0, 0f, platinumGems));

        // weighted ore drops + gemstone bonus chance
        var mythrilGems = new java.util.LinkedHashMap<Item, Float>();
        mythrilGems.put(ModItems.AQUAMARINE_GEM.get(), 0.05f);
        mythrilGems.put(ModItems.SAPPHIRE_GEM.get(), 0.05f);
        add(ModBlocks.MYTHRIL_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MYTHRIL.get(), 4, 0.18f, mythrilGems));
        add(ModBlocks.DEEPSLATE_MYTHRIL_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MYTHRIL.get(), 4, 0.18f, mythrilGems));
        add(ModBlocks.NETHER_MYTHRIL_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MYTHRIL.get(), 4, 0.18f, mythrilGems));
        add(ModBlocks.END_MYTHRIL_ORE.get(),
                block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MYTHRIL.get(), 4, 0.18f, mythrilGems));

        var adamantiumGems = new java.util.LinkedHashMap<Item, Float>();
        adamantiumGems.put(net.minecraft.world.item.Items.EMERALD, 0.05f);
        adamantiumGems.put(ModItems.JADE_GEM.get(), 0.05f);
        add(ModBlocks.ADAMANTIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_ADAMANTIUM.get(), 0, 0f, adamantiumGems));
        add(ModBlocks.DEEPSLATE_ADAMANTIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_ADAMANTIUM.get(), 0, 0f, adamantiumGems));
        add(ModBlocks.NETHER_ADAMANTIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_ADAMANTIUM.get(), 0, 0f, adamantiumGems));
        add(ModBlocks.END_ADAMANTIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_ADAMANTIUM.get(), 0, 0f, adamantiumGems));

        var mandervilliumGems = new java.util.LinkedHashMap<Item, Float>();
        mandervilliumGems.put(ModItems.TOPAZ_GEM.get(), 0.05f);
        add(ModBlocks.MANDERVILLIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MANDERVILLIUM.get(), 0, 0f, mandervilliumGems));
        add(ModBlocks.DEEPSLATE_MANDERVILLIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MANDERVILLIUM.get(), 0, 0f, mandervilliumGems));
        add(ModBlocks.NETHER_MANDERVILLIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MANDERVILLIUM.get(), 0, 0f, mandervilliumGems));
        add(ModBlocks.END_MANDERVILLIUM_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_MANDERVILLIUM.get(), 0, 0f, mandervilliumGems));

        var silverGems = new java.util.LinkedHashMap<Item, Float>();
        silverGems.put(ModItems.OPAL_GEM.get(), 0.05f);
        silverGems.put(ModItems.ONYX_GEM.get(), 0.05f);
        add(ModBlocks.SILVER_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_SILVER.get(), 0, 0f, silverGems));
        add(ModBlocks.DEEPSLATE_SILVER_ORE.get(), block -> createWeightedOreDropsWithGemChances(block, ModItems.RAW_SILVER.get(), 0, 0f, silverGems));

        for (var block : net.chriskatze.katzencraftmetals.gem.ModGems.allBlocks()) {
            add(block, noDrop());
        }
    }

    /**
     * Creates an ore drop table with:
     * - Silk Touch support (drops the ore block itself)
     * - 1 guaranteed base raw drop
     * - additional bonus raw drops using a binomial distribution
     * - optional flat gem bonus chance on normal mining only
     *
     * HOW IT WORKS
     *
     * Raw ore drops:
     * Total raw drops = base drop + Binomial(extraRolls, extraChance)
     *
     * Example with:
     *   extraRolls = 4
     *   extraChance = 0.18
     *
     * The game performs 4 independent "extra raw drop attempts":
     *   - each attempt has an 18% chance to succeed
     *   - each success adds +1 raw item
     *
     * So outcomes look like:
     *   0 successes -> 1 total raw drop
     *   1 success   -> 2 total raw drops
     *   2 successes -> 3 total raw drops
     *   3 successes -> 4 total raw drops
     *   4 successes -> 5 total raw drops
     *
     * Because the chance is low (0.18), fewer successes are more likely:
     *   - 1 raw drop is most common
     *   - 2 raw drops are fairly common
     *   - 3+ raw drops become increasingly rare
     *
     * FORTUNE
     *
     * Fortune affects ONLY the initial base raw drop.
     * The extra binomial raw drops are NOT increased by Fortune.
     *
     * GEM BONUS
     *
     * The gem bonus is a separate independent loot pool:
     *   - it is checked only once
     *   - it is NOT affected by Silk Touch
     *   - it is NOT affected by Fortune
     *   - it is NOT multiplied by extra raw-drop rolls
     *
     * Example:
     *   gemDropChance = 0.05f
     * means a flat 5% chance to also receive 1 gemstone on normal mining.
     */
    protected LootTable.Builder createWeightedOreDropsWithGemChance(
            Block block,
            Item rawDrop,
            int extraRolls,
            float extraChance,
            Item bonusGem,
            float gemDropChance
    ) {
        java.util.Map<Item, Float> bonusGems = gemDropChance > 0
                ? java.util.Map.of(bonusGem, gemDropChance)
                : java.util.Map.of();
        return createWeightedOreDropsWithGemChances(block, rawDrop, extraRolls, extraChance, bonusGems);
    }

    protected LootTable.Builder createWeightedOreDropsWithGemChances(
            Block block,
            Item rawDrop,
            int extraRolls,
            float extraChance,
            java.util.Map<Item, Float> bonusGems
    ) {
        HolderLookup.RegistryLookup<Enchantment> registryLookup =
                this.registries.lookupOrThrow(Registries.ENCHANTMENT);

        LootTable.Builder table = this.createSilkTouchDispatchTable(
                block,
                this.applyExplosionDecay(
                        block,
                        LootItem.lootTableItem(rawDrop)
                                .apply(ApplyBonusCount.addOreBonusCount(
                                        registryLookup.getOrThrow(Enchantments.FORTUNE)
                                ))
                                .apply(SetItemCountFunction.setCount(
                                        BinomialDistributionGenerator.binomial(extraRolls, extraChance),
                                        true
                                ))
                )
        );

        for (var entry : bonusGems.entrySet()) {
            float gemDropChance = entry.getValue();
            if (gemDropChance > 0) {
                table.withPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1))
                        .when(doesNotHaveSilkTouch())
                        .add(LootItem.lootTableItem(entry.getKey())
                                .when(LootItemRandomChanceCondition.randomChance(gemDropChance))));
            }
        }

        return table;
    }

    private void metalDecorativeLoot(
            Block cutBlock, Block cutStairs, Block cutSlab, Block door, Block trapdoor,
            Block chain, Block lantern, Block ladder, Block button, Block lever) {
        dropSelf(cutBlock);
        dropSelf(cutStairs);
        add(cutSlab, this::createSlabItemTable);
        add(door, this::createDoorTable);
        dropSelf(trapdoor);
        dropSelf(chain);
        dropSelf(lantern);
        dropSelf(ladder);
        dropSelf(button);
        dropSelf(lever);
    }

    private static List<Block> copperDecorativeBlocks() {
        return List.of(
                ModBlocks.COPPER_CHAIN.get(), ModBlocks.EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.OXIDIZED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get(),
                ModBlocks.COPPER_BARS.get(), ModBlocks.EXPOSED_COPPER_BARS.get(),
                ModBlocks.WEATHERED_COPPER_BARS.get(), ModBlocks.OXIDIZED_COPPER_BARS.get(),
                ModBlocks.WAXED_COPPER_BARS.get(), ModBlocks.WAXED_EXPOSED_COPPER_BARS.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_BARS.get(), ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get(),
                ModBlocks.COPPER_LANTERN.get(), ModBlocks.EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.OXIDIZED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get(),
                ModBlocks.COPPER_LADDER.get(), ModBlocks.EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.OXIDIZED_COPPER_LADDER.get(),
                ModBlocks.WAXED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get()
        );
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        var extraBlocks = new java.util.ArrayList<Block>(List.of(
                net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS,
                ModBlocks.PLATINUM_ORE.get(),
                ModBlocks.DEEPSLATE_PLATINUM_ORE.get(),
                ModBlocks.NETHER_PLATINUM_ORE.get(),
                ModBlocks.END_PLATINUM_ORE.get(),

                ModBlocks.MYTHRIL_ORE.get(),
                ModBlocks.DEEPSLATE_MYTHRIL_ORE.get(),
                ModBlocks.NETHER_MYTHRIL_ORE.get(),
                ModBlocks.END_MYTHRIL_ORE.get(),

                ModBlocks.ADAMANTIUM_ORE.get(),
                ModBlocks.DEEPSLATE_ADAMANTIUM_ORE.get(),
                ModBlocks.NETHER_ADAMANTIUM_ORE.get(),
                ModBlocks.END_ADAMANTIUM_ORE.get(),

                ModBlocks.MANDERVILLIUM_ORE.get(),
                ModBlocks.DEEPSLATE_MANDERVILLIUM_ORE.get(),
                ModBlocks.NETHER_MANDERVILLIUM_ORE.get(),
                ModBlocks.END_MANDERVILLIUM_ORE.get(),

                ModBlocks.SILVER_ORE.get(),
                ModBlocks.DEEPSLATE_SILVER_ORE.get(),

                ModBlocks.CUT_STEEL_BLOCK.get(),
                ModBlocks.STEEL_BARS.get(),
                ModBlocks.STEEL_CHAIN.get(),
                ModBlocks.STEEL_PRESSURE_PLATE.get(),
                ModBlocks.STEEL_BUTTON.get(),
                ModBlocks.STEEL_LEVER.get(),
                ModBlocks.STEEL_DOOR.get(),
                ModBlocks.STEEL_TRAPDOOR.get(),
                ModBlocks.CUT_STEEL_STAIRS.get(),
                ModBlocks.CUT_STEEL_SLAB.get(),
                ModBlocks.STEEL_LADDER.get(),
                ModBlocks.STEEL_LANTERN.get(),

                ModBlocks.FUEL_CHAMBER.get(),
                ModBlocks.FOUNDRY_CONTROLLER.get(),
                ModBlocks.FOUNDRY_TANK.get(),
                ModBlocks.FOUNDRY_BASIN.get(),
                ModBlocks.FOUNDRY_TABLE.get(),
                ModBlocks.FOUNDRY_LEVER.get(),
                ModBlocks.FOUNDRY_BUTTON.get(),
                ModBlocks.FOUNDRY_FAUCET.get()
        ));
        extraBlocks.addAll(copperDecorativeBlocks());
        extraBlocks.addAll(List.of(
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(),
                ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(), ModBlocks.GOLD_BUTTON.get(), ModBlocks.GOLD_LEVER.get(),
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(),
                ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(), ModBlocks.PLATINUM_BUTTON.get(), ModBlocks.PLATINUM_LEVER.get(),
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(),
                ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(), ModBlocks.NETHERITE_BUTTON.get(), ModBlocks.NETHERITE_LEVER.get(),
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get(),
                ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(), ModBlocks.MYTHRIL_BUTTON.get(), ModBlocks.MYTHRIL_LEVER.get(),
                ModBlocks.CUT_BRONZE_BLOCK.get(), ModBlocks.CUT_BRONZE_STAIRS.get(), ModBlocks.CUT_BRONZE_SLAB.get(),
                ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(), ModBlocks.BRONZE_BUTTON.get(), ModBlocks.BRONZE_LEVER.get(),
                ModBlocks.CUT_ADAMANTIUM_BLOCK.get(), ModBlocks.CUT_ADAMANTIUM_STAIRS.get(), ModBlocks.CUT_ADAMANTIUM_SLAB.get(),
                ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(), ModBlocks.ADAMANTIUM_BUTTON.get(), ModBlocks.ADAMANTIUM_LEVER.get(),
                ModBlocks.CUT_MANDERVILLIUM_BLOCK.get(), ModBlocks.CUT_MANDERVILLIUM_STAIRS.get(), ModBlocks.CUT_MANDERVILLIUM_SLAB.get(),
                ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(), ModBlocks.MANDERVILLIUM_BUTTON.get(), ModBlocks.MANDERVILLIUM_LEVER.get(),
                ModBlocks.CUT_TIN_BLOCK.get(), ModBlocks.CUT_TIN_STAIRS.get(), ModBlocks.CUT_TIN_SLAB.get(),
                ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(), ModBlocks.TIN_BUTTON.get(), ModBlocks.TIN_LEVER.get(),
                ModBlocks.CUT_SILVER_BLOCK.get(), ModBlocks.CUT_SILVER_STAIRS.get(), ModBlocks.CUT_SILVER_SLAB.get(),
                ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(), ModBlocks.SILVER_BUTTON.get(), ModBlocks.SILVER_LEVER.get(),
                ModBlocks.CUT_WHITEGOLD_BLOCK.get(), ModBlocks.CUT_WHITEGOLD_STAIRS.get(), ModBlocks.CUT_WHITEGOLD_SLAB.get(),
                ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get(), ModBlocks.WHITEGOLD_BUTTON.get(), ModBlocks.WHITEGOLD_LEVER.get()
        ));
        return java.util.stream.Stream.concat(
                java.util.stream.Stream.concat(
                        StandardMetalForms.entries().stream().filter(form -> form.form().block).map(form -> form.block()),
                        extraBlocks.stream()
                ),
                net.chriskatze.katzencraftmetals.gem.ModGems.allBlocks().stream()
        ).toList();
    }
}