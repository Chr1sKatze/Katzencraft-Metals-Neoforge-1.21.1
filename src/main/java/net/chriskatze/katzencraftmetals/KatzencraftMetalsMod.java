package net.chriskatze.katzencraftmetals;

import com.mojang.logging.LogUtils;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.entity.ModBlockEntities;
import net.chriskatze.katzencraftmetals.config.CatoToolTierConfig;
import net.chriskatze.katzencraftmetals.config.KatzencraftClientConfig;
import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.chriskatze.katzencraftmetals.item.ModArmorMaterials;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.chriskatze.katzencraftmetals.item.ModCreativeModeTabs;
import net.chriskatze.katzencraftmetals.menu.ModMenuTypes;
import net.chriskatze.katzencraftmetals.recipe.ModRecipes;
import net.chriskatze.katzencraftmetals.world.KatzencraftWorldRulesData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.chriskatze.katzencraftmetals.sound.ModSounds;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import org.slf4j.Logger;

@Mod(KatzencraftMetalsMod.MODID)
public class KatzencraftMetalsMod {

    public static final String MODID =
            "katzencraftmetals";

    public static final Logger LOGGER =
            LogUtils.getLogger();

    public KatzencraftMetalsMod(
            IEventBus modEventBus,
            ModContainer modContainer
    ) {
        net.chriskatze.katzencraftmetals.worldgen.ModOreGeneration.register(modEventBus);

        ModArmorMaterials.register(
                modEventBus
        );

        ModItems.register(
                modEventBus
        );

        ModBlocks.register(
                modEventBus
        );

        ModCreativeModeTabs.register(modEventBus);

        ModBlockEntities.register(
                modEventBus
        );

        ModRecipes.RECIPE_SERIALIZERS.register(
                modEventBus
        );

        ModRecipes.RECIPE_TYPES.register(
                modEventBus
        );

        ModMenuTypes.MENUS.register(
                modEventBus
        );

        modEventBus.addListener(
                this::addCreative
        );

        NeoForge.EVENT_BUS.register(
                this
        );

        ModSounds.register(
                modEventBus
        );

        net.chriskatze.katzencraftmetals.worldgen.ModFeatures.register(modEventBus);
        net.chriskatze.katzencraftmetals.loot.ModLootModifiers.register(modEventBus);

        modContainer.registerConfig(
                ModConfig.Type.COMMON,
                CatoToolTierConfig.SPEC,
                "katzencraftmetals-tooltiers.toml"
        );

        modContainer.registerConfig(
                ModConfig.Type.COMMON,
                KatzencraftCommonConfig.SPEC,
                "katzencraftmetals-common.toml"
        );

        modContainer.registerConfig(
                ModConfig.Type.CLIENT,
                KatzencraftClientConfig.SPEC,
                "katzencraftmetals-client.toml"
        );
    }

