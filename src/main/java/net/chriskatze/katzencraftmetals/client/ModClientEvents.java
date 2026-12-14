package net.chriskatze.katzencraftmetals.client;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.entity.ModBlockEntities;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryBasinBlockEntityRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryTableBlockEntityRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryCastingRenderType;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryBasinLightingModel;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryControllerBlockEntityRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryFaucetBlockEntityRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryMetalBlendRenderType;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryMetalEffectPalette;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryIngotTextures;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryFlowingTextures;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryTankSurfaceRenderType;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryTankHeatHazeRenderer;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryTankConnectedFrameModel;
import net.chriskatze.katzencraftmetals.client.renderer.FoundryTankIntakeHatchRenderer;
import net.chriskatze.katzencraftmetals.menu.ModMenuTypes;
import net.chriskatze.katzencraftmetals.screen.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

import java.io.IOException;

import static net.chriskatze.katzencraftmetals.KatzencraftMetalsMod.LOGGER;

@EventBusSubscriber(
        modid = KatzencraftMetalsMod.MODID,
        value = Dist.CLIENT
)
public class ModClientEvents {

    @SubscribeEvent
    public static void onClientSetup(
            FMLClientSetupEvent event
    ) {
        LOGGER.info("Katzencraft Metals client setup");
        LOGGER.info(
                "Minecraft user: {}",
                Minecraft.getInstance().getUser().getName()
        );

        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_TRAPDOOR.get(),
                    RenderType.cutout()
            );

            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_DOOR.get(),
                    RenderType.cutout()
            );

            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_BARS.get(),
                    RenderType.cutout()
            );

            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_CHAIN.get(),
                    RenderType.cutout()
            );

            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_LADDER.get(),
                    RenderType.cutout()
            );

            ItemBlockRenderTypes.setRenderLayer(
                    ModBlocks.STEEL_LANTERN.get(),
                    RenderType.cutout()
            );

            for (var block : java.util.List.of(
                    ModBlocks.COPPER_CHAIN.get(), ModBlocks.EXPOSED_COPPER_CHAIN.get(),
                    ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.OXIDIZED_COPPER_CHAIN.get(),
                    ModBlocks.WAXED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(),
                    ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get(),
                    ModBlocks.COPPER_BARS.get(), ModBlocks.EXPOSED_COPPER_BARS.get(),
                    ModBlocks.WEATHERED_COPPER_BARS.get(), ModBlocks.OXIDIZED_COPPER_BARS.get(),
                    ModBlocks.WAXED_COPPER_BARS.get(), ModBlocks.WAXED_EXPOSED_COPPER_BARS.get(),
                    ModBlocks.WAXED_WEATHERED_COPPER_BARS.get(), ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get(),
                    ModBlocks.COPPER_LANTERN.get(), ModBlocks.EXPOSED_COPPER_LANTERN.get(),
                    ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.OXIDIZED_COPPER_LANTERN.get(),
                    ModBlocks.WAXED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(),
                    ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get(),
                    ModBlocks.COPPER_LADDER.get(), ModBlocks.EXPOSED_COPPER_LADDER.get(),
                    ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.OXIDIZED_COPPER_LADDER.get(),
                    ModBlocks.WAXED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(),
                    ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get(),
                    ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                    ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(),
                    ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                    ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(),
                    ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                    ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(),
                    ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                    ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(),
                    ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                    ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(),
                    ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                    ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(),
                    ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                    ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(),
                    ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                    ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(),
                    ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                    ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(),
                    ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                    ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get()
            )) {
                ItemBlockRenderTypes.setRenderLayer(block, RenderType.cutout());
            }
            for (var block : net.chriskatze.katzencraftmetals.gem.ModGems.allBlocks()) {
                ItemBlockRenderTypes.setRenderLayer(block, RenderType.cutout());
            }
        });
    }

    @SubscribeEvent
    public static void registerEffectPaletteReload(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new FoundryMetalEffectPalette());
        event.registerReloadListener(new FoundryIngotTextures());
        event.registerReloadListener(new FoundryFlowingTextures());
    }

    @SubscribeEvent
    public static void registerShaders(
            RegisterShadersEvent event
    ) throws IOException {
        FoundryMetalBlendRenderType.registerShader(event);
        FoundryTankSurfaceRenderType.registerShader(event);
        FoundryCastingRenderType.registerShader(event);
        FoundryTankHeatHazeRenderer.registerShader(event);
    }

    @SubscribeEvent
    public static void registerAdditionalModels(
            ModelEvent.RegisterAdditional event
    ) {
        FoundryTankConnectedFrameModel.registerAdditionalModels(event);
        FoundryTankIntakeHatchRenderer.registerAdditionalModels(event);
    }

    @SubscribeEvent
    public static void modifyBakingResult(
            ModelEvent.ModifyBakingResult event
    ) {
        FoundryTankConnectedFrameModel.modifyBakingResult(event);
        FoundryBasinLightingModel.modifyBakingResult(event);
    }

    @SubscribeEvent
    public static void registerScreens(
            RegisterMenuScreensEvent event
    ) {
        event.register(ModMenuTypes.FOUNDRY_CONTROL_MENU.get(), FoundryControlScreen::new);
        event.register(
                ModMenuTypes.FUEL_CHAMBER_MENU.get(),
                FuelChamberScreen::new
        );

        event.register(
                ModMenuTypes.FOUNDRY_CONTROLLER_MENU.get(),
                FoundryControllerScreen::new
        );

        event.register(
                ModMenuTypes.FOUNDRY_FAUCET_OUTPUT_MENU.get(),
                FoundryFaucetOutputScreen::new
        );

        event.register(
                ModMenuTypes.KATZENCRAFT_ANVIL_MENU.get(),
                KatzencraftAnvilScreen::new
        );
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(
            EntityRenderersEvent.RegisterRenderers event
    ) {
        event.registerBlockEntityRenderer(ModBlockEntities.FOUNDRY_TABLE.get(), FoundryTableBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(
                ModBlockEntities.FOUNDRY_BASIN.get(),
                FoundryBasinBlockEntityRenderer::new
        );

        event.registerBlockEntityRenderer(
                ModBlockEntities.FOUNDRY_FAUCET.get(),
                FoundryFaucetBlockEntityRenderer::new
        );

        /*
         * One Controller BER owns the complete active Tank vessel. There is no
         * Tank BER registration anymore.
         */
        event.registerBlockEntityRenderer(
                ModBlockEntities.FOUNDRY_CONTROLLER.get(),
                FoundryControllerBlockEntityRenderer::new
        );
    }
}
