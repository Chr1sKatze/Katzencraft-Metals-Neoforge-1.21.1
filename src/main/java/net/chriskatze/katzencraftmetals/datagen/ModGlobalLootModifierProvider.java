package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.chriskatze.katzencraftmetals.loot.AddBonusGemLootModifier;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.data.GlobalLootModifierProvider;
import net.neoforged.neoforge.common.loot.LootTableIdCondition;

import java.util.concurrent.CompletableFuture;

public class ModGlobalLootModifierProvider extends GlobalLootModifierProvider {

    public ModGlobalLootModifierProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries, KatzencraftMetalsMod.MODID);
    }

    @Override
    protected void start() {
        add("gold_ore_citrine", new AddBonusGemLootModifier(
                new LootItemCondition[] {
                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("blocks/gold_ore")).build()
                },
                ModItems.CITRINE_GEM.get(),
                -1.0F
        ));
        add("deepslate_gold_ore_citrine", new AddBonusGemLootModifier(
                new LootItemCondition[] {
                        LootTableIdCondition.builder(ResourceLocation.withDefaultNamespace("blocks/deepslate_gold_ore")).build()
                },
                ModItems.CITRINE_GEM.get(),
                -1.0F
        ));
    }
}
