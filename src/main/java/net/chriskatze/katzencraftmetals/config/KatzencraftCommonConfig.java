package net.chriskatze.katzencraftmetals.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Common configuration for Katzencraft Metals.
 *
 * <p>Controls whether the mod applies its global RPG-pack world and UX overrides
 * (disabling XP, forcing gamerules on new worlds, custom repair anvil, disabling enchanting,
 * custom Zombie/Skeleton equipment, and removing Hero of the Village). Defaults remain {@code true}
 * to preserve existing Katzencraft worlds, while allowing standalone players and modpacks to opt out.</p>
 */
public final class KatzencraftCommonConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue DISABLE_EXPERIENCE;
    private static final ModConfigSpec.BooleanValue FORCE_DEFAULT_GAMERULES;
    private static final ModConfigSpec.BooleanValue OVERRIDE_VANILLA_ANVIL;
    private static final ModConfigSpec.BooleanValue DISABLE_ENCHANTING_TABLE;
    private static final ModConfigSpec.BooleanValue OVERRIDE_MOB_EQUIPMENT;
    private static final ModConfigSpec.BooleanValue DISABLE_HERO_OF_THE_VILLAGE;

    private static final ModConfigSpec.DoubleValue ORE_GEM_DROP_CHANCE;
    private static final ModConfigSpec.DoubleValue CRYSTAL_CORE_DROP_CHANCE;
    private static final ModConfigSpec.DoubleValue WILD_FLOWER_SEED_DROP_CHANCE;
    private static final ModConfigSpec.DoubleValue CULTIVATED_FLOWER_EXTRA_SEED_CHANCE;
    private static final Map<String, ModConfigSpec.IntValue> CRYSTAL_MIN_DROPS = new LinkedHashMap<>();
    private static final Map<String, ModConfigSpec.IntValue> CRYSTAL_MAX_DROPS = new LinkedHashMap<>();

    private static final List<String> GEM_IDS = List.of(
            "diamond", "emerald", "jade", "aquamarine", "sapphire",
            "topaz", "opal", "onyx", "citrine", "tourmaline", "amethyst"
    );

    static {
        BUILDER.push("rpg_pack_overrides");

        DISABLE_EXPERIENCE = BUILDER
                .comment("Suppress experience drops, experience orbs, and the vanilla XP bar/level HUD.")
                .define("disableExperience", true);

        FORCE_DEFAULT_GAMERULES = BUILDER
                .comment("Once per Overworld save, set doFireTick=false and keepInventory=true on first load.")
                .define("forceDefaultGamerules", true);

        OVERRIDE_VANILLA_ANVIL = BUILDER
                .comment("Replace the vanilla Anvil GUI with Katzencraft Metals' material-percent repair anvil.")
                .define("overrideVanillaAnvil", true);

        DISABLE_ENCHANTING_TABLE = BUILDER
                .comment("Prevent players from opening vanilla Enchanting Tables.")
                .define("disableEnchantingTable", true);

        OVERRIDE_MOB_EQUIPMENT = BUILDER
                .comment("Replace initial spawn equipment on vanilla Zombies and Skeletons with balanced early-game gear.")
                .define("overrideMobEquipment", true);

        DISABLE_HERO_OF_THE_VILLAGE = BUILDER
                .comment("Prevent players from receiving the Hero of the Village status effect.")
                .define("disableHeroOfTheVillage", true);

        BUILDER.pop();

        BUILDER.push("gems");

        ORE_GEM_DROP_CHANCE = BUILDER
                .comment("Chance for bonus gemstone drops when mining ores without Silk Touch.")
                .defineInRange("oreGemDropChance", 0.05D, 0.0D, 1.0D);

        CRYSTAL_CORE_DROP_CHANCE = BUILDER
                .comment("Chance for a mined gemstone crystal formation to also drop its Crystal Core.")
                .defineInRange("crystalCoreDropChance", 0.10D, 0.0D, 1.0D);

        WILD_FLOWER_SEED_DROP_CHANCE = BUILDER
                .comment("Chance for a broken mature Wild Gemstone Flower to also drop its Wild Seed.")
                .defineInRange("wildFlowerSeedDropChance", 0.15D, 0.0D, 1.0D);

        CULTIVATED_FLOWER_EXTRA_SEED_CHANCE = BUILDER
                .comment("Chance when harvesting a mature Cultivated Gemstone Flower to also drop an extra seed.")
                .defineInRange("cultivatedFlowerExtraSeedChance", 0.20D, 0.0D, 1.0D);

        BUILDER.push("crystal_drops");
        for (String gemId : GEM_IDS) {
            int defaultMax = gemId.equals("diamond") ? 2 : 1;
            CRYSTAL_MIN_DROPS.put(gemId, BUILDER
                    .comment("Minimum gemstones dropped by " + gemId + " crystal formation.")
                    .defineInRange(gemId + "MinDrops", 1, 0, 16));
            CRYSTAL_MAX_DROPS.put(gemId, BUILDER
                    .comment("Maximum gemstones dropped by " + gemId + " crystal formation.")
                    .defineInRange(gemId + "MaxDrops", defaultMax, 0, 16));
        }
        BUILDER.pop();

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private KatzencraftCommonConfig() {
    }

    private static boolean readBoolean(ModConfigSpec.BooleanValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static boolean disableExperience() {
        return readBoolean(DISABLE_EXPERIENCE);
    }

    public static boolean forceDefaultGamerules() {
        return readBoolean(FORCE_DEFAULT_GAMERULES);
    }

    public static boolean overrideVanillaAnvil() {
        return readBoolean(OVERRIDE_VANILLA_ANVIL);
    }

    public static boolean disableEnchantingTable() {
        return readBoolean(DISABLE_ENCHANTING_TABLE);
    }

    public static boolean overrideMobEquipment() {
        return readBoolean(OVERRIDE_MOB_EQUIPMENT);
    }

    public static boolean disableHeroOfTheVillage() {
        return readBoolean(DISABLE_HERO_OF_THE_VILLAGE);
    }

    private static double readDouble(ModConfigSpec.DoubleValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private static int readInt(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    public static double oreGemDropChance() {
        return readDouble(ORE_GEM_DROP_CHANCE);
    }

    public static double crystalCoreDropChance() {
        return readDouble(CRYSTAL_CORE_DROP_CHANCE);
    }

    public static double wildFlowerSeedDropChance() {
        return readDouble(WILD_FLOWER_SEED_DROP_CHANCE);
    }

    public static double cultivatedFlowerExtraSeedChance() {
        return readDouble(CULTIVATED_FLOWER_EXTRA_SEED_CHANCE);
    }

    public static int crystalMinDrops(String gemId) {
        ModConfigSpec.IntValue minVal = CRYSTAL_MIN_DROPS.get(gemId);
        return minVal == null ? 1 : readInt(minVal);
    }

    public static int crystalMaxDrops(String gemId) {
        ModConfigSpec.IntValue maxVal = CRYSTAL_MAX_DROPS.get(gemId);
        int defaultMax = "diamond".equals(gemId) ? 2 : 1;
        int max = maxVal == null ? defaultMax : readInt(maxVal);
        return Math.max(crystalMinDrops(gemId), max);
    }
}
