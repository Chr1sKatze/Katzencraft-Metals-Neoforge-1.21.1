package net.chriskatze.katzencraftmetals.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.chriskatze.katzencraftmetals.block.entity.FoundryControllerBlockEntity;
import net.chriskatze.katzencraftmetals.block.entity.FoundryTankNetwork;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.LIQUID_EPSILON;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.LIQUID_INSET;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.LIQUID_SIDE_INSET;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.LIQUID_SIDE_MAX;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.LIQUID_MAX_INSET;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.PIXEL;

/**
 * Renders all molten Tank volume once from the Controller.
 *
 * The renderer consumes only the Controller's cached structure and synchronized
 * pooled metal amounts. It never discovers a Tank network while rendering.
 */
final class FoundryControllerTankLiquidRenderer {

    /*
     * Visual-only boundary treatment between two different molten metals.
     *
     * The actual stored volumes remain perfectly flat and exact. The renderer
     * changes only the visible side boundary. At any point either the lower
     * metal pushes upward OR the upper metal pushes downward, never both.
     * This keeps one continuous wavy boundary and prevents detached strips.
     */
    private static final int INTERFACE_SEGMENTS_PER_BLOCK = 8;
    private static final float INTERFACE_MAX_WAVE_AMPLITUDE = 1.35f * PIXEL;
    private static final float INTERFACE_MIN_WAVE_AMPLITUDE = 0.05f * PIXEL;

    /*
     * Real shader blur width around the moving wavy contact line.
     *
     * The normal side faces are carved away by the complete shader band extent,
     * so this blur has no coplanar geometry underneath it.
     */
    private static final float INTERFACE_SHADER_BLUR_HALF_WIDTH =
            0.35f * PIXEL;

    /*
     * Two broad world-space waves are combined. Their long wavelengths prevent
     * the interface from looking noisy or like a separate wave per Tank block.
     */
    private static final double INTERFACE_PRIMARY_WAVELENGTH = 5.00D;
    private static final double INTERFACE_SECONDARY_WAVELENGTH = 3.25D;
    private static final double INTERFACE_PRIMARY_SPEED = 0.88D;
    private static final double INTERFACE_SECONDARY_SPEED = -0.50D;
    private static final ResourceLocation FRAME_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/block/foundry_tank_frame.png");

    private final FoundryControllerLiquidSmoother smoother =
            new FoundryControllerLiquidSmoother();

    private final FoundryControllerSurfaceEffectsRenderer surfaceEffects =
            new FoundryControllerSurfaceEffectsRenderer();

    private final FoundryTankJunctionMaterial junctionScratch = new FoundryTankJunctionMaterial();
    private final FoundryTankSurfaceRenderer.SideConsumer sideGlowScratch = new FoundryTankSurfaceRenderer.SideConsumer();
    private final BlockPos.MutableBlockPos scratchPos = new BlockPos.MutableBlockPos();

    // A BER is shared by Controllers. Never share one vessel's layout with another.
    private final Map<Object, LayerCache> layerCaches = new java.util.WeakHashMap<>();
    private java.lang.ref.WeakReference<Object> cacheWorld = new java.lang.ref.WeakReference<>(null);

    LayerCache cachedLayers(Object identity, Object world, Set<BlockPos> structure,
                            Map<ResourceLocation, Float> displayedAmounts) {
        if (cacheWorld.get() != world) {
            layerCaches.clear();
            cacheWorld = new java.lang.ref.WeakReference<>(world);
        }
        LayerCache cache = layerCaches.computeIfAbsent(identity, ignored -> new LayerCache());
        cache.update(structure, displayedAmounts);
        return cache;
    }

    @javax.annotation.Nullable
    Map<BlockPos, List<FoundryTankRenderedMetalLayer>> getCachedLayers(Object identity, Object world) {
        if (cacheWorld.get() != world) {
            return null;
        }
        LayerCache cache = layerCaches.get(identity);
        return cache == null ? null : cache.layers;
    }

    /** Cache only deterministic layout data, keyed by the exact SMOOTHED amounts.
     * Texture frames, waves, partial ticks, colors/light and hotspots stay live.
     */
    static final class LayerCache {
        private Set<BlockPos> structure = Set.of();
        private Map<ResourceLocation, Float> amounts = Map.of();
        Map<BlockPos, List<FoundryTankRenderedMetalLayer>> layers = Map.of();
        final Map<Integer, Integer> surfaceCounts = new LinkedHashMap<>();
        final Map<BlockPos, Cell> cells = new LinkedHashMap<>();
        private final Map<BlockPos, Bounds> bounds = new LinkedHashMap<>();
        final List<FoundryTankJunctionMaterial.Face> junctionFrames = new ArrayList<>();
        final Map<MoltenMetalDefinition, List<LayerJob>> layersByMetal = new LinkedHashMap<>();
        final Map<MetalPair, List<InterfaceJob>> interfacesByPair = new LinkedHashMap<>();
        private long waveOriginLong;
        private boolean hasWaveOrigin;
        private final Map<MetalPair, WavePhases> wavePhases = new LinkedHashMap<>();

        WavePhases wavePhases(BlockPos origin, MetalPair pair) {
            long originLong = origin.asLong();
            if (!hasWaveOrigin || waveOriginLong != originLong) {
                waveOriginLong = originLong;
                hasWaveOrigin = true;
                wavePhases.clear();
            }
            return wavePhases.computeIfAbsent(pair, key -> {
                long seed = createInterfaceSeed(origin, key.lower().id(), key.upper().id());
                return new WavePhases(
                        unit(mix64(seed ^ 0x9E3779B97F4A7C15L)) * Math.PI * 2.0D,
                        unit(mix64(seed ^ 0xC2B2AE3D27D4EB4FL)) * Math.PI * 2.0D
                );
            });
        }

        void update(Set<BlockPos> currentStructure, Map<ResourceLocation, Float> currentAmounts) {
            boolean changedStructure = !structure.equals(currentStructure);
            if (!changedStructure && amounts.equals(currentAmounts)) return;
            if (changedStructure) {
                structure = Set.copyOf(currentStructure);
                surfaceCounts.clear();
                bounds.clear();
                for (BlockPos pos : currentStructure) {
                    surfaceCounts.merge(pos.getY(), 1, Integer::sum);
                    bounds.put(pos, new Bounds(currentStructure.contains(pos.west()) ? 0 : LIQUID_SIDE_INSET,
                            currentStructure.contains(pos.east()) ? 1 : LIQUID_SIDE_MAX,
                            currentStructure.contains(pos.north()) ? 0 : LIQUID_SIDE_INSET,
                            currentStructure.contains(pos.south()) ? 1 : LIQUID_SIDE_MAX));
                }
            }
            amounts = Map.copyOf(currentAmounts);
            var byY = distributeAcrossHorizontalLevels(currentStructure, currentAmounts);
            var next = new LinkedHashMap<BlockPos, List<FoundryTankRenderedMetalLayer>>();
            for (BlockPos pos : currentStructure) next.put(pos, createRenderedLayers(pos, currentStructure, byY));
            layers = new LayerMap(next, bounds);
            cells.clear();
            for (var entry : next.entrySet()) {
                BlockPos pos = entry.getKey();
                Bounds footprint = bounds.get(pos);
                float minX = footprint.minX(), maxX = footprint.maxX(), minZ = footprint.minZ(), maxZ = footprint.maxZ();
                var geometry = new ArrayList<FoundryTankLiquidGeometry>();
                var routes = new ArrayList<FoundryTankJunctionMaterial.Route>();
                for (var layer : entry.getValue()) {
                    geometry.add(new FoundryTankLiquidGeometry(minX, maxX,
                            layer.minY(), layer.maxY(), minZ, maxZ, layer.renderTop(), layer.renderBottom()));
                    routes.add(FoundryTankJunctionMaterial.route(pos, layer, layers));
                }
                int edgeMask = FoundryTankSurfaceRenderer.edgeMask(pos, currentStructure);
                int exteriorSideMask = 0;
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    if (!currentStructure.contains(pos.relative(side))) {
                        exteriorSideMask |= 1 << side.get2DDataValue();
                    }
                }
                cells.put(pos, new Cell(minX, maxX, minZ, maxZ, edgeMask, exteriorSideMask, List.copyOf(geometry),
                        java.util.Collections.unmodifiableList(routes),
                        FoundryTankSurfaceRenderer.sideGlow(pos, layers)));
            }
            rebuildBatches(next);
        }

