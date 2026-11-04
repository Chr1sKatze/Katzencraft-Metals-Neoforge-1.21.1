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
