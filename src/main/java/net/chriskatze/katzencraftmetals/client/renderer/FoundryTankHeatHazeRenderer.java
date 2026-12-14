package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexSorting;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.config.KatzencraftClientConfig;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.GlStateBackup;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import javax.annotation.Nullable;
import java.io.IOException;
import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Lightweight screen-space heat refraction inside heated or molten-filled Foundry Tanks.
 *
 * <p>Performs at most one scene framebuffer copy and one single batched draw call per frame
 * across all visible hot tanks, tints the furnace haze smoothly per vessel after each
 * tank's topmost molten metal, and avoids per-cell allocations during rendering.</p>
 */
@EventBusSubscriber(modid = KatzencraftMetalsMod.MODID, value = Dist.CLIENT)
public final class FoundryTankHeatHazeRenderer {

    private static final float MAX_VIEW_DISTANCE = 28.0F;
    private static final double MAX_VIEW_DISTANCE_SQ = MAX_VIEW_DISTANCE * MAX_VIEW_DISTANCE;
    private static final float HEAT_INSET = 0.06F / 16.0F;
    private static final float HEAT_MAX = 15.94F / 16.0F;
    private static final float FULL_CELL_CUTOFF = 0.998F;
    private static final double COLOR_LERP_RATE = 2.8D;

    private static final int AXIS_XY = 0;
    private static final int AXIS_ZY = 1;
    private static final int AXIS_XZ = 2;

    private static final List<HeatVolume> PENDING = new ArrayList<>();
    private static final List<HeatVolume> VISIBLE_SCRATCH = new ArrayList<>();
    private static final BlockPos.MutableBlockPos SCRATCH_POS = new BlockPos.MutableBlockPos();
    private static final Map<Object, SmoothedColor> SMOOTHED_COLORS = new WeakHashMap<>();
    private static final GlStateBackup GL_BACKUP = new GlStateBackup();

    private static ShaderInstance shader;
    private static int copyTextureId = 0;
    private static int copyWidth = 0;
    private static int copyHeight = 0;

    private static volatile boolean irisChecked = false;
    private static volatile Object irisApiInstance;
    private static volatile Method irisIsShaderPackInUse;

    private record HeatVolume(
            Object vesselId,
            Set<BlockPos> physicalStructure,
            @Nullable Map<BlockPos, List<FoundryTankRenderedMetalLayer>> renderedLayers,
            @Nullable ResourceLocation topMetal,
            float intensity,
            AABB bounds
    ) {
    }

    private static final class SmoothedColor {
        float r;
        float g;
        float b;
        long lastNanos;

        SmoothedColor(float r, float g, float b, long lastNanos) {
            this.r = r;
            this.g = g;
            this.b = b;
            this.lastNanos = lastNanos;
        }

        void stepToward(float targetR, float targetG, float targetB, long nowNanos) {
            double dt = Math.max(0.0D, Math.min(0.25D, (nowNanos - lastNanos) * 1.0e-9D));
            lastNanos = nowNanos;
            float alpha = (float) (1.0D - Math.exp(-dt * COLOR_LERP_RATE));
            r += (targetR - r) * alpha;
            g += (targetG - g) * alpha;
            b += (targetB - b) * alpha;
        }
    }

    private FoundryTankHeatHazeRenderer() {
    }

    public static void registerShader(RegisterShadersEvent event) throws IOException {
        event.registerShader(new ShaderInstance(
                event.getResourceProvider(),
                ResourceLocation.fromNamespaceAndPath(KatzencraftMetalsMod.MODID, "foundry_tank_heat_haze"),
                DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP
        ), loaded -> shader = loaded);
    }

    @Nullable
    static ResourceLocation resolveTopMetal(@Nullable Map<ResourceLocation, Integer> contents) {
        if (contents == null || contents.isEmpty()) {
            return null;
        }
        for (MoltenMetalDefinition def : ModMoltenMetals.lightestFirst()) {
            if (contents.getOrDefault(def.id(), 0) > 0) {
                return def.id();
            }
        }
        return null;
    }

