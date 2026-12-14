package net.chriskatze.katzencraftmetals.loot;

import com.mojang.serialization.MapCodec;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class ModLootModifiers {

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> LOOT_MODIFIER_SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, KatzencraftMetalsMod.MODID);

    public static final DeferredHolder<MapCodec<? extends IGlobalLootModifier>, MapCodec<AddBonusGemLootModifier>> ADD_BONUS_GEM =
            LOOT_MODIFIER_SERIALIZERS.register("add_bonus_gem", () -> AddBonusGemLootModifier.CODEC);

    private ModLootModifiers() {}

    public static void register(IEventBus bus) {
        LOOT_MODIFIER_SERIALIZERS.register(bus);
    }
}
