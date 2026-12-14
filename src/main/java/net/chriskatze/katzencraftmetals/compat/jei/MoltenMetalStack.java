package net.chriskatze.katzencraftmetals.compat.jei;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;

/**
 * Immutable molten metal ingredient quantity used by optional JEI displays.
 */
public record MoltenMetalStack(ResourceLocation metalId, int amount) {

    public static final Codec<MoltenMetalStack> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("metal").forGetter(MoltenMetalStack::metalId),
            Codec.intRange(1, Integer.MAX_VALUE).fieldOf("amount").forGetter(MoltenMetalStack::amount)
    ).apply(instance, MoltenMetalStack::new));

    public MoltenMetalStack {
        if (metalId == null) {
            throw new IllegalArgumentException("Molten metal id cannot be null.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Molten metal amount must be positive.");
        }
    }

    public Optional<MoltenMetalDefinition> definition() {
        return ModMoltenMetals.get(metalId);
    }

    public int unitsPerOre() {
        return definition().map(MoltenMetalDefinition::unitsPerOre).orElse(6);
    }

    public Component displayName() {
        return definition()
                .map(def -> Component.translatable(def.translationKey()))
                .orElseGet(() -> Component.literal(metalId.toString()));
    }

    public static String formatOreAmount(int units, int unitsPerOre) {
        if (unitsPerOre <= 0) {
            return units + "u";
        }
        if (units % unitsPerOre == 0) {
            int ingots = units / unitsPerOre;
            return ingots == 1
                    ? "1 Ingot (" + units + "u)"
                    : ingots + " Ingots (" + units + "u)";
        }
        double equiv = (double) units / unitsPerOre;
        return String.format(java.util.Locale.ROOT, "%.2f Ingots (%du)", equiv, units);
    }

    public static String formatTicks(int ticks) {
        double seconds = ticks / 20.0D;
        return String.format(java.util.Locale.ROOT, "%.1fs (%dt)", seconds, ticks);
    }
}
