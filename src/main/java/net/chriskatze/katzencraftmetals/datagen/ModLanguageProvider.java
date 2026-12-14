package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public class ModLanguageProvider extends LanguageProvider {

    private final String locale;
    public ModLanguageProvider(PackOutput output) { this(output, "en_us"); }
    public ModLanguageProvider(PackOutput output, String locale) {
        super(output, KatzencraftMetalsMod.MODID, locale);
        this.locale = locale;
    }

    @Override
    protected void addTranslations() {
        add("creativetab.katzencraftmetals.foundry", locale.equals("de_de") ? "Gie\u00dferei" : "Foundry");
        add("creativetab.katzencraftmetals.gemstones", locale.equals("de_de") ? "Edelsteine" : "Gemstones");
        for (var gem : net.chriskatze.katzencraftmetals.gem.GemType.values()) {
            String name = locale.equals("de_de") ? gem.deName() : gem.enName();
            add(net.chriskatze.katzencraftmetals.gem.ModGems.crystal(gem),
                    locale.equals("de_de") ? name + "kristall" : name + " Crystal");
            add(net.chriskatze.katzencraftmetals.gem.ModGems.crystalCore(gem),
                    locale.equals("de_de") ? name + "-Kristallkern" : name + " Crystal Core");
            add(net.chriskatze.katzencraftmetals.gem.ModGems.wildFlower(gem),
                    locale.equals("de_de") ? "Wilde " + name + "blume" : "Wild " + name + " Flower");
            add(net.chriskatze.katzencraftmetals.gem.ModGems.wildSeed(gem),
                    locale.equals("de_de") ? "Wilder " + name + "blumen-Samen" : "Wild " + name + " Seed");
            add(net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedFlower(gem),
                    locale.equals("de_de") ? name + "blume" : name + " Flower");
            add(net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedSeed(gem),
                    locale.equals("de_de") ? name + "blumen-Samen" : name + " Flower Seed");
        }
        add(ModItems.JADE_GEM.get(), "Jade");
        add(ModItems.AQUAMARINE_GEM.get(), locale.equals("de_de") ? "Aquamarin" : "Aquamarine");
        add(ModItems.TOPAZ_GEM.get(), locale.equals("de_de") ? "Topas" : "Topaz");
        add(ModItems.OPAL_GEM.get(), "Opal");
        add(ModItems.ONYX_GEM.get(), "Onyx");
        add(ModItems.CITRINE_GEM.get(), locale.equals("de_de") ? "Citrin" : "Citrine");
        add(ModItems.TOURMALINE_GEM.get(), locale.equals("de_de") ? "Turmalin" : "Tourmaline");
        add(ModBlocks.FOUNDRY_LEVER.get(),locale.equals("de_de")?"Gießerei-Hebel":"Foundry Lever");
        add(ModBlocks.FOUNDRY_BUTTON.get(),locale.equals("de_de")?"Gießerei-Knopf":"Foundry Button");
        add("gui.katzencraftmetals.foundry_control","FOUNDRY CONTROL");
        add("gui.katzencraftmetals.control.unassigned",locale.equals("de_de")?"Nicht zugewiesen":"Unassigned");
        add("gui.katzencraftmetals.control.all",locale.equals("de_de")?"Alle":"All");
        add("gui.katzencraftmetals.control.full",locale.equals("de_de")?"Nur bei voller Gießerei":"Only pour when Foundry is full");
        add("gui.katzencraftmetals.control.complete",locale.equals("de_de")?"Metall für vollständigen Guss erforderlich":"Require metal for a complete casting");
        add("gui.katzencraftmetals.control.auto_off",locale.equals("de_de")?"Bei Metallmangel ausschalten":"Turn OFF when selected metal is depleted");
        add("gui.katzencraftmetals.control.reserve",locale.equals("de_de")?"Mindestreserve":"Minimum metal reserve");
        add("gui.katzencraftmetals.control.unassociated",locale.equals("de_de")?"Keine eindeutige Gießerei in der Nähe":"No unique Foundry nearby");
        add("gui.katzencraftmetals.control.together",locale.equals("de_de")?"Warten, bis alle passenden Gussformen bereit sind, dann gemeinsam starten":"Wait until all matching casting targets are ready, then start together");
        add("gui.katzencraftmetals.control.limit",locale.equals("de_de")?"Gemeinsames verbleibendes Gießlimit":"Shared remaining pour limit");
        add("gui.katzencraftmetals.control.unlimited_hint",locale.equals("de_de")?"Leeres Feld = unbegrenzt; 0 = erschöpft":"Empty field = unlimited; 0 = exhausted");
        add("gui.katzencraftmetals.control.units",locale.equals("de_de")?"1 Einheit = 1 Barren (6 Schmelzeinheiten)":"1 unit = 1 ingot (6 molten units)");
        MetalLanguageEntries.entries(net.chriskatze.katzencraftmetals.metal.MetalCatalog.values(), locale).forEach(this::add);
        add("tooltip.katzencraftmetals.foundry_recovery", locale.equals("de_de")
                ? "Gießerei-Rückgewinnung: %s %s-Erz" : "Foundry Recovery: %s %s Ore");
        add("jei.katzencraftmetals.category.melting", locale.equals("de_de") ? "Gießerei-Schmelzen" : "Foundry Melting");
        add("jei.katzencraftmetals.category.recycling", locale.equals("de_de") ? "Gießerei-Recycling" : "Foundry Recycling");
        add("jei.katzencraftmetals.category.alloying", locale.equals("de_de") ? "Gießerei-Legierungen" : "Foundry Alloying");
        add("jei.katzencraftmetals.category.casting", locale.equals("de_de") ? "Gießerei-Gießen" : "Foundry Casting");
        add("jei.katzencraftmetals.category.fuels", locale.equals("de_de") ? "Gießerei-Brennstoffe" : "Foundry Fuels");
        add("jei.katzencraftmetals.tooltip.density", locale.equals("de_de") ? "Dichte: %s" : "Density: %s");
        add("jei.katzencraftmetals.tooltip.durability_scaled", locale.equals("de_de")
                ? "Rückgewinnung: %s-%s Barren (Haltbarkeit)" : "Recovery: %s-%s Ingots (durability)");
        add(ModItems.COPPER_SWORD.get(), locale.equals("de_de") ? "Kupferschwert" : "Copper Sword");
        add(ModItems.COPPER_PICKAXE.get(), locale.equals("de_de") ? "Kupferspitzhacke" : "Copper Pickaxe");
        add(ModItems.COPPER_AXE.get(), locale.equals("de_de") ? "Kupferaxt" : "Copper Axe");
        add(ModItems.COPPER_SHOVEL.get(), locale.equals("de_de") ? "Kupferschaufel" : "Copper Shovel");
        add(ModItems.COPPER_HOE.get(), locale.equals("de_de") ? "Kupferhacke" : "Copper Hoe");
        add(ModItems.COPPER_HELMET.get(), locale.equals("de_de") ? "Kupferhelm" : "Copper Helmet");
        add(ModItems.COPPER_CHESTPLATE.get(), locale.equals("de_de") ? "Kupferbrustpanzer" : "Copper Chestplate");
        add(ModItems.COPPER_LEGGINGS.get(), locale.equals("de_de") ? "Kupferbeinschutz" : "Copper Leggings");
        add(ModItems.COPPER_BOOTS.get(), locale.equals("de_de") ? "Kupferstiefel" : "Copper Boots");
        add(ModItems.DIAMOND_STEEL_SWORD.get(), locale.equals("de_de") ? "Diamantstahlschwert" : "Diamond Steel Sword");
        add(ModItems.DIAMOND_STEEL_PICKAXE.get(), locale.equals("de_de") ? "Diamantstahlspitzhacke" : "Diamond Steel Pickaxe");
        add(ModItems.DIAMOND_STEEL_AXE.get(), locale.equals("de_de") ? "Diamantstahlaxt" : "Diamond Steel Axe");
        add(ModItems.DIAMOND_STEEL_SHOVEL.get(), locale.equals("de_de") ? "Diamantstahlschaufel" : "Diamond Steel Shovel");
        add(ModItems.DIAMOND_STEEL_HOE.get(), locale.equals("de_de") ? "Diamantstahlhacke" : "Diamond Steel Hoe");
        add(ModItems.COPPER_HORSE_ARMOR.get(), locale.equals("de_de") ? "Kupferner Rossharnisch" : "Copper Horse Armor");

        add(ModBlocks.STEEL_LANTERN.get(), locale.equals("de_de") ? "Stahllaterne" : "Steel Lantern");

        add(ModBlocks.COPPER_CHAIN.get(), locale.equals("de_de") ? "Kupferkette" : "Copper Chain");
        add(ModBlocks.EXPOSED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Angelaufene Kupferkette" : "Exposed Copper Chain");
        add(ModBlocks.WEATHERED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Verwitterte Kupferkette" : "Weathered Copper Chain");
        add(ModBlocks.OXIDIZED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Oxidierte Kupferkette" : "Oxidized Copper Chain");
        add(ModBlocks.WAXED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Gewachste Kupferkette" : "Waxed Copper Chain");
        add(ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Gewachste angelaufene Kupferkette" : "Waxed Exposed Copper Chain");
        add(ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Gewachste verwitterte Kupferkette" : "Waxed Weathered Copper Chain");
        add(ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get(), locale.equals("de_de") ? "Gewachste oxidierte Kupferkette" : "Waxed Oxidized Copper Chain");

        add(ModBlocks.COPPER_BARS.get(), locale.equals("de_de") ? "Kupfergitter" : "Copper Bars");
        add(ModBlocks.EXPOSED_COPPER_BARS.get(), locale.equals("de_de") ? "Angelaufenes Kupfergitter" : "Exposed Copper Bars");
        add(ModBlocks.WEATHERED_COPPER_BARS.get(), locale.equals("de_de") ? "Verwittertes Kupfergitter" : "Weathered Copper Bars");
        add(ModBlocks.OXIDIZED_COPPER_BARS.get(), locale.equals("de_de") ? "Oxidiertes Kupfergitter" : "Oxidized Copper Bars");
        add(ModBlocks.WAXED_COPPER_BARS.get(), locale.equals("de_de") ? "Gewachstes Kupfergitter" : "Waxed Copper Bars");
        add(ModBlocks.WAXED_EXPOSED_COPPER_BARS.get(), locale.equals("de_de") ? "Gewachstes angelaufenes Kupfergitter" : "Waxed Exposed Copper Bars");
        add(ModBlocks.WAXED_WEATHERED_COPPER_BARS.get(), locale.equals("de_de") ? "Gewachstes verwittertes Kupfergitter" : "Waxed Weathered Copper Bars");
        add(ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get(), locale.equals("de_de") ? "Gewachstes oxidiertes Kupfergitter" : "Waxed Oxidized Copper Bars");

        add(ModBlocks.COPPER_LANTERN.get(), locale.equals("de_de") ? "Kupferlaterne" : "Copper Lantern");
        add(ModBlocks.EXPOSED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Angelaufene Kupferlaterne" : "Exposed Copper Lantern");
        add(ModBlocks.WEATHERED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Verwitterte Kupferlaterne" : "Weathered Copper Lantern");
        add(ModBlocks.OXIDIZED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Oxidierte Kupferlaterne" : "Oxidized Copper Lantern");
        add(ModBlocks.WAXED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Gewachste Kupferlaterne" : "Waxed Copper Lantern");
        add(ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Gewachste angelaufene Kupferlaterne" : "Waxed Exposed Copper Lantern");
        add(ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Gewachste verwitterte Kupferlaterne" : "Waxed Weathered Copper Lantern");
        add(ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get(), locale.equals("de_de") ? "Gewachste oxidierte Kupferlaterne" : "Waxed Oxidized Copper Lantern");

        add(ModBlocks.COPPER_LADDER.get(), locale.equals("de_de") ? "Kupferleiter" : "Copper Ladder");
        add(ModBlocks.EXPOSED_COPPER_LADDER.get(), locale.equals("de_de") ? "Angelaufene Kupferleiter" : "Exposed Copper Ladder");
        add(ModBlocks.WEATHERED_COPPER_LADDER.get(), locale.equals("de_de") ? "Verwitterte Kupferleiter" : "Weathered Copper Ladder");
        add(ModBlocks.OXIDIZED_COPPER_LADDER.get(), locale.equals("de_de") ? "Oxidierte Kupferleiter" : "Oxidized Copper Ladder");
        add(ModBlocks.WAXED_COPPER_LADDER.get(), locale.equals("de_de") ? "Gewachste Kupferleiter" : "Waxed Copper Ladder");
        add(ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(), locale.equals("de_de") ? "Gewachste angelaufene Kupferleiter" : "Waxed Exposed Copper Ladder");
        add(ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), locale.equals("de_de") ? "Gewachste verwitterte Kupferleiter" : "Waxed Weathered Copper Ladder");
        add(ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get(), locale.equals("de_de") ? "Gewachste oxidierte Kupferleiter" : "Waxed Oxidized Copper Ladder");
        addMetalBuildingNames("Gold", "Gold",
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(),
                ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(), ModBlocks.GOLD_BUTTON.get(), ModBlocks.GOLD_LEVER.get());
        addMetalBuildingNames("Platinum", "Platin",
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(),
                ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(), ModBlocks.PLATINUM_BUTTON.get(), ModBlocks.PLATINUM_LEVER.get());
        addMetalBuildingNames("Netherite", "Netherit",
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(),
                ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(), ModBlocks.NETHERITE_BUTTON.get(), ModBlocks.NETHERITE_LEVER.get());
        addMetalBuildingNames("Mythril", "Mythril",
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get(),
                ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(), ModBlocks.MYTHRIL_BUTTON.get(), ModBlocks.MYTHRIL_LEVER.get());
        addMetalBuildingNames("Bronze", "Bronze",
                ModBlocks.CUT_BRONZE_BLOCK.get(), ModBlocks.CUT_BRONZE_STAIRS.get(), ModBlocks.CUT_BRONZE_SLAB.get(),
                ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(), ModBlocks.BRONZE_BUTTON.get(), ModBlocks.BRONZE_LEVER.get());
        addMetalBuildingNames("Adamantium", "Adamantium",
                ModBlocks.CUT_ADAMANTIUM_BLOCK.get(), ModBlocks.CUT_ADAMANTIUM_STAIRS.get(), ModBlocks.CUT_ADAMANTIUM_SLAB.get(),
                ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(), ModBlocks.ADAMANTIUM_BUTTON.get(), ModBlocks.ADAMANTIUM_LEVER.get());
        addMetalBuildingNames("Mandervillium", "Mandervillium",
                ModBlocks.CUT_MANDERVILLIUM_BLOCK.get(), ModBlocks.CUT_MANDERVILLIUM_STAIRS.get(), ModBlocks.CUT_MANDERVILLIUM_SLAB.get(),
                ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(), ModBlocks.MANDERVILLIUM_BUTTON.get(), ModBlocks.MANDERVILLIUM_LEVER.get());
        addMetalBuildingNames("Tin", "Zinn",
                ModBlocks.CUT_TIN_BLOCK.get(), ModBlocks.CUT_TIN_STAIRS.get(), ModBlocks.CUT_TIN_SLAB.get(),
                ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(), ModBlocks.TIN_BUTTON.get(), ModBlocks.TIN_LEVER.get());
        addMetalBuildingNames("Silver", "Silber",
                ModBlocks.CUT_SILVER_BLOCK.get(), ModBlocks.CUT_SILVER_STAIRS.get(), ModBlocks.CUT_SILVER_SLAB.get(),
                ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(), ModBlocks.SILVER_BUTTON.get(), ModBlocks.SILVER_LEVER.get());
        addMetalBuildingNames("White Gold", "Weißgold",
                ModBlocks.CUT_WHITEGOLD_BLOCK.get(), ModBlocks.CUT_WHITEGOLD_STAIRS.get(), ModBlocks.CUT_WHITEGOLD_SLAB.get(),
                ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get(), ModBlocks.WHITEGOLD_BUTTON.get(), ModBlocks.WHITEGOLD_LEVER.get());

        if (!locale.equals("en_us")) return;
        // Items

        add(ModItems.SAPPHIRE_GEM.get(), "Sapphire");
        add(ModItems.AMETHYST_GEM.get(), "Amethyst");

        add(ModItems.STEEL_SWORD.get(), "Steel Sword");
        add(ModItems.STEEL_PICKAXE.get(), "Steel Pickaxe");
        add(ModItems.STEEL_AXE.get(), "Steel Axe");
        add(ModItems.STEEL_SHOVEL.get(), "Steel Shovel");
        add(ModItems.STEEL_HOE.get(), "Steel Hoe");
        add(ModItems.STEEL_HELMET.get(), "Steel Helmet");
        add(ModItems.STEEL_CHESTPLATE.get(), "Steel Chestplate");
        add(ModItems.STEEL_LEGGINGS.get(), "Steel Leggings");
        add(ModItems.STEEL_BOOTS.get(), "Steel Boots");
        add(ModItems.STEEL_HORSE_ARMOR.get(), "Steel Horse Armor");

        add(ModItems.MYTHRIL_SWORD.get(), "Mythril Sword");
        add(ModItems.MYTHRIL_PICKAXE.get(), "Mythril Pickaxe");
        add(ModItems.MYTHRIL_AXE.get(), "Mythril Axe");
        add(ModItems.MYTHRIL_SHOVEL.get(), "Mythril Shovel");
        add(ModItems.MYTHRIL_HOE.get(), "Mythril Hoe");
        add(ModItems.MYTHRIL_HELMET.get(), "Mythril Helmet");
        add(ModItems.MYTHRIL_CHESTPLATE.get(), "Mythril Chestplate");
        add(ModItems.MYTHRIL_LEGGINGS.get(), "Mythril Leggings");
        add(ModItems.MYTHRIL_BOOTS.get(), "Mythril Boots");

        add(ModItems.SILVER_SWORD.get(), "Silver Sword");
        add(ModItems.SILVER_PICKAXE.get(), "Silver Pickaxe");
        add(ModItems.SILVER_AXE.get(), "Silver Axe");
        add(ModItems.SILVER_SHOVEL.get(), "Silver Shovel");
        add(ModItems.SILVER_HOE.get(), "Silver Hoe");
        add(ModItems.SILVER_HELMET.get(), "Silver Helmet");
        add(ModItems.SILVER_CHESTPLATE.get(), "Silver Chestplate");
        add(ModItems.SILVER_LEGGINGS.get(), "Silver Leggings");
        add(ModItems.SILVER_BOOTS.get(), "Silver Boots");

        // Blocks
        add(ModBlocks.CUT_STEEL_BLOCK.get(), "Cut Steel Block");
        add(ModBlocks.STEEL_TRAPDOOR.get(), "Steel Trapdoor");
        add(ModBlocks.STEEL_DOOR.get(), "Steel Door");
        add(ModBlocks.STEEL_CHAIN.get(), "Steel Chain");
        add(ModBlocks.STEEL_BARS.get(), "Steel Bars");
        add(ModBlocks.STEEL_BUTTON.get(), "Steel Button");
        add(ModBlocks.STEEL_LEVER.get(), "Steel Lever");
        add(ModBlocks.STEEL_PRESSURE_PLATE.get(), "Steel Pressure Plate");
        add(ModBlocks.CUT_STEEL_STAIRS.get(), "Cut Steel Stairs");
        add(ModBlocks.CUT_STEEL_SLAB.get(), "Cut Steel Slab");
        add(ModBlocks.STEEL_LADDER.get(), "Steel Ladder");

        add(ModBlocks.FUEL_CHAMBER.get(), "Fuel Chamber");
        add(ModBlocks.FOUNDRY_CONTROLLER.get(), "Foundry Controller");
        add(ModBlocks.FOUNDRY_TANK.get(), "Foundry Tank");
        add(ModBlocks.FOUNDRY_BASIN.get(), "Foundry Basin");
        add(ModBlocks.FOUNDRY_TABLE.get(), "Foundry Table");
        add(ModBlocks.FOUNDRY_FAUCET.get(), "Foundry Faucet");

        // Molten metals

        // Foundry Controller GUI
        add("gui.katzencraftmetals.foundry.empty", "Empty");
        add("gui.katzencraftmetals.foundry.ore_amount", "%s ore");
        add("gui.katzencraftmetals.foundry.select_output", "Click to select output");
        add("gui.katzencraftmetals.foundry.selected_output", "Selected output");
    }

    private void addMetalBuildingNames(
            String en, String de,
            net.minecraft.world.level.block.Block cutBlock, net.minecraft.world.level.block.Block cutStairs,
            net.minecraft.world.level.block.Block cutSlab, net.minecraft.world.level.block.Block door,
            net.minecraft.world.level.block.Block trapdoor, net.minecraft.world.level.block.Block chain,
            net.minecraft.world.level.block.Block lantern, net.minecraft.world.level.block.Block ladder,
            net.minecraft.world.level.block.Block button, net.minecraft.world.level.block.Block lever) {
        boolean deLocale = locale.equals("de_de");
        add(cutBlock, deLocale ? "Geschnittener " + de + "block" : "Cut " + en + " Block");
        add(cutStairs, deLocale ? "Geschnittene " + de + "treppe" : "Cut " + en + " Stairs");
        add(cutSlab, deLocale ? "Geschnittene " + de + "stufe" : "Cut " + en + " Slab");
        add(door, deLocale ? de + "tür" : en + " Door");
        add(trapdoor, deLocale ? de + "falltür" : en + " Trapdoor");
        add(chain, deLocale ? de + "kette" : en + " Chain");
        add(lantern, deLocale ? de + "laterne" : en + " Lantern");
        add(ladder, deLocale ? de + "leiter" : en + " Ladder");
        add(button, deLocale ? de + "knopf" : en + " Button");
        add(lever, deLocale ? de + "hebel" : en + " Lever");
    }
}
