package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.chriskatze.katzencraftmetals.block.entity.FoundryFaucetBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.Map;

public class FoundryFaucetBlockEntityRenderer
        implements BlockEntityRenderer<FoundryFaucetBlockEntity> {

    private final Map<FoundryFaucetBlockEntity, FoundryFaucetStreamRenderState>
            streamRenderStates =
            FoundryFaucetStreamAnimation.visualStates();

    private final FoundryFaucetPourParticleEffects particleEffects =
            new FoundryFaucetPourParticleEffects();

    public FoundryFaucetBlockEntityRenderer(
            BlockEntityRendererProvider.Context context
    ) {
    }

    @Override
    public void render(
            FoundryFaucetBlockEntity faucet,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (faucet.getLevel() == null) {
            return;
        }

        /*
         * Restore the old translucent black entrance shadow.
         *
         * This must happen BEFORE the stream renderer's idle early-return:
         * an idle Faucet is exactly when the entrance is supposed to appear
         * closed/dark.
         *
         * The Faucet already owns this BER, so there is no Tank-BE renderer and
         * no per-Tank face scan involved.
         */
        FoundryTankFaucetOverlayRenderer.renderForFaucet(
                faucet,
                partialTick,
                poseStack,
                bufferSource,
                packedOverlay
        );

        if (!faucet.isPouring() && faucet.getStreamAnimationStep() <= 0 && !streamRenderStates.containsKey(faucet)) {
            return;
        }

        float animationProgress =
                FoundryFaucetStreamAnimation
                        .updateAndGetAnimationProgress(
                                faucet,
                                partialTick,
                                streamRenderStates
                        );

        FoundryFaucetStreamRenderState renderState =
                streamRenderStates.get(
                        faucet
                );

        boolean pouring =
                faucet.isPouring();

        float shutdownProgress =
                pouring
                        ? 0.0f
                        : animationProgress;

        if (
                !pouring
                        && shutdownProgress >= 0.9999f
        ) {
            if (faucet.getStreamAnimationStep() <= 0) {
                streamRenderStates.remove(
                        faucet
                );
            }

            return;
        }

        FoundryFaucetRenderContext context =
                FoundryFaucetRenderContext.create(
                        faucet,
                        partialTick
                );

        if (context == null) {
            return;
        }

        FoundryFaucetDripStyle dripStyle =
                renderState != null
                        ? renderState.dripStyle
                        : FoundryFaucetDripStyle.HORIZONTAL_ONLY;

        float shutdownStartProgress =
                renderState != null
                        ? renderState.drainStartProgress
                        : 0.0f;

        BlockState faucetState = faucet.getBlockState();
        if (!faucetState.hasProperty(FoundryFaucetBlock.FACING)) {
            return;
        }

        Direction facing = faucetState.getValue(FoundryFaucetBlock.FACING);
        boolean bottomMounted = facing == Direction.DOWN;
        Direction downRotation = bottomMounted && faucetState.hasProperty(FoundryFaucetBlock.DOWN_ROTATION)
                ? faucetState.getValue(FoundryFaucetBlock.DOWN_ROTATION)
                : Direction.NORTH;
        FoundryFaucetStreamGeometry geometry = bottomMounted
                ? FoundryFaucetStreamGeometry.resolveDown(
                        pouring,
                        animationProgress,
                        shutdownStartProgress,
                        context.basinSurfaceY()
                )
                : FoundryFaucetStreamGeometry.resolve(
                        pouring,
                        animationProgress,
                        shutdownStartProgress,
                        context.basinSurfaceY()
                );

        MoltenIronAnimation.Frame animationFrame =
                MoltenIronAnimation.getFrame(
                        faucet.getLevel().getGameTime()
                );

        VertexConsumer consumer =
                bufferSource.getBuffer(
                        RenderType.entityTranslucent(
                                FoundryFlowingTextures.get(context.metal())
                        )
                );

        if (context.tableMold() != null) {
            consumer = new FoundryFaucetTableStreamClip(consumer, faucet.getBlockPos(),
                    facing, context.tableMold(), downRotation);
        }
        poseStack.pushPose();

        if (bottomMounted) FoundryFaucetRenderTransform.rotateDownAssembly(poseStack, downRotation);
        FoundryFaucetRenderTransform.rotateForFacing(
                poseStack,
                facing
        );

        FoundryFaucetStreamRenderer.render(
                consumer,
                poseStack.last(),
                geometry,
                dripStyle,
                context.dripDisappearY(),
                packedOverlay,
                animationFrame.minV(),
                animationFrame.maxV(),
                255
        );

        poseStack.popPose();

        particleEffects.spawnWhilePouring(
                faucet,
                context,
                animationProgress
        );
    }

    @Override
    public AABB getRenderBoundingBox(
            FoundryFaucetBlockEntity faucet
    ) {
        BlockPos faucetPos =
                faucet.getBlockPos();

        BlockPos tankPos =
                getAttachedTankPositionForBounds(
                        faucet,
                        faucetPos
                );

        int minX =
                Math.min(
                        faucetPos.getX(),
                        tankPos.getX()
                );

        int maxX =
                Math.max(
                        faucetPos.getX(),
                        tankPos.getX()
                );

        int minZ =
                Math.min(
                        faucetPos.getZ(),
                        tankPos.getZ()
                );

        int maxZ =
                Math.max(
                        faucetPos.getZ(),
                        tankPos.getZ()
                );

        int maxY =
                Math.max(
                        faucetPos.getY(),
                        tankPos.getY()
                );

        return new AABB(
                minX,
                faucetPos.getY()
                        - FoundryFaucetBlockEntity.MAX_BASIN_DISTANCE,
                minZ,
                maxX + 1.0,
                maxY + 1.0,
                maxZ + 1.0
        );
    }

    /**
     * Include the attached Tank face in this BER's render bounds because the
     * entrance shadow is rendered one block behind the Faucet.
     */
    private static BlockPos getAttachedTankPositionForBounds(
            FoundryFaucetBlockEntity faucet,
            BlockPos faucetPos
    ) {
        BlockState state =
                faucet.getBlockState();

        if (!state.hasProperty(FoundryFaucetBlock.FACING)) {
            return faucetPos;
        }

        Direction facing =
                state.getValue(
                        FoundryFaucetBlock.FACING
                );

        return faucetPos.relative(
                facing.getOpposite()
        );
    }

    /**
     * Render Faucets in LevelRenderer's globalBlockEntities pass (after chunk-section BERs).
     *
     * FoundryControllerBlockEntityRenderer renders molten tank liquid during the chunk-section
     * pass (shouldRenderOffScreen == false). Because FoundryTankFaucetOverlayRenderer draws the
     * depth-writing translucent faucet entrance behind the faucet, drawing the Faucet afterwards
     * ensures the tank liquid inside is rendered before the translucent entrance overlay rather than
     * being depth-occluded when looking through the opening.
     */
    @Override
    public boolean shouldRenderOffScreen(
            FoundryFaucetBlockEntity faucet
    ) {
        return true;
    }
}
