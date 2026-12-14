package net.chriskatze.katzencraftmetals.gem;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Registers all gemstone crystals, crystal cores, wild flowers, and cultivated flowers
 * directly into {@link ModBlocks#BLOCKS} and {@link ModItems#ITEMS}.
 */
public final class ModGems {

    private static final Map<GemType, DeferredBlock<GemCrystalBlock>> CRYSTALS = new EnumMap<>(GemType.class);
    private static final Map<GemType, DeferredItem<Item>> CRYSTAL_CORES = new EnumMap<>(GemType.class);
    private static final Map<GemType, DeferredBlock<WildGemFlowerBlock>> WILD_FLOWERS = new EnumMap<>(GemType.class);
    private static final Map<GemType, DeferredItem<ItemNameBlockItem>> WILD_SEEDS = new EnumMap<>(GemType.class);
    private static final Map<GemType, DeferredBlock<CultivatedGemFlowerBlock>> CULTIVATED_FLOWERS = new EnumMap<>(GemType.class);
    private static final Map<GemType, DeferredItem<ItemNameBlockItem>> CULTIVATED_SEEDS = new EnumMap<>(GemType.class);

    static {
        for (GemType gem : GemType.values()) {
            DeferredBlock<GemCrystalBlock> crystal = ModBlocks.BLOCKS.register(
                    gem.id() + "_crystal",
                    () -> new GemCrystalBlock(gem, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_LIGHT_BLUE)
                            .forceSolidOn()
                            .sound(SoundType.AMETHYST_CLUSTER)
                            .strength(1.5F)
                            .requiresCorrectToolForDrops()
                            .noOcclusion()
                            .pushReaction(PushReaction.DESTROY)
                            .lightLevel(state -> gem.lightLevel()))
            );
            ModBlocks.BLOCK_ITEMS.register(gem.id() + "_crystal", () -> new BlockItem(crystal.get(), new Item.Properties()));
            CRYSTALS.put(gem, crystal);

            CRYSTAL_CORES.put(gem, ModItems.ITEMS.registerSimpleItem(gem.id() + "_crystal_core"));

            DeferredBlock<WildGemFlowerBlock> wildFlower = ModBlocks.BLOCKS.register(
                    "wild_" + gem.id() + "_flower",
                    () -> new WildGemFlowerBlock(gem, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .noCollission()
                            .randomTicks()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .offsetType(BlockBehaviour.OffsetType.XZ)
                            .pushReaction(PushReaction.DESTROY)
                            .lightLevel(state -> stageLightLevel(
                                    gem,
                                    state.getValue(AbstractGemFlowerBlock.AGE),
                                    state.getValue(AbstractGemFlowerBlock.HALF))))
            );
            WILD_FLOWERS.put(gem, wildFlower);
            WILD_SEEDS.put(gem, ModItems.ITEMS.register(
                    "wild_" + gem.id() + "_seed",
                    () -> new ItemNameBlockItem(wildFlower.get(), new Item.Properties())
            ));

            DeferredBlock<CultivatedGemFlowerBlock> cultivatedFlower = ModBlocks.BLOCKS.register(
                    gem.id() + "_flower",
                    () -> new CultivatedGemFlowerBlock(gem, BlockBehaviour.Properties.of()
                            .mapColor(MapColor.PLANT)
                            .noCollission()
                            .randomTicks()
                            .instabreak()
                            .sound(SoundType.GRASS)
                            .pushReaction(PushReaction.DESTROY)
                            .lightLevel(state -> stageLightLevel(
                                    gem,
                                    state.getValue(AbstractGemFlowerBlock.AGE),
                                    state.getValue(AbstractGemFlowerBlock.HALF))))
            );
            CULTIVATED_FLOWERS.put(gem, cultivatedFlower);
            CULTIVATED_SEEDS.put(gem, ModItems.ITEMS.register(
                    gem.id() + "_flower_seed",
                    () -> new ItemNameBlockItem(cultivatedFlower.get(), new Item.Properties())
            ));
        }
    }

    private ModGems() {}

    private static int stageLightLevel(GemType gem, int age, DoubleBlockHalf half) {
        return switch (age) {
            case 0 -> 0;
            case 1 -> 1;
            case 2 -> half == DoubleBlockHalf.UPPER ? Math.max(2, gem.lightLevel()) : 1;
            default -> half == DoubleBlockHalf.UPPER ? Math.min(15, gem.lightLevel() + 3) : 2;
        };
    }

    /** Ensures static block/item registrations execute before DeferredRegister registration. */
    public static void init() {}

    public static GemCrystalBlock crystal(GemType gem) { return CRYSTALS.get(gem).get(); }
    public static Item crystalCore(GemType gem) { return CRYSTAL_CORES.get(gem).get(); }
    public static WildGemFlowerBlock wildFlower(GemType gem) { return WILD_FLOWERS.get(gem).get(); }
    public static Item wildSeed(GemType gem) { return WILD_SEEDS.get(gem).get(); }
    public static CultivatedGemFlowerBlock cultivatedFlower(GemType gem) { return CULTIVATED_FLOWERS.get(gem).get(); }
    public static Item cultivatedSeed(GemType gem) { return CULTIVATED_SEEDS.get(gem).get(); }

    public static List<GemCrystalBlock> allCrystalBlocks() {
        return CRYSTALS.values().stream().map(DeferredBlock::get).toList();
    }

    public static List<AbstractGemFlowerBlock> allFlowerBlocks() {
        List<AbstractGemFlowerBlock> list = new java.util.ArrayList<>(22);
        WILD_FLOWERS.values().forEach(b -> list.add(b.get()));
        CULTIVATED_FLOWERS.values().forEach(b -> list.add(b.get()));
        return List.copyOf(list);
    }

    public static List<Block> allBlocks() {
        List<Block> list = new java.util.ArrayList<>(33);
        list.addAll(allCrystalBlocks());
        list.addAll(allFlowerBlocks());
        return List.copyOf(list);
    }
}
