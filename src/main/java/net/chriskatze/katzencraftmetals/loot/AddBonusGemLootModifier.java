package net.chriskatze.katzencraftmetals.loot;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Adds a configurable chance for a bonus gemstone drop when mining qualifying blocks
 * without Silk Touch (used for Overworld & Deepslate Gold Ore -> Citrine).
 */
public class AddBonusGemLootModifier extends LootModifier {

    public static final MapCodec<AddBonusGemLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance ->
            codecStart(instance).and(instance.group(
                    BuiltInRegistries.ITEM.byNameCodec().fieldOf("gem").forGetter(m -> m.gem),
                    Codec.FLOAT.optionalFieldOf("chance", -1.0F).forGetter(m -> m.chanceOverride)
            )).apply(instance, AddBonusGemLootModifier::new));

    private final Item gem;
    private final float chanceOverride;

    public AddBonusGemLootModifier(LootItemCondition[] conditionsIn, Item gem, float chanceOverride) {
        super(conditionsIn);
        this.gem = gem;
        this.chanceOverride = chanceOverride;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        ItemStack tool = context.getParamOrNull(LootContextParams.TOOL);
        if (tool != null && !tool.isEmpty()) {
            Holder<Enchantment> silkTouch = context.getLevel().registryAccess()
                    .lookupOrThrow(Registries.ENCHANTMENT)
                    .getOrThrow(Enchantments.SILK_TOUCH);
            if (tool.getEnchantmentLevel(silkTouch) > 0) {
                return generatedLoot;
            }
        }
        double chance = chanceOverride < 0.0F ? KatzencraftCommonConfig.oreGemDropChance() : chanceOverride;
        if (context.getRandom().nextDouble() < chance) {
            generatedLoot.add(new ItemStack(gem, 1));
        }
        return generatedLoot;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }
}
