package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.metal.StandardMetalForms;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModBlockStateProvider extends BlockStateProvider {

    public ModBlockStateProvider(PackOutput output, ExistingFileHelper exFileHelper) {
        super(output, KatzencraftMetalsMod.MODID, exFileHelper);
    }

    @Override
    protected void registerStatesAndModels() {
        blockWithItem(ModBlocks.CUT_STEEL_BLOCK.get());
        customLever(ModBlocks.STEEL_LEVER.get(), "steel");
        customLever(ModBlocks.FOUNDRY_LEVER.get(), "foundry");
        customFoundryButton(ModBlocks.FOUNDRY_BUTTON.get(), "foundry_button");
        vanillaPressurePlate((PressurePlateBlock) ModBlocks.STEEL_PRESSURE_PLATE.get(), ModBlocks.STEEL_BLOCK.get());
        vanillaDoor((DoorBlock) ModBlocks.STEEL_DOOR.get(), "steel");
        vanillaChain((ChainBlock) ModBlocks.STEEL_CHAIN.get(), "steel");
        vanillaBars((IronBarsBlock) ModBlocks.STEEL_BARS.get(), "steel");
        vanillaStairs(ModBlocks.CUT_STEEL_STAIRS.get(), ModBlocks.CUT_STEEL_BLOCK.get());
        vanillaSlab(ModBlocks.CUT_STEEL_SLAB.get(), ModBlocks.CUT_STEEL_BLOCK.get());
        vanillaButton((ButtonBlock) ModBlocks.STEEL_BUTTON.get(), ModBlocks.STEEL_BLOCK.get());
        vanillaTrapdoor((TrapDoorBlock) ModBlocks.STEEL_TRAPDOOR.get(), "steel");
        vanillaLadder((LadderBlock) ModBlocks.STEEL_LADDER.get(), "steel");
        vanillaLantern(ModBlocks.STEEL_LANTERN.get(), "steel_lantern");

        copperChainSet(
                ModBlocks.COPPER_CHAIN.get(), ModBlocks.EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.OXIDIZED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get()
        );
        copperBarsSet(
                ModBlocks.COPPER_BARS.get(), ModBlocks.EXPOSED_COPPER_BARS.get(),
                ModBlocks.WEATHERED_COPPER_BARS.get(), ModBlocks.OXIDIZED_COPPER_BARS.get(),
                ModBlocks.WAXED_COPPER_BARS.get(), ModBlocks.WAXED_EXPOSED_COPPER_BARS.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_BARS.get(), ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get()
        );
        copperLanternSet(
                ModBlocks.COPPER_LANTERN.get(), ModBlocks.EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.OXIDIZED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get()
        );
        copperLadderSet(
                ModBlocks.COPPER_LADDER.get(), ModBlocks.EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.OXIDIZED_COPPER_LADDER.get(),
                ModBlocks.WAXED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get()
        );

        metalBuildingSet(
                "gold", Blocks.GOLD_BLOCK,
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(),
                ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(), ModBlocks.GOLD_BUTTON.get(), ModBlocks.GOLD_LEVER.get()
        );
        metalBuildingSet(
                "platinum", ModBlocks.PLATINUM_BLOCK.get(),
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(),
                ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(), ModBlocks.PLATINUM_BUTTON.get(), ModBlocks.PLATINUM_LEVER.get()
        );
        metalBuildingSet(
                "netherite", Blocks.NETHERITE_BLOCK,
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(),
                ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(), ModBlocks.NETHERITE_BUTTON.get(), ModBlocks.NETHERITE_LEVER.get()
        );
        metalBuildingSet(
                "mythril", ModBlocks.MYTHRIL_BLOCK.get(),
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get(),
                ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(), ModBlocks.MYTHRIL_BUTTON.get(), ModBlocks.MYTHRIL_LEVER.get()
        );
        metalBuildingSet(
                "bronze", ModBlocks.BRONZE_BLOCK.get(),
                ModBlocks.CUT_BRONZE_BLOCK.get(), ModBlocks.CUT_BRONZE_STAIRS.get(), ModBlocks.CUT_BRONZE_SLAB.get(),
                ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(), ModBlocks.BRONZE_BUTTON.get(), ModBlocks.BRONZE_LEVER.get()
        );
        metalBuildingSet(
                "adamantium", ModBlocks.ADAMANTIUM_BLOCK.get(),
                ModBlocks.CUT_ADAMANTIUM_BLOCK.get(), ModBlocks.CUT_ADAMANTIUM_STAIRS.get(), ModBlocks.CUT_ADAMANTIUM_SLAB.get(),
                ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(), ModBlocks.ADAMANTIUM_BUTTON.get(), ModBlocks.ADAMANTIUM_LEVER.get()
        );
        metalBuildingSet(
                "mandervillium", ModBlocks.MANDERVILLIUM_BLOCK.get(),
                ModBlocks.CUT_MANDERVILLIUM_BLOCK.get(), ModBlocks.CUT_MANDERVILLIUM_STAIRS.get(), ModBlocks.CUT_MANDERVILLIUM_SLAB.get(),
                ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(), ModBlocks.MANDERVILLIUM_BUTTON.get(), ModBlocks.MANDERVILLIUM_LEVER.get()
        );
        metalBuildingSet(
                "tin", ModBlocks.TIN_BLOCK.get(),
                ModBlocks.CUT_TIN_BLOCK.get(), ModBlocks.CUT_TIN_STAIRS.get(), ModBlocks.CUT_TIN_SLAB.get(),
                ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(), ModBlocks.TIN_BUTTON.get(), ModBlocks.TIN_LEVER.get()
        );
        metalBuildingSet(
                "silver", ModBlocks.SILVER_BLOCK.get(),
                ModBlocks.CUT_SILVER_BLOCK.get(), ModBlocks.CUT_SILVER_STAIRS.get(), ModBlocks.CUT_SILVER_SLAB.get(),
                ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(), ModBlocks.SILVER_BUTTON.get(), ModBlocks.SILVER_LEVER.get()
        );
        metalBuildingSet(
                "whitegold", ModBlocks.WHITEGOLD_BLOCK.get(),
                ModBlocks.CUT_WHITEGOLD_BLOCK.get(), ModBlocks.CUT_WHITEGOLD_STAIRS.get(), ModBlocks.CUT_WHITEGOLD_SLAB.get(),
                ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get(), ModBlocks.WHITEGOLD_BUTTON.get(), ModBlocks.WHITEGOLD_LEVER.get()
        );

        for (var form : StandardMetalForms.entries()) if (form.form().block) blockWithItem(form.block());
        blockWithItem(ModBlocks.PLATINUM_ORE.get());
        blockWithItem(ModBlocks.DEEPSLATE_PLATINUM_ORE.get());
        blockWithItem(ModBlocks.NETHER_PLATINUM_ORE.get());
        blockWithItem(ModBlocks.END_PLATINUM_ORE.get());

        blockWithItem(ModBlocks.MYTHRIL_ORE.get());
        blockWithItem(ModBlocks.DEEPSLATE_MYTHRIL_ORE.get());
        blockWithItem(ModBlocks.NETHER_MYTHRIL_ORE.get());
        blockWithItem(ModBlocks.END_MYTHRIL_ORE.get());

        blockWithItem(ModBlocks.ADAMANTIUM_ORE.get());
        blockWithItem(ModBlocks.DEEPSLATE_ADAMANTIUM_ORE.get());
        blockWithItem(ModBlocks.NETHER_ADAMANTIUM_ORE.get());
        blockWithItem(ModBlocks.END_ADAMANTIUM_ORE.get());

        blockWithItem(ModBlocks.MANDERVILLIUM_ORE.get());
        blockWithItem(ModBlocks.DEEPSLATE_MANDERVILLIUM_ORE.get());
        blockWithItem(ModBlocks.NETHER_MANDERVILLIUM_ORE.get());
        blockWithItem(ModBlocks.END_MANDERVILLIUM_ORE.get());

        blockWithItem(ModBlocks.SILVER_ORE.get());
        blockWithItem(ModBlocks.DEEPSLATE_SILVER_ORE.get());

        blockWithItem(ModBlocks.FUEL_CHAMBER.get());

        foundryControllerBlock();

        foundryTankBlock();

        ModelFile tableModel = new ModelFile.UncheckedModelFile(modLoc("block/foundry_table"));
        getVariantBuilder(ModBlocks.FOUNDRY_TABLE.get()).forAllStatesExcept(state ->
                ConfiguredModel.builder().modelFile(tableModel)
                        .rotationY(net.chriskatze.katzencraftmetals.block.custom.FoundryTableBlock.modelRotation(
                                state.getValue(net.chriskatze.katzencraftmetals.block.custom.FoundryTableBlock.FACING))).build());
        simpleBlockItem(ModBlocks.FOUNDRY_TABLE.get(), tableModel);

        ModelFile foundryBasinModel = models().getBuilder("foundry_basin_rendered")
                .customLoader(FoundryBasinModelAdapter::new).end();
        getVariantBuilder(ModBlocks.FOUNDRY_BASIN.get())
                .forAllStatesExcept(state -> ConfiguredModel.builder()
                        .modelFile(foundryBasinModel)
                        .build(), net.chriskatze.katzencraftmetals.block.custom.FoundryBasinBlock.CONTAINED_WATER,
                        net.chriskatze.katzencraftmetals.block.custom.FoundryBasinBlock.CONTAINED_LAVA,
                        net.chriskatze.katzencraftmetals.block.custom.FoundryBasinBlock.FLUID_LEVEL);
        simpleBlockItem(ModBlocks.FOUNDRY_BASIN.get(), foundryBasinModel);

        ModelFile faucetModel = new ModelFile.UncheckedModelFile(modLoc("block/foundry_faucet"));
        ModelFile bottomFaucetModel = new ModelFile.UncheckedModelFile(modLoc("block/foundry_faucet_down"));
        getVariantBuilder(ModBlocks.FOUNDRY_FAUCET.get()).forAllStates(state -> {
            Direction facing = state.getValue(FoundryFaucetBlock.FACING);
            return ConfiguredModel.builder()
                    .modelFile(facing == Direction.DOWN ? bottomFaucetModel : faucetModel)
                    .rotationY(facing == Direction.DOWN ? FoundryFaucetBlock.downRotationDegrees(state) : ((int) facing.toYRot() + 180) % 360)
                    .build();
        });

        for (var gem : net.chriskatze.katzencraftmetals.gem.GemType.values()) {
            gemCrystal3d(gem);
            gemFlowerStages(net.chriskatze.katzencraftmetals.gem.ModGems.wildFlower(gem), "wild_" + gem.id() + "_flower");
            gemFlowerStages(net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedFlower(gem), gem.id() + "_flower");
        }
    }

    private void foundryControllerBlock() {
        Block controller =
                ModBlocks.FOUNDRY_CONTROLLER.get();

        ModelFile controllerOff =
                models().withExistingParent(
                                "foundry_controller",
                                mcLoc("block/orientable")
                        )
                        .texture(
                                "front",
                                modLoc("block/foundry_controller_front")
                        )
                        .texture(
                                "side",
                                modLoc("block/foundry_controller_side")
                        )
                        .texture(
                                "top",
                                modLoc("block/foundry_controller_top")
                        );

        ModelFile controllerOn =
                models().withExistingParent(
                                "foundry_controller_on",
                                mcLoc("block/orientable")
                        )
                        .texture(
                                "front",
                                modLoc("block/foundry_controller_front_on")
                        )
                        .texture(
                                "side",
                                modLoc("block/foundry_controller_side")
                        )
                        .texture(
                                "top",
                                modLoc("block/foundry_controller_top")
                        );

        getVariantBuilder(controller)
                .forAllStates(state -> {
                    Direction facing =
                            state.getValue(
                                    FoundryControllerBlock.FACING
                            );

                    boolean lit =
                            state.getValue(
                                    FoundryControllerBlock.LIT
                            );

                    int rotationY =
                            switch (facing) {
                                case EAST -> 90;
                                case SOUTH -> 180;
                                case WEST -> 270;
                                default -> 0;
                            };

                    return ConfiguredModel.builder()
                            .modelFile(
                                    lit
                                            ? controllerOn
                                            : controllerOff
                            )
                            .rotationY(rotationY)
                            .build();
                });

        simpleBlockItem(
                controller,
                controllerOff
        );
    }

    private void foundryTankBlock() {
        Block tank =
                ModBlocks.FOUNDRY_TANK.get();

        ModelFile itemModel =
                models().getExistingFile(
                        modLoc("block/foundry_tank")
                );

        MultiPartBlockStateBuilder builder =
                getMultipartBuilder(
                        tank
                );

        /*
         * Every exposed Tank face gets a guaranteed panel surface.
         *
         * The conditional frame pieces below are only the metal border. If
         * those pieces are the only geometry, highly connected Tanks can lose
         * most or all visible surface geometry. The panel is slightly behind
         * the frame plane to avoid z-fighting.
         */
        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_north",
                        Direction.NORTH,
                        0.0f, 0.0f, 0.11f,
                        16.0f, 16.0f, 0.12f,
                        "side",
                        3.0f, 1.0f, 13.0f, 15.0f
                ),
                FoundryTankBlock.NORTH,
                false
        );

        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_south",
                        Direction.SOUTH,
                        0.0f, 0.0f, 15.88f,
                        16.0f, 16.0f, 15.89f,
                        "side",
                        3.0f, 1.0f, 13.0f, 15.0f
                ),
                FoundryTankBlock.SOUTH,
                false
        );

        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_west",
                        Direction.WEST,
                        0.11f, 0.0f, 0.0f,
                        0.12f, 16.0f, 16.0f,
                        "side",
                        3.0f, 1.0f, 13.0f, 15.0f
                ),
                FoundryTankBlock.WEST,
                false
        );

        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_east",
                        Direction.EAST,
                        15.88f, 0.0f, 0.0f,
                        15.89f, 16.0f, 16.0f,
                        "side",
                        3.0f, 1.0f, 13.0f, 15.0f
                ),
                FoundryTankBlock.EAST,
                false
        );

        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_up",
                        Direction.UP,
                        0.0f, 15.88f, 0.0f,
                        16.0f, 15.89f, 16.0f,
                        "top",
                        0.0f, 0.0f, 16.0f, 16.0f
                ),
                FoundryTankBlock.UP,
                false
        );

        tankPart(
                builder,
                tankPanelModel(
                        "foundry_tank_panel_down",
                        Direction.DOWN,
                        0.0f, 0.11f, 0.0f,
                        16.0f, 0.12f, 16.0f,
                        "top",
                        0.0f, 0.0f, 16.0f, 16.0f
                ),
                FoundryTankBlock.DOWN,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_north_top",
                        Direction.NORTH,
                        0.0f,
                        15.0f,
                        0.0f,
                        16.0f,
                        16.0f,
                        0.1f,
                        "side",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.NORTH,
                false,
                FoundryTankBlock.UP,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_north_bottom",
                        Direction.NORTH,
                        0.0f,
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f,
                        0.1f,
                        "side",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.NORTH,
                false,
                FoundryTankBlock.DOWN,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_north_west",
                        Direction.NORTH,
                        0.0f,
                        0.0f,
                        0.0f,
                        3.0f,
                        16.0f,
                        0.1f,
                        "side",
                        0.0f,
                        0.0f,
                        3.0f,
                        16.0f
                ),
                FoundryTankBlock.NORTH,
                false,
                FoundryTankBlock.WEST,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_north_east",
                        Direction.NORTH,
                        13.0f,
                        0.0f,
                        0.0f,
                        16.0f,
                        16.0f,
                        0.1f,
                        "side",
                        13.0f,
                        0.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.NORTH,
                false,
                FoundryTankBlock.EAST,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_south_top",
                        Direction.SOUTH,
                        0.0f,
                        15.0f,
                        15.9f,
                        16.0f,
                        16.0f,
                        16.0f,
                        "side",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.SOUTH,
                false,
                FoundryTankBlock.UP,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_south_bottom",
                        Direction.SOUTH,
                        0.0f,
                        0.0f,
                        15.9f,
                        16.0f,
                        1.0f,
                        16.0f,
                        "side",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.SOUTH,
                false,
                FoundryTankBlock.DOWN,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_south_west",
                        Direction.SOUTH,
                        0.0f,
                        0.0f,
                        15.9f,
                        3.0f,
                        16.0f,
                        16.0f,
                        "side",
                        13.0f,
                        0.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.SOUTH,
                false,
                FoundryTankBlock.WEST,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_south_east",
                        Direction.SOUTH,
                        13.0f,
                        0.0f,
                        15.9f,
                        16.0f,
                        16.0f,
                        16.0f,
                        "side",
                        0.0f,
                        0.0f,
                        3.0f,
                        16.0f
                ),
                FoundryTankBlock.SOUTH,
                false,
                FoundryTankBlock.EAST,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_west_top",
                        Direction.WEST,
                        0.0f,
                        15.0f,
                        0.0f,
                        0.1f,
                        16.0f,
                        16.0f,
                        "side",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.WEST,
                false,
                FoundryTankBlock.UP,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_west_bottom",
                        Direction.WEST,
                        0.0f,
                        0.0f,
                        0.0f,
                        0.1f,
                        1.0f,
                        16.0f,
                        "side",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.WEST,
                false,
                FoundryTankBlock.DOWN,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_west_north",
                        Direction.WEST,
                        0.0f,
                        0.0f,
                        0.0f,
                        0.1f,
                        16.0f,
                        3.0f,
                        "side",
                        13.0f,
                        0.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.WEST,
                false,
                FoundryTankBlock.NORTH,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_west_south",
                        Direction.WEST,
                        0.0f,
                        0.0f,
                        13.0f,
                        0.1f,
                        16.0f,
                        16.0f,
                        "side",
                        0.0f,
                        0.0f,
                        3.0f,
                        16.0f
                ),
                FoundryTankBlock.WEST,
                false,
                FoundryTankBlock.SOUTH,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_east_top",
                        Direction.EAST,
                        15.9f,
                        15.0f,
                        0.0f,
                        16.0f,
                        16.0f,
                        16.0f,
                        "side",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.EAST,
                false,
                FoundryTankBlock.UP,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_east_bottom",
                        Direction.EAST,
                        15.9f,
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f,
                        16.0f,
                        "side",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.EAST,
                false,
                FoundryTankBlock.DOWN,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_east_north",
                        Direction.EAST,
                        15.9f,
                        0.0f,
                        0.0f,
                        16.0f,
                        16.0f,
                        3.0f,
                        "side",
                        0.0f,
                        0.0f,
                        3.0f,
                        16.0f
                ),
                FoundryTankBlock.EAST,
                false,
                FoundryTankBlock.NORTH,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_side_east_south",
                        Direction.EAST,
                        15.9f,
                        0.0f,
                        13.0f,
                        16.0f,
                        16.0f,
                        16.0f,
                        "side",
                        13.0f,
                        0.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.EAST,
                false,
                FoundryTankBlock.SOUTH,
                false
        );

        /*
         * Horizontal perimeter ownership:
         *
         * NORTH/SOUTH strips own the 1x1 corner pixels. WEST/EAST are split
         * into a middle run plus optional one-pixel end extensions. This
         * reproduces the old renderer's sideMinZ/sideMaxZ rule and guarantees
         * that a normal top/bottom corner has exactly one quad instead of two
         * or three coplanar quads.
         */
        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_top_north",
                        Direction.UP,
                        0.0f,
                        15.9f,
                        0.0f,
                        16.0f,
                        16.0f,
                        1.0f,
                        "top",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.UP,
                false,
                FoundryTankBlock.NORTH,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_top_south",
                        Direction.UP,
                        0.0f,
                        15.9f,
                        15.0f,
                        16.0f,
                        16.0f,
                        16.0f,
                        "top",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.UP,
                false,
                FoundryTankBlock.SOUTH,
                false
        );

        tankHorizontalSidePerimeterParts(
                builder,
                "foundry_tank_top_west",
                Direction.UP,
                FoundryTankBlock.UP,
                FoundryTankBlock.WEST,
                0.0f,
                1.0f,
                15.9f,
                16.0f,
                0.0f,
                1.0f
        );

        tankHorizontalSidePerimeterParts(
                builder,
                "foundry_tank_top_east",
                Direction.UP,
                FoundryTankBlock.UP,
                FoundryTankBlock.EAST,
                15.0f,
                16.0f,
                15.9f,
                16.0f,
                15.0f,
                16.0f
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_bottom_north",
                        Direction.DOWN,
                        0.0f,
                        0.0f,
                        0.0f,
                        16.0f,
                        0.1f,
                        1.0f,
                        "top",
                        0.0f,
                        0.0f,
                        16.0f,
                        1.0f
                ),
                FoundryTankBlock.DOWN,
                false,
                FoundryTankBlock.NORTH,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        "foundry_tank_bottom_south",
                        Direction.DOWN,
                        0.0f,
                        0.0f,
                        15.0f,
                        16.0f,
                        0.1f,
                        16.0f,
                        "top",
                        0.0f,
                        15.0f,
                        16.0f,
                        16.0f
                ),
                FoundryTankBlock.DOWN,
                false,
                FoundryTankBlock.SOUTH,
                false
        );

        tankHorizontalSidePerimeterParts(
                builder,
                "foundry_tank_bottom_west",
                Direction.DOWN,
                FoundryTankBlock.DOWN,
                FoundryTankBlock.WEST,
                0.0f,
                1.0f,
                0.0f,
                0.1f,
                0.0f,
                1.0f
        );

        tankHorizontalSidePerimeterParts(
                builder,
                "foundry_tank_bottom_east",
                Direction.DOWN,
                FoundryTankBlock.DOWN,
                FoundryTankBlock.EAST,
                15.0f,
                16.0f,
                0.0f,
                0.1f,
                15.0f,
                16.0f
        );

        /*
         * Do NOT add diagonal-aware corrections directly to the multipart
         * BlockState. Six direct-neighbor booleans cannot encode diagonals.
         *
         * Instead, generate small standalone correction models below. The
         * client-side FoundryTankConnectedFrameModel selects them from
         * world-aware ModelData during chunk rebuilds. This works both with and
         * without a Controller and requires no Tank BlockEntity.
         */
        generateFoundryTankConnectedCorrectionModels();

        simpleBlockItem(
                tank,
                itemModel
        );
    }

    /**
     * Standalone world-aware correction models.
     *
     * These models are NOT referenced by the multipart BlockState directly.
     * FoundryTankConnectedFrameModel registers them as additional baked models
     * and selects them only when diagonal topology requires a frame that the
     * six direct-neighbor BlockState properties cannot describe.
     *
     * Correction planes match the baked frame planes exactly. The connected
     * model trims coplanar intersections instead of separating adjoining
     * surfaces with an outward epsilon.
     */
    private void generateFoundryTankConnectedCorrectionModels() {
        final float O = 0.0f;

        // -------------------------
        // Vertical side-face edges
        // -------------------------
        correctionSideModel("foundry_tank_correction_side_north_top",
                Direction.NORTH, 0.0f, 15.0f, -O, 16.0f, 16.0f, 0.1f,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_side_north_bottom",
                Direction.NORTH, 0.0f, 0.0f, -O, 16.0f, 1.0f, 0.1f,
                0.0f, 15.0f, 16.0f, 16.0f);
        correctionMarkerRailModel(
                "foundry_tank_correction_side_north_west",
                Direction.NORTH,
                true,
                O
        );
        correctionMarkerRailModel(
                "foundry_tank_correction_side_north_east",
                Direction.NORTH,
                false,
                O
        );

        correctionSideModel("foundry_tank_correction_side_south_top",
                Direction.SOUTH, 0.0f, 15.0f, 15.9f, 16.0f, 16.0f, 16.0f + O,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_side_south_bottom",
                Direction.SOUTH, 0.0f, 0.0f, 15.9f, 16.0f, 1.0f, 16.0f + O,
                0.0f, 15.0f, 16.0f, 16.0f);
        /*
         * SOUTH local-left is EAST and local-right is WEST.
         */
        correctionMarkerRailModel(
                "foundry_tank_correction_side_south_east",
                Direction.SOUTH,
                true,
                O
        );
        correctionMarkerRailModel(
                "foundry_tank_correction_side_south_west",
                Direction.SOUTH,
                false,
                O
        );

        correctionSideModel("foundry_tank_correction_side_west_top",
                Direction.WEST, -O, 15.0f, 0.0f, 0.1f, 16.0f, 16.0f,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_side_west_bottom",
                Direction.WEST, -O, 0.0f, 0.0f, 0.1f, 1.0f, 16.0f,
                0.0f, 15.0f, 16.0f, 16.0f);
        /*
         * WEST local-left is SOUTH and local-right is NORTH.
         */
        correctionMarkerRailModel(
                "foundry_tank_correction_side_west_south",
                Direction.WEST,
                true,
                O
        );
        correctionMarkerRailModel(
                "foundry_tank_correction_side_west_north",
                Direction.WEST,
                false,
                O
        );

        correctionSideModel("foundry_tank_correction_side_east_top",
                Direction.EAST, 15.9f, 15.0f, 0.0f, 16.0f + O, 16.0f, 16.0f,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_side_east_bottom",
                Direction.EAST, 15.9f, 0.0f, 0.0f, 16.0f + O, 1.0f, 16.0f,
                0.0f, 15.0f, 16.0f, 16.0f);
        /*
         * EAST local-left is NORTH and local-right is SOUTH.
         */
        correctionMarkerRailModel(
                "foundry_tank_correction_side_east_north",
                Direction.EAST,
                true,
                O
        );
        correctionMarkerRailModel(
                "foundry_tank_correction_side_east_south",
                Direction.EAST,
                false,
                O
        );

        // -------------------------
        // UP / DOWN perimeter edges
        // -------------------------
        correctionTopModel("foundry_tank_correction_up_north",
                Direction.UP, 0.0f, 15.9f, 0.0f, 16.0f, 16.0f + O, 1.0f,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionTopModel("foundry_tank_correction_up_south",
                Direction.UP, 0.0f, 15.9f, 15.0f, 16.0f, 16.0f + O, 16.0f,
                0.0f, 15.0f, 16.0f, 16.0f);
        correctionTopModel("foundry_tank_correction_up_west",
                Direction.UP, 0.0f, 15.9f, 0.0f, 1.0f, 16.0f + O, 16.0f,
                0.0f, 0.0f, 1.0f, 16.0f);
        correctionTopModel("foundry_tank_correction_up_east",
                Direction.UP, 15.0f, 15.9f, 0.0f, 16.0f, 16.0f + O, 16.0f,
                15.0f, 0.0f, 16.0f, 16.0f);

        correctionTopModel("foundry_tank_correction_down_north",
                Direction.DOWN, 0.0f, -O, 0.0f, 16.0f, 0.1f, 1.0f,
                0.0f, 0.0f, 16.0f, 1.0f);
        correctionTopModel("foundry_tank_correction_down_south",
                Direction.DOWN, 0.0f, -O, 15.0f, 16.0f, 0.1f, 16.0f,
                0.0f, 15.0f, 16.0f, 16.0f);
        correctionTopModel("foundry_tank_correction_down_west",
                Direction.DOWN, 0.0f, -O, 0.0f, 1.0f, 0.1f, 16.0f,
                0.0f, 0.0f, 1.0f, 16.0f);
        correctionTopModel("foundry_tank_correction_down_east",
                Direction.DOWN, 15.0f, -O, 0.0f, 16.0f, 0.1f, 16.0f,
                15.0f, 0.0f, 16.0f, 16.0f);

        // ------------------------------------------
        // Historical vertical side-frame seam joins
        // ------------------------------------------
        /*
         * These reproduce FoundryTankSideFrameRenderer.renderMarkerJoin()
         * from the original Tank renderer exactly:
         *
         * - a LOWER Tank whose exposed face continues above contributes a
         *   1x1 extension at its TOP edge;
         * - the Tank ABOVE contributes a 2x1 extension at its BOTTOM edge.
         *
         * v12 invented generic 1x1 side-corner caps instead. Those caps could
         * overlap an existing rail (the yellow z-fighting pixel in the
         * screenshot) while the real historical join pixel remained absent
         * one cell away (the pink position).
         *
         * The models below are face-local equivalents of the old helper, but
         * use the current lightened #frame texture and the same tiny outward
         * correction offset as the other connected-frame models.
         */

        // NORTH: local left = WEST (low X), local right = EAST (high X).
        correctionSideModel("foundry_tank_correction_join_north_left_above",
                Direction.NORTH, 1.0f, 15.0f, -O, 2.0f, 16.0f, 0.1f,
                1.0f, 0.0f, 2.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_north_right_above",
                Direction.NORTH, 14.0f, 15.0f, -O, 15.0f, 16.0f, 0.1f,
                14.0f, 0.0f, 15.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_north_left_below",
                Direction.NORTH, 1.0f, 0.0f, -O, 3.0f, 1.0f, 0.1f,
                1.0f, 15.0f, 3.0f, 16.0f);
        correctionSideModel("foundry_tank_correction_join_north_right_below",
                Direction.NORTH, 13.0f, 0.0f, -O, 15.0f, 1.0f, 0.1f,
                13.0f, 15.0f, 15.0f, 16.0f);

        // SOUTH: local left = EAST (high X), local right = WEST (low X).
        correctionSideModel("foundry_tank_correction_join_south_left_above",
                Direction.SOUTH, 14.0f, 15.0f, 15.9f, 15.0f, 16.0f, 16.0f + O,
                1.0f, 0.0f, 2.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_south_right_above",
                Direction.SOUTH, 1.0f, 15.0f, 15.9f, 2.0f, 16.0f, 16.0f + O,
                14.0f, 0.0f, 15.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_south_left_below",
                Direction.SOUTH, 13.0f, 0.0f, 15.9f, 15.0f, 1.0f, 16.0f + O,
                1.0f, 15.0f, 3.0f, 16.0f);
        correctionSideModel("foundry_tank_correction_join_south_right_below",
                Direction.SOUTH, 1.0f, 0.0f, 15.9f, 3.0f, 1.0f, 16.0f + O,
                13.0f, 15.0f, 15.0f, 16.0f);

        // WEST: local left = SOUTH (high Z), local right = NORTH (low Z).
        correctionSideModel("foundry_tank_correction_join_west_left_above",
                Direction.WEST, -O, 15.0f, 14.0f, 0.1f, 16.0f, 15.0f,
                1.0f, 0.0f, 2.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_west_right_above",
                Direction.WEST, -O, 15.0f, 1.0f, 0.1f, 16.0f, 2.0f,
                14.0f, 0.0f, 15.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_west_left_below",
                Direction.WEST, -O, 0.0f, 13.0f, 0.1f, 1.0f, 15.0f,
                1.0f, 15.0f, 3.0f, 16.0f);
        correctionSideModel("foundry_tank_correction_join_west_right_below",
                Direction.WEST, -O, 0.0f, 1.0f, 0.1f, 1.0f, 3.0f,
                13.0f, 15.0f, 15.0f, 16.0f);

        // EAST: local left = NORTH (low Z), local right = SOUTH (high Z).
        correctionSideModel("foundry_tank_correction_join_east_left_above",
                Direction.EAST, 15.9f, 15.0f, 1.0f, 16.0f + O, 16.0f, 2.0f,
                1.0f, 0.0f, 2.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_east_right_above",
                Direction.EAST, 15.9f, 15.0f, 14.0f, 16.0f + O, 16.0f, 15.0f,
                14.0f, 0.0f, 15.0f, 1.0f);
        correctionSideModel("foundry_tank_correction_join_east_left_below",
                Direction.EAST, 15.9f, 0.0f, 1.0f, 16.0f + O, 1.0f, 3.0f,
                1.0f, 15.0f, 3.0f, 16.0f);
        correctionSideModel("foundry_tank_correction_join_east_right_below",
                Direction.EAST, 15.9f, 0.0f, 13.0f, 16.0f + O, 1.0f, 15.0f,
                13.0f, 15.0f, 15.0f, 16.0f);

        // -----------------------------------
        // 1x1 SIDE concave-corner cap models
        // -----------------------------------
        /*
         * IMPORTANT:
         * v16 placed these at local 1..2 / 14..15.
         * v16.1 moved them the wrong way to 2..3 / 13..14.
         * The verified direction is the opposite:
         *     left edge  -> 0..1
         *     right edge -> 15..16
         */
        /*
         * These fill the single same-face re-entrant corner square in a 2x2
         * side-face cavity:
         *
         *   XX
         *   X.
         *
         * The cap belongs to the block diagonally opposite the missing cell.
         */

        // NORTH: local left = WEST, local right = EAST.
        correctionSolidCapModel("foundry_tank_correction_cap_north_top_west",
                Direction.NORTH,
                0.0f, 15.0f, -O,
                1.0f, 16.0f, 0.1f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_north_top_east",
                Direction.NORTH,
                15.0f, 15.0f, -O,
                16.0f, 16.0f, 0.1f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_north_bottom_west",
                Direction.NORTH,
                0.0f, 0.0f, -O,
                1.0f, 1.0f, 0.1f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_north_bottom_east",
                Direction.NORTH,
                15.0f, 0.0f, -O,
                16.0f, 1.0f, 0.1f
        );

        // SOUTH: local left = EAST, local right = WEST.
        correctionSolidCapModel("foundry_tank_correction_cap_south_top_east",
                Direction.SOUTH,
                15.0f, 15.0f, 15.9f,
                16.0f, 16.0f, 16.0f + O
        );
        correctionSolidCapModel("foundry_tank_correction_cap_south_top_west",
                Direction.SOUTH,
                0.0f, 15.0f, 15.9f,
                1.0f, 16.0f, 16.0f + O
        );
        correctionSolidCapModel("foundry_tank_correction_cap_south_bottom_east",
                Direction.SOUTH,
                15.0f, 0.0f, 15.9f,
                16.0f, 1.0f, 16.0f + O
        );
        correctionSolidCapModel("foundry_tank_correction_cap_south_bottom_west",
                Direction.SOUTH,
                0.0f, 0.0f, 15.9f,
                1.0f, 1.0f, 16.0f + O
        );

        // WEST: local left = SOUTH, local right = NORTH.
        correctionSolidCapModel("foundry_tank_correction_cap_west_top_south",
                Direction.WEST,
                -O, 15.0f, 15.0f,
                0.1f, 16.0f, 16.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_west_top_north",
                Direction.WEST,
                -O, 15.0f, 0.0f,
                0.1f, 16.0f, 1.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_west_bottom_south",
                Direction.WEST,
                -O, 0.0f, 15.0f,
                0.1f, 1.0f, 16.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_west_bottom_north",
                Direction.WEST,
                -O, 0.0f, 0.0f,
                0.1f, 1.0f, 1.0f
        );

        // EAST: local left = NORTH, local right = SOUTH.
        correctionSolidCapModel("foundry_tank_correction_cap_east_top_north",
                Direction.EAST,
                15.9f, 15.0f, 0.0f,
                16.0f + O, 16.0f, 1.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_east_top_south",
                Direction.EAST,
                15.9f, 15.0f, 15.0f,
                16.0f + O, 16.0f, 16.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_east_bottom_north",
                Direction.EAST,
                15.9f, 0.0f, 0.0f,
                16.0f + O, 1.0f, 1.0f
        );
        correctionSolidCapModel("foundry_tank_correction_cap_east_bottom_south",
                Direction.EAST,
                15.9f, 0.0f, 15.0f,
                16.0f + O, 1.0f, 16.0f
        );

        // -------------------------
        // 1x1 UP / DOWN concave caps
        // -------------------------
        correctionCap("foundry_tank_correction_cap_up_north_west",
                Direction.UP, 0.0f, 15.9f, 0.0f, 1.0f, 16.0f + O, 1.0f);
        correctionCap("foundry_tank_correction_cap_up_north_east",
                Direction.UP, 15.0f, 15.9f, 0.0f, 16.0f, 16.0f + O, 1.0f);
        correctionCap("foundry_tank_correction_cap_up_south_west",
                Direction.UP, 0.0f, 15.9f, 15.0f, 1.0f, 16.0f + O, 16.0f);
        correctionCap("foundry_tank_correction_cap_up_south_east",
                Direction.UP, 15.0f, 15.9f, 15.0f, 16.0f, 16.0f + O, 16.0f);

        correctionCap("foundry_tank_correction_cap_down_north_west",
                Direction.DOWN, 0.0f, -O, 0.0f, 1.0f, 0.1f, 1.0f);
        correctionCap("foundry_tank_correction_cap_down_north_east",
                Direction.DOWN, 15.0f, -O, 0.0f, 16.0f, 0.1f, 1.0f);
        correctionCap("foundry_tank_correction_cap_down_south_west",
                Direction.DOWN, 0.0f, -O, 15.0f, 1.0f, 0.1f, 16.0f);
        correctionCap("foundry_tank_correction_cap_down_south_east",
                Direction.DOWN, 15.0f, -O, 15.0f, 16.0f, 0.1f, 16.0f);
    }

    /**
     * Rebuilds one diagonal-aware vertical side rail exactly like the original
     * FoundryTankSideFrameRenderer instead of relying on a 3-pixel-wide
     * transparent texture slice.
     *
     * Geometry:
     *   - permanent 1px rail;
     *   - at marker rows 3, 7, 11: a 2x1 arm;
     *   - directly below every arm: one 1x1 pixel.
     *
     * This explicit ownership is important at re-entrant corners. A generic
     * 1x1 corner cap can overlap the marker arm (z-fighting), while a cropped
     * 3px strip can make the lower one-pixel part ambiguous at a block seam.
     */
    private BlockModelBuilder correctionMarkerRailModel(
            String name,
            Direction face,
            boolean leftSide,
            float outwardOffset
    ) {
        BlockModelBuilder model =
                models().withExistingParent(
                                name,
                                mcLoc("block/block")
                        )
                        .renderType("cutout")
                        .texture(
                                "particle",
                                modLoc("block/foundry_tank_frame")
                        )
                        .texture(
                                "frame",
                                modLoc("block/foundry_tank_frame")
                        )
                        .ao(false);

        /*
         * Permanent one-pixel rail.
         */
        if (leftSide) {
            addCorrectionMarkerRect(
                    model,
                    face,
                    outwardOffset,
                    0.0f,
                    1.0f,
                    0.0f,
                    16.0f,
                    0.0f,
                    0.0f,
                    1.0f,
                    16.0f
            );
        } else {
            addCorrectionMarkerRect(
                    model,
                    face,
                    outwardOffset,
                    15.0f,
                    16.0f,
                    0.0f,
                    16.0f,
                    15.0f,
                    0.0f,
                    16.0f,
                    16.0f
            );
        }

        int[] markerRows = {
                3,
                7,
                11
        };

        for (int row : markerRows) {
            float armMinY =
                    16.0f - (row + 1.0f);

            float armMaxY =
                    16.0f - row;

            float lowerMinY =
                    16.0f - (row + 2.0f);

            float lowerMaxY =
                    16.0f - (row + 1.0f);

            if (leftSide) {
                /*
                 * ##
                 */
                addCorrectionMarkerRect(
                        model,
                        face,
                        outwardOffset,
                        1.0f,
                        3.0f,
                        armMinY,
                        armMaxY,
                        1.0f,
                        row,
                        3.0f,
                        row + 1.0f
                );

                /*
                 * #
                 * The exact one-pixel piece that was still missing in the
                 * reported inner-corner view.
                 */
                addCorrectionMarkerRect(
                        model,
                        face,
                        outwardOffset,
                        1.0f,
                        2.0f,
                        lowerMinY,
                        lowerMaxY,
                        1.0f,
                        row + 1.0f,
                        2.0f,
                        row + 2.0f
                );
            } else {
                addCorrectionMarkerRect(
                        model,
                        face,
                        outwardOffset,
                        13.0f,
                        15.0f,
                        armMinY,
                        armMaxY,
                        13.0f,
                        row,
                        15.0f,
                        row + 1.0f
                );

                addCorrectionMarkerRect(
                        model,
                        face,
                        outwardOffset,
                        14.0f,
                        15.0f,
                        lowerMinY,
                        lowerMaxY,
                        14.0f,
                        row + 1.0f,
                        15.0f,
                        row + 2.0f
                );
            }
        }

        return model;
    }

    /**
     * Adds one face-local side rectangle to a correction model.
     *
     * The conversion is copied from the old FoundryTankCasingQuads coordinate
     * system:
     *   NORTH: horizontal grows west -> east
     *   SOUTH: horizontal grows east -> west
     *   WEST:  horizontal grows south -> north
     *   EAST:  horizontal grows north -> south
     *
     * The outward face keeps the same known-good reversed-U convention used by
     * the current static Tank frames; the inward/back face keeps normal U.
     */
    private void addCorrectionMarkerRect(
            BlockModelBuilder model,
            Direction face,
            float outwardOffset,
            float minHorizontal,
            float maxHorizontal,
            float minY,
            float maxY,
            float minU,
            float minV,
            float maxU,
            float maxV
    ) {
        float fromX;
        float fromZ;
        float toX;
        float toZ;

        switch (face) {
            case NORTH -> {
                fromX = minHorizontal;
                toX = maxHorizontal;
                fromZ = -outwardOffset;
                toZ = 0.1f;
            }
            case SOUTH -> {
                fromX = 16.0f - maxHorizontal;
                toX = 16.0f - minHorizontal;
                fromZ = 15.9f;
                toZ = 16.0f + outwardOffset;
            }
            case WEST -> {
                fromX = -outwardOffset;
                toX = 0.1f;
                fromZ = 16.0f - maxHorizontal;
                toZ = 16.0f - minHorizontal;
            }
            case EAST -> {
                fromX = 15.9f;
                toX = 16.0f + outwardOffset;
                fromZ = minHorizontal;
                toZ = maxHorizontal;
            }
            default -> throw new IllegalArgumentException(
                    "Foundry Tank marker rail must use a horizontal face."
            );
        }

        model.element()
                .from(
                        fromX,
                        minY,
                        fromZ
                )
                .to(
                        toX,
                        maxY,
                        toZ
                )
                .face(face)
                .texture("#frame")
                .uvs(
                        maxU,
                        minV,
                        minU,
                        maxV
                )
                .end()
                .face(face.getOpposite())
                .texture("#frame")
                .uvs(
                        minU,
                        minV,
                        maxU,
                        maxV
                )
                .end()
                .end();
    }

    /**
     * Closed 1x1 concave side-corner cap.
     *
     * The flat v16 cap fixed a pure standing L:
     *
     *   XX
     *   X.
     *
     * but it only emitted the two faces parallel to the Tank face. If another
     * Tank exists one block in front of the missing quadrant, that corner is a
     * true 3-D turn and the tiny orthogonal/end face of the cap becomes visible.
     *
     * Build the exact same confirmed-good 1x1 cap volume as a CLOSED miniature
     * box. The front/back pixel therefore remains in the same position, while
     * the four edge faces close the 3-D corner. No second cap is added, so this
     * does not reintroduce the TURN_* z-fighting problem.
     */
    /**
     * 1x1 concave side-corner cap.
     *
     * IMPORTANT:
     * This pixel belongs ONLY to one vertical Tank side plane.
     *
     * The previous helper rendered all six faces of the tiny cap volume
     * (N/S/E/W/UP/DOWN). That made the otherwise-correct corner pixel visible
     * on top/bottom and perpendicular faces where no frame pixel should exist.
     *
     * Render exactly the same confirmed-good cap volume and position, but only
     * on:
     *   - the intended vertical side face; and
     *   - its opposite face, so the pixel is also visible from inside the Tank.
     *
     * No orthogonal edge faces are generated.
     */
    private BlockModelBuilder correctionSolidCapModel(
            String name,
            Direction face,
            float fromX,
            float fromY,
            float fromZ,
            float toX,
            float toY,
            float toZ
    ) {
        BlockModelBuilder.ElementBuilder element =
                models().withExistingParent(
                                name,
                                mcLoc("block/block")
                        )
                        .renderType("cutout")
                        .texture(
                                "particle",
                                modLoc("block/foundry_tank_frame")
                        )
                        .texture(
                                "frame",
                                modLoc("block/foundry_tank_frame")
                        )
                        .ao(false)
                        .element()
                        .from(
                                fromX,
                                fromY,
                                fromZ
                        )
                        .to(
                                toX,
                                toY,
                                toZ
                        );

        element.face(face)
                .texture("#frame")
                .uvs(
                        0.0f,
                        0.0f,
                        1.0f,
                        1.0f
                )
                .end();

        element.face(face.getOpposite())
                .texture("#frame")
                .uvs(
                        0.0f,
                        0.0f,
                        1.0f,
                        1.0f
                )
                .end();

        return element.end();
    }

    private void correctionSideModel(
            String name,
            Direction face,
            float fromX, float fromY, float fromZ,
            float toX, float toY, float toZ,
            float minU, float minV, float maxU, float maxV
    ) {
        tankSideModel(
                name,
                face,
                fromX, fromY, fromZ,
                toX, toY, toZ,
                "side",
                minU, minV, maxU, maxV
        );
    }

    private void correctionTopModel(
            String name,
            Direction face,
            float fromX, float fromY, float fromZ,
            float toX, float toY, float toZ,
            float minU, float minV, float maxU, float maxV
    ) {
        BlockModelBuilder model = tankSideModel(
                name,
                face,
                fromX, fromY, fromZ,
                toX, toY, toZ,
                "top",
                minU, minV, maxU, maxV
        );
        if (face == Direction.UP) {
            // Mirror the existing 0.12-model-pixel underside frame return:
            // extend this horizontal rail across the shared boundary toward
            // the inset vertical wall, rather than capping the interior join.
            float lipMinX = fromX, lipMaxX = toX, lipMinZ = fromZ, lipMaxZ = toZ;
            if (toZ - fromZ <= 1.0f) {
                lipMinZ = fromZ < 8.0f ? -0.12f : 16.0f;
                lipMaxZ = fromZ < 8.0f ? 0.0f : 16.12f;
            } else {
                lipMinX = fromX < 8.0f ? -0.12f : 16.0f;
                lipMaxX = fromX < 8.0f ? 0.0f : 16.12f;
            }
            // Adjacent full cells stop at Y=15.8, whereas this rail's underside is
            // Y=15.9. Close that exposed side strip at the rail's inward edge.
            // Keep the original horizontal faces, footprint and corner ownership.
            Direction inward;
            if (toZ - fromZ <= 1.0f) {
                inward = fromZ < 8.0f ? Direction.SOUTH : Direction.NORTH;
                fromZ = toZ = fromZ < 8.0f ? toZ : fromZ;
            } else {
                inward = fromX < 8.0f ? Direction.EAST : Direction.WEST;
                fromX = toX = fromX < 8.0f ? toX : fromX;
            }
            model.element().from(fromX, 15.8f, fromZ).to(toX, toY, toZ)
                    .face(inward).texture("#frame")
                    // Same opaque bevel pixel used by the existing interior joins.
                    .uvs(0.25f, 0.25f, 0.75f, 0.75f).end().end();
            model.element().from(lipMinX, toY, lipMinZ).to(lipMaxX, toY, lipMaxZ)
                    .face(Direction.UP).texture("#frame")
                    .uvs(0.25f, 0.25f, 0.75f, 0.75f).end().end();
        }
    }

    private void correctionCap(
            String name,
            Direction face,
            float fromX, float fromY, float fromZ,
            float toX, float toY, float toZ
    ) {
        tankSideModel(
                name,
                face,
                fromX, fromY, fromZ,
                toX, toY, toZ,
                "frame",
                0.0f, 0.0f, 1.0f, 1.0f
        );
    }

    /**
     * Generates one WEST/EAST top/bottom perimeter run without corner overlap.
     *
     * The middle 14 pixels are always present while this edge is exposed.
     * The NORTH end pixel is present only when there is a Tank to the north,
     * because otherwise the NORTH perimeter strip owns that corner pixel.
     * SOUTH follows the same rule.
     */
    private void tankHorizontalSidePerimeterParts(
            MultiPartBlockStateBuilder builder,
            String namePrefix,
            Direction face,
            BooleanProperty exposedFaceProperty,
            BooleanProperty sideBoundaryProperty,
            float minX,
            float maxX,
            float minY,
            float maxY,
            float minU,
            float maxU
    ) {
        tankPart(
                builder,
                tankSideModel(
                        namePrefix + "_middle",
                        face,
                        minX,
                        minY,
                        1.0f,
                        maxX,
                        maxY,
                        15.0f,
                        "top",
                        minU,
                        1.0f,
                        maxU,
                        15.0f
                ),
                exposedFaceProperty,
                false,
                sideBoundaryProperty,
                false
        );

        tankPart(
                builder,
                tankSideModel(
                        namePrefix + "_north_extension",
                        face,
                        minX,
                        minY,
                        0.0f,
                        maxX,
                        maxY,
                        1.0f,
                        "top",
                        minU,
                        0.0f,
                        maxU,
                        1.0f
                ),
                exposedFaceProperty,
                false,
                sideBoundaryProperty,
                false,
                FoundryTankBlock.NORTH,
                true
        );

        tankPart(
                builder,
                tankSideModel(
                        namePrefix + "_south_extension",
                        face,
                        minX,
                        minY,
                        15.0f,
                        maxX,
                        maxY,
                        16.0f,
                        "top",
                        minU,
                        15.0f,
                        maxU,
                        16.0f
                ),
                exposedFaceProperty,
                false,
                sideBoundaryProperty,
                false,
                FoundryTankBlock.SOUTH,
                true
        );
    }

    private BlockModelBuilder tankPanelModel(
            String name,
            Direction face,
            float fromX,
            float fromY,
            float fromZ,
            float toX,
            float toY,
            float toZ,
            String texture,
            float minU,
            float minV,
            float maxU,
            float maxV
    ) {
        boolean flipSideTextureU =
                shouldFlipTankSideTextureU(
                        face,
                        texture
                );

        float adjustedMinU =
                flipSideTextureU
                        ? maxU
                        : minU;

        float adjustedMaxU =
                flipSideTextureU
                        ? minU
                        : maxU;

        return models().withExistingParent(
                        name,
                        mcLoc("block/block")
                )
                .renderType("translucent")
                .texture(
                        "particle",
                        modLoc("block/foundry_tank_side")
                )
                .texture(
                        "side",
                        modLoc("block/foundry_tank_side")
                )
                .texture(
                        "top",
                        modLoc("block/foundry_tank_top")
                )
                .texture(
                        "glass",
                        modLoc("block/foundry_tank_glass_tint")
                )
                .element()
                .from(
                        fromX,
                        fromY,
                        fromZ
                )
                .to(
                        toX,
                        toY,
                        toZ
                )
                .face(face)
                .texture("#glass")
                .uvs(
                        adjustedMinU,
                        minV,
                        adjustedMaxU,
                        maxV
                )
                .end()
                .end();
    }

    private BlockModelBuilder tankSideModel(
            String name,
            Direction face,
            float fromX,
            float fromY,
            float fromZ,
            float toX,
            float toY,
            float toZ,
            String texture,
            float minU,
            float minV,
            float maxU,
            float maxV
    ) {
        /*
         * Side-frame pieces are thin physical planes that are visible from
         * both outside and inside the Tank. Their UV handedness must be based
         * on the physical plane being generated, not independently on the two
         * face directions.
         *
         * NORTH/EAST were already visually correct in the stable static model:
         * their outward face used the reversed U range and their inward/back
         * face used the normal U range. SOUTH/WEST used the opposite pair,
         * which mirrored the measurement arms on both sides of those planes.
         *
         * Use the known-good pair for every horizontal side plane:
         *   outward face -> reversed U
         *   inward face  -> normal U
         *
         * Top/bottom texture parts do not use this directional side-frame
         * mapping and therefore keep their supplied UV range unchanged.
         */
        boolean sideFrameTexture =
                "side".equals(texture)
                        && face.getAxis().isHorizontal();

        float adjustedMinU =
                sideFrameTexture
                        ? maxU
                        : minU;

        float adjustedMaxU =
                sideFrameTexture
                        ? minU
                        : maxU;

        float oppositeMinU = minU;
        float oppositeMaxU = maxU;

        return models().withExistingParent(
                        name,
                        mcLoc("block/block")
                )
                .renderType(
                        "cutout"
                )
                .texture(
                        "particle",
                        modLoc("block/foundry_tank_side")
                )
                .texture(
                        "side",
                        modLoc("block/foundry_tank_side")
                )
                .texture(
                        "frame",
                        modLoc("block/foundry_tank_frame")
                )
                .texture(
                        "top",
                        modLoc("block/foundry_tank_top")
                )
                .ao(false)
                .element()
                .from(
                        fromX,
                        fromY,
                        fromZ
                )
                .to(
                        toX,
                        toY,
                        toZ
                )
                .face(
                        face
                )
                .texture(
                        sideFrameTexture
                                ? "#frame"
                                : "#" + texture
                )
                .uvs(
                        adjustedMinU,
                        minV,
                        adjustedMaxU,
                        maxV
                )
                .end()
                .face(
                        face.getOpposite()
                )
                .texture(
                        sideFrameTexture
                                ? "#frame"
                                : "#" + texture
                )
                .uvs(
                        oppositeMinU,
                        minV,
                        oppositeMaxU,
                        maxV
                )
                .end()
                .end();
    }

    private boolean shouldFlipTankSideTextureU(
            Direction face,
            String texture
    ) {
        /*
         * Minecraft's baked block-model side faces do not all share the same
         * horizontal UV direction. The old BER submitted its own vertices, so
         * north/east visually matched south/west there.
         *
         * When baking these model parts through JSON/datagen, the exterior
         * north and east side textures need their U range flipped so the
         * measurement/marker line stays on the same physical Tank corner as it
         * did in the dynamic renderer.
         */
        return "side".equals(
                texture
        )
                && (
                face == Direction.NORTH
                        || face == Direction.EAST
        );
    }

    /**
     * The complete top/bottom texture belongs only to a horizontally isolated
     * Tank. Connected horizontal runs expose only their perimeter frames.
     */
    private void tankIsolatedHorizontalPart(
            MultiPartBlockStateBuilder builder,
            ModelFile model,
            BooleanProperty exposedFaceConnection
    ) {
        builder.part()
                .modelFile(model)
                .addModel()
                .condition(exposedFaceConnection, false)
                .condition(FoundryTankBlock.NORTH, false)
                .condition(FoundryTankBlock.EAST, false)
                .condition(FoundryTankBlock.SOUTH, false)
                .condition(FoundryTankBlock.WEST, false)
                .end();
    }

    private void tankPart(
            MultiPartBlockStateBuilder builder,
            ModelFile model,
            BooleanProperty property,
            boolean value
    ) {
        builder.part()
                .modelFile(model)
                .addModel()
                .condition(
                        property,
                        value
                )
                .end();
    }

    private void tankPart(
            MultiPartBlockStateBuilder builder,
            ModelFile model,
            BooleanProperty firstProperty,
            boolean firstValue,
            BooleanProperty secondProperty,
            boolean secondValue
    ) {
        builder.part()
                .modelFile(
                        model
                )
                .addModel()
                .condition(
                        firstProperty,
                        firstValue
                )
                .condition(
                        secondProperty,
                        secondValue
                )
                .end();
    }

    private void tankPart(
            MultiPartBlockStateBuilder builder,
            ModelFile model,
            BooleanProperty firstProperty,
            boolean firstValue,
            BooleanProperty secondProperty,
            boolean secondValue,
            BooleanProperty thirdProperty,
            boolean thirdValue
    ) {
        builder.part()
                .modelFile(
                        model
                )
                .addModel()
                .condition(
                        firstProperty,
                        firstValue
                )
                .condition(
                        secondProperty,
                        secondValue
                )
                .condition(
                        thirdProperty,
                        thirdValue
                )
                .end();
    }

    private void blockWithItem(Block block) {
        simpleBlockWithItem(block, cubeAll(block));
    }

    // =========================
    // LEVER
    // =========================
    private void customLever(Block block, String textureName) {

        ModelFile lever =
                models().withExistingParent(
                                textureName + "_lever",
                                modLoc("block/custom_lever")
                        )
                        .texture("lever",
                                modLoc("block/" + textureName + "_lever"));

        ModelFile leverOn =
                models().withExistingParent(
                                textureName + "_lever_on",
                                modLoc("block/custom_lever_on")
                        )
                        .texture("lever",
                                modLoc("block/" + textureName + "_lever"));

        leverBlockCustom(
                block,
                lever,
                leverOn
        );
        itemModels().withExistingParent(
                textureName + "_lever",
                modLoc("block/custom_lever")
        ).texture(
                "lever",
                modLoc("block/" + textureName + "_lever")
        );
    }

    // fix for rotating UV
    private void leverBlockCustom(Block block,
                            ModelFile lever,
                            ModelFile leverOn) {

        getVariantBuilder(block).forAllStates(state -> {

            Direction facing = state.getValue(LeverBlock.FACING);
            AttachFace face = state.getValue(LeverBlock.FACE);
            boolean powered = state.getValue(LeverBlock.POWERED);

            return ConfiguredModel.builder()
                    .modelFile(powered ? lever : leverOn)
                    .rotationX(
                            face == AttachFace.FLOOR ? 0 :
                                    face == AttachFace.WALL ? 90 :
                                            180
                    )
                    .rotationY(
                            (int)(
                                    face == AttachFace.CEILING
                                            ? facing.toYRot()
                                            : facing.getOpposite().toYRot()
                            )
                    )
                    .uvLock(false)
                    .build();
        });
    }

    // =========================
    // VANILLA-STYLE PRESSURE PLATE
    // =========================
    private void vanillaPressurePlate(
            PressurePlateBlock pressurePlate,
            Block baseBlock
    ) {
        pressurePlateBlock(
                pressurePlate,
                blockTexture(baseBlock)
        );

        itemModels().withExistingParent(
                blockName(pressurePlate),
                modLoc("block/" + blockName(pressurePlate))
        );
    }

    // =========================
    // VANILLA-STYLE TRAP DOOR
    // =========================
    private void vanillaTrapdoor(TrapDoorBlock block, String textureName) {

        ModelFile bottom =
                models().withExistingParent(
                                textureName + "_trapdoor_bottom",
                                mcLoc("block/template_trapdoor_bottom")
                        )
                        .texture(
                                "texture",
                                modLoc("block/" + textureName + "_trapdoor")
                        )
                        .renderType("cutout");

        ModelFile top =
                models().withExistingParent(
                                textureName + "_trapdoor_top",
                                mcLoc("block/template_trapdoor_top")
                        )
                        .texture(
                                "texture",
                                modLoc("block/" + textureName + "_trapdoor")
                        )
                        .renderType("cutout");

        ModelFile open =
                models().withExistingParent(
                                textureName + "_trapdoor_open",
                                mcLoc("block/template_trapdoor_open")
                        )
                        .texture(
                                "texture",
                                modLoc("block/" + textureName + "_trapdoor")
                        )
                        .renderType("cutout");

        trapdoorBlock(
                block,
                bottom,
                top,
                open,
                true
        );

        itemModels().withExistingParent(
                textureName + "_trapdoor",
                modLoc("block/" + textureName + "_trapdoor_bottom")
        );
    }

    // =========================
    // VANILLA-STYLE DOOR
    // =========================
    private void vanillaDoor(DoorBlock block, String textureName) {

        doorBlockWithRenderType(
                block,
                textureName,
                modLoc("block/" + textureName + "_door_bottom"),
                modLoc("block/" + textureName + "_door_top"),
                "cutout"
        );
        simpleItemTexture(textureName + "_door");
    }

    // =========================
    // VANILLA-STYLE CHAINS
    // =========================
    private void vanillaChain(ChainBlock block, String textureName) {

        ModelFile chain =
                models().withExistingParent(
                                textureName + "_chain",
                                mcLoc("block/chain")
                        )
                        .texture(
                                "all",
                                modLoc("block/" + textureName + "_chain")
                        )
                        .renderType("cutout");

        axisBlock(
                block,
                chain,
                chain
        );

        simpleItemTexture(textureName + "_chain");
    }

    // =========================
    // VANILLA-STYLE BARS
    // =========================
    private void vanillaBars(IronBarsBlock block, String textureName) {

        paneBlock(
                block,
                modLoc("block/" + textureName + "_bars"),
                modLoc("block/" + textureName + "_bars")
        );

        itemModels().withExistingParent(
                textureName + "_bars",
                mcLoc("item/generated")
        ).texture(
                "layer0",
                modLoc("block/" + textureName + "_bars")
        );
    }

    // =========================
    // VANILLA-STYLE STAIRS
    // =========================
    private void vanillaStairs(StairBlock stairs, Block baseBlock) {

        String stairsName = blockName(stairs);

        stairsBlock(
                stairs,
                blockTexture(baseBlock)
        );

        itemModels().withExistingParent(
                stairsName,
                modLoc("block/" + stairsName)
        );
    }

    // =========================
    // VANILLA-STYLE SLABS
    // =========================
    private void vanillaSlab(SlabBlock slab, Block baseBlock) {

        String slabName = blockName(slab);
        String baseBlockName = blockName(baseBlock);

        slabBlock(
                slab,
                modLoc("block/" + baseBlockName),
                blockTexture(baseBlock)
        );

        itemModels().withExistingParent(
                slabName,
                modLoc("block/" + slabName)
        );
    }

    private void customFoundryButton(ButtonBlock button, String textureName) {
        String name = blockName(button);

        ModelFile unpressed =
                models().withExistingParent(
                                name,
                                modLoc("block/custom_foundry_button")
                        )
                        .texture("texture", modLoc("block/" + textureName));

        ModelFile pressed =
                models().withExistingParent(
                                name + "_pressed",
                                modLoc("block/custom_foundry_button_pressed")
                        )
                        .texture("texture", modLoc("block/" + textureName));

        getVariantBuilder(button).forAllStates(state -> {
            Direction facing = state.getValue(ButtonBlock.FACING);
            AttachFace face = state.getValue(ButtonBlock.FACE);
            boolean powered = state.getValue(ButtonBlock.POWERED);

            int rotationX = switch (face) {
                case FLOOR -> 0;
                case WALL -> 90;
                case CEILING -> 180;
            };

            int rotationY = (int) (
                    face == AttachFace.CEILING
                            ? facing.toYRot()
                            : facing.getOpposite().toYRot()
            ) % 360;

            return ConfiguredModel.builder()
                    .modelFile(powered ? pressed : unpressed)
                    .rotationX(rotationX)
                    .rotationY(rotationY)
                    .uvLock(false)
                    .build();
        });

        itemModels().withExistingParent(
                name,
                modLoc("block/custom_foundry_button_inventory")
        ).texture("texture", modLoc("block/" + textureName));
    }

    // =========================
    // VANILLA-STYLE BUTTON
    // =========================
    private void vanillaButton(ButtonBlock button, Block baseBlock) {

        buttonBlock(
                button,
                blockTexture(baseBlock)
        );

        itemModels().buttonInventory(
                blockName(button),
                blockTexture(baseBlock)
        );
    }

    // =========================
    // VANILLA-STYLE LADDER
    // =========================
    private void vanillaLadder(
            LadderBlock ladder,
            String textureName
    ) {
        String ladderName = blockName(ladder);

        ModelFile ladderModel =
                models().withExistingParent(
                                ladderName,
                                mcLoc("block/ladder")
                        )
                        .texture(
                                "texture",
                                modLoc("block/" + textureName + "_ladder")
                        )
                        .renderType("cutout");

        horizontalBlock(
                ladder,
                ladderModel
        );

        itemModels().singleTexture(
                ladderName,
                mcLoc("item/generated"),
                "layer0",
                modLoc("block/" + textureName + "_ladder")
        );
    }

    private void copperChainSet(ChainBlock c, ChainBlock e, ChainBlock w, ChainBlock o,
                                ChainBlock wc, ChainBlock we, ChainBlock ww, ChainBlock wo) {
        copperChainPair(c, wc, "copper_chain");
        copperChainPair(e, we, "exposed_copper_chain");
        copperChainPair(w, ww, "weathered_copper_chain");
        copperChainPair(o, wo, "oxidized_copper_chain");
    }

    private void copperChainPair(ChainBlock unwaxed, ChainBlock waxed, String name) {
        ModelFile chain = models().withExistingParent(name, mcLoc("block/chain"))
                .texture("all", modLoc("block/" + name))
                .renderType("cutout");
        axisBlock(unwaxed, chain, chain);
        axisBlock(waxed, chain, chain);
        simpleItemTexture(name);
        itemModels().singleTexture(blockName(waxed), mcLoc("item/generated"), "layer0", modLoc("item/" + name));
    }

    private void copperBarsSet(IronBarsBlock c, IronBarsBlock e, IronBarsBlock w, IronBarsBlock o,
                               IronBarsBlock wc, IronBarsBlock we, IronBarsBlock ww, IronBarsBlock wo) {
        copperBarsPair(c, wc, "copper_bars");
        copperBarsPair(e, we, "exposed_copper_bars");
        copperBarsPair(w, ww, "weathered_copper_bars");
        copperBarsPair(o, wo, "oxidized_copper_bars");
    }

    private void copperBarsPair(IronBarsBlock unwaxed, IronBarsBlock waxed, String textureName) {
        var tex = modLoc("block/" + textureName);
        paneBlockWithRenderType(unwaxed, tex, tex, "cutout");
        paneBlockWithRenderType(waxed, tex, tex, "cutout");
        itemModels().singleTexture(blockName(unwaxed), mcLoc("item/generated"), "layer0", tex);
        itemModels().singleTexture(blockName(waxed), mcLoc("item/generated"), "layer0", tex);
    }

    private void copperLanternSet(LanternBlock c, LanternBlock e, LanternBlock w, LanternBlock o,
                                  LanternBlock wc, LanternBlock we, LanternBlock ww, LanternBlock wo) {
        copperLanternPair(c, wc, "copper_lantern");
        copperLanternPair(e, we, "exposed_copper_lantern");
        copperLanternPair(w, ww, "weathered_copper_lantern");
        copperLanternPair(o, wo, "oxidized_copper_lantern");
    }

    private void vanillaLantern(LanternBlock block, String textureName) {
        ModelFile standing = models().withExistingParent(textureName, mcLoc("block/template_lantern"))
                .texture("lantern", modLoc("block/" + textureName))
                .renderType("cutout");
        ModelFile hanging = models().withExistingParent(textureName + "_hanging", mcLoc("block/template_hanging_lantern"))
                .texture("lantern", modLoc("block/" + textureName))
                .renderType("cutout");
        getVariantBuilder(block).forAllStatesExcept(state ->
                ConfiguredModel.builder().modelFile(state.getValue(LanternBlock.HANGING) ? hanging : standing).build(),
                LanternBlock.WATERLOGGED);
        simpleItemTexture(textureName);
    }

    private void copperLanternPair(LanternBlock unwaxed, LanternBlock waxed, String name) {
        ModelFile standing = models().withExistingParent(name, mcLoc("block/template_lantern"))
                .texture("lantern", modLoc("block/" + name))
                .renderType("cutout");
        ModelFile hanging = models().withExistingParent(name + "_hanging", mcLoc("block/template_hanging_lantern"))
                .texture("lantern", modLoc("block/" + name))
                .renderType("cutout");
        getVariantBuilder(unwaxed).forAllStatesExcept(state ->
                ConfiguredModel.builder().modelFile(state.getValue(LanternBlock.HANGING) ? hanging : standing).build(),
                LanternBlock.WATERLOGGED);
        getVariantBuilder(waxed).forAllStatesExcept(state ->
                ConfiguredModel.builder().modelFile(state.getValue(LanternBlock.HANGING) ? hanging : standing).build(),
                LanternBlock.WATERLOGGED);
        simpleItemTexture(name);
        itemModels().singleTexture(blockName(waxed), mcLoc("item/generated"), "layer0", modLoc("item/" + name));
    }

    private void copperLadderSet(LadderBlock c, LadderBlock e, LadderBlock w, LadderBlock o,
                                 LadderBlock wc, LadderBlock we, LadderBlock ww, LadderBlock wo) {
        copperLadderPair(c, wc, "copper_ladder");
        copperLadderPair(e, we, "exposed_copper_ladder");
        copperLadderPair(w, ww, "weathered_copper_ladder");
        copperLadderPair(o, wo, "oxidized_copper_ladder");
    }

    private void copperLadderPair(LadderBlock unwaxed, LadderBlock waxed, String name) {
        ModelFile model = models().withExistingParent(name, mcLoc("block/ladder"))
                .texture("texture", modLoc("block/" + name))
                .renderType("cutout");
        horizontalBlock(unwaxed, model);
        horizontalBlock(waxed, model);
        var tex = modLoc("block/" + name);
        itemModels().singleTexture(blockName(unwaxed), mcLoc("item/generated"), "layer0", tex);
        itemModels().singleTexture(blockName(waxed), mcLoc("item/generated"), "layer0", tex);
    }

    private void metalBuildingSet(
            String metal, Block baseStorageBlock, Block cutBlock, StairBlock cutStairs, SlabBlock cutSlab,
            DoorBlock door, TrapDoorBlock trapdoor, ChainBlock chain, LanternBlock lantern,
            LadderBlock ladder, ButtonBlock button, LeverBlock lever) {
        blockWithItem(cutBlock);
        vanillaStairs(cutStairs, cutBlock);
        vanillaSlab(cutSlab, cutBlock);
        vanillaDoor(door, metal);
        vanillaTrapdoor(trapdoor, metal);
        vanillaChain(chain, metal);
        vanillaLantern(lantern, metal + "_lantern");
        vanillaLadder(ladder, metal);
        vanillaButton(button, baseStorageBlock);
        customLever(lever, metal);
    }

    // =========================
    // BLOCK NAME HELPER
    // =========================
    private String blockName(Block block) {

        return BuiltInRegistries.BLOCK
                .getKey(block)
                .getPath();
    }

    // =========================
    // HELPER TO GENERATE ITEM MODELS
    // =========================

    private void gemCrystal3d(net.chriskatze.katzencraftmetals.gem.GemType gem) {
        var block = net.chriskatze.katzencraftmetals.gem.ModGems.crystal(gem);
        String name = blockName(block);
        var tex = modLoc("block/" + gem.id() + "_crystal");
        ModelFile m0 = models().withExistingParent(name, modLoc(gem.shape().parentModel()))
                .texture("crystal", tex)
                .renderType("cutout");
        ModelFile m1 = models().withExistingParent(name + "_v1", modLoc(gem.shape().parentModel() + "_v1"))
                .texture("crystal", tex)
                .renderType("cutout");
        ModelFile m2 = models().withExistingParent(name + "_v2", modLoc(gem.shape().parentModel() + "_v2"))
                .texture("crystal", tex)
                .renderType("cutout");
        ModelFile m3 = models().withExistingParent(name + "_v3", modLoc(gem.shape().parentModel() + "_v3"))
                .texture("crystal", tex)
                .renderType("cutout");
        ModelFile m4 = models().withExistingParent(name + "_v4", modLoc(gem.shape().parentModel() + "_v4"))
                .texture("crystal", tex)
                .renderType("cutout");
        ModelFile[] variants = { m0, m1, m2, m3, m4 };

        getVariantBuilder(block).forAllStatesExcept(state -> {
            Direction facing = state.getValue(net.chriskatze.katzencraftmetals.gem.GemCrystalBlock.FACING);
            int variantIdx = state.getValue(net.chriskatze.katzencraftmetals.gem.GemCrystalBlock.VARIANT);
            ModelFile chosen = variants[variantIdx];
            int rotX = switch (facing) {
                case DOWN -> 180;
                case NORTH, SOUTH, EAST, WEST -> 90;
                default -> 0;
            };
            if (facing == Direction.UP || facing == Direction.DOWN) {
                java.util.List<ConfiguredModel> list = new java.util.ArrayList<>(4);
                for (int rotY : new int[] { 0, 90, 180, 270 }) {
                    list.add(ConfiguredModel.builder()
                            .modelFile(chosen)
                            .rotationX(rotX)
                            .rotationY(rotY)
                            .build()[0]);
                }
                return list.toArray(ConfiguredModel[]::new);
            }
            int rotY = switch (facing) {
                case EAST -> 90;
                case SOUTH -> 180;
                case WEST -> 270;
                default -> 0;
            };
            return ConfiguredModel.builder()
                    .modelFile(chosen)
                    .rotationX(rotX)
                    .rotationY(rotY)
                    .build();
        }, net.chriskatze.katzencraftmetals.gem.GemCrystalBlock.WATERLOGGED);
        itemModels().withExistingParent(name, modLoc("block/" + name));
    }

    private void gemFlowerStages(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock flower, String baseName) {
        ModelFile stage0 = models().cross(baseName + "_stage0", modLoc("block/" + baseName + "_stage0")).renderType("cutout");
        ModelFile stage1 = models().cross(baseName + "_stage1", modLoc("block/" + baseName + "_stage1")).renderType("cutout");
        ModelFile stage2Lower = models().cross(baseName + "_stage2", modLoc("block/" + baseName + "_stage2")).renderType("cutout");
        ModelFile stage2Upper = models().cross(baseName + "_stage2_top", modLoc("block/" + baseName + "_stage2_top")).renderType("cutout");
        ModelFile stage3Lower = models().cross(baseName + "_stage3", modLoc("block/" + baseName + "_stage3")).renderType("cutout");
        ModelFile stage3Upper = models().cross(baseName + "_stage3_top", modLoc("block/" + baseName + "_stage3_top")).renderType("cutout");

        getVariantBuilder(flower).forAllStates(state -> {
            int age = state.getValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE);
            var half = state.getValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.HALF);
            ModelFile model;
            if (half == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER) {
                model = age >= net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.MAX_AGE ? stage3Upper : stage2Upper;
            } else {
                model = switch (age) {
                    case 0 -> stage0;
                    case 1 -> stage1;
                    case 2 -> stage2Lower;
                    default -> stage3Lower;
                };
            }
            return ConfiguredModel.builder().modelFile(model).build();
        });
    }

    private void simpleItemTexture(String itemName) {

        itemModels().singleTexture(
                itemName,
                mcLoc("item/generated"),
                "layer0",
                modLoc("item/" + itemName)
        );
    }
}
