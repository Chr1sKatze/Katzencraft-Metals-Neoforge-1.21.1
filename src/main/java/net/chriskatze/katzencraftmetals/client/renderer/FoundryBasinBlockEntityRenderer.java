package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.chriskatze.katzencraftmetals.block.entity.FoundryBasinBlockEntity;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public class FoundryBasinBlockEntityRenderer
        implements BlockEntityRenderer<FoundryBasinBlockEntity> {

    private static final float MOLTEN_FRAME_SIZE = 16.0f;
    private static final float COOLED_TEXTURE_SIZE = 16.0f;

    private static final float COOLED_OVERLAY_OFFSET =
            0.0005f;

    private static final float MIN_X =
            FoundryBasinRenderGeometry.WALL_MIN;

    private static final float MAX_X =
            FoundryBasinRenderGeometry.WALL_MAX;

    private static final float MIN_Z =
            FoundryBasinRenderGeometry.WALL_MIN;

    private static final float MAX_Z =
            FoundryBasinRenderGeometry.WALL_MAX;

    private static final float MIN_Y =
            FoundryBasinRenderGeometry.FLOOR;

    public FoundryBasinBlockEntityRenderer(
            BlockEntityRendererProvider.Context context
    ) {
    }

    @Override
    public boolean shouldRender(
            FoundryBasinBlockEntity basin,
            Vec3 cameraPosition
    ) {
        // The contents belong to the chunk-rendered basin. Let visible-section
        // selection and the normal block-sized frustum bounds control visibility,
        // without the additional default 64-block block-entity distance cutoff.
        return true;
    }

    @Override
    public void render(
            FoundryBasinBlockEntity basin,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedLight,
            int packedOverlay
    ) {
        if (basin.getLevel() == null) {
            return;
        }

        if (FoundryBasinWaterRenderer.render(basin, poseStack, bufferSource, packedLight, packedOverlay)) return;

        MoltenMetalDefinition metal =
                ModMoltenMetals.get(
                                basin.getStoredMetal()
                        )
                        .orElse(null);

        if (metal == null) {
            return;
        }

        float displayedMoltenAmount =
                FoundryBasinFillSmoother
                        .getDisplayedMoltenAmount(
                                basin,
                                partialTick
                        );

        if (displayedMoltenAmount <= 0.0f) {
            return;
        }

        float fillPercentage =
                Mth.clamp(
                        displayedMoltenAmount
                                / FoundryBasinBlockEntity
                                .REQUIRED_MOLTEN_AMOUNT,
                        0.0f,
                        1.0f
                );

        float surfaceY =
                FoundryBasinRenderGeometry.surface(fillPercentage);

        float coolingBlend;

        if (basin.isCooled()) {
            coolingBlend = 1.0f;
        } else if (basin.isFull()) {
            coolingBlend =
                    Mth.clamp(
                            (
                                    basin.getCoolingProgress()
                                            + partialTick
                            )
                                    / Math.max(1, basin.getCoolingDuration()),
                            0.0f,
                            1.0f
                    );
        } else {
            coolingBlend = 0.0f;
        }

        coolingBlend =
                coolingBlend
                        * coolingBlend
                        * (3.0f - 2.0f * coolingBlend);

        MoltenIronAnimation.Frame animationFrame =
                MoltenIronAnimation.getFrame(
                        basin.getLevel()
                                .getGameTime()
                );

        poseStack.pushPose();

        PoseStack.Pose pose =
                poseStack.last();

        if (!basin.isCooled()) {
            VertexConsumer moltenConsumer =
                    bufferSource.getBuffer(
                            RenderType.entityTranslucent(
                                    metal.animatedTexture()
                            )
                    );

            renderMetalVolume(
                    moltenConsumer,
                    pose,
                    surfaceY,
                    MOLTEN_FRAME_SIZE,
                    animationFrame.minV(),
                    animationFrame.maxV(),
                    LightTexture.FULL_BRIGHT,
                    packedOverlay,
                    1.0f,
                    0.0f,
                    false
            );
        }

        if (coolingBlend > 0.001f) {
            VertexConsumer cooledConsumer =
                    bufferSource.getBuffer(
                            RenderType.entityTranslucent(metal.cooledTexture())
                    );

            renderMetalVolume(
                    cooledConsumer,
                    pose,
                    surfaceY,
                    COOLED_TEXTURE_SIZE,
                    0.0f,
                    1.0f,
                    packedLight,
                    packedOverlay,
                    coolingBlend,
                    COOLED_OVERLAY_OFFSET,
                    true
            );
        }

        poseStack.popPose();
    }

    private static void renderMetalVolume(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float surfaceY,
            float textureSize,
            float frameMinV,
            float frameMaxV,
            int packedLight,
            int packedOverlay,
            float alpha,
            float geometryOffset,
            boolean mapFullTexture
    ) {
        float minX =
                MIN_X - geometryOffset;

        float maxX =
                MAX_X + geometryOffset;

        float minZ =
                MIN_Z - geometryOffset;

        float maxZ =
                MAX_Z + geometryOffset;

        float minY =
                MIN_Y;

        float topY =
                surfaceY + geometryOffset;

        float uvScale =
                16.0f / textureSize;

        /*
         * Molten sheets keep their physical-size UV mapping so the animated
         * pattern remains seamless and proportionate while the fill level
         * changes.
         *
         * A cooled cast represents a solid metal block. It must map the
         * complete 16x16 block texture across each visible face. Using the
         * physical 11.9-pixel Basin interior as the UV width sampled only
         * part of the source texture and made both Iron and Copper pixels look
         * enlarged.
         */
        float widthUv =
                mapFullTexture
                        ? 1.0f
                        : (MAX_X - MIN_X) * uvScale;

        float depthUv =
                mapFullTexture
                        ? 1.0f
                        : (MAX_Z - MIN_Z) * uvScale;

        float liquidHeightUv =
                mapFullTexture
                        ? 1.0f
                        : (surfaceY - MIN_Y) * uvScale;

        float sideTopV =
                1.0f - liquidHeightUv;

        // TOP
        addVertex(
                consumer, pose,
                minX, topY, minZ,
                0.0f, 0.0f,
                0.0f, 1.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, topY, maxZ,
                0.0f, depthUv,
                0.0f, 1.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, maxZ,
                widthUv, depthUv,
                0.0f, 1.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, minZ,
                widthUv, 0.0f,
                0.0f, 1.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        // NORTH
        addVertex(
                consumer, pose,
                minX, minY, minZ,
                0.0f, 1.0f,
                0.0f, 0.0f, -1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, minY, minZ,
                widthUv, 1.0f,
                0.0f, 0.0f, -1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, minZ,
                widthUv, sideTopV,
                0.0f, 0.0f, -1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, topY, minZ,
                0.0f, sideTopV,
                0.0f, 0.0f, -1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        // SOUTH
        addVertex(
                consumer, pose,
                maxX, minY, maxZ,
                0.0f, 1.0f,
                0.0f, 0.0f, 1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, minY, maxZ,
                widthUv, 1.0f,
                0.0f, 0.0f, 1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, topY, maxZ,
                widthUv, sideTopV,
                0.0f, 0.0f, 1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, maxZ,
                0.0f, sideTopV,
                0.0f, 0.0f, 1.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        // WEST
        addVertex(
                consumer, pose,
                minX, minY, maxZ,
                0.0f, 1.0f,
                -1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, minY, minZ,
                depthUv, 1.0f,
                -1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, topY, minZ,
                depthUv, sideTopV,
                -1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                minX, topY, maxZ,
                0.0f, sideTopV,
                -1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        // EAST
        addVertex(
                consumer, pose,
                maxX, minY, minZ,
                0.0f, 1.0f,
                1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, minY, maxZ,
                depthUv, 1.0f,
                1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, maxZ,
                depthUv, sideTopV,
                1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );

        addVertex(
                consumer, pose,
                maxX, topY, minZ,
                0.0f, sideTopV,
                1.0f, 0.0f, 0.0f,
                packedLight, packedOverlay,
                frameMinV, frameMaxV, alpha
        );
    }

    private static void addVertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x,
            float y,
            float z,
            float u,
            float localV,
            float normalX,
            float normalY,
            float normalZ,
            int packedLight,
            int packedOverlay,
            float frameMinV,
            float frameMaxV,
            float alpha
    ) {
        float textureV =
                Mth.lerp(
                        localV,
                        frameMinV,
                        frameMaxV
                );

        int alphaValue =
                Mth.clamp(
                        Math.round(
                                alpha * 255.0f
                        ),
                        0,
                        255
                );

        consumer.addVertex(
                        pose.pose(),
                        x,
                        y,
                        z
                )
                .setColor(
                        255,
                        255,
                        255,
                        alphaValue
                )
                .setUv(
                        u,
                        textureV
                )
                .setOverlay(
                        packedOverlay
                )
                .setLight(
                        packedLight
                )
                .setNormal(
                        pose,
                        normalX,
                        normalY,
                        normalZ
                );
    }
}
