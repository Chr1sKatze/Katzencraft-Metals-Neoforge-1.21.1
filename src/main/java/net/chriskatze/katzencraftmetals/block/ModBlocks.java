package net.chriskatze.katzencraftmetals.block;

import net.chriskatze.katzencraftmetals.metal.MetalDefinition;
import net.chriskatze.katzencraftmetals.metal.StandardMetalForms;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.custom.*;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public class ModBlocks {

    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(KatzencraftMetalsMod.MODID);

    public static final DeferredRegister.Items BLOCK_ITEMS =
            DeferredRegister.createItems(KatzencraftMetalsMod.MODID);

    private static final java.util.Map<String, DeferredBlock<Block>> STANDARD_BLOCKS = new java.util.LinkedHashMap<>();

    // =========================
    // STEEL
    // =========================

    public static final DeferredBlock<Block> STEEL_BLOCK = standardBlock("steel_block");

    // =========================
    // CUT STEEL BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> CUT_STEEL_BLOCK =
            registerBlock(
                    "cut_steel_block",
                    () -> new Block(
                            Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                                    .sound(SoundType.COPPER)
                                    .requiresCorrectToolForDrops()
                    )
            );

    public static final DeferredBlock<StairBlock> CUT_STEEL_STAIRS =
            registerBlock(
                    "cut_steel_stairs",
                    () -> new StairBlock(
                            CUT_STEEL_BLOCK.get().defaultBlockState(),
                            Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                                    .sound(SoundType.COPPER)
                                    .requiresCorrectToolForDrops()
                    )
            );

    public static final DeferredBlock<SlabBlock> CUT_STEEL_SLAB =
            registerBlock(
                    "cut_steel_slab",
                    () -> new SlabBlock(
                            Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                                    .sound(SoundType.COPPER)
                                    .requiresCorrectToolForDrops()
                    )
            );

    // =========================
    // STEEL BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> STEEL_BARS =
            BLOCKS.register(
                    "steel_bars",
                    () -> new IronBarsBlock(
                            Block.Properties.ofFullCopy(Blocks.IRON_BARS)
                                    .sound(SoundType.COPPER)
                    )
            );

    public static final DeferredBlock<Block> STEEL_CHAIN =
            BLOCKS.register(
                    "steel_chain",
                    () -> new ChainBlock(
                            Block.Properties.ofFullCopy(Blocks.CHAIN)
                                    .sound(SoundType.CHAIN)
                    )
            );

    public static final DeferredBlock<Block> STEEL_PRESSURE_PLATE =
            BLOCKS.register(
                    "steel_pressure_plate",
                    () -> new PressurePlateBlock(
                            BlockSetType.IRON,
                            Block.Properties.ofFullCopy(Blocks.STONE_PRESSURE_PLATE)
                                    .sound(SoundType.COPPER)
                    )
            );

    public static final DeferredBlock<Block> STEEL_BUTTON =
            BLOCKS.register(
                    "steel_button",
                    () -> new ButtonBlock(
                            BlockSetType.IRON,
                            20,
                            Block.Properties.ofFullCopy(Blocks.STONE_BUTTON)
                                    .sound(SoundType.COPPER)
                    )
            );

    public static final DeferredBlock<FoundryLeverBlock> FOUNDRY_LEVER = registerBlock("foundry_lever",
            () -> new FoundryLeverBlock(Block.Properties.ofFullCopy(Blocks.LEVER).sound(SoundType.COPPER)));
    public static final DeferredBlock<FoundryButtonBlock> FOUNDRY_BUTTON = registerBlock("foundry_button",
            () -> new FoundryButtonBlock(Block.Properties.ofFullCopy(Blocks.STONE_BUTTON).sound(SoundType.COPPER)));

    public static final DeferredBlock<Block> STEEL_LEVER =
            BLOCKS.register(
                    "steel_lever",
                    () -> new LeverBlock(
                            Block.Properties.ofFullCopy(Blocks.LEVER)
                                    .sound(SoundType.COPPER)
                    )
            );

    public static final DeferredBlock<Block> STEEL_DOOR =
            BLOCKS.register("steel_door",
                    () -> new DoorBlock(
                            BlockSetType.COPPER,
                            Block.Properties.ofFullCopy(Blocks.IRON_DOOR)
                                    .sound(SoundType.COPPER)
                    ));

    public static final DeferredBlock<Block> STEEL_TRAPDOOR =
            BLOCKS.register("steel_trapdoor",
                    () -> new TrapDoorBlock(
                            BlockSetType.COPPER,
                            Block.Properties.ofFullCopy(Blocks.IRON_TRAPDOOR)
                                    .sound(SoundType.COPPER)
                    ));

    public static final DeferredBlock<LadderBlock> STEEL_LADDER =
            BLOCKS.register(
                    "steel_ladder",
                    () -> new LadderBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER)
                                    .sound(SoundType.COPPER)
                                    .requiresCorrectToolForDrops()
                    )
            );

    public static final DeferredBlock<LanternBlock> STEEL_LANTERN =
            registerBlock(
                    "steel_lantern",
                    () -> new LanternBlock(
                            BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)
                    )
            );

    // =========================
    // COPPER BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<WeatheringCopperChainBlock> COPPER_CHAIN =
            copperChain("copper_chain", WeatheringCopper.WeatherState.UNAFFECTED);
    public static final DeferredBlock<WeatheringCopperChainBlock> EXPOSED_COPPER_CHAIN =
            copperChain("exposed_copper_chain", WeatheringCopper.WeatherState.EXPOSED);
    public static final DeferredBlock<WeatheringCopperChainBlock> WEATHERED_COPPER_CHAIN =
            copperChain("weathered_copper_chain", WeatheringCopper.WeatherState.WEATHERED);
    public static final DeferredBlock<WeatheringCopperChainBlock> OXIDIZED_COPPER_CHAIN =
            copperChain("oxidized_copper_chain", WeatheringCopper.WeatherState.OXIDIZED);

    public static final DeferredBlock<ChainBlock> WAXED_COPPER_CHAIN =
            waxedChain("waxed_copper_chain");
    public static final DeferredBlock<ChainBlock> WAXED_EXPOSED_COPPER_CHAIN =
            waxedChain("waxed_exposed_copper_chain");
    public static final DeferredBlock<ChainBlock> WAXED_WEATHERED_COPPER_CHAIN =
            waxedChain("waxed_weathered_copper_chain");
    public static final DeferredBlock<ChainBlock> WAXED_OXIDIZED_COPPER_CHAIN =
            waxedChain("waxed_oxidized_copper_chain");

    public static final DeferredBlock<WeatheringCopperBarsBlock> COPPER_BARS =
            copperBars("copper_bars", WeatheringCopper.WeatherState.UNAFFECTED);
    public static final DeferredBlock<WeatheringCopperBarsBlock> EXPOSED_COPPER_BARS =
            copperBars("exposed_copper_bars", WeatheringCopper.WeatherState.EXPOSED);
    public static final DeferredBlock<WeatheringCopperBarsBlock> WEATHERED_COPPER_BARS =
            copperBars("weathered_copper_bars", WeatheringCopper.WeatherState.WEATHERED);
    public static final DeferredBlock<WeatheringCopperBarsBlock> OXIDIZED_COPPER_BARS =
            copperBars("oxidized_copper_bars", WeatheringCopper.WeatherState.OXIDIZED);

    public static final DeferredBlock<IronBarsBlock> WAXED_COPPER_BARS =
            waxedBars("waxed_copper_bars");
    public static final DeferredBlock<IronBarsBlock> WAXED_EXPOSED_COPPER_BARS =
            waxedBars("waxed_exposed_copper_bars");
    public static final DeferredBlock<IronBarsBlock> WAXED_WEATHERED_COPPER_BARS =
            waxedBars("waxed_weathered_copper_bars");
    public static final DeferredBlock<IronBarsBlock> WAXED_OXIDIZED_COPPER_BARS =
            waxedBars("waxed_oxidized_copper_bars");

    public static final DeferredBlock<WeatheringCopperLanternBlock> COPPER_LANTERN =
            copperLantern("copper_lantern", WeatheringCopper.WeatherState.UNAFFECTED);
    public static final DeferredBlock<WeatheringCopperLanternBlock> EXPOSED_COPPER_LANTERN =
            copperLantern("exposed_copper_lantern", WeatheringCopper.WeatherState.EXPOSED);
    public static final DeferredBlock<WeatheringCopperLanternBlock> WEATHERED_COPPER_LANTERN =
            copperLantern("weathered_copper_lantern", WeatheringCopper.WeatherState.WEATHERED);
    public static final DeferredBlock<WeatheringCopperLanternBlock> OXIDIZED_COPPER_LANTERN =
            copperLantern("oxidized_copper_lantern", WeatheringCopper.WeatherState.OXIDIZED);

    public static final DeferredBlock<LanternBlock> WAXED_COPPER_LANTERN =
            waxedLantern("waxed_copper_lantern");
    public static final DeferredBlock<LanternBlock> WAXED_EXPOSED_COPPER_LANTERN =
            waxedLantern("waxed_exposed_copper_lantern");
    public static final DeferredBlock<LanternBlock> WAXED_WEATHERED_COPPER_LANTERN =
            waxedLantern("waxed_weathered_copper_lantern");
    public static final DeferredBlock<LanternBlock> WAXED_OXIDIZED_COPPER_LANTERN =
            waxedLantern("waxed_oxidized_copper_lantern");

    public static final DeferredBlock<WeatheringCopperLadderBlock> COPPER_LADDER =
            copperLadder("copper_ladder", WeatheringCopper.WeatherState.UNAFFECTED);
    public static final DeferredBlock<WeatheringCopperLadderBlock> EXPOSED_COPPER_LADDER =
            copperLadder("exposed_copper_ladder", WeatheringCopper.WeatherState.EXPOSED);
    public static final DeferredBlock<WeatheringCopperLadderBlock> WEATHERED_COPPER_LADDER =
            copperLadder("weathered_copper_ladder", WeatheringCopper.WeatherState.WEATHERED);
    public static final DeferredBlock<WeatheringCopperLadderBlock> OXIDIZED_COPPER_LADDER =
            copperLadder("oxidized_copper_ladder", WeatheringCopper.WeatherState.OXIDIZED);

    public static final DeferredBlock<LadderBlock> WAXED_COPPER_LADDER =
            waxedLadder("waxed_copper_ladder");
    public static final DeferredBlock<LadderBlock> WAXED_EXPOSED_COPPER_LADDER =
            waxedLadder("waxed_exposed_copper_ladder");
    public static final DeferredBlock<LadderBlock> WAXED_WEATHERED_COPPER_LADDER =
            waxedLadder("waxed_weathered_copper_ladder");
    public static final DeferredBlock<LadderBlock> WAXED_OXIDIZED_COPPER_LADDER =
            waxedLadder("waxed_oxidized_copper_ladder");

    // =========================
    // GOLD BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> CUT_GOLD_BLOCK =
            cutBlock("cut_gold_block", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_GOLD_STAIRS =
            cutStairs("cut_gold_stairs", CUT_GOLD_BLOCK, Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_GOLD_SLAB =
            cutSlab("cut_gold_slab", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> GOLD_DOOR =
            metalDoor("gold_door", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> GOLD_TRAPDOOR =
            metalTrapdoor("gold_trapdoor", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> GOLD_CHAIN =
            metalChain("gold_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> GOLD_LANTERN =
            metalLantern("gold_lantern", false);
    public static final DeferredBlock<LadderBlock> GOLD_LADDER =
            metalLadder("gold_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> GOLD_BUTTON =
            metalButton("gold_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> GOLD_LEVER =
            metalLever("gold_lever", SoundType.COPPER, false);

    // =========================
    // PLATINUM BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> CUT_PLATINUM_BLOCK =
            cutBlock("cut_platinum_block", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_PLATINUM_STAIRS =
            cutStairs("cut_platinum_stairs", CUT_PLATINUM_BLOCK, Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_PLATINUM_SLAB =
            cutSlab("cut_platinum_slab", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> PLATINUM_DOOR =
            metalDoor("platinum_door", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> PLATINUM_TRAPDOOR =
            metalTrapdoor("platinum_trapdoor", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> PLATINUM_CHAIN =
            metalChain("platinum_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> PLATINUM_LANTERN =
            metalLantern("platinum_lantern", false);
    public static final DeferredBlock<LadderBlock> PLATINUM_LADDER =
            metalLadder("platinum_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> PLATINUM_BUTTON =
            metalButton("platinum_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> PLATINUM_LEVER =
            metalLever("platinum_lever", SoundType.COPPER, false);

    // =========================
    // NETHERITE BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> CUT_NETHERITE_BLOCK =
            cutBlock("cut_netherite_block", Blocks.NETHERITE_BLOCK, SoundType.COPPER, true);
    public static final DeferredBlock<StairBlock> CUT_NETHERITE_STAIRS =
            cutStairs("cut_netherite_stairs", CUT_NETHERITE_BLOCK, Blocks.NETHERITE_BLOCK, SoundType.COPPER, true);
    public static final DeferredBlock<SlabBlock> CUT_NETHERITE_SLAB =
            cutSlab("cut_netherite_slab", Blocks.NETHERITE_BLOCK, SoundType.COPPER, true);
    public static final DeferredBlock<DoorBlock> NETHERITE_DOOR =
            metalDoor("netherite_door", Blocks.NETHERITE_BLOCK, SoundType.COPPER, true);
    public static final DeferredBlock<TrapDoorBlock> NETHERITE_TRAPDOOR =
            metalTrapdoor("netherite_trapdoor", Blocks.NETHERITE_BLOCK, SoundType.COPPER, true);
    public static final DeferredBlock<ChainBlock> NETHERITE_CHAIN =
            metalChain("netherite_chain", SoundType.CHAIN, true);
    public static final DeferredBlock<LanternBlock> NETHERITE_LANTERN =
            metalLantern("netherite_lantern", true);
    public static final DeferredBlock<LadderBlock> NETHERITE_LADDER =
            metalLadder("netherite_ladder", SoundType.COPPER, true);
    public static final DeferredBlock<ButtonBlock> NETHERITE_BUTTON =
            metalButton("netherite_button", SoundType.COPPER, true);
    public static final DeferredBlock<LeverBlock> NETHERITE_LEVER =
            metalLever("netherite_lever", SoundType.COPPER, true);

    // =========================
    // MYTHRIL BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> CUT_MYTHRIL_BLOCK =
            cutBlock("cut_mythril_block", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_MYTHRIL_STAIRS =
            cutStairs("cut_mythril_stairs", CUT_MYTHRIL_BLOCK, Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_MYTHRIL_SLAB =
            cutSlab("cut_mythril_slab", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> MYTHRIL_DOOR =
            metalDoor("mythril_door", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> MYTHRIL_TRAPDOOR =
            metalTrapdoor("mythril_trapdoor", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> MYTHRIL_CHAIN =
            metalChain("mythril_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> MYTHRIL_LANTERN =
            metalLantern("mythril_lantern", false);
    public static final DeferredBlock<LadderBlock> MYTHRIL_LADDER =
            metalLadder("mythril_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> MYTHRIL_BUTTON =
            metalButton("mythril_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> MYTHRIL_LEVER =
            metalLever("mythril_lever", SoundType.COPPER, false);

    // =========================
    // BRONZE STORAGE & BUILDING BLOCKS
    // =========================

    public static final DeferredBlock<Block> BRONZE_BLOCK = standardBlock("bronze_block");
    public static final DeferredBlock<Block> CUT_BRONZE_BLOCK =
            cutBlock("cut_bronze_block", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_BRONZE_STAIRS =
            cutStairs("cut_bronze_stairs", CUT_BRONZE_BLOCK, Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_BRONZE_SLAB =
            cutSlab("cut_bronze_slab", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> BRONZE_DOOR =
            metalDoor("bronze_door", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> BRONZE_TRAPDOOR =
            metalTrapdoor("bronze_trapdoor", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> BRONZE_CHAIN =
            metalChain("bronze_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> BRONZE_LANTERN =
            metalLantern("bronze_lantern", false);
    public static final DeferredBlock<LadderBlock> BRONZE_LADDER =
            metalLadder("bronze_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> BRONZE_BUTTON =
            metalButton("bronze_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> BRONZE_LEVER =
            metalLever("bronze_lever", SoundType.COPPER, false);

    // =========================
    // ADAMANTIUM, MANDERVILLIUM, TIN, SILVER, WHITE GOLD
    // =========================

    public static final DeferredBlock<Block> ADAMANTIUM_BLOCK = standardBlock("adamantium_block");
    public static final DeferredBlock<Block> ADAMANTIUM_ORE = stoneOre("adamantium_ore");
    public static final DeferredBlock<Block> DEEPSLATE_ADAMANTIUM_ORE = deepslateOre("deepslate_adamantium_ore");
    public static final DeferredBlock<Block> NETHER_ADAMANTIUM_ORE = netherOre("nether_adamantium_ore");
    public static final DeferredBlock<Block> END_ADAMANTIUM_ORE = endOre("end_adamantium_ore");
    public static final DeferredBlock<Block> CUT_ADAMANTIUM_BLOCK = cutBlock("cut_adamantium_block", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_ADAMANTIUM_STAIRS = cutStairs("cut_adamantium_stairs", CUT_ADAMANTIUM_BLOCK, Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_ADAMANTIUM_SLAB = cutSlab("cut_adamantium_slab", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> ADAMANTIUM_DOOR = metalDoor("adamantium_door", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> ADAMANTIUM_TRAPDOOR = metalTrapdoor("adamantium_trapdoor", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> ADAMANTIUM_CHAIN = metalChain("adamantium_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> ADAMANTIUM_LANTERN = metalLantern("adamantium_lantern", false);
    public static final DeferredBlock<LadderBlock> ADAMANTIUM_LADDER = metalLadder("adamantium_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> ADAMANTIUM_BUTTON = metalButton("adamantium_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> ADAMANTIUM_LEVER = metalLever("adamantium_lever", SoundType.COPPER, false);

    public static final DeferredBlock<Block> MANDERVILLIUM_BLOCK = standardBlock("mandervillium_block");
    public static final DeferredBlock<Block> MANDERVILLIUM_ORE = stoneOre("mandervillium_ore");
    public static final DeferredBlock<Block> DEEPSLATE_MANDERVILLIUM_ORE = deepslateOre("deepslate_mandervillium_ore");
    public static final DeferredBlock<Block> NETHER_MANDERVILLIUM_ORE = netherOre("nether_mandervillium_ore");
    public static final DeferredBlock<Block> END_MANDERVILLIUM_ORE = endOre("end_mandervillium_ore");
    public static final DeferredBlock<Block> CUT_MANDERVILLIUM_BLOCK = cutBlock("cut_mandervillium_block", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_MANDERVILLIUM_STAIRS = cutStairs("cut_mandervillium_stairs", CUT_MANDERVILLIUM_BLOCK, Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_MANDERVILLIUM_SLAB = cutSlab("cut_mandervillium_slab", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> MANDERVILLIUM_DOOR = metalDoor("mandervillium_door", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> MANDERVILLIUM_TRAPDOOR = metalTrapdoor("mandervillium_trapdoor", Blocks.IRON_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> MANDERVILLIUM_CHAIN = metalChain("mandervillium_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> MANDERVILLIUM_LANTERN = metalLantern("mandervillium_lantern", false);
    public static final DeferredBlock<LadderBlock> MANDERVILLIUM_LADDER = metalLadder("mandervillium_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> MANDERVILLIUM_BUTTON = metalButton("mandervillium_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> MANDERVILLIUM_LEVER = metalLever("mandervillium_lever", SoundType.COPPER, false);

    public static final DeferredBlock<Block> TIN_BLOCK = standardBlock("tin_block");
    public static final DeferredBlock<Block> CUT_TIN_BLOCK = cutBlock("cut_tin_block", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_TIN_STAIRS = cutStairs("cut_tin_stairs", CUT_TIN_BLOCK, Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_TIN_SLAB = cutSlab("cut_tin_slab", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> TIN_DOOR = metalDoor("tin_door", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> TIN_TRAPDOOR = metalTrapdoor("tin_trapdoor", Blocks.COPPER_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> TIN_CHAIN = metalChain("tin_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> TIN_LANTERN = metalLantern("tin_lantern", false);
    public static final DeferredBlock<LadderBlock> TIN_LADDER = metalLadder("tin_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> TIN_BUTTON = metalButton("tin_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> TIN_LEVER = metalLever("tin_lever", SoundType.COPPER, false);

    public static final DeferredBlock<Block> SILVER_BLOCK = standardBlock("silver_block");
    public static final DeferredBlock<Block> SILVER_ORE = stoneOre("silver_ore");
    public static final DeferredBlock<Block> DEEPSLATE_SILVER_ORE = deepslateOre("deepslate_silver_ore");
    public static final DeferredBlock<Block> CUT_SILVER_BLOCK = cutBlock("cut_silver_block", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_SILVER_STAIRS = cutStairs("cut_silver_stairs", CUT_SILVER_BLOCK, Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_SILVER_SLAB = cutSlab("cut_silver_slab", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> SILVER_DOOR = metalDoor("silver_door", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> SILVER_TRAPDOOR = metalTrapdoor("silver_trapdoor", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> SILVER_CHAIN = metalChain("silver_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> SILVER_LANTERN = metalLantern("silver_lantern", false);
    public static final DeferredBlock<LadderBlock> SILVER_LADDER = metalLadder("silver_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> SILVER_BUTTON = metalButton("silver_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> SILVER_LEVER = metalLever("silver_lever", SoundType.COPPER, false);

    public static final DeferredBlock<Block> WHITEGOLD_BLOCK = standardBlock("whitegold_block");
    public static final DeferredBlock<Block> CUT_WHITEGOLD_BLOCK = cutBlock("cut_whitegold_block", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<StairBlock> CUT_WHITEGOLD_STAIRS = cutStairs("cut_whitegold_stairs", CUT_WHITEGOLD_BLOCK, Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<SlabBlock> CUT_WHITEGOLD_SLAB = cutSlab("cut_whitegold_slab", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<DoorBlock> WHITEGOLD_DOOR = metalDoor("whitegold_door", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<TrapDoorBlock> WHITEGOLD_TRAPDOOR = metalTrapdoor("whitegold_trapdoor", Blocks.GOLD_BLOCK, SoundType.COPPER, false);
    public static final DeferredBlock<ChainBlock> WHITEGOLD_CHAIN = metalChain("whitegold_chain", SoundType.CHAIN, false);
    public static final DeferredBlock<LanternBlock> WHITEGOLD_LANTERN = metalLantern("whitegold_lantern", false);
    public static final DeferredBlock<LadderBlock> WHITEGOLD_LADDER = metalLadder("whitegold_ladder", SoundType.COPPER, false);
    public static final DeferredBlock<ButtonBlock> WHITEGOLD_BUTTON = metalButton("whitegold_button", SoundType.COPPER, false);
    public static final DeferredBlock<LeverBlock> WHITEGOLD_LEVER = metalLever("whitegold_lever", SoundType.COPPER, false);

    // =========================
    // PLATINUM
    // =========================

    public static final DeferredBlock<Block> PLATINUM_BLOCK = standardBlock("platinum_block");

    public static final DeferredBlock<Block> PLATINUM_ORE = registerBlock("platinum_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.STONE)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> DEEPSLATE_PLATINUM_ORE = registerBlock("deepslate_platinum_ore",
            () -> new DropExperienceBlock(UniformInt.of(3, 6),
                    Block.Properties.ofFullCopy(Blocks.DEEPSLATE)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> NETHER_PLATINUM_ORE = registerBlock("nether_platinum_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.NETHERRACK)
                            .strength(3.0f, 3.0f)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> END_PLATINUM_ORE = registerBlock("end_platinum_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.END_STONE)
                            .requiresCorrectToolForDrops()));

    // =========================
    // MYTHRIL
    // =========================

    public static final DeferredBlock<Block> MYTHRIL_BLOCK = standardBlock("mythril_block");

    public static final DeferredBlock<Block> MYTHRIL_ORE = registerBlock("mythril_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.STONE)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> DEEPSLATE_MYTHRIL_ORE = registerBlock("deepslate_mythril_ore",
            () -> new DropExperienceBlock(UniformInt.of(3, 6),
                    Block.Properties.ofFullCopy(Blocks.DEEPSLATE)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> NETHER_MYTHRIL_ORE = registerBlock("nether_mythril_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.NETHERRACK)
                            .strength(4.5f, 3.0f)
                            .requiresCorrectToolForDrops()));

    public static final DeferredBlock<Block> END_MYTHRIL_ORE = registerBlock("end_mythril_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 4),
                    Block.Properties.ofFullCopy(Blocks.END_STONE)
                            .requiresCorrectToolForDrops()));

    // =========================
    // MACHINES
    // =========================

    public static final DeferredBlock<FuelChamberBlock> FUEL_CHAMBER =
            registerBlock(
                    "fuel_chamber",
                    () -> new FuelChamberBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                    )
            );

    public static final DeferredBlock<FoundryControllerBlock> FOUNDRY_CONTROLLER =
            registerBlock(
                    "foundry_controller",
                    () -> new FoundryControllerBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(3.5f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                    )
            );

    public static final DeferredBlock<FoundryTankBlock> FOUNDRY_TANK =
            registerBlock(
                    "foundry_tank",
                    () -> new FoundryTankBlock(
                            BlockBehaviour.Properties.of()
                                    .lightLevel(state -> state.getValue(FoundryTankBlock.MOLTEN_LIT) ? 12 : 0)
                                    .strength(8.0f, 12.0f)
                                    .noOcclusion()
                                    .pushReaction(PushReaction.BLOCK)
                                    .sound(SoundType.GLASS)
                    )
            );

    public static final DeferredBlock<FoundryTableBlock> FOUNDRY_TABLE =
            registerBlock("foundry_table", () -> new FoundryTableBlock(
                    BlockBehaviour.Properties.of().strength(3.5f, 6.0f)
                            .lightLevel(state -> state.getValue(FoundryBasinBlock.CAST_STATE) == FoundryBasinBlock.CastState.MOLTEN ? 12 : 0)
                            .requiresCorrectToolForDrops().noOcclusion().sound(SoundType.METAL)));

    public static final DeferredBlock<FoundryBasinBlock> FOUNDRY_BASIN =
            registerBlock(
                    "foundry_basin",
                    () -> new FoundryBasinBlock(
                            BlockBehaviour.Properties.of()
                                    .lightLevel(FoundryBasinBlock::lightEmission)
                                    .randomTicks()
                                    .strength(3.5f, 6.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                    )
            );

    public static final DeferredBlock<FoundryFaucetBlock> FOUNDRY_FAUCET =
            BLOCKS.register(
                    "foundry_faucet",
                    () -> new FoundryFaucetBlock(
                            BlockBehaviour.Properties.of()
                                    .strength(2.5f, 4.0f)
                                    .requiresCorrectToolForDrops()
                                    .sound(SoundType.METAL)
                    )
            );

    // =========================
    // HELPERS
    // =========================

    private static DeferredBlock<Block> cutBlock(String name, Block copyFrom, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> new Block(
                BlockBehaviour.Properties.ofFullCopy(copyFrom).sound(sound).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<StairBlock> cutStairs(String name, DeferredBlock<Block> baseBlock, Block copyFrom,
                                                       SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> new StairBlock(
                baseBlock.get().defaultBlockState(),
                BlockBehaviour.Properties.ofFullCopy(copyFrom).sound(sound).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<SlabBlock> cutSlab(String name, Block copyFrom, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> new SlabBlock(
                BlockBehaviour.Properties.ofFullCopy(copyFrom).sound(sound).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<DoorBlock> metalDoor(String name, Block resistanceSource, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR).sound(sound).requiresCorrectToolForDrops();
            if (resistanceSource == Blocks.NETHERITE_BLOCK) props.explosionResistance(1200.0F);
            return new DoorBlock(BlockSetType.COPPER, props);
        });
    }

    private static DeferredBlock<TrapDoorBlock> metalTrapdoor(String name, Block resistanceSource, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_TRAPDOOR).sound(sound).requiresCorrectToolForDrops();
            if (resistanceSource == Blocks.NETHERITE_BLOCK) props.explosionResistance(1200.0F);
            return new TrapDoorBlock(BlockSetType.COPPER, props);
        });
    }

    private static DeferredBlock<ChainBlock> metalChain(String name, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.CHAIN).sound(sound).requiresCorrectToolForDrops();
            if (fireResistant) props.explosionResistance(1200.0F);
            return new ChainBlock(props);
        });
    }

    private static DeferredBlock<LanternBlock> metalLantern(String name, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN).requiresCorrectToolForDrops();
            if (fireResistant) props.explosionResistance(1200.0F);
            return new LanternBlock(props);
        });
    }

    private static DeferredBlock<LadderBlock> metalLadder(String name, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER).sound(sound).requiresCorrectToolForDrops();
            if (fireResistant) props.explosionResistance(1200.0F);
            return new LadderBlock(props);
        });
    }

    private static DeferredBlock<ButtonBlock> metalButton(String name, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.STONE_BUTTON).sound(sound).requiresCorrectToolForDrops();
            if (fireResistant) props.explosionResistance(1200.0F);
            return new ButtonBlock(BlockSetType.IRON, 20, props);
        });
    }

    private static DeferredBlock<LeverBlock> metalLever(String name, SoundType sound, boolean fireResistant) {
        return registerConfigurableBlock(name, fireResistant, () -> {
            var props = BlockBehaviour.Properties.ofFullCopy(Blocks.LEVER).sound(sound).requiresCorrectToolForDrops();
            if (fireResistant) props.explosionResistance(1200.0F);
            return new LeverBlock(props);
        });
    }

    private static DeferredBlock<Block> stoneOre(String name) {
        return registerBlock(name, () -> new DropExperienceBlock(UniformInt.of(2, 4),
                Block.Properties.ofFullCopy(Blocks.STONE).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<Block> deepslateOre(String name) {
        return registerBlock(name, () -> new DropExperienceBlock(UniformInt.of(3, 6),
                Block.Properties.ofFullCopy(Blocks.DEEPSLATE).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<Block> netherOre(String name) {
        return registerBlock(name, () -> new DropExperienceBlock(UniformInt.of(2, 4),
                Block.Properties.ofFullCopy(Blocks.NETHERRACK).strength(3.0f, 3.0f).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<Block> endOre(String name) {
        return registerBlock(name, () -> new DropExperienceBlock(UniformInt.of(2, 4),
                Block.Properties.ofFullCopy(Blocks.END_STONE).requiresCorrectToolForDrops()));
    }

    private static <T extends Block> DeferredBlock<T> registerConfigurableBlock(
            String name, boolean fireResistant, Supplier<T> blockSupplier) {
        DeferredBlock<T> registeredBlock = BLOCKS.register(name, blockSupplier);
        BLOCK_ITEMS.register(name, () -> {
            var props = new Item.Properties();
            if (fireResistant) props.fireResistant();
            return new BlockItem(registeredBlock.get(), props);
        });
        return registeredBlock;
    }

    private static DeferredBlock<WeatheringCopperChainBlock> copperChain(String name, WeatheringCopper.WeatherState age) {
        return registerBlock(name, () -> new WeatheringCopperChainBlock(age,
                BlockBehaviour.Properties.ofFullCopy(Blocks.CHAIN).sound(SoundType.CHAIN)));
    }

    private static DeferredBlock<ChainBlock> waxedChain(String name) {
        return registerBlock(name, () -> new ChainBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.CHAIN).sound(SoundType.CHAIN)));
    }

    private static DeferredBlock<WeatheringCopperBarsBlock> copperBars(String name, WeatheringCopper.WeatherState age) {
        return registerBlock(name, () -> new WeatheringCopperBarsBlock(age,
                BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).sound(SoundType.COPPER)));
    }

    private static DeferredBlock<IronBarsBlock> waxedBars(String name) {
        return registerBlock(name, () -> new IronBarsBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BARS).sound(SoundType.COPPER)));
    }

    private static DeferredBlock<WeatheringCopperLanternBlock> copperLantern(String name, WeatheringCopper.WeatherState age) {
        return registerBlock(name, () -> new WeatheringCopperLanternBlock(age,
                BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)));
    }

    private static DeferredBlock<LanternBlock> waxedLantern(String name) {
        return registerBlock(name, () -> new LanternBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.LANTERN)));
    }

    private static DeferredBlock<WeatheringCopperLadderBlock> copperLadder(String name, WeatheringCopper.WeatherState age) {
        return registerBlock(name, () -> new WeatheringCopperLadderBlock(age,
                BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER).sound(SoundType.COPPER).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<LadderBlock> waxedLadder(String name) {
        return registerBlock(name, () -> new LadderBlock(
                BlockBehaviour.Properties.ofFullCopy(Blocks.LADDER).sound(SoundType.COPPER).requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<Block> standardBlock(String path) {
        var id = net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, path);
        var form = StandardMetalForms.find(id).orElseThrow();
        if (form.form() != MetalDefinition.Form.STORAGE_BLOCK)
            throw new IllegalArgumentException("Expected storage block: " + path);
        return STANDARD_BLOCKS.computeIfAbsent(path, key -> registerBlock(key, () -> {
            var settings = form.metal().storageBlock();
            var properties = Block.Properties.ofFullCopy(Blocks.IRON_BLOCK)
                    .strength(settings.strength(), settings.resistance()).requiresCorrectToolForDrops();
            if (settings.sound() == MetalDefinition.StorageSound.COPPER)
                properties.sound(SoundType.COPPER);
            return new Block(properties);
        }));
    }

    private static <T extends Block> DeferredBlock<T> registerBlock(String name, Supplier<T> blockSupplier) {
        DeferredBlock<T> registeredBlock = BLOCKS.register(name, blockSupplier);
        registerBlockItem(name, registeredBlock);
        return registeredBlock;
    }

    private static <T extends Block> DeferredHolder<Item, BlockItem> registerBlockItem(String name, DeferredBlock<T> block) {
        return BLOCK_ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    // =========================
    // REGISTER
    // =========================

    public static void register(IEventBus modEventBus) {
        net.chriskatze.katzencraftmetals.gem.ModGems.init();
        for (var form : StandardMetalForms.entries()) {
            if (form.form().block) standardBlock(form.id().getPath());
        }
        BLOCKS.register(modEventBus);
        BLOCK_ITEMS.register(modEventBus);
    }
}
