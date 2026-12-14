package net.chriskatze.katzencraftmetals.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client-side visual configuration for Katzencraft Metals.
 */
public final class KatzencraftClientConfig {

    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue FOUNDRY_TANK_HEAT_HAZE;
    private static final ModConfigSpec.DoubleValue FOUNDRY_TANK_HEAT_HAZE_STRENGTH;

    static {
        BUILDER.push("foundry");

        FOUNDRY_TANK_HEAT_HAZE = BUILDER
                .comment("Render subtle heat distortion inside heated or molten-filled Foundry Tanks.")
                .define("foundryTankHeatHaze", true);

        FOUNDRY_TANK_HEAT_HAZE_STRENGTH = BUILDER
                .comment("Intensity multiplier for Foundry Tank interior heat distortion (0.0 to 2.0).")
                .defineInRange("foundryTankHeatHazeStrength", 1.0D, 0.0D, 2.0D);

        BUILDER.pop();

        SPEC = BUILDER.build();
    }

    private KatzencraftClientConfig() {}

    public static boolean foundryTankHeatHazeEnabled() {
        try {
            return SPEC.isLoaded() ? FOUNDRY_TANK_HEAT_HAZE.get() : FOUNDRY_TANK_HEAT_HAZE.getDefault();
        } catch (IllegalStateException ignored) {
            return FOUNDRY_TANK_HEAT_HAZE.getDefault();
        }
    }

    public static float foundryTankHeatHazeStrength() {
        try {
            double value = SPEC.isLoaded() ? FOUNDRY_TANK_HEAT_HAZE_STRENGTH.get() : FOUNDRY_TANK_HEAT_HAZE_STRENGTH.getDefault();
            return (float) value;
        } catch (IllegalStateException ignored) {
            return (float) (double) FOUNDRY_TANK_HEAT_HAZE_STRENGTH.getDefault();
        }
    }
}
