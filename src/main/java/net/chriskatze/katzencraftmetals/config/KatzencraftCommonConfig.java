package net.chriskatze.katzencraftmetals.config;

import net.neoforged.neoforge.common.ModConfigSpec;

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
}