        private void rebuildBatches(Map<BlockPos, List<FoundryTankRenderedMetalLayer>> rendered) {
            layersByMetal.clear();
            interfacesByPair.clear();

            for (var entry : rendered.entrySet()) {
                BlockPos pos = entry.getKey();
                List<FoundryTankRenderedMetalLayer> localLayers = entry.getValue();
                if (localLayers.isEmpty()) continue;

                Cell cell = cells.get(pos);
                var sideGlow = cell.sideGlow();

                for (int layerIndex = 0; layerIndex < localLayers.size(); layerIndex++) {
                    FoundryTankRenderedMetalLayer layer = localLayers.get(layerIndex);
                    MoltenMetalDefinition definition = ModMoltenMetals.get(layer.metal()).orElse(null);
                    if (definition == null) continue;

                    FoundryTankLiquidGeometry geometry = cell.geometry().get(layerIndex);
                    boolean differentAbove = hasDifferentMetalDirectlyAbove(pos, layer, localLayers, layers);
                    boolean renderTop = layer.renderTop() && !differentAbove;
                    boolean hasSideGlow = FoundryTankSurfaceRenderer.needsSideGlow(geometry, sideGlow);

                    layersByMetal.computeIfAbsent(definition, ignored -> new ArrayList<>())
                            .add(new LayerJob(pos, cell, layer, geometry, cell.routes().get(layerIndex), renderTop, hasSideGlow));
                }

                for (int index = 0; index + 1 < localLayers.size(); index++) {
                    FoundryTankRenderedMetalLayer lower = localLayers.get(index);
                    FoundryTankRenderedMetalLayer upper = localLayers.get(index + 1);
                    if (lower.metal().equals(upper.metal())) continue;
                    MoltenMetalDefinition lowerDef = ModMoltenMetals.get(lower.metal()).orElse(null);
                    MoltenMetalDefinition upperDef = ModMoltenMetals.get(upper.metal()).orElse(null);
                    if (lowerDef == null || upperDef == null) continue;

                    InterfaceMetrics metrics = getInterfaceMetrics(lower, upper);
                    if (!metrics.active()) continue;
                    float boundaryY = (lower.maxY() + upper.minY()) * 0.5f;
                    MetalPair pair = new MetalPair(lowerDef, upperDef);
                    interfacesByPair.computeIfAbsent(pair, ignored -> new ArrayList<>())
                            .add(new InterfaceJob(pos, cell, boundaryY,
                                    boundaryY - metrics.bandHalfExtent(), boundaryY + metrics.bandHalfExtent(),
                                    metrics, true, true));
                }

                FoundryTankRenderedMetalLayer lower = localLayers.getLast();
                BlockPos abovePos = pos.above();
                if (lower.maxY() >= 1.0f - LIQUID_EPSILON && structure.contains(abovePos)) {
                    List<FoundryTankRenderedMetalLayer> aboveLayers = layers.get(abovePos);
                    if (aboveLayers != null && !aboveLayers.isEmpty()) {
                        FoundryTankRenderedMetalLayer upper = aboveLayers.getFirst();
                        if (upper.minY() <= LIQUID_EPSILON && !lower.metal().equals(upper.metal())) {
                            MoltenMetalDefinition lowerDef = ModMoltenMetals.get(lower.metal()).orElse(null);
                            MoltenMetalDefinition upperDef = ModMoltenMetals.get(upper.metal()).orElse(null);
                            if (lowerDef == null || upperDef == null) continue;
                            InterfaceMetrics metrics = getInterfaceMetrics(lower, upper);
                            if (!metrics.active()) continue;

                            MetalPair pair = new MetalPair(lowerDef, upperDef);
                            List<InterfaceJob> pairJobs = interfacesByPair.computeIfAbsent(pair, ignored -> new ArrayList<>());
                            // Split cross-block seam strictly inside each cell's [0, 1] local Y so texture UVs never bleed outside the animated sprite frame.
                            pairJobs.add(new InterfaceJob(pos, cell, 1.0f,
                                    1.0f - metrics.bandHalfExtent(), 1.0f, metrics, false, true));
                            Cell aboveCell = cells.get(abovePos);
                            if (aboveCell != null) {
                                pairJobs.add(new InterfaceJob(abovePos, aboveCell, 0.0f,
                                        0.0f, metrics.bandHalfExtent(), metrics, true, false));
                            }
                        }
                    }
                }
            }
        }
    }

    private record LayerJob(
            BlockPos pos,
            Cell cell,
            FoundryTankRenderedMetalLayer layer,
            FoundryTankLiquidGeometry geometry,
            FoundryTankJunctionMaterial.Route route,
            boolean renderTop,
            boolean hasSideGlow
    ) {}

    private record MetalPair(MoltenMetalDefinition lower, MoltenMetalDefinition upper) {}

    private record InterfaceJob(
            BlockPos renderPos,
            Cell cell,
            float boundaryLocalY,
            float subBottomY,
            float subTopY,
            InterfaceMetrics metrics,
            boolean emitFallbackLower,
            boolean emitFallbackUpper
    ) {}

    private record Bounds(float minX, float maxX, float minZ, float maxZ) {}

    /** Exact-height metadata only: no UV frame, wave sample, light or pose is retained. */
    private static final class LayerMap extends java.util.AbstractMap<BlockPos, List<FoundryTankRenderedMetalLayer>> {
        private final Map<BlockPos, List<FoundryTankRenderedMetalLayer>> values;
        private final Map<FoundryTankRenderedMetalLayer, InterfaceTrim> trims = new java.util.IdentityHashMap<>();
        private final Map<FoundryTankRenderedMetalLayer, SideVisibility[]> sides = new java.util.IdentityHashMap<>();
        LayerMap(Map<BlockPos, List<FoundryTankRenderedMetalLayer>> source, Map<BlockPos, Bounds> bounds) {
            values = java.util.Collections.unmodifiableMap(source);
            for (var entry : source.entrySet()) for (var layer : entry.getValue()) {
                BlockPos pos = entry.getKey();
                trims.put(layer, getShaderInterfaceTrim(pos, layer, values));
                Bounds b = bounds.get(pos);
                var g = new FoundryTankLiquidGeometry(b.minX(), b.maxX(), layer.minY(), layer.maxY(),
                        b.minZ(), b.maxZ(), layer.renderTop(), layer.renderBottom());
                var visibility = new SideVisibility[4];
                for (Direction side : Direction.Plane.HORIZONTAL)
                    visibility[side.get2DDataValue()] = sideVisibility(pos, side, layer, g, values);
                sides.put(layer, visibility);
            }
        }
        @Override public List<FoundryTankRenderedMetalLayer> get(Object key) { return values.get(key); }
        @Override public boolean containsKey(Object key) { return values.containsKey(key); }
        @Override public int size() { return values.size(); }
        @Override public Set<Entry<BlockPos, List<FoundryTankRenderedMetalLayer>>> entrySet() { return values.entrySet(); }
    }

    private record SideVisibility(BlockPos neighbor, List<FoundryTankRenderedMetalLayer> neighbors,
                                  FoundryTankLiquidGeometry left, FoundryTankLiquidGeometry right,
                                  FoundryTankLiquidGeometry overlap, List<FoundryTankVerticalInterval> visible) {}

    private static SideVisibility sideVisibility(BlockPos pos, Direction side, FoundryTankRenderedMetalLayer layer,
                                                 FoundryTankLiquidGeometry geometry,
                                                 Map<BlockPos, List<FoundryTankRenderedMetalLayer>> layers) {
        BlockPos neighbor = pos.relative(side);
        var neighbors = layers.get(neighbor);
        if (neighbors == null || neighbors.isEmpty()) return new SideVisibility(neighbor, neighbors, null, null, geometry, List.of());
        boolean alongX = side == Direction.NORTH || side == Direction.SOUTH;
        float min = alongX ? geometry.minX() : geometry.minZ(), max = alongX ? geometry.maxX() : geometry.maxZ();
        float neighborMin = layers.containsKey(neighbor.relative(alongX ? Direction.WEST : Direction.NORTH)) ? 0 : LIQUID_SIDE_INSET;
        float neighborMax = layers.containsKey(neighbor.relative(alongX ? Direction.EAST : Direction.SOUTH)) ? 1 : LIQUID_SIDE_MAX;
        float overlapMin = Math.max(min, neighborMin), overlapMax = Math.min(max, neighborMax);
        var left = min < overlapMin ? sideWidth(geometry, alongX, min, overlapMin) : null;
        var right = overlapMax < max ? sideWidth(geometry, alongX, overlapMax, max) : null;
        var overlap = min == overlapMin && max == overlapMax ? geometry : sideWidth(geometry, alongX, overlapMin, overlapMax);
        List<FoundryTankVerticalInterval> visible = List.of(new FoundryTankVerticalInterval(layer.minY(), layer.maxY()));
        // Keep the original interval subtraction and epsilon decisions exactly.
        for (var other : neighbors) {
            visible = subtractInterval(visible, new FoundryTankVerticalInterval(other.minY(), other.maxY()));
            if (visible.isEmpty()) break;
        }
        return new SideVisibility(neighbor, neighbors, left, right, overlap, List.copyOf(visible));
    }

    private record Cell(float minX, float maxX, float minZ, float maxZ,
                        int edgeMask, int exteriorSideMask,
                        List<FoundryTankLiquidGeometry> geometry, List<FoundryTankJunctionMaterial.Route> routes,
                        FoundryTankSurfaceRenderer.SideGlow sideGlow) {}

    private record WavePhases(double primaryPhase, double secondaryPhase) {}

    void render(
            FoundryControllerBlockEntity controller,
            FoundryTankNetwork network,
            Set<BlockPos> structure,
            float partialTick,
            PoseStack poseStack,
            MultiBufferSource bufferSource,
            int packedOverlay
    ) {
        render(controller, controller.getLevel(), controller.getBlockPos(), network.getMoltenContents(),
                structure, structure, partialTick, poseStack, bufferSource, packedOverlay);
    }

    /** Same mesh, shaders and effects for a synchronized detached snapshot. No storage mutation. */
    void render(Object identity, Level level, BlockPos origin, Map<ResourceLocation,Integer> contents,
                Set<BlockPos> structure, Set<BlockPos> visibleCells, float partialTick,
                PoseStack poseStack, MultiBufferSource bufferSource, int packedOverlay) {
        if(level==null||structure.isEmpty()||visibleCells.isEmpty())return;
        Map<ResourceLocation,Float> displayedGlobalAmounts=smoother.getDisplayedAmounts(identity,level,contents,
                structure.size()*FoundryTankNetwork.TANK_CAPACITY,partialTick);

        if (displayedGlobalAmounts.isEmpty()) {
            return;
        }

        LayerCache cached = cachedLayers(identity, level, structure, displayedGlobalAmounts);
        Map<BlockPos, List<FoundryTankRenderedMetalLayer>> renderedLayers = cached.layers;
        Map<Integer, Integer> surfaceCellCounts = cached.surfaceCounts;

        BlockPos controllerPos = origin;

        /*
         * Give the complete Foundry one stable molten-animation phase derived
         * from its Controller position.
         *
         * Every Tank cell and every metal layer in this Foundry receives the
         * exact same frame, so the connected liquid remains visually seamless.
         * A different Foundry normally has a different Controller position and
         * therefore a different phase, preventing all Foundries in the world
         * from pulsing in perfect synchronization.
         */
        MoltenIronAnimation.Frame animationFrame =
                MoltenIronAnimation.getFrame(
                        level.getGameTime(),
                        controllerPos.asLong()
                );

        List<FoundryTankJunctionMaterial.Face> junctionFrames = cached.junctionFrames;
        junctionFrames.clear();
        boolean allVisible = visibleCells == structure;

        // Pass 1A: Depth liquid pass grouped per metal (at most one BufferBuilder flush per metal).
        for (var metalEntry : cached.layersByMetal.entrySet()) {
            MoltenMetalDefinition definition = metalEntry.getKey();
            List<LayerJob> jobs = metalEntry.getValue();
            boolean surfaceShaderAvailable = FoundryTankSurfaceRenderType.get(definition.animatedTexture()) != null;
            VertexConsumer depthConsumer = null;

            for (int i = 0; i < jobs.size(); i++) {
                LayerJob job = jobs.get(i);
                BlockPos tankPos = job.pos();
                if (!allVisible && !visibleCells.contains(tankPos)) continue;

                boolean emitDepthTop = !surfaceShaderAvailable && job.renderTop();
                boolean emitDepthSides = !surfaceShaderAvailable || !job.hasSideGlow();
                if (!emitDepthTop && job.layer().minY() > LIQUID_EPSILON && !job.layer().renderBottom() && !emitDepthSides) {
                    continue;
                }

                if (depthConsumer == null) {
                    depthConsumer = bufferSource.getBuffer(
                            FoundryTankLiquidDepthRenderType.get(definition.animatedTexture())
                    );
                }

                poseStack.pushPose();
                poseStack.translate(
                        tankPos.getX() - controllerPos.getX(),
                        tankPos.getY() - controllerPos.getY(),
                        tankPos.getZ() - controllerPos.getZ()
                );
                PoseStack.Pose pose = poseStack.last();

                if (emitDepthTop) {
                    FoundryTankLiquidQuads.renderLiquidHorizontalFace(
                            Direction.UP, depthConsumer, pose,
                            job.geometry().minX(), job.geometry().maxX(), job.geometry().surfaceY(),
                            job.geometry().minZ(), job.geometry().maxZ(),
                            packedOverlay, animationFrame.minV(), animationFrame.maxV()
                    );
                }

                VertexConsumer junctionConsumer = junctionScratch.reuse(
                        depthConsumer, junctionFrames, job.route(), level, tankPos
                );

                renderLayerBottom(tankPos, job.layer(), job.geometry(), renderedLayers,
                        junctionConsumer, pose, packedOverlay, animationFrame.minV(), animationFrame.maxV(), scratchPos);

                if (emitDepthSides) {
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        renderLayerSide(
                                tankPos, side, job.layer(), job.geometry(), renderedLayers,
                                junctionConsumer, pose, packedOverlay,
                                animationFrame.minV(), animationFrame.maxV()
                        );
                    }
                }

                poseStack.popPose();
            }
        }

        // Pass 1B: Surface/side-glow shader pass grouped per metal.
        for (var metalEntry : cached.layersByMetal.entrySet()) {
            MoltenMetalDefinition definition = metalEntry.getKey();
            RenderType surfaceType = FoundryTankSurfaceRenderType.get(definition.animatedTexture());
            if (surfaceType == null) continue;

            List<LayerJob> jobs = metalEntry.getValue();
            int tint = FoundryMetalEffectPalette.baseTint(definition.id());
            float rimMaxAlpha = FoundryMetalEffectPalette.rimMaxAlpha(definition.id());
            VertexConsumer surfaceConsumer = null;

            for (int i = 0; i < jobs.size(); i++) {
                LayerJob job = jobs.get(i);
                if (!job.renderTop() && !job.hasSideGlow()) continue;
                BlockPos tankPos = job.pos();
                if (!allVisible && !visibleCells.contains(tankPos)) continue;

                if (surfaceConsumer == null) {
                    surfaceConsumer = bufferSource.getBuffer(surfaceType);
                }

                poseStack.pushPose();
                poseStack.translate(
                        tankPos.getX() - controllerPos.getX(),
                        tankPos.getY() - controllerPos.getY(),
                        tankPos.getZ() - controllerPos.getZ()
                );
                PoseStack.Pose pose = poseStack.last();

                if (job.renderTop()) {
                    FoundryTankSurfaceRenderer.renderToConsumer(
                            surfaceConsumer, pose, job.geometry(), job.cell().edgeMask(), tint, rimMaxAlpha,
                            surfaceCellCounts.getOrDefault(tankPos.getY(), 1),
                            animationFrame.minV(), animationFrame.maxV()
                    );
                }

                if (job.hasSideGlow()) {
                    VertexConsumer glowConsumer = sideGlowScratch.reset(
                            surfaceConsumer, job.cell().sideGlow(),
                            animationFrame.minV(), animationFrame.maxV(),
                            tint, rimMaxAlpha, tint, rimMaxAlpha, false
                    );
                    VertexConsumer junctionConsumer = junctionScratch.reuse(
                            glowConsumer, junctionFrames, job.route(), level, tankPos
                    );
                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        renderLayerSide(
                                tankPos, side, job.layer(), job.geometry(), renderedLayers,
                                junctionConsumer, pose, packedOverlay,
                                animationFrame.minV(), animationFrame.maxV()
                        );
                    }
                }

                poseStack.popPose();
            }
        }

        // Pass 1C: Metal-to-metal wavy interface bands grouped per ordered metal pair.
        long gameTime = level.getGameTime();
        double seconds = (gameTime + partialTick) / 20.0D;
        for (var pairEntry : cached.interfacesByPair.entrySet()) {
            MetalPair pair = pairEntry.getKey();
            List<InterfaceJob> jobs = pairEntry.getValue();
            WavePhases phases = cached.wavePhases(controllerPos, pair);
            double primaryOffset = phases.primaryPhase() + seconds * INTERFACE_PRIMARY_SPEED;
            double secondaryOffset = phases.secondaryPhase() + seconds * INTERFACE_SECONDARY_SPEED;
            RenderType blendRenderType = FoundryMetalBlendRenderType.get(
                    pair.lower().animatedTexture(), pair.upper().animatedTexture()
            );

            if (blendRenderType != null) {
                int lowerTint = FoundryMetalEffectPalette.baseTint(pair.lower().id());
                float lowerRimAlpha = FoundryMetalEffectPalette.rimMaxAlpha(pair.lower().id());
                int upperTint = FoundryMetalEffectPalette.baseTint(pair.upper().id());
                float upperRimAlpha = FoundryMetalEffectPalette.rimMaxAlpha(pair.upper().id());
                VertexConsumer blendBaseConsumer = null;
                for (int i = 0; i < jobs.size(); i++) {
                    InterfaceJob job = jobs.get(i);
                    BlockPos tankPos = job.renderPos();
                    if (!allVisible && !visibleCells.contains(tankPos)) continue;

                    if (blendBaseConsumer == null) {
                        blendBaseConsumer = bufferSource.getBuffer(blendRenderType);
                    }

                    VertexConsumer blendConsumer = job.cell().sideGlow() == null
                            ? blendBaseConsumer
                            : sideGlowScratch.reset(
                                    blendBaseConsumer, job.cell().sideGlow(),
                                    animationFrame.minV(), animationFrame.maxV(),
                                    lowerTint, lowerRimAlpha, upperTint, upperRimAlpha, true
                            );

                    poseStack.pushPose();
                    poseStack.translate(
                            tankPos.getX() - controllerPos.getX(),
                            tankPos.getY() - controllerPos.getY(),
                            tankPos.getZ() - controllerPos.getZ()
                    );
                    PoseStack.Pose pose = poseStack.last();

                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if ((job.cell().exteriorSideMask() & (1 << side.get2DDataValue())) == 0) continue;
                        renderInterfaceShaderBand(
                                side, blendConsumer, pose, tankPos,
                                job.cell().minX(), job.cell().maxX(), job.cell().minZ(), job.cell().maxZ(),
                                job.boundaryLocalY(), job.subBottomY(), job.subTopY(), job.metrics(),
                                primaryOffset, secondaryOffset,
                                animationFrame.minV(), animationFrame.maxV()
                        );
                    }

                    poseStack.popPose();
                }
            } else {
                // Shader unavailable fallback: group lower-metal corrections then upper-metal corrections.
                VertexConsumer lowerConsumer = null;
                for (int i = 0; i < jobs.size(); i++) {
                    InterfaceJob job = jobs.get(i);
                    if (!job.emitFallbackLower()) continue;
                    BlockPos tankPos = job.renderPos();
                    if (!allVisible && !visibleCells.contains(tankPos)) continue;

                    if (lowerConsumer == null) {
                        lowerConsumer = bufferSource.getBuffer(
                                FoundryTankLiquidDepthRenderType.get(pair.lower().animatedTexture())
                        );
                    }

                    poseStack.pushPose();
                    poseStack.translate(
                            tankPos.getX() - controllerPos.getX(),
                            tankPos.getY() - controllerPos.getY(),
                            tankPos.getZ() - controllerPos.getZ()
                    );
                    PoseStack.Pose pose = poseStack.last();

                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if ((job.cell().exteriorSideMask() & (1 << side.get2DDataValue())) == 0) continue;
                        renderInterfaceCorrection(
                                side, true, lowerConsumer, pose, tankPos,
                                job.cell().minX(), job.cell().maxX(), job.cell().minZ(), job.cell().maxZ(),
                                job.boundaryLocalY(), job.metrics().waveAmplitude(),
                                primaryOffset, secondaryOffset, packedOverlay,
                                animationFrame.minV(), animationFrame.maxV()
                        );
                    }

                    poseStack.popPose();
                }

                VertexConsumer upperConsumer = null;
                for (int i = 0; i < jobs.size(); i++) {
                    InterfaceJob job = jobs.get(i);
                    if (!job.emitFallbackUpper()) continue;
                    BlockPos tankPos = job.renderPos();
                    if (!allVisible && !visibleCells.contains(tankPos)) continue;

                    if (upperConsumer == null) {
                        upperConsumer = bufferSource.getBuffer(
                                FoundryTankLiquidDepthRenderType.get(pair.upper().animatedTexture())
                        );
                    }

                    poseStack.pushPose();
                    poseStack.translate(
                            tankPos.getX() - controllerPos.getX(),
                            tankPos.getY() - controllerPos.getY(),
                            tankPos.getZ() - controllerPos.getZ()
                    );
                    PoseStack.Pose pose = poseStack.last();

                    for (Direction side : Direction.Plane.HORIZONTAL) {
                        if ((job.cell().exteriorSideMask() & (1 << side.get2DDataValue())) == 0) continue;
                        renderInterfaceCorrection(
                                side, false, upperConsumer, pose, tankPos,
                                job.cell().minX(), job.cell().maxX(), job.cell().minZ(), job.cell().maxZ(),
                                job.boundaryLocalY(), job.metrics().waveAmplitude(),
                                primaryOffset, secondaryOffset, packedOverlay,
                                animationFrame.minV(), animationFrame.maxV()
                        );
                    }

                    poseStack.popPose();
                }
            }
        }
        // Hotspots can span neighboring cells. Complete their liquid backing
        // before submitting any surface effects, without extra world queries.
        // Submit replacement material after liquid buffers are finished, avoiding
        // stale consumers and duplicate coplanar liquid/frame submissions.
        for (int part = 0; part < 2; part++) {
            boolean bottom = part == 1;
            boolean present = false;
            for (var face : junctionFrames) if (face.bottom() == bottom) { present = true; break; }
            if (!present) continue;
            ResourceLocation texture = bottom ? FoundryTankRenderConstants.TOP_TEXTURE : FRAME_TEXTURE;
            VertexConsumer frameConsumer = bufferSource.getBuffer(RenderType.entityCutout(texture));
            for (FoundryTankJunctionMaterial.Face face : junctionFrames) {
                if (face.bottom() == bottom) FoundryTankJunctionMaterial.emitFrame(frameConsumer, face);
            }
        }

        for (BlockPos tankPos : structure) {
            if(!allVisible && !visibleCells.contains(tankPos))continue;
            List<FoundryTankRenderedMetalLayer> layers = renderedLayers.getOrDefault(tankPos, List.of());
            scratchPos.set(tankPos.getX(), tankPos.getY() + 1, tankPos.getZ());
            if (layers.isEmpty() || !allLayersEmpty(renderedLayers.get(scratchPos))) continue;
            FoundryTankRenderedMetalLayer layer = layers.getLast();
            if (!layer.renderTop()) continue;
            MoltenMetalDefinition definition = ModMoltenMetals.get(layer.metal()).orElse(null);
            if (definition == null) continue;
            FoundryTankLiquidGeometry geometry = cached.cells.get(tankPos).geometry().getLast();
            poseStack.pushPose();
            poseStack.translate(tankPos.getX() - controllerPos.getX(), tankPos.getY() - controllerPos.getY(),
                    tankPos.getZ() - controllerPos.getZ());
            surfaceEffects.renderAndSpawn(identity, level, origin, tankPos, structure,
                    surfaceCellCounts.getOrDefault(tankPos.getY(), 1),
                    definition, geometry, renderedLayers,
                    partialTick, poseStack.last(), bufferSource, packedOverlay,
                    animationFrame.minV(), animationFrame.maxV());
            poseStack.popPose();
        }
    }

    private static Map<Integer, Map<ResourceLocation, Float>> distributeAcrossHorizontalLevels(
            Set<BlockPos> structure,
            Map<ResourceLocation, Float> globalAmounts
    ) {
        Map<Integer, Integer> tanksPerY = new TreeMap<>();

        for (BlockPos pos : structure) {
            tanksPerY.merge(pos.getY(), 1, Integer::sum);
        }

        Map<ResourceLocation, Float> remaining =
                new LinkedHashMap<>(globalAmounts);

        Map<Integer, Map<ResourceLocation, Float>> result =
                new TreeMap<>();

        for (Map.Entry<Integer, Integer> yEntry : tanksPerY.entrySet()) {
            int tankCount = Math.max(1, yEntry.getValue());
            float free = tankCount * (float) FoundryTankNetwork.TANK_CAPACITY;
            Map<ResourceLocation, Float> averagePerTank = new LinkedHashMap<>();

            for (MoltenMetalDefinition definition : ModMoltenMetals.heaviestFirst()) {
                if (free <= LIQUID_EPSILON) {
                    break;
                }

                float available = remaining.getOrDefault(definition.id(), 0.0f);

                if (available <= LIQUID_EPSILON) {
                    continue;
                }

                float placed = Math.min(free, available);
                averagePerTank.put(definition.id(), placed / tankCount);

                float left = available - placed;
                if (left > LIQUID_EPSILON) {
                    remaining.put(definition.id(), left);
                } else {
                    remaining.remove(definition.id());
                }

                free -= placed;
            }

            result.put(yEntry.getKey(), Map.copyOf(averagePerTank));
        }

        return result;
    }

    private static List<FoundryTankRenderedMetalLayer> createRenderedLayers(
            BlockPos tankPos,
            Set<BlockPos> structure,
            Map<Integer, Map<ResourceLocation, Float>> amountsByY
    ) {
        Map<ResourceLocation, Float> displayedAmounts =
                amountsByY.getOrDefault(tankPos.getY(), Map.of());

        if (displayedAmounts.isEmpty()) {
            return List.of();
        }

        Map<ResourceLocation, Float> belowAmounts =
                structure.contains(tankPos.below())
                        ? amountsByY.getOrDefault(tankPos.getY() - 1, Map.of())
                        : Map.of();

        Map<ResourceLocation, Float> aboveAmounts =
                structure.contains(tankPos.above())
                        ? amountsByY.getOrDefault(tankPos.getY() + 1, Map.of())
                        : Map.of();

        boolean anyLiquidBelow = sum(belowAmounts) > LIQUID_EPSILON;
        float cumulativeAmount = 0.0f;
        List<FoundryTankRenderedMetalLayer> result = new ArrayList<>();
        List<MoltenMetalDefinition> ordered = ModMoltenMetals.heaviestFirst();

        for (int index = 0; index < ordered.size(); index++) {
            MoltenMetalDefinition definition = ordered.get(index);
            float layerAmount = displayedAmounts.getOrDefault(definition.id(), 0.0f);

            if (layerAmount <= LIQUID_EPSILON) {
                continue;
            }

            float startAmount = cumulativeAmount;
            cumulativeAmount = Math.min(
                    FoundryTankNetwork.TANK_CAPACITY,
                    cumulativeAmount + layerAmount
            );
            float endAmount = cumulativeAmount;

            float minY = startAmount <= LIQUID_EPSILON && anyLiquidBelow
                    ? 0.0f
                    : Mth.lerp(
                            Mth.clamp(
                                    startAmount / FoundryTankNetwork.TANK_CAPACITY,
                                    0.0f,
                                    1.0f
                            ),
                            LIQUID_INSET,
                            LIQUID_MAX_INSET
                    );

            boolean continuesAbove =
                    endAmount >= FoundryTankNetwork.TANK_CAPACITY - LIQUID_EPSILON
                            && sum(aboveAmounts) > LIQUID_EPSILON;

            float maxY = continuesAbove
                    ? 1.0f
                    : Mth.lerp(
                            Mth.clamp(
                                    endAmount / FoundryTankNetwork.TANK_CAPACITY,
                                    0.0f,
                                    1.0f
                            ),
                            LIQUID_INSET,
                            LIQUID_MAX_INSET
                    );

            ResourceLocation nextMetal =
                    getNextDisplayedMetal(displayedAmounts, ordered, index + 1);

            boolean renderTop;
            if (nextMetal != null) {
                renderTop = !nextMetal.equals(definition.id());
            } else if (continuesAbove) {
                ResourceLocation metalAbove = getBottomDisplayedMetal(aboveAmounts);
                renderTop = metalAbove == null || !metalAbove.equals(definition.id());
            } else {
                renderTop = true;
            }

            boolean renderBottom = result.isEmpty() && !anyLiquidBelow;

            if (maxY - minY > LIQUID_EPSILON) {
                result.add(
                        new FoundryTankRenderedMetalLayer(
                                definition.id(),
                                minY,
                                maxY,
                                renderTop,
                                renderBottom
                        )
                );
            }
        }

        return List.copyOf(result);
    }

    /** Retain exposed underside margins where the lower cell covers only part of the footprint. */
    private static void renderLayerBottom(
            BlockPos tankPos, FoundryTankRenderedMetalLayer layer, FoundryTankLiquidGeometry geometry,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers,
            VertexConsumer consumer, PoseStack.Pose pose, int overlay, float minV, float maxV
    ) {
        renderLayerBottom(tankPos, layer, geometry, allLayers, consumer, pose, overlay, minV, maxV, new BlockPos.MutableBlockPos());
    }

    private static void renderLayerBottom(
            BlockPos tankPos, FoundryTankRenderedMetalLayer layer, FoundryTankLiquidGeometry geometry,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers,
            VertexConsumer consumer, PoseStack.Pose pose, int overlay, float minV, float maxV,
            BlockPos.MutableBlockPos scratch
    ) {
        if (layer.renderBottom()) {
            bottomRect(consumer, pose, geometry.minX(), geometry.maxX(), layer.minY(),
                    geometry.minZ(), geometry.maxZ(), overlay, minV, maxV);
            return;
        }
        // Higher local layers are enclosed metal-to-metal interfaces, not vessel bottoms.
        if (layer.minY() > LIQUID_EPSILON) return;
        int bx = tankPos.getX();
        int by = tankPos.getY() - 1;
        int bz = tankPos.getZ();
        scratch.set(bx, by, bz);
        List<FoundryTankRenderedMetalLayer> belowLayers = allLayers.getOrDefault(scratch, List.of());
        if (belowLayers.isEmpty() || belowLayers.getLast().maxY() < 1.0f - LIQUID_EPSILON) {
            bottomRect(consumer, pose, geometry.minX(), geometry.maxX(), layer.minY(),
                    geometry.minZ(), geometry.maxZ(), overlay, minV, maxV);
            return;
        }
        scratch.set(bx - 1, by, bz);
        float coveredMinX = Math.max(geometry.minX(), allLayers.containsKey(scratch) ? 0 : LIQUID_SIDE_INSET);
        scratch.set(bx + 1, by, bz);
        float coveredMaxX = Math.min(geometry.maxX(), allLayers.containsKey(scratch) ? 1 : LIQUID_SIDE_MAX);
        scratch.set(bx, by, bz - 1);
        float coveredMinZ = Math.max(geometry.minZ(), allLayers.containsKey(scratch) ? 0 : LIQUID_SIDE_INSET);
        scratch.set(bx, by, bz + 1);
        float coveredMaxZ = Math.min(geometry.maxZ(), allLayers.containsKey(scratch) ? 1 : LIQUID_SIDE_MAX);
        // Four disjoint rectangles, so corner pixels have one coverage only.
        bottomRect(consumer, pose, geometry.minX(), coveredMinX, layer.minY(),
                geometry.minZ(), geometry.maxZ(), overlay, minV, maxV);
        bottomRect(consumer, pose, coveredMaxX, geometry.maxX(), layer.minY(),
                geometry.minZ(), geometry.maxZ(), overlay, minV, maxV);
        bottomRect(consumer, pose, coveredMinX, coveredMaxX, layer.minY(),
                geometry.minZ(), coveredMinZ, overlay, minV, maxV);
        bottomRect(consumer, pose, coveredMinX, coveredMaxX, layer.minY(),
                coveredMaxZ, geometry.maxZ(), overlay, minV, maxV);
    }

    private static void bottomRect(VertexConsumer consumer, PoseStack.Pose pose,
                                   float minX, float maxX, float y, float minZ, float maxZ,
                                   int overlay, float minV, float maxV) {
        if (maxX <= minX || maxZ <= minZ) return;
        FoundryTankLiquidQuads.renderLiquidHorizontalFace(Direction.DOWN, consumer, pose,
                minX, maxX, y, minZ, maxZ, overlay, minV, maxV);
    }

    private static void renderLayerSide(
            BlockPos tankPos,
            Direction side,
            FoundryTankRenderedMetalLayer renderedLayer,
            FoundryTankLiquidGeometry geometry,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            int packedOverlay,
            float frameMinV,
            float frameMaxV
    ) {
        SideVisibility[] cachedSides = allLayers instanceof LayerMap map ? map.sides.get(renderedLayer) : null;
        SideVisibility cached = cachedSides == null ? null : cachedSides[side.get2DDataValue()];
        if (cached != null && cached.neighbors() != null) {
            if (cached.neighbors().isEmpty()) {
                FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose, geometry,
                        renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
            } else {
                if (cached.left() != null) FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose, cached.left(),
                        renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
                if (cached.right() != null) FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose, cached.right(),
                        renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
                for (int i = 0; i < cached.visible().size(); i++) {
                    var interval = cached.visible().get(i);
                    FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose, cached.overlap(),
                            interval.minY(), interval.maxY(), true, packedOverlay, frameMinV, frameMaxV);
                }
            }
            return;
        }
        BlockPos neighborPos = cached == null ? tankPos.relative(side) : cached.neighbor();
        List<FoundryTankRenderedMetalLayer> neighborLayers = allLayers.get(neighborPos);

        if (neighborLayers == null) {
            float visibleMinY =
                    renderedLayer.minY();

            float visibleMaxY =
                    renderedLayer.maxY();

            /*
             * When the custom two-metal shader is active, carve its complete
             * interface strip out of the normal exterior side geometry first.
             *
             * The shader strip will fill exactly this missing region later.
             * Therefore:
             *
             * - no duplicate side geometry;
             * - no coplanar shader/base faces;
             * - no new z-fighting source.
             *
             * Internal Tank-to-Tank faces are deliberately left untouched.
             */
            if (FoundryMetalBlendRenderType.isAvailable()) {
                InterfaceTrim trim =
                        getShaderInterfaceTrim(
                                tankPos,
                                renderedLayer,
                                allLayers
                        );

                visibleMinY += trim.bottom();
                visibleMaxY -= trim.top();
            }

            if (visibleMaxY - visibleMinY <= LIQUID_EPSILON) {
                return;
            }

            FoundryTankLiquidQuads.renderLiquidSideSegment(
                    side,
                    consumer,
                    pose,
                    geometry,
                    visibleMinY,
                    visibleMaxY,
                    false,
                    packedOverlay,
                    frameMinV,
                    frameMaxV
            );
            return;
        }

        /*
         * A neighbor can cover only part of this side horizontally: at an L
         * corner its perpendicular exterior wall is inset. Culling the whole
         * width by Y alone removes the narrow exposed return at the corner.
         * Keep those returns, then subtract Y coverage only in the overlap.
         */
        boolean alongX = side == Direction.NORTH || side == Direction.SOUTH;
        float localMin = alongX ? geometry.minX() : geometry.minZ();
        float localMax = alongX ? geometry.maxX() : geometry.maxZ();
        float neighborMin = allLayers.containsKey(neighborPos.relative(alongX ? Direction.WEST : Direction.NORTH))
                ? 0.0f : LIQUID_SIDE_INSET;
        float neighborMax = allLayers.containsKey(neighborPos.relative(alongX ? Direction.EAST : Direction.SOUTH))
                ? 1.0f : LIQUID_SIDE_MAX;
        if (neighborLayers.isEmpty()) {
            FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose, geometry,
                    renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
            return;
        }
        float overlapMin = Math.max(localMin, neighborMin);
        float overlapMax = Math.min(localMax, neighborMax);
        if (localMin < overlapMin) {
            FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose,
                    sideWidth(geometry, alongX, localMin, overlapMin),
                    renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
        }
        if (overlapMax < localMax) {
            FoundryTankLiquidQuads.renderLiquidSideSegment(side, consumer, pose,
                    sideWidth(geometry, alongX, overlapMax, localMax),
                    renderedLayer.minY(), renderedLayer.maxY(), true, packedOverlay, frameMinV, frameMaxV);
        }
        FoundryTankLiquidGeometry overlap = localMin == overlapMin && localMax == overlapMax
                ? geometry : sideWidth(geometry, alongX, overlapMin, overlapMax);
        List<FoundryTankVerticalInterval> visible = new ArrayList<>();
        visible.add(
                new FoundryTankVerticalInterval(
                        renderedLayer.minY(),
                        renderedLayer.maxY()
                )
        );

        for (FoundryTankRenderedMetalLayer neighborLayer : neighborLayers) {
            visible = subtractInterval(
                    visible,
                    new FoundryTankVerticalInterval(
                            neighborLayer.minY(),
                            neighborLayer.maxY()
                    )
            );

            if (visible.isEmpty()) {
                return;
            }
        }

        for (FoundryTankVerticalInterval interval : visible) {
            FoundryTankLiquidQuads.renderLiquidSideSegment(
                    side,
                    consumer,
                    pose,
                    overlap,
                    interval.minY(),
                    interval.maxY(),
                    true,
                    packedOverlay,
                    frameMinV,
                    frameMaxV
            );
        }
    }

    private static FoundryTankLiquidGeometry sideWidth(
            FoundryTankLiquidGeometry geometry, boolean alongX, float min, float max
    ) {
        return new FoundryTankLiquidGeometry(
                alongX ? min : geometry.minX(), alongX ? max : geometry.maxX(),
                geometry.minY(), geometry.surfaceY(),
                alongX ? geometry.minZ() : min, alongX ? geometry.maxZ() : max,
                geometry.renderTop(), geometry.renderBottom());
    }

    /**
     * Draws only the part required to move the visible boundary away from its
     * exact flat quantity line.
     *
     * lowerMetal=true keeps positive wave values only.
     * lowerMetal=false keeps negative wave values only.
     */
    private static void renderInterfaceCorrection(
            Direction side,
            boolean lowerMetal,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            BlockPos tankPos,
            float minX,
            float maxX,
            float minZ,
            float maxZ,
            float boundaryY,
            float waveAmplitude,
            double primaryOffset,
            double secondaryOffset,
            int packedOverlay,
            float frameMinV,
            float frameMaxV
    ) {
        float horizontalMin =
                switch (side) {
                    case NORTH, SOUTH -> minX;
                    case WEST, EAST -> minZ;
                    default -> throw new IllegalArgumentException(
                            "Interface side must be horizontal."
                    );
                };

        float horizontalMax =
                switch (side) {
                    case NORTH, SOUTH -> maxX;
                    case WEST, EAST -> maxZ;
                    default -> throw new IllegalArgumentException(
                            "Interface side must be horizontal."
                    );
                };

        boolean alongX = side == Direction.NORTH || side == Direction.SOUTH;
        double fixedCoord = switch (side) {
            case NORTH -> tankPos.getZ() + minZ;
            case SOUTH -> tankPos.getZ() + maxZ;
            case WEST -> tankPos.getX() + minX;
            case EAST -> tankPos.getX() + maxX;
            default -> throw new IllegalArgumentException("Interface side must be horizontal.");
        };
        int originAxis = alongX ? tankPos.getX() : tankPos.getZ();
        double prevAxis = originAxis + horizontalMin;
        float prevWave = sampleInterfaceWavePhased(
                alongX ? prevAxis : fixedCoord,
                alongX ? fixedCoord : prevAxis,
                primaryOffset,
                secondaryOffset,
                waveAmplitude
        );

        for (int segment = 0; segment < INTERFACE_SEGMENTS_PER_BLOCK; segment++) {
            float start =
                    Mth.lerp(
                            segment / (float) INTERFACE_SEGMENTS_PER_BLOCK,
                            horizontalMin,
                            horizontalMax
                    );

            float end =
                    Mth.lerp(
                            (segment + 1) / (float) INTERFACE_SEGMENTS_PER_BLOCK,
                            horizontalMin,
                            horizontalMax
                    );

            double nextAxis = originAxis + end;
            float nextWave = sampleInterfaceWavePhased(
                    alongX ? nextAxis : fixedCoord,
                    alongX ? fixedCoord : nextAxis,
                    primaryOffset,
                    secondaryOffset,
                    waveAmplitude
            );

            float waveStart = prevWave;
            float waveEnd = nextWave;
            prevWave = nextWave;

            if (lowerMetal) {
                waveStart = Math.max(0.0f, waveStart);
                waveEnd = Math.max(0.0f, waveEnd);

                if (
                        waveStart <= LIQUID_EPSILON
                                && waveEnd <= LIQUID_EPSILON
                ) {
                    continue;
                }

                renderInterfaceSideQuad(
                        side,
                        consumer,
                        pose,
                        start,
                        end,
                        minX,
                        maxX,
                        minZ,
                        maxZ,
                        boundaryY,
                        boundaryY,
                        boundaryY + waveStart,
                        boundaryY + waveEnd,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            } else {
                waveStart = Math.min(0.0f, waveStart);
                waveEnd = Math.min(0.0f, waveEnd);

                if (
                        waveStart >= -LIQUID_EPSILON
                                && waveEnd >= -LIQUID_EPSILON
                ) {
                    continue;
                }

                renderInterfaceSideQuad(
                        side,
                        consumer,
                        pose,
                        start,
                        end,
                        minX,
                        maxX,
                        minZ,
                        maxZ,
                        boundaryY + waveStart,
                        boundaryY + waveEnd,
                        boundaryY,
                        boundaryY,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            }
        }
    }

    /**
     * Renders the one and only shader-owned interface strip.
     *
     * The normal molten side geometry has already been removed from
     * boundary +/- bandHalfExtent, so this strip fills a real hole rather than
     * sitting on top of another quad.
     *
     * It deliberately uses the exact same exterior X/Z plane as the surrounding
     * liquid side geometry. The old outward interface offset belonged to the
     * previous overlay design and would leave a razor-thin depth crack when the
     * interface is viewed from a steep angle.
     *
     * The strip itself is flat at its outer edges; only the blend center moves
     * with the existing world-continuous wave. That lets the shader create a
     * real smooth transition around the wavy contact line.
     */
    private static void renderInterfaceShaderBand(
            Direction side,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            BlockPos tankPos,
            float minX,
            float maxX,
            float minZ,
            float maxZ,
            float boundaryY,
            float bottomY,
            float topY,
            InterfaceMetrics metrics,
            long interfaceSeed,
            long gameTime,
            float partialTick,
            float frameMinV,
            float frameMaxV
    ) {
        double seconds = (gameTime + partialTick) / 20.0D;
        double primaryOffset = unit(mix64(interfaceSeed ^ 0x9E3779B97F4A7C15L)) * Math.PI * 2.0D
                + seconds * INTERFACE_PRIMARY_SPEED;
        double secondaryOffset = unit(mix64(interfaceSeed ^ 0xC2B2AE3D27D4EB4FL)) * Math.PI * 2.0D
                + seconds * INTERFACE_SECONDARY_SPEED;
        renderInterfaceShaderBand(side, consumer, pose, tankPos, minX, maxX, minZ, maxZ,
                boundaryY, bottomY, topY, metrics, primaryOffset, secondaryOffset, frameMinV, frameMaxV);
    }

    private static void renderInterfaceShaderBand(
            Direction side,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            BlockPos tankPos,
            float minX,
            float maxX,
            float minZ,
            float maxZ,
            float boundaryY,
            float bottomY,
            float topY,
            InterfaceMetrics metrics,
            double primaryOffset,
            double secondaryOffset,
            float frameMinV,
            float frameMaxV
    ) {
        if (topY - bottomY <= LIQUID_EPSILON) {
            return;
        }
        float horizontalMin =
                switch (side) {
                    case NORTH, SOUTH -> minX;
                    case WEST, EAST -> minZ;
                    default -> throw new IllegalArgumentException(
                            "Interface side must be horizontal."
                    );
                };

        float horizontalMax =
                switch (side) {
                    case NORTH, SOUTH -> maxX;
                    case WEST, EAST -> maxZ;
                    default -> throw new IllegalArgumentException(
                            "Interface side must be horizontal."
                    );
                };

        boolean alongX = side == Direction.NORTH || side == Direction.SOUTH;
        double fixedCoord = switch (side) {
            case NORTH -> tankPos.getZ() + minZ;
            case SOUTH -> tankPos.getZ() + maxZ;
            case WEST -> tankPos.getX() + minX;
            case EAST -> tankPos.getX() + maxX;
            default -> throw new IllegalArgumentException("Interface side must be horizontal.");
        };
        int originAxis = alongX ? tankPos.getX() : tankPos.getZ();
        double prevAxis = originAxis + horizontalMin;
        float prevWave = sampleInterfaceWavePhased(
                alongX ? prevAxis : fixedCoord,
                alongX ? fixedCoord : prevAxis,
                primaryOffset,
                secondaryOffset,
                metrics.waveAmplitude()
        );

        for (int segment = 0; segment < INTERFACE_SEGMENTS_PER_BLOCK; segment++) {
            float start =
                    Mth.lerp(
                            segment / (float) INTERFACE_SEGMENTS_PER_BLOCK,
                            horizontalMin,
                            horizontalMax
                    );

            float end =
                    Mth.lerp(
                            (segment + 1) / (float) INTERFACE_SEGMENTS_PER_BLOCK,
                            horizontalMin,
                            horizontalMax
                    );

            double nextAxis = originAxis + end;
            float nextWave = sampleInterfaceWavePhased(
                    alongX ? nextAxis : fixedCoord,
                    alongX ? fixedCoord : nextAxis,
                    primaryOffset,
                    secondaryOffset,
                    metrics.waveAmplitude()
            );

            float centerStart = boundaryY + prevWave;
            float centerEnd = boundaryY + nextWave;
            prevWave = nextWave;

            float bottomDistanceStart =
                    (bottomY - centerStart)
                            / metrics.blurHalfWidth();

            float bottomDistanceEnd =
                    (bottomY - centerEnd)
                            / metrics.blurHalfWidth();

            float topDistanceStart =
                    (topY - centerStart)
                            / metrics.blurHalfWidth();

            float topDistanceEnd =
                    (topY - centerEnd)
                            / metrics.blurHalfWidth();

            renderInterfaceShaderBandSideQuad(
                    side,
                    consumer,
                    pose,
                    start,
                    end,
                    minX,
                    maxX,
                    minZ,
                    maxZ,
                    bottomY,
                    topY,
                    bottomDistanceStart,
                    bottomDistanceEnd,
                    topDistanceStart,
                    topDistanceEnd,
                    frameMinV,
                    frameMaxV
            );
        }
    }

    private static void renderInterfaceShaderBandSideQuad(
            Direction side,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float start,
            float end,
            float minX,
            float maxX,
            float minZ,
            float maxZ,
            float bottomY,
            float topY,
            float bottomDistanceStart,
            float bottomDistanceEnd,
            float topDistanceStart,
            float topDistanceEnd,
            float frameMinV,
            float frameMaxV
    ) {
        switch (side) {
            case NORTH -> {
                float z = minZ;

                addShaderBandVertex(
                        consumer, pose,
                        start, topY, z,
                        start, topDistanceStart,
                        0.0f, 0.0f, -1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        end, topY, z,
                        end, topDistanceEnd,
                        0.0f, 0.0f, -1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        end, bottomY, z,
                        end, bottomDistanceEnd,
                        0.0f, 0.0f, -1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        start, bottomY, z,
                        start, bottomDistanceStart,
                        0.0f, 0.0f, -1.0f,
                        frameMinV, frameMaxV
                );
            }

            case SOUTH -> {
                float z = maxZ;

                addShaderBandVertex(
                        consumer, pose,
                        end, topY, z,
                        1.0f - end, topDistanceEnd,
                        0.0f, 0.0f, 1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        start, topY, z,
                        1.0f - start, topDistanceStart,
                        0.0f, 0.0f, 1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        start, bottomY, z,
                        1.0f - start, bottomDistanceStart,
                        0.0f, 0.0f, 1.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        end, bottomY, z,
                        1.0f - end, bottomDistanceEnd,
                        0.0f, 0.0f, 1.0f,
                        frameMinV, frameMaxV
                );
            }

            case WEST -> {
                float x = minX;

                addShaderBandVertex(
                        consumer, pose,
                        x, topY, end,
                        1.0f - end, topDistanceEnd,
                        -1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, topY, start,
                        1.0f - start, topDistanceStart,
                        -1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, bottomY, start,
                        1.0f - start, bottomDistanceStart,
                        -1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, bottomY, end,
                        1.0f - end, bottomDistanceEnd,
                        -1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
            }

            case EAST -> {
                float x = maxX;

                addShaderBandVertex(
                        consumer, pose,
                        x, topY, start,
                        start, topDistanceStart,
                        1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, topY, end,
                        end, topDistanceEnd,
                        1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, bottomY, end,
                        end, bottomDistanceEnd,
                        1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
                addShaderBandVertex(
                        consumer, pose,
                        x, bottomY, start,
                        start, bottomDistanceStart,
                        1.0f, 0.0f, 0.0f,
                        frameMinV, frameMaxV
                );
            }

            default -> {
            }
        }
    }

    /**
     * Stores signed distance to the wavy contact line in UV1.x.
     *
     * -1 means one blur-half-width into the lower metal.
     * +1 means one blur-half-width into the upper metal.
     *
     * Values outside +/-1 are already pure source metal. We encode a wider
     * +/-2 range so the strip edges remain safely saturated.
     */
    private static void addShaderBandVertex(
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float x,
            float y,
            float z,
            float u,
            float signedDistance,
            float normalX,
            float normalY,
            float normalZ,
            float frameMinV,
            float frameMaxV
    ) {
        float textureV =
                Mth.lerp(
                        1.0f - y,
                        frameMinV,
                        frameMaxV
                );

        float encoded =
                Mth.clamp(
                        (signedDistance + 2.0f) / 4.0f,
                        0.0f,
                        1.0f
                );

        int distanceCoordinate =
                Mth.clamp(
                        Math.round(encoded * 32767.0f),
                        0,
                        32767
                );

        consumer.addVertex(
                        pose.pose(),
                        x,
                        y,
                        z
                )
                .setColor(0xFFFFFFFF)
                .setUv(
                        u,
                        textureV
                )
                .setUv1(
                        distanceCoordinate,
                        0
                )
                .setLight(
                        LightTexture.FULL_BRIGHT
                )
                .setNormal(
                        pose,
                        normalX,
                        normalY,
                        normalZ
                );
    }

    private static InterfaceTrim getShaderInterfaceTrim(
            BlockPos tankPos,
            FoundryTankRenderedMetalLayer layer,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers
    ) {
        if (allLayers instanceof LayerMap cached) {
            InterfaceTrim trim = cached.trims.get(layer);
            if (trim != null) return trim;
        }
        float bottom = 0.0f;
        float top = 0.0f;

        FoundryTankRenderedMetalLayer below =
                getDifferentMetalDirectlyBelow(
                        tankPos,
                        layer,
                        allLayers
                );

        if (below != null) {
            InterfaceMetrics metrics =
                    getInterfaceMetrics(
                            below,
                            layer
                    );

            if (metrics.active()) {
                bottom = metrics.bandHalfExtent();
            }
        }

        FoundryTankRenderedMetalLayer above =
                getDifferentMetalDirectlyAbove(
                        tankPos,
                        layer,
                        allLayers
                );

        if (above != null) {
            InterfaceMetrics metrics =
                    getInterfaceMetrics(
                            layer,
                            above
                    );

            if (metrics.active()) {
                top = metrics.bandHalfExtent();
            }
        }

        return new InterfaceTrim(
                bottom,
                top
        );
    }

    private static InterfaceMetrics getInterfaceMetrics(
            FoundryTankRenderedMetalLayer lower,
            FoundryTankRenderedMetalLayer upper
    ) {
        float lowerThickness =
                Math.max(
                        0.0f,
                        lower.maxY() - lower.minY()
                );

        float upperThickness =
                Math.max(
                        0.0f,
                        upper.maxY() - upper.minY()
                );

        float thinnerLayer =
                Math.min(
                        lowerThickness,
                        upperThickness
                );

        float waveAmplitude =
                Math.min(
                        INTERFACE_MAX_WAVE_AMPLITUDE,
                        thinnerLayer * 0.30f
                );

        if (waveAmplitude < INTERFACE_MIN_WAVE_AMPLITUDE) {
            return InterfaceMetrics.INACTIVE;
        }

        /*
         * For normal-sized layers this reaches 0.35 texture pixels each side,
         * giving about 0.70 pixels of actual crossfade.
         *
         * Very thin layers automatically receive less blur.
         */
        float blurHalfWidth =
                Math.min(
                        INTERFACE_SHADER_BLUR_HALF_WIDTH,
                        thinnerLayer * 0.12f
                );

        if (blurHalfWidth <= LIQUID_EPSILON) {
            return InterfaceMetrics.INACTIVE;
        }

        float bandHalfExtent =
                waveAmplitude + blurHalfWidth;

        return new InterfaceMetrics(
                waveAmplitude,
                blurHalfWidth,
                bandHalfExtent
        );
    }

    private static FoundryTankRenderedMetalLayer getDifferentMetalDirectlyBelow(
            BlockPos tankPos,
            FoundryTankRenderedMetalLayer layer,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers
    ) {
        List<FoundryTankRenderedMetalLayer> localLayers =
                allLayers.getOrDefault(
                        tankPos,
                        List.of()
                );

        for (FoundryTankRenderedMetalLayer candidate : localLayers) {
            if (candidate == layer) {
                continue;
            }

            if (
                    Math.abs(candidate.maxY() - layer.minY())
                            <= LIQUID_EPSILON
                            && !candidate.metal().equals(layer.metal())
            ) {
                return candidate;
            }
        }

        if (layer.minY() > LIQUID_EPSILON) {
            return null;
        }

        List<FoundryTankRenderedMetalLayer> belowLayers =
                allLayers.get(tankPos.below());

        if (belowLayers == null || belowLayers.isEmpty()) {
            return null;
        }

        FoundryTankRenderedMetalLayer below =
                belowLayers.getLast();

        if (
                below.maxY() >= 1.0f - LIQUID_EPSILON
                        && !below.metal().equals(layer.metal())
        ) {
            return below;
        }

        return null;
    }

    private static FoundryTankRenderedMetalLayer getDifferentMetalDirectlyAbove(
            BlockPos tankPos,
            FoundryTankRenderedMetalLayer layer,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers
    ) {
        List<FoundryTankRenderedMetalLayer> localLayers =
                allLayers.getOrDefault(
                        tankPos,
                        List.of()
                );

        for (FoundryTankRenderedMetalLayer candidate : localLayers) {
            if (candidate == layer) {
                continue;
            }

            if (
                    Math.abs(candidate.minY() - layer.maxY())
                            <= LIQUID_EPSILON
                            && !candidate.metal().equals(layer.metal())
            ) {
                return candidate;
            }
        }

        if (layer.maxY() < 1.0f - LIQUID_EPSILON) {
            return null;
        }

        List<FoundryTankRenderedMetalLayer> aboveLayers =
                allLayers.get(tankPos.above());

        if (aboveLayers == null || aboveLayers.isEmpty()) {
            return null;
        }

        FoundryTankRenderedMetalLayer above =
                aboveLayers.getFirst();

        if (
                above.minY() <= LIQUID_EPSILON
                        && !above.metal().equals(layer.metal())
        ) {
            return above;
        }

        return null;
    }

    private record InterfaceTrim(
            float bottom,
            float top
    ) {
    }

    private record InterfaceMetrics(
            float waveAmplitude,
            float blurHalfWidth,
            float bandHalfExtent
    ) {
        private static final InterfaceMetrics INACTIVE =
                new InterfaceMetrics(
                        0.0f,
                        0.0f,
                        0.0f
                );

        boolean active() {
            return bandHalfExtent > LIQUID_EPSILON;
        }
    }

    private static void renderInterfaceSideQuad(
            Direction side,
            VertexConsumer consumer,
            PoseStack.Pose pose,
            float start,
            float end,
            float minX,
            float maxX,
            float minZ,
            float maxZ,
            float bottomStart,
            float bottomEnd,
            float topStart,
            float topEnd,
            int packedOverlay,
            float frameMinV,
            float frameMaxV
    ) {
        switch (side) {
            case NORTH -> {
                float z = minZ;

                FoundryTankLiquidQuads.renderLiquidQuad(
                        consumer,
                        pose,
                        start,
                        topStart,
                        z,
                        end,
                        topEnd,
                        z,
                        end,
                        bottomEnd,
                        z,
                        start,
                        bottomStart,
                        z,
                        start,
                        1.0f - topStart,
                        end,
                        1.0f - topEnd,
                        end,
                        1.0f - bottomEnd,
                        start,
                        1.0f - bottomStart,
                        0.0f,
                        0.0f,
                        -1.0f,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            }

            case SOUTH -> {
                float z = maxZ;

                FoundryTankLiquidQuads.renderLiquidQuad(
                        consumer,
                        pose,
                        end,
                        topEnd,
                        z,
                        start,
                        topStart,
                        z,
                        start,
                        bottomStart,
                        z,
                        end,
                        bottomEnd,
                        z,
                        1.0f - end,
                        1.0f - topEnd,
                        1.0f - start,
                        1.0f - topStart,
                        1.0f - start,
                        1.0f - bottomStart,
                        1.0f - end,
                        1.0f - bottomEnd,
                        0.0f,
                        0.0f,
                        1.0f,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            }

            case WEST -> {
                float x = minX;

                FoundryTankLiquidQuads.renderLiquidQuad(
                        consumer,
                        pose,
                        x,
                        topEnd,
                        end,
                        x,
                        topStart,
                        start,
                        x,
                        bottomStart,
                        start,
                        x,
                        bottomEnd,
                        end,
                        1.0f - end,
                        1.0f - topEnd,
                        1.0f - start,
                        1.0f - topStart,
                        1.0f - start,
                        1.0f - bottomStart,
                        1.0f - end,
                        1.0f - bottomEnd,
                        -1.0f,
                        0.0f,
                        0.0f,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            }

            case EAST -> {
                float x = maxX;

                FoundryTankLiquidQuads.renderLiquidQuad(
                        consumer,
                        pose,
                        x,
                        topStart,
                        start,
                        x,
                        topEnd,
                        end,
                        x,
                        bottomEnd,
                        end,
                        x,
                        bottomStart,
                        start,
                        start,
                        1.0f - topStart,
                        end,
                        1.0f - topEnd,
                        end,
                        1.0f - bottomEnd,
                        start,
                        1.0f - bottomStart,
                        1.0f,
                        0.0f,
                        0.0f,
                        packedOverlay,
                        frameMinV,
                        frameMaxV
                );
            }

            default -> {
            }
        }
    }

    private static float sampleInterfaceWave(
            double worldX,
            double worldZ,
            long interfaceSeed,
            long gameTime,
            float partialTick,
            float amplitude
    ) {
        double seconds =
                (gameTime + partialTick) / 20.0D;

        double primaryPhase =
                unit(
                        mix64(
                                interfaceSeed
                                        ^ 0x9E3779B97F4A7C15L
                        )
                )
                        * Math.PI
                        * 2.0D;

        double secondaryPhase =
                unit(
                        mix64(
                                interfaceSeed
                                        ^ 0xC2B2AE3D27D4EB4FL
                        )
                )
                        * Math.PI
                        * 2.0D;

        return sampleInterfaceWavePhased(
                worldX,
                worldZ,
                primaryPhase + seconds * INTERFACE_PRIMARY_SPEED,
                secondaryPhase + seconds * INTERFACE_SECONDARY_SPEED,
                amplitude
        );
    }

    private static float sampleInterfaceWavePhased(
            double worldX,
            double worldZ,
            double primaryOffset,
            double secondaryOffset,
            float amplitude
    ) {
        double primary =
                Math.sin(
                        (
                                worldX * 0.82D
                                        + worldZ * 0.57D
                        )
                                * (Math.PI * 2.0D / INTERFACE_PRIMARY_WAVELENGTH)
                                + primaryOffset
                );

        double secondary =
                Math.sin(
                        (
                                worldX * -0.46D
                                        + worldZ * 0.89D
                        )
                                * (Math.PI * 2.0D / INTERFACE_SECONDARY_WAVELENGTH)
                                + secondaryOffset
                );

        return (float) (
                amplitude
                        * (
                        primary * 0.72D
                                + secondary * 0.28D
                )
        );
    }

    private static long createInterfaceSeed(
            BlockPos controllerPos,
            ResourceLocation lowerMetal,
            ResourceLocation upperMetal
    ) {
        long lowerSalt =
                lowerMetal.toString().hashCode();

        long upperSalt =
                upperMetal.toString().hashCode();

        return mix64(
                controllerPos.asLong()
                        ^ lowerSalt * 0x9E3779B97F4A7C15L
                        ^ upperSalt * 0xC2B2AE3D27D4EB4FL
        );
    }

    /**
     * Returns true when this layer ends exactly where another, different molten
     * metal begins. In that case the visible boundary is provided by the
     * interface system rather than by a flat horizontal quad.
     */
    private static boolean hasDifferentMetalDirectlyAbove(
            BlockPos tankPos,
            FoundryTankRenderedMetalLayer layer,
            List<FoundryTankRenderedMetalLayer> localLayers,
            Map<BlockPos, List<FoundryTankRenderedMetalLayer>> allLayers
    ) {
        return getDifferentMetalDirectlyAbove(
                tankPos,
                layer,
                allLayers
        ) != null;
    }

    private static List<FoundryTankVerticalInterval> subtractInterval(
            List<FoundryTankVerticalInterval> source,
            FoundryTankVerticalInterval removed
    ) {
        List<FoundryTankVerticalInterval> result = new ArrayList<>();

        for (FoundryTankVerticalInterval interval : source) {
            float overlapMin = Math.max(interval.minY(), removed.minY());
            float overlapMax = Math.min(interval.maxY(), removed.maxY());

            if (overlapMax - overlapMin <= LIQUID_EPSILON) {
                result.add(interval);
                continue;
            }

            if (overlapMin - interval.minY() > LIQUID_EPSILON) {
                result.add(
                        new FoundryTankVerticalInterval(
                                interval.minY(),
                                overlapMin
                        )
                );
            }

            if (interval.maxY() - overlapMax > LIQUID_EPSILON) {
                result.add(
                        new FoundryTankVerticalInterval(
                                overlapMax,
                                interval.maxY()
                        )
                );
            }
        }

        return result;
    }

    private static ResourceLocation getNextDisplayedMetal(
            Map<ResourceLocation, Float> displayedAmounts,
            List<MoltenMetalDefinition> ordered,
            int startIndex
    ) {
        for (int index = startIndex; index < ordered.size(); index++) {
            MoltenMetalDefinition definition = ordered.get(index);
            if (displayedAmounts.getOrDefault(definition.id(), 0.0f) > LIQUID_EPSILON) {
                return definition.id();
            }
        }
        return null;
    }

    private static ResourceLocation getBottomDisplayedMetal(
            Map<ResourceLocation, Float> displayedAmounts
    ) {
        for (MoltenMetalDefinition definition : ModMoltenMetals.heaviestFirst()) {
            if (displayedAmounts.getOrDefault(definition.id(), 0.0f) > LIQUID_EPSILON) {
                return definition.id();
            }
        }
        return null;
    }

    private static boolean allLayersEmpty(
            List<FoundryTankRenderedMetalLayer> layers
    ) {
        return layers == null || layers.isEmpty();
    }

    private static float sum(
            Map<ResourceLocation, Float> amounts
    ) {
        float total = 0.0f;
        for (Float amount : amounts.values()) {
            if (amount != null && amount > 0.0f) {
                total += amount;
            }
        }
        return total;
    }

    private static float unit(
            long value
    ) {
        return (float) ((value >>> 40) & 0xFFFFFFL)
                / (float) 0x1000000;
    }

    private static long mix64(
            long value
    ) {
        value ^= value >>> 33;
        value *= 0xff51afd7ed558ccdL;
        value ^= value >>> 33;
        value *= 0xc4ceb9fe1a85ec53L;
        value ^= value >>> 33;
        return value;
    }
}