    private void addCreative(
            BuildCreativeModeTabContentsEvent event
    ) {
        if (
                event.getTabKey()
                        == CreativeModeTabs.INGREDIENTS
        ) {

            event.accept(ModItems.RAW_PLATINUM);

            event.accept(ModItems.RAW_MYTHRIL);

            event.accept(ModItems.RAW_ADAMANTIUM);
            event.accept(ModItems.RAW_MANDERVILLIUM);
            event.accept(ModItems.RAW_SILVER);

            event.accept(ModItems.SAPPHIRE_GEM);
            event.accept(ModItems.JADE_GEM);
            event.accept(ModItems.AQUAMARINE_GEM);
            event.accept(ModItems.TOPAZ_GEM);
            event.accept(ModItems.OPAL_GEM);
            event.accept(ModItems.ONYX_GEM);
            event.accept(ModItems.CITRINE_GEM);
            event.accept(ModItems.TOURMALINE_GEM);
        }

        if (
                event.getTabKey()
                        == CreativeModeTabs.BUILDING_BLOCKS
        ) {

            event.accept(ModBlocks.CUT_STEEL_BLOCK);
            event.accept(ModBlocks.CUT_STEEL_SLAB);
            event.accept(ModBlocks.CUT_STEEL_STAIRS);
            event.accept(ModBlocks.STEEL_DOOR);
            event.accept(ModBlocks.STEEL_TRAPDOOR);
            event.accept(ModBlocks.STEEL_LEVER);
            event.accept(ModBlocks.STEEL_BARS);
            event.accept(ModBlocks.STEEL_CHAIN);
            event.accept(ModBlocks.STEEL_PRESSURE_PLATE);
            event.accept(ModBlocks.STEEL_BUTTON);
            event.accept(ModBlocks.STEEL_LADDER);
            event.accept(ModBlocks.STEEL_LANTERN);

            event.accept(ModBlocks.COPPER_CHAIN);
            event.accept(ModBlocks.EXPOSED_COPPER_CHAIN);
            event.accept(ModBlocks.WEATHERED_COPPER_CHAIN);
            event.accept(ModBlocks.OXIDIZED_COPPER_CHAIN);
            event.accept(ModBlocks.WAXED_COPPER_CHAIN);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_CHAIN);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_CHAIN);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN);

            event.accept(ModBlocks.COPPER_BARS);
            event.accept(ModBlocks.EXPOSED_COPPER_BARS);
            event.accept(ModBlocks.WEATHERED_COPPER_BARS);
            event.accept(ModBlocks.OXIDIZED_COPPER_BARS);
            event.accept(ModBlocks.WAXED_COPPER_BARS);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_BARS);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_BARS);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_BARS);

            event.accept(ModBlocks.COPPER_LANTERN);
            event.accept(ModBlocks.EXPOSED_COPPER_LANTERN);
            event.accept(ModBlocks.WEATHERED_COPPER_LANTERN);
            event.accept(ModBlocks.OXIDIZED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN);

            event.accept(ModBlocks.COPPER_LADDER);
            event.accept(ModBlocks.EXPOSED_COPPER_LADDER);
            event.accept(ModBlocks.WEATHERED_COPPER_LADDER);
            event.accept(ModBlocks.OXIDIZED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_LADDER);

            event.accept(ModBlocks.CUT_GOLD_BLOCK);
            event.accept(ModBlocks.CUT_GOLD_STAIRS);
            event.accept(ModBlocks.CUT_GOLD_SLAB);
            event.accept(ModBlocks.GOLD_DOOR);
            event.accept(ModBlocks.GOLD_TRAPDOOR);
            event.accept(ModBlocks.GOLD_CHAIN);
            event.accept(ModBlocks.GOLD_LANTERN);
            event.accept(ModBlocks.GOLD_LADDER);
            event.accept(ModBlocks.GOLD_BUTTON);
            event.accept(ModBlocks.GOLD_LEVER);

            event.accept(ModBlocks.CUT_PLATINUM_BLOCK);
            event.accept(ModBlocks.CUT_PLATINUM_STAIRS);
            event.accept(ModBlocks.CUT_PLATINUM_SLAB);
            event.accept(ModBlocks.PLATINUM_DOOR);
            event.accept(ModBlocks.PLATINUM_TRAPDOOR);
            event.accept(ModBlocks.PLATINUM_CHAIN);
            event.accept(ModBlocks.PLATINUM_LANTERN);
            event.accept(ModBlocks.PLATINUM_LADDER);
            event.accept(ModBlocks.PLATINUM_BUTTON);
            event.accept(ModBlocks.PLATINUM_LEVER);

            event.accept(ModBlocks.CUT_NETHERITE_BLOCK);
            event.accept(ModBlocks.CUT_NETHERITE_STAIRS);
            event.accept(ModBlocks.CUT_NETHERITE_SLAB);
            event.accept(ModBlocks.NETHERITE_DOOR);
            event.accept(ModBlocks.NETHERITE_TRAPDOOR);
            event.accept(ModBlocks.NETHERITE_CHAIN);
            event.accept(ModBlocks.NETHERITE_LANTERN);
            event.accept(ModBlocks.NETHERITE_LADDER);
            event.accept(ModBlocks.NETHERITE_BUTTON);
            event.accept(ModBlocks.NETHERITE_LEVER);

            event.accept(ModBlocks.CUT_MYTHRIL_BLOCK);
            event.accept(ModBlocks.CUT_MYTHRIL_STAIRS);
            event.accept(ModBlocks.CUT_MYTHRIL_SLAB);
            event.accept(ModBlocks.MYTHRIL_DOOR);
            event.accept(ModBlocks.MYTHRIL_TRAPDOOR);
            event.accept(ModBlocks.MYTHRIL_CHAIN);
            event.accept(ModBlocks.MYTHRIL_LANTERN);
            event.accept(ModBlocks.MYTHRIL_LADDER);
            event.accept(ModBlocks.MYTHRIL_BUTTON);
            event.accept(ModBlocks.MYTHRIL_LEVER);
            event.accept(ModBlocks.CUT_BRONZE_BLOCK);
            event.accept(ModBlocks.CUT_BRONZE_STAIRS);
            event.accept(ModBlocks.CUT_BRONZE_SLAB);
            event.accept(ModBlocks.BRONZE_DOOR);
            event.accept(ModBlocks.BRONZE_TRAPDOOR);
            event.accept(ModBlocks.BRONZE_CHAIN);
            event.accept(ModBlocks.BRONZE_LANTERN);
            event.accept(ModBlocks.BRONZE_LADDER);
            event.accept(ModBlocks.BRONZE_BUTTON);
            event.accept(ModBlocks.BRONZE_LEVER);
            event.accept(ModBlocks.CUT_ADAMANTIUM_BLOCK);
            event.accept(ModBlocks.CUT_ADAMANTIUM_STAIRS);
            event.accept(ModBlocks.CUT_ADAMANTIUM_SLAB);
            event.accept(ModBlocks.ADAMANTIUM_DOOR);
            event.accept(ModBlocks.ADAMANTIUM_TRAPDOOR);
            event.accept(ModBlocks.ADAMANTIUM_CHAIN);
            event.accept(ModBlocks.ADAMANTIUM_LANTERN);
            event.accept(ModBlocks.ADAMANTIUM_LADDER);
            event.accept(ModBlocks.ADAMANTIUM_BUTTON);
            event.accept(ModBlocks.ADAMANTIUM_LEVER);
            event.accept(ModBlocks.CUT_MANDERVILLIUM_BLOCK);
            event.accept(ModBlocks.CUT_MANDERVILLIUM_STAIRS);
            event.accept(ModBlocks.CUT_MANDERVILLIUM_SLAB);
            event.accept(ModBlocks.MANDERVILLIUM_DOOR);
            event.accept(ModBlocks.MANDERVILLIUM_TRAPDOOR);
            event.accept(ModBlocks.MANDERVILLIUM_CHAIN);
            event.accept(ModBlocks.MANDERVILLIUM_LANTERN);
            event.accept(ModBlocks.MANDERVILLIUM_LADDER);
            event.accept(ModBlocks.MANDERVILLIUM_BUTTON);
            event.accept(ModBlocks.MANDERVILLIUM_LEVER);
            event.accept(ModBlocks.CUT_TIN_BLOCK);
            event.accept(ModBlocks.CUT_TIN_STAIRS);
            event.accept(ModBlocks.CUT_TIN_SLAB);
            event.accept(ModBlocks.TIN_DOOR);
            event.accept(ModBlocks.TIN_TRAPDOOR);
            event.accept(ModBlocks.TIN_CHAIN);
            event.accept(ModBlocks.TIN_LANTERN);
            event.accept(ModBlocks.TIN_LADDER);
            event.accept(ModBlocks.TIN_BUTTON);
            event.accept(ModBlocks.TIN_LEVER);
            event.accept(ModBlocks.CUT_SILVER_BLOCK);
            event.accept(ModBlocks.CUT_SILVER_STAIRS);
            event.accept(ModBlocks.CUT_SILVER_SLAB);
            event.accept(ModBlocks.SILVER_DOOR);
            event.accept(ModBlocks.SILVER_TRAPDOOR);
            event.accept(ModBlocks.SILVER_CHAIN);
            event.accept(ModBlocks.SILVER_LANTERN);
            event.accept(ModBlocks.SILVER_LADDER);
            event.accept(ModBlocks.SILVER_BUTTON);
            event.accept(ModBlocks.SILVER_LEVER);
            event.accept(ModBlocks.CUT_WHITEGOLD_BLOCK);
            event.accept(ModBlocks.CUT_WHITEGOLD_STAIRS);
            event.accept(ModBlocks.CUT_WHITEGOLD_SLAB);
            event.accept(ModBlocks.WHITEGOLD_DOOR);
            event.accept(ModBlocks.WHITEGOLD_TRAPDOOR);
            event.accept(ModBlocks.WHITEGOLD_CHAIN);
            event.accept(ModBlocks.WHITEGOLD_LANTERN);
            event.accept(ModBlocks.WHITEGOLD_LADDER);
            event.accept(ModBlocks.WHITEGOLD_BUTTON);
            event.accept(ModBlocks.WHITEGOLD_LEVER);
        }

        if (
                event.getTabKey()
                        == CreativeModeTabs.FUNCTIONAL_BLOCKS
        ) {
            event.accept(ModBlocks.STEEL_LANTERN);
            event.accept(ModBlocks.STEEL_LADDER);
            event.accept(ModBlocks.COPPER_LANTERN);
            event.accept(ModBlocks.EXPOSED_COPPER_LANTERN);
            event.accept(ModBlocks.WEATHERED_COPPER_LANTERN);
            event.accept(ModBlocks.OXIDIZED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_LANTERN);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN);
            event.accept(ModBlocks.COPPER_LADDER);
            event.accept(ModBlocks.EXPOSED_COPPER_LADDER);
            event.accept(ModBlocks.WEATHERED_COPPER_LADDER);
            event.accept(ModBlocks.OXIDIZED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_EXPOSED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_WEATHERED_COPPER_LADDER);
            event.accept(ModBlocks.WAXED_OXIDIZED_COPPER_LADDER);
            event.accept(ModBlocks.GOLD_LANTERN);
            event.accept(ModBlocks.GOLD_LADDER);
            event.accept(ModBlocks.PLATINUM_LANTERN);
            event.accept(ModBlocks.PLATINUM_LADDER);
            event.accept(ModBlocks.NETHERITE_LANTERN);
            event.accept(ModBlocks.NETHERITE_LADDER);
            event.accept(ModBlocks.MYTHRIL_LANTERN);
            event.accept(ModBlocks.MYTHRIL_LADDER);
            event.accept(ModBlocks.BRONZE_LANTERN);
            event.accept(ModBlocks.BRONZE_LADDER);
            event.accept(ModBlocks.ADAMANTIUM_LANTERN);
            event.accept(ModBlocks.ADAMANTIUM_LADDER);
            event.accept(ModBlocks.MANDERVILLIUM_LANTERN);
            event.accept(ModBlocks.MANDERVILLIUM_LADDER);
            event.accept(ModBlocks.TIN_LANTERN);
            event.accept(ModBlocks.TIN_LADDER);
            event.accept(ModBlocks.SILVER_LANTERN);
            event.accept(ModBlocks.SILVER_LADDER);
            event.accept(ModBlocks.WHITEGOLD_LANTERN);
            event.accept(ModBlocks.WHITEGOLD_LADDER);
        }

        if (
                event.getTabKey()
                        == CreativeModeTabs.NATURAL_BLOCKS
        ) {
            event.accept(ModBlocks.PLATINUM_ORE);
            event.accept(ModBlocks.DEEPSLATE_PLATINUM_ORE);
            event.accept(ModBlocks.NETHER_PLATINUM_ORE);
            event.accept(ModBlocks.END_PLATINUM_ORE);

            event.accept(ModBlocks.MYTHRIL_ORE);
            event.accept(ModBlocks.DEEPSLATE_MYTHRIL_ORE);
            event.accept(ModBlocks.NETHER_MYTHRIL_ORE);
            event.accept(ModBlocks.END_MYTHRIL_ORE);

            event.accept(ModBlocks.ADAMANTIUM_ORE);
            event.accept(ModBlocks.DEEPSLATE_ADAMANTIUM_ORE);
            event.accept(ModBlocks.NETHER_ADAMANTIUM_ORE);
            event.accept(ModBlocks.END_ADAMANTIUM_ORE);

            event.accept(ModBlocks.MANDERVILLIUM_ORE);
            event.accept(ModBlocks.DEEPSLATE_MANDERVILLIUM_ORE);
            event.accept(ModBlocks.NETHER_MANDERVILLIUM_ORE);
            event.accept(ModBlocks.END_MANDERVILLIUM_ORE);

            event.accept(ModBlocks.SILVER_ORE);
            event.accept(ModBlocks.DEEPSLATE_SILVER_ORE);
            for (var crystal : net.chriskatze.katzencraftmetals.gem.ModGems.allCrystalBlocks()) {
                event.accept(crystal);
            }
        }

        if (
                event.getTabKey()
                        == CreativeModeTabs.COMBAT
        ) {
            event.accept(ModItems.COPPER_SWORD);
            event.accept(ModItems.COPPER_HELMET);
            event.accept(ModItems.COPPER_CHESTPLATE);
            event.accept(ModItems.COPPER_LEGGINGS);
            event.accept(ModItems.COPPER_BOOTS);
            event.accept(ModItems.COPPER_HORSE_ARMOR);
            event.accept(ModItems.SILVER_SWORD);
            event.accept(ModItems.SILVER_HELMET);
            event.accept(ModItems.SILVER_CHESTPLATE);
            event.accept(ModItems.SILVER_LEGGINGS);
            event.accept(ModItems.SILVER_BOOTS);
            event.accept(ModItems.STEEL_SWORD);
            event.accept(ModItems.DIAMOND_STEEL_SWORD);
            event.accept(ModItems.STEEL_HELMET);
            event.accept(ModItems.STEEL_CHESTPLATE);
            event.accept(ModItems.STEEL_LEGGINGS);
            event.accept(ModItems.STEEL_BOOTS);
            event.accept(ModItems.STEEL_HORSE_ARMOR);

            event.accept(ModItems.MYTHRIL_SWORD);
            event.accept(ModItems.MYTHRIL_HELMET);
            event.accept(ModItems.MYTHRIL_CHESTPLATE);
            event.accept(ModItems.MYTHRIL_LEGGINGS);
            event.accept(ModItems.MYTHRIL_BOOTS);
        }

        if (
                event.getTabKey()
                        == CreativeModeTabs.TOOLS_AND_UTILITIES
        ) {
            event.accept(ModItems.COPPER_PICKAXE);
            event.accept(ModItems.COPPER_AXE);
            event.accept(ModItems.COPPER_SHOVEL);
            event.accept(ModItems.COPPER_HOE);
            event.accept(ModItems.SILVER_PICKAXE);
            event.accept(ModItems.SILVER_AXE);
            event.accept(ModItems.SILVER_SHOVEL);
            event.accept(ModItems.SILVER_HOE);
            event.accept(ModItems.STEEL_PICKAXE);
            event.accept(ModItems.STEEL_AXE);
            event.accept(ModItems.STEEL_SHOVEL);
            event.accept(ModItems.STEEL_HOE);
            event.accept(ModItems.DIAMOND_STEEL_PICKAXE);
            event.accept(ModItems.DIAMOND_STEEL_AXE);
            event.accept(ModItems.DIAMOND_STEEL_SHOVEL);
            event.accept(ModItems.DIAMOND_STEEL_HOE);

            event.accept(ModItems.MYTHRIL_PICKAXE);
            event.accept(ModItems.MYTHRIL_AXE);
            event.accept(ModItems.MYTHRIL_SHOVEL);
            event.accept(ModItems.MYTHRIL_HOE);
        }
            net.chriskatze.katzencraftmetals.item.MetalCreativeEntries.add(event);
    }

    @SubscribeEvent
    public void onServerStarting(
            ServerStartingEvent event
    ) {
        LOGGER.info(
                "Katzencraft Metals server starting"
        );
    }

    @SubscribeEvent
    public void onLevelLoad(
            LevelEvent.Load event
    ) {
        if (!KatzencraftCommonConfig.forceDefaultGamerules()) {
            return;
        }

        if (
                !(event.getLevel()
                        instanceof ServerLevel level)
        ) {
            return;
        }

        if (level.getServer() == null) {
            return;
        }

        if (level.dimension() != Level.OVERWORLD) {
            return;
        }

        KatzencraftWorldRulesData data =
                KatzencraftWorldRulesData.get(
                        level
                );

        if (data.isApplied()) {
            return;
        }

        level.getGameRules()
                .getRule(
                        GameRules.RULE_DOFIRETICK
                )
                .set(
                        false,
                        level.getServer()
                );

        level.getGameRules()
                .getRule(
                        GameRules.RULE_KEEPINVENTORY
                )
                .set(
                        true,
                        level.getServer()
                );

        data.setApplied();

        LOGGER.info(
                "Applied Katzencraft Metals default gamerules."
        );
    }
}
