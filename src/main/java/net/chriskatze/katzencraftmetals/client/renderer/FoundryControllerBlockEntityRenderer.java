package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.chriskatze.katzencraftmetals.block.entity.FoundryControllerBlockEntity;
import net.chriskatze.katzencraftmetals.block.entity.FoundryTankNetwork;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Single renderer for dynamic Foundry visuals.
 *
 * Tank casing and diagonal/concave frame corrections are normal chunk
 * rendering through FoundryTankConnectedFrameModel. This Controller BER owns
 * dynamic liquid and the player-toggled intake hatch visual. Liquid and hatch
 * rendering are additionally clipped against the client's real physical Tank
 * blocks, so a stale Controller snapshot can never draw dynamic geometry in a
 * Tank position that the client has already received as air after a break.
 */
public final class FoundryControllerBlockEntityRenderer
        implements BlockEntityRenderer<FoundryControllerBlockEntity> {

    private static final int VIEW_DISTANCE = 20 * 16;

    private final FoundryControllerTankLiquidRenderer liquidRenderer =
            new FoundryControllerTankLiquidRenderer();

    private final Map<FoundryControllerBlockEntity, CachedBounds> boundsCache =
            new WeakHashMap<>();
    private final Map<BlockPos, BlockState> openHatchScratch =
            new HashMap<>();

    private record CachedBounds(
            FoundryTankNetwork network,
            BlockPos controllerPos,
            AABB bounds
    ) {
    }

    public FoundryControllerBlockEntityRenderer(
            BlockEntityRendererProvider.Context context
    ) {
    }

    @Override
    public void render(
            FoundryControllerBlockEntity controller,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        // LevelRenderer wraps the supplied BER buffers with the Controller's crumbling
        // consumer. These vertices belong to remote tanks, not the mined Controller.
        bufferSource = net.minecraft.client.Minecraft.getInstance().renderBuffers().bufferSource();
        packedOverlay = net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY;
        FoundryTankNetwork network = controller.getOwnedTankNetwork();

        if (network == null || network.getTankPositions().isEmpty()) {
            return;
        }

        Set<BlockPos> physicalStructure =
                getPhysicalClientStructure(
                        controller,
                        network,
                        openHatchScratch
                );

        if (physicalStructure.isEmpty()) {
            openHatchScratch.clear();
            return;
        }

        if(!network.getMoltenContents().isEmpty())FoundryDetachedTankRenderer.markActive(physicalStructure);
        boolean hasLiquid = !network.getMoltenContents().isEmpty();
        boolean controllerLit = controller.getBlockState().hasProperty(FoundryControllerBlock.LIT)
                && controller.getBlockState().getValue(FoundryControllerBlock.LIT);
        liquidRenderer.render(
                controller,
                network,
                physicalStructure,
                partialTick,
                poseStack,
                bufferSource,
                packedOverlay
        );
        if (controllerLit || hasLiquid) {
            float hazeIntensity = controllerLit
                    ? (hasLiquid ? 1.00F : 0.78F)
                    : 0.68F;
            FoundryTankHeatHazeRenderer.enqueue(
                    controller,
                    physicalStructure,
                    hasLiquid ? liquidRenderer.getCachedLayers(controller, controller.getLevel()) : null,
                    hasLiquid ? FoundryTankHeatHazeRenderer.resolveTopMetal(network.getMoltenContents()) : null,
                    hazeIntensity
            );
        }
        // Draw the depth-writing translucent hatch after all liquid behind it.
        if (!openHatchScratch.isEmpty()) {
            renderOpenIntakeHatches(controller.getLevel(), controller.getBlockPos(), physicalStructure,
                    poseStack, bufferSource, packedOverlay, openHatchScratch);
            openHatchScratch.clear();
        }
    }

    /**
     * Draws only actually-open top hatches.
     *
     * We first use the already-filtered physical structure to identify top
     * Tanks, so at most one Tank per x/z column needs another BlockState read.
     * A 4x4x4 vessel therefore checks at most 16 candidates here rather than
     * all 64 Tanks every frame.
     */
    static void renderOpenIntakeHatches(
            Level level,
            BlockPos renderOrigin,
            Set<BlockPos> physicalStructure,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedOverlay
    ) {
        renderOpenIntakeHatches(level, renderOrigin, physicalStructure, poseStack, bufferSource, packedOverlay, null);
    }

    private static void renderOpenIntakeHatches(
            Level level,
            BlockPos renderOrigin,
            Set<BlockPos> physicalStructure,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedOverlay,
            Map<BlockPos, BlockState> openHatchStates
    ) {
        if (level == null) {
            return;
        }

        BlockPos controllerPos = renderOrigin;

        for (BlockPos tankPos : physicalStructure) {
            /*
             * Only a top Tank can own a visible intake hatch. Using the
             * physical set avoids an extra world lookup for the block above.
             */
            if (physicalStructure.contains(tankPos.above())) {
                continue;
            }

            BlockState tankState;
            if (openHatchStates != null) {
                tankState = openHatchStates.get(tankPos);
                if (tankState == null) {
                    continue;
                }
            } else {
                tankState = level.getBlockState(tankPos);
                if (
                        !(tankState.getBlock() instanceof FoundryTankBlock)
                                || !tankState.hasProperty(
                                FoundryTankBlock.HATCH_OPEN
                        )
                                || !tankState.getValue(
                                FoundryTankBlock.HATCH_OPEN
                        )
                ) {
                    continue;
                }
            }

            poseStack.pushPose();

            poseStack.translate(
                    tankPos.getX() - controllerPos.getX(),
                    tankPos.getY() - controllerPos.getY(),
                    tankPos.getZ() - controllerPos.getZ()
            );

            FoundryTankIntakeHatchRenderer.render(
                    level,
                    tankPos,
                    tankState,
                    poseStack.last(),
                    bufferSource,
                    LevelRenderer.getLightColor(
                            level,
                            tankPos
                    ),
                    packedOverlay
            );

            poseStack.popPose();
        }
    }

    private static Set<BlockPos> getPhysicalClientStructure(
            FoundryControllerBlockEntity controller,
            FoundryTankNetwork network
    ) {
        return getPhysicalClientStructure(controller, network, null);
    }

    private static Set<BlockPos> getPhysicalClientStructure(
            FoundryControllerBlockEntity controller,
            FoundryTankNetwork network,
            Map<BlockPos, BlockState> openHatches
    ) {
        if (openHatches != null) {
            openHatches.clear();
        }
        Level level = controller.getLevel();

        if (level == null) {
            return Set.of();
        }

        Set<BlockPos> positions = network.getTankPositions();
        Set<BlockPos> physical = null;

        for (BlockPos tankPos : positions) {
            BlockState state = level.getBlockState(tankPos);
            if (!state.is(ModBlocks.FOUNDRY_TANK.get())) {
                // Keep live block checks. Only allocate a filtered set when a snapshot is stale.
                if (physical == null) physical = new HashSet<>(positions);
                physical.remove(tankPos);
            } else if (openHatches != null
                    && state.hasProperty(FoundryTankBlock.HATCH_OPEN)
                    && state.getValue(FoundryTankBlock.HATCH_OPEN)) {
                openHatches.put(tankPos, state);
            }
        }

        return physical == null ? positions : Set.copyOf(physical);
    }

    @Override
    public boolean shouldRenderOffScreen(
            FoundryControllerBlockEntity controller
    ) {
        return false;
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    @Override
    public AABB getRenderBoundingBox(
            FoundryControllerBlockEntity controller
    ) {
        FoundryTankNetwork network = controller.getOwnedTankNetwork();
        BlockPos controllerPos = controller.getBlockPos();

        if (network == null || network.getTankPositions().isEmpty()) {
            return new AABB(controllerPos);
        }

        CachedBounds cached = boundsCache.get(controller);
        if (cached != null
                && cached.network == network
                && cached.controllerPos.equals(controllerPos)) {
            return cached.bounds;
        }

        Set<BlockPos> structure = network.getTankPositions();

        int minX = controllerPos.getX();
        int minY = controllerPos.getY();
        int minZ = controllerPos.getZ();
        int maxX = minX;
        int maxY = minY;
        int maxZ = minZ;

        for (BlockPos pos : structure) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            minZ = Math.min(minZ, pos.getZ());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
            maxZ = Math.max(maxZ, pos.getZ());
        }

        AABB computed = new AABB(
                minX,
                minY,
                minZ,
                maxX + 1.0D,
                maxY + 18.0D / 16.0D, // Include the custom hatch above the tank.
                maxZ + 1.0D
        );
        boundsCache.put(controller, new CachedBounds(network, controllerPos.immutable(), computed));
        return computed;
    }
}