    public static void enqueue(
            Object vesselId,
            Set<BlockPos> physicalStructure,
            @Nullable Map<BlockPos, List<FoundryTankRenderedMetalLayer>> renderedLayers,
            @Nullable ResourceLocation topMetal,
            float intensity
    ) {
        if (shader == null
                || vesselId == null
                || intensity <= 0.0F
                || physicalStructure.isEmpty()
                || !KatzencraftClientConfig.foundryTankHeatHazeEnabled()
                || KatzencraftClientConfig.foundryTankHeatHazeStrength() <= 0.001F) {
            return;
        }
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : physicalStructure) {
            if (pos.getX() < minX) minX = pos.getX();
            if (pos.getY() < minY) minY = pos.getY();
            if (pos.getZ() < minZ) minZ = pos.getZ();
            if (pos.getX() > maxX) maxX = pos.getX();
            if (pos.getY() > maxY) maxY = pos.getY();
            if (pos.getZ() > maxZ) maxZ = pos.getZ();
        }
        PENDING.add(new HeatVolume(
                vesselId,
                physicalStructure,
                renderedLayers,
                topMetal,
                intensity,
                new AABB(minX, minY, minZ, maxX + 1.0D, maxY + 1.0D, maxZ + 1.0D)
        ));
    }

    @SubscribeEvent
    public static void onClientLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        PENDING.clear();
        VISIBLE_SCRATCH.clear();
        SMOOTHED_COLORS.clear();
    }

    @SubscribeEvent
    public static void onLevelUnload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            PENDING.clear();
            VISIBLE_SCRATCH.clear();
            SMOOTHED_COLORS.clear();
        }
    }

    @SubscribeEvent
    public static void onRenderLevelStage(RenderLevelStageEvent event) {
        RenderLevelStageEvent.Stage stage = event.getStage();
        if (stage == RenderLevelStageEvent.Stage.AFTER_SKY) {
            PENDING.clear();
            return;
        }
        if (stage != RenderLevelStageEvent.Stage.AFTER_LEVEL || PENDING.isEmpty()) {
            return;
        }

        try {
            if (shader == null || !KatzencraftClientConfig.foundryTankHeatHazeEnabled()) {
                return;
            }
            float strengthScale = KatzencraftClientConfig.foundryTankHeatHazeStrength();
            if (strengthScale <= 0.001F) {
                return;
            }

            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.level == null) {
                return;
            }

            Vec3 camera = event.getCamera().getPosition();
            VISIBLE_SCRATCH.clear();
            for (HeatVolume vol : PENDING) {
                if (vol.bounds().distanceToSqr(camera) <= MAX_VIEW_DISTANCE_SQ
                        && event.getFrustum().isVisible(vol.bounds())
                        && hasAnyAirHeadroom(vol)) {
                    VISIBLE_SCRATCH.add(vol);
                }
            }
            if (VISIBLE_SCRATCH.isEmpty()) {
                return;
            }

            BufferBuilder builder = Tesselator.getInstance().begin(
                    VertexFormat.Mode.QUADS,
                    DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP
            );
            long nowNanos = System.nanoTime();
            int totalQuads = 0;
            for (HeatVolume vol : VISIBLE_SCRATCH) {
                int targetHex = FoundryMetalEffectPalette.hazeTint(vol.topMetal());
                float targetR = ((targetHex >> 16) & 0xFF) / 255.0F;
                float targetG = ((targetHex >> 8) & 0xFF) / 255.0F;
                float targetB = (targetHex & 0xFF) / 255.0F;
                SmoothedColor smoothed = SMOOTHED_COLORS.get(vol.vesselId());
                if (smoothed == null) {
                    smoothed = new SmoothedColor(targetR, targetG, targetB, nowNanos);
                    SMOOTHED_COLORS.put(vol.vesselId(), smoothed);
                } else {
                    smoothed.stepToward(targetR, targetG, targetB, nowNanos);
                }
                totalQuads += emitVolumeQuads(builder, vol, camera, smoothed.r, smoothed.g, smoothed.b);
            }

            MeshData mesh = builder.build();
            if (mesh == null) {
                return;
            }
            if (totalQuads == 0) {
                mesh.close();
                return;
            }

            boolean drawn = false;
            RenderTarget mainTarget = minecraft.getMainRenderTarget();
            boolean useRefraction = !isExternalShaderPackActive();
            int prevTex0 = RenderSystem.getShaderTexture(0);

            RenderSystem.backupGlState(GL_BACKUP);
            RenderSystem.backupProjectionMatrix();
            RenderSystem.getModelViewStack().pushMatrix();
            try {
                if (useRefraction) {
                    copyFramebufferColor(mainTarget);
                    RenderSystem.setShaderTexture(0, copyTextureId);
                }

                RenderSystem.setProjectionMatrix(event.getProjectionMatrix(), VertexSorting.DISTANCE_TO_ORIGIN);
                RenderSystem.getModelViewStack().set(event.getModelViewMatrix());
                RenderSystem.applyModelViewMatrix();

                RenderSystem.enableDepthTest();
                RenderSystem.depthMask(false);
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.enableCull();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.setShader(() -> shader);

                float hazeTime = (float) ((minecraft.level.getGameTime()
                        + event.getPartialTick().getGameTimeDeltaPartialTick(false)) * 0.05D);
                shader.safeGetUniform("HazeScreenSize").set((float) mainTarget.width, (float) mainTarget.height);
                shader.safeGetUniform("CameraPos").set(
                        wrapCoord64(camera.x),
                        wrapCoord64(camera.y),
                        wrapCoord64(camera.z)
                );
                shader.safeGetUniform("HazeTime").set(hazeTime);
                shader.safeGetUniform("HazeParams").set(useRefraction ? 1.0F : 0.0F, strengthScale, 0.0F, 0.0F);

                BufferUploader.drawWithShader(mesh);
                drawn = true;
            } finally {
                if (!drawn) {
                    mesh.close();
                }
                RenderSystem.setShaderTexture(0, prevTex0);
                RenderSystem.depthMask(true);
                RenderSystem.disableBlend();
                RenderSystem.getModelViewStack().popMatrix();
                RenderSystem.applyModelViewMatrix();
                RenderSystem.restoreProjectionMatrix();
                RenderSystem.restoreGlState(GL_BACKUP);
            }
        } finally {
            VISIBLE_SCRATCH.clear();
            PENDING.clear();
        }
    }

    private static float wrapCoord64(double value) {
        double mod = value % 64.0D;
        return (float) (mod < 0.0D ? mod + 64.0D : mod);
    }

    private static boolean hasNeighbor(Set<BlockPos> structure, BlockPos pos, int dx, int dy, int dz) {
        SCRATCH_POS.set(pos.getX() + dx, pos.getY() + dy, pos.getZ() + dz);
        return structure.contains(SCRATCH_POS);
    }

    private static boolean hasAnyAirHeadroom(HeatVolume volume) {
        Map<BlockPos, List<FoundryTankRenderedMetalLayer>> layers = volume.renderedLayers();
        if (layers == null || layers.isEmpty()) {
            return true;
        }
        for (BlockPos pos : volume.physicalStructure()) {
            List<FoundryTankRenderedMetalLayer> cellLayers = layers.get(pos);
            if (cellLayers == null || cellLayers.isEmpty()) {
                return true;
            }
            float maxY = 0.0F;
            for (FoundryTankRenderedMetalLayer layer : cellLayers) {
                if (layer.maxY() > maxY) {
                    maxY = layer.maxY();
                }
            }
            if (maxY < FULL_CELL_CUTOFF) {
                return true;
            }
        }
        return false;
    }

    private static void copyFramebufferColor(RenderTarget target) {
        int width = Math.max(1, target.width);
        int height = Math.max(1, target.height);

        GlStateManager._activeTexture(GL13.GL_TEXTURE0);
        if (copyTextureId == 0) {
            copyTextureId = GL11.glGenTextures();
        }
        GlStateManager._bindTexture(copyTextureId);
        if (copyWidth != width || copyHeight != height) {
            GL11.glTexImage2D(
                    GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8,
                    width, height, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null
            );
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            copyWidth = width;
            copyHeight = height;
        }

        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, target.frameBufferId);
        GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, 0, 0, width, height);
    }

    private static float resolveVesselAirBaseY(
            Set<BlockPos> structure,
            @Nullable Map<BlockPos, List<FoundryTankRenderedMetalLayer>> layers,
            double minVesselY
    ) {
        if (layers == null || layers.isEmpty()) {
            return (float) (minVesselY + HEAT_INSET);
        }
        float highestSurfaceY = Float.NEGATIVE_INFINITY;
        for (BlockPos pos : structure) {
            List<FoundryTankRenderedMetalLayer> cellLayers = layers.get(pos);
            if (cellLayers == null || cellLayers.isEmpty()) {
                continue;
            }
            for (FoundryTankRenderedMetalLayer layer : cellLayers) {
                float topY = pos.getY() + layer.maxY();
                if (topY > highestSurfaceY) {
                    highestSurfaceY = topY;
                }
            }
        }
        return highestSurfaceY == Float.NEGATIVE_INFINITY
                ? (float) (minVesselY + HEAT_INSET)
                : highestSurfaceY;
    }

    private static int emitVolumeQuads(
            BufferBuilder builder,
            HeatVolume volume,
            Vec3 camera,
            float hazeR,
            float hazeG,
            float hazeB
    ) {
        Set<BlockPos> structure = volume.physicalStructure();
        Map<BlockPos, List<FoundryTankRenderedMetalLayer>> layers = volume.renderedLayers();
        float intensity = Math.min(1.0F, Math.max(0.0F, volume.intensity()));
        float vesselAirBaseY = resolveVesselAirBaseY(structure, layers, volume.bounds().minY);

        int quads = 0;
        for (BlockPos pos : structure) {
            boolean hasNorth = hasNeighbor(structure, pos, 0, 0, -1);
            boolean hasSouth = hasNeighbor(structure, pos, 0, 0, 1);
            boolean hasWest = hasNeighbor(structure, pos, -1, 0, 0);
            boolean hasEast = hasNeighbor(structure, pos, 1, 0, 0);
            boolean hasAbove = hasNeighbor(structure, pos, 0, 1, 0);
            boolean hasBelow = hasNeighbor(structure, pos, 0, -1, 0);
            if (hasNorth && hasSouth && hasWest && hasEast && hasAbove && hasBelow) {
                continue;
            }

            float cellMaxLiquidY = 0.0F;
            if (layers != null) {
                List<FoundryTankRenderedMetalLayer> cellLayers = layers.get(pos);
                if (cellLayers != null && !cellLayers.isEmpty()) {
                    for (FoundryTankRenderedMetalLayer layer : cellLayers) {
                        if (layer.maxY() > cellMaxLiquidY) {
                            cellMaxLiquidY = layer.maxY();
                        }
                    }
                    if (cellMaxLiquidY >= FULL_CELL_CUTOFF) {
                        continue;
                    }
                }
            }

            float airMinY = (cellMaxLiquidY > 0.0F)
                    ? Math.max(HEAT_INSET, cellMaxLiquidY)
                    : (hasBelow ? 0.0F : HEAT_INSET);
            float airMaxY = hasAbove ? 1.0F : HEAT_MAX;
            if (airMaxY - airMinY <= 0.002F) {
                continue;
            }

            float x0 = (float) (pos.getX() - camera.x + (hasWest ? 0.0D : HEAT_INSET));
            float x1 = (float) (pos.getX() - camera.x + (hasEast ? 1.0D : HEAT_MAX));
            float y0 = (float) (pos.getY() - camera.y + airMinY);
            float y1 = (float) (pos.getY() - camera.y + airMaxY);
            float z0 = (float) (pos.getZ() - camera.z + (hasNorth ? 0.0D : HEAT_INSET));
            float z1 = (float) (pos.getZ() - camera.z + (hasSouth ? 1.0D : HEAT_MAX));

            int hBottom = Math.round(Math.max(0.0F, Math.min(1.0F, (pos.getY() + airMinY - vesselAirBaseY) / 4.0F)) * 32767.0F);
            int hTop = Math.round(Math.max(0.0F, Math.min(1.0F, (pos.getY() + airMaxY - vesselAirBaseY) / 4.0F)) * 32767.0F);
            int topFlag = hasAbove ? 0 : 8;
            int bottomFlag = (!hasBelow && cellMaxLiquidY <= 0.0F) ? 4 : 0;

            if (!hasNorth) {
                int mask = (hasEast ? 0 : 1) | (hasWest ? 0 : 2) | bottomFlag | topFlag | (AXIS_XY << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hBottom, hTop,
                        x1, y0, z0, 0.0F, 0.0F,
                        x0, y0, z0, 1.0F, 0.0F,
                        x0, y1, z0, 1.0F, 1.0F,
                        x1, y1, z0, 0.0F, 1.0F);
                quads++;
            }
            if (!hasSouth) {
                int mask = (hasWest ? 0 : 1) | (hasEast ? 0 : 2) | bottomFlag | topFlag | (AXIS_XY << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hBottom, hTop,
                        x0, y0, z1, 0.0F, 0.0F,
                        x1, y0, z1, 1.0F, 0.0F,
                        x1, y1, z1, 1.0F, 1.0F,
                        x0, y1, z1, 0.0F, 1.0F);
                quads++;
            }
            if (!hasWest) {
                int mask = (hasNorth ? 0 : 1) | (hasSouth ? 0 : 2) | bottomFlag | topFlag | (AXIS_ZY << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hBottom, hTop,
                        x0, y0, z0, 0.0F, 0.0F,
                        x0, y0, z1, 1.0F, 0.0F,
                        x0, y1, z1, 1.0F, 1.0F,
                        x0, y1, z0, 0.0F, 1.0F);
                quads++;
            }
            if (!hasEast) {
                int mask = (hasSouth ? 0 : 1) | (hasNorth ? 0 : 2) | bottomFlag | topFlag | (AXIS_ZY << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hBottom, hTop,
                        x1, y0, z1, 0.0F, 0.0F,
                        x1, y0, z0, 1.0F, 0.0F,
                        x1, y1, z0, 1.0F, 1.0F,
                        x1, y1, z1, 0.0F, 1.0F);
                quads++;
            }
            if (!hasAbove) {
                int mask = (hasWest ? 0 : 1) | (hasEast ? 0 : 2) | (hasNorth ? 0 : 4) | (hasSouth ? 0 : 8) | (AXIS_XZ << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hTop, hTop,
                        x0, y1, z0, 0.0F, 0.0F,
                        x0, y1, z1, 0.0F, 1.0F,
                        x1, y1, z1, 1.0F, 1.0F,
                        x1, y1, z0, 1.0F, 0.0F);
                quads++;
            }
            if (!hasBelow && cellMaxLiquidY <= 0.0F) {
                int mask = (hasWest ? 0 : 1) | (hasEast ? 0 : 2) | (hasNorth ? 0 : 4) | (hasSouth ? 0 : 8) | (AXIS_XZ << 4);
                addQuad(builder, mask, hazeR, hazeG, hazeB, intensity, hBottom, hBottom,
                        x0, y0, z0, 0.0F, 0.0F,
                        x1, y0, z0, 1.0F, 0.0F,
                        x1, y0, z1, 1.0F, 1.0F,
                        x0, y0, z1, 0.0F, 1.0F);
                quads++;
            }
        }
        return quads;
    }

    private static void addQuad(
            BufferBuilder builder,
            int packedMeta,
            float r,
            float g,
            float b,
            float intensity,
            int hBottom,
            int hTop,
            float x0, float y0, float z0, float u0, float v0,
            float x1, float y1, float z1, float u1, float v1,
            float x2, float y2, float z2, float u2, float v2,
            float x3, float y3, float z3, float u3, float v3
    ) {
        builder.addVertex(x0, y0, z0).setColor(r, g, b, intensity).setUv(u0, v0).setUv2(packedMeta, v0 > 0.5F ? hTop : hBottom);
        builder.addVertex(x1, y1, z1).setColor(r, g, b, intensity).setUv(u1, v1).setUv2(packedMeta, v1 > 0.5F ? hTop : hBottom);
        builder.addVertex(x2, y2, z2).setColor(r, g, b, intensity).setUv(u2, v2).setUv2(packedMeta, v2 > 0.5F ? hTop : hBottom);
        builder.addVertex(x3, y3, z3).setColor(r, g, b, intensity).setUv(u3, v3).setUv2(packedMeta, v3 > 0.5F ? hTop : hBottom);
    }

    private static boolean isExternalShaderPackActive() {
        if (!irisChecked) {
            irisChecked = true;
            try {
                Class<?> apiClass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                irisApiInstance = apiClass.getMethod("getInstance").invoke(null);
                irisIsShaderPackInUse = apiClass.getMethod("isShaderPackInUse");
            } catch (Throwable ignored) {
                irisApiInstance = null;
                irisIsShaderPackInUse = null;
            }
        }
        if (irisApiInstance != null && irisIsShaderPackInUse != null) {
            try {
                return Boolean.TRUE.equals(irisIsShaderPackInUse.invoke(irisApiInstance));
            } catch (Throwable ignored) {
                return false;
            }
        }
        return false;
    }
}
