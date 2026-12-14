package net.chriskatze.katzencraftmetals.client.renderer;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockModelShaper;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.ChunkRenderTypeSet;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Set;

/**
 * Chunk-rendered diagonal/concave frame corrections for Foundry Tanks.
 *
 * This is deliberately a BakedModel wrapper instead of a Tank BlockEntity
 * renderer:
 *
 * - works before a Controller is attached;
 * - works after a Controller is removed;
 * - has no Tank BlockEntity;
 * - performs topology reads only when chunk geometry/model data is rebuilt;
 * - does not perform a per-frame world scan;
 * - Controller renderer remains liquid-only.
 *
 * The normal multipart Tank model still owns all geometry expressible through
 * the six direct-neighbor BlockState properties. This wrapper adds only the
 * diagonal-aware pieces those properties cannot represent.
 */
public final class FoundryTankConnectedFrameModel
        extends BakedModelWrapper<BakedModel> {

    private static final ModelProperty<Long> CORRECTION_MASK =
            new ModelProperty<>();

    private static final ModelProperty<Integer> INTERIOR_JOINS = new ModelProperty<>();
    private final java.util.concurrent.ConcurrentMap<Integer, List<BakedQuad>> interiorQuads;
    private record MeshKey(long corrections, int joins) {}
    private final java.util.concurrent.ConcurrentMap<MeshKey, List<BakedQuad>> cutoutMeshes =
            new java.util.concurrent.ConcurrentHashMap<>();
    private final EnumMap<CorrectionPart, BakedModel> correctionModels;

    private FoundryTankConnectedFrameModel(
            BakedModel originalModel,
            EnumMap<CorrectionPart, BakedModel> correctionModels,
            java.util.concurrent.ConcurrentMap<Integer, List<BakedQuad>> interiorQuads
    ) {
        super(originalModel);
        this.correctionModels = correctionModels;
        this.interiorQuads = interiorQuads;
    }

    public static void registerAdditionalModels(
            ModelEvent.RegisterAdditional event
    ) {
        for (CorrectionPart part : CorrectionPart.VALUES) {
            event.register(part.location());
        }
    }

    public static void modifyBakingResult(
            ModelEvent.ModifyBakingResult event
    ) {
        EnumMap<CorrectionPart, BakedModel> correctionModels =
                new EnumMap<>(CorrectionPart.class);

        for (CorrectionPart part : CorrectionPart.VALUES) {
            BakedModel model =
                    event.getModels().get(part.location());

            if (model == null) {
                KatzencraftMetalsMod.LOGGER.warn(
                        "Missing Foundry Tank correction model {}",
                        part.location()
                );
                continue;
            }

            correctionModels.put(part, model);
        }

        java.util.concurrent.ConcurrentMap<Integer, List<BakedQuad>> sharedInteriorQuads =
                new java.util.concurrent.ConcurrentHashMap<>();

        for (BlockState state :
                ModBlocks.FOUNDRY_TANK.get()
                        .getStateDefinition()
                        .getPossibleStates()) {

            ModelResourceLocation location =
                    BlockModelShaper.stateToModelLocation(state);

            BakedModel original =
                    event.getModels().get(location);

            if (original == null) {
                continue;
            }

            event.getModels().put(
                    location,
                    new FoundryTankConnectedFrameModel(
                            original,
                            correctionModels,
                            sharedInteriorQuads
                    )
            );
        }
    }

    @Override
    public @NotNull List<BakedQuad> getQuads(
            @Nullable BlockState state,
            @Nullable Direction side,
            @NotNull RandomSource rand,
            @NotNull ModelData modelData,
            @Nullable RenderType renderType
    ) {
        List<BakedQuad> base =
                originalModel.getQuads(
                        state,
                        side,
                        rand,
                        modelData,
                        renderType
                );

        /*
         * The standalone correction models contain non-cull faces. Append them
         * only in the side == null pass; otherwise the same correction could be
         * emitted again during directional cull passes.
         */
        if (state == null || side != null || (renderType != null && renderType != RenderType.cutout())) {
            return base;
        }

        Long maskObject =
                modelData.get(CORRECTION_MASK);

        long mask =
                maskObject == null
                        ? 0L
                        : maskObject;

        int joins = modelData.get(INTERIOR_JOINS) == null ? 0 : modelData.get(INTERIOR_JOINS);
        if (mask == 0L && joins == 0) {
            return base;
        }

        MeshKey key = new MeshKey(mask, joins);
        if (renderType != null) {
            List<BakedQuad> cached = cutoutMeshes.get(key);
            if (cached != null) return cached;
        }
        ArrayList<BakedQuad> result = new ArrayList<>(base);

        for (CorrectionPart part : CorrectionPart.VALUES) {
            if ((mask & part.bit()) == 0L) {
                continue;
            }

            BakedModel correction =
                    correctionModels.get(part);

            if (correction == null) {
                continue;
            }

            result.addAll(
                    correction.getQuads(
                            state,
                            null,
                            rand,
                            ModelData.EMPTY,
                            renderType
                    )
            );
        }

        if (joins != 0) {
            BakedModel frame = correctionModels.get(CorrectionPart.CAP_NORTH_TOP_WEST);
            if (frame != null) result.addAll(interiorQuads.computeIfAbsent(joins,
                    joinMask -> FoundryTankInteriorFrameJoins.bake(joinMask, frame.getParticleIcon())));
        }
        if (renderType != null) {
            List<BakedQuad> joined = FoundryTankFrameQuadJoiner.join(result);
            cutoutMeshes.putIfAbsent(key, joined);
            return joined;
        }
        return result;
    }

    @Override
    public ChunkRenderTypeSet getRenderTypes(BlockState state, RandomSource rand, ModelData data) {
        ChunkRenderTypeSet base = originalModel.getRenderTypes(state, rand, data);
        Long mask = data.get(CORRECTION_MASK);
        Integer joins = data.get(INTERIOR_JOINS);
        return (mask != null && mask != 0L) || (joins != null && joins != 0)
                ? ChunkRenderTypeSet.union(base, ChunkRenderTypeSet.of(RenderType.cutout())) : base;
    }

    @Override
    public @NotNull ModelData getModelData(
            @NotNull BlockAndTintGetter level,
            @NotNull BlockPos pos,
            @NotNull BlockState state,
            @NotNull ModelData modelData
    ) {
        ModelData base =
                originalModel.getModelData(
                        level,
                        pos,
                        state,
                        modelData
                );

        if (!state.is(ModBlocks.FOUNDRY_TANK.get())) {
            return base;
        }

        Set<BlockPos> neighborhood = FoundryTankFrameConnections.collect(pos, (from, direction) -> {
            BlockState first = level.getBlockState(from);
            BlockState second = level.getBlockState(from.relative(direction));
            return first.is(ModBlocks.FOUNDRY_TANK.get()) && second.is(ModBlocks.FOUNDRY_TANK.get())
                    && first.getValue(connectionProperty(direction))
                    && second.getValue(connectionProperty(direction.getOpposite()));
        });
        long mask = computeCorrectionMask(neighborhood, pos);
        int joins = FoundryTankInteriorFrameJoins.mask(neighborhood::contains,
                direction -> state.getValue(connectionProperty(direction)), pos);
        // Write zero too: model data may carry a previous topology's corrections.
        return base.derive()
                .with(CORRECTION_MASK, mask)
                .with(INTERIOR_JOINS, joins)
                .build();
    }

    private static long computeCorrectionMask(
            Set<BlockPos> level,
            BlockPos pos
    ) {
        long mask = 0L;

        // -------------------------
        // Four vertical side faces
        // -------------------------
        mask |= sideFaceMask(
                level,
                pos,
                Direction.NORTH,
                Direction.WEST,
                Direction.EAST,
                CorrectionPart.SIDE_NORTH_TOP,
                CorrectionPart.SIDE_NORTH_BOTTOM,
                CorrectionPart.SIDE_NORTH_WEST,
                CorrectionPart.SIDE_NORTH_EAST,
                CorrectionPart.JOIN_NORTH_LEFT_ABOVE,
                CorrectionPart.JOIN_NORTH_RIGHT_ABOVE,
                CorrectionPart.JOIN_NORTH_LEFT_BELOW,
                CorrectionPart.JOIN_NORTH_RIGHT_BELOW,
                CorrectionPart.CAP_NORTH_TOP_WEST,
                CorrectionPart.CAP_NORTH_TOP_EAST,
                CorrectionPart.CAP_NORTH_BOTTOM_WEST,
                CorrectionPart.CAP_NORTH_BOTTOM_EAST
        );

        mask |= sideFaceMask(
                level,
                pos,
                Direction.SOUTH,
                Direction.EAST,
                Direction.WEST,
                CorrectionPart.SIDE_SOUTH_TOP,
                CorrectionPart.SIDE_SOUTH_BOTTOM,
                CorrectionPart.SIDE_SOUTH_EAST,
                CorrectionPart.SIDE_SOUTH_WEST,
                CorrectionPart.JOIN_SOUTH_LEFT_ABOVE,
                CorrectionPart.JOIN_SOUTH_RIGHT_ABOVE,
                CorrectionPart.JOIN_SOUTH_LEFT_BELOW,
                CorrectionPart.JOIN_SOUTH_RIGHT_BELOW,
                CorrectionPart.CAP_SOUTH_TOP_EAST,
                CorrectionPart.CAP_SOUTH_TOP_WEST,
                CorrectionPart.CAP_SOUTH_BOTTOM_EAST,
                CorrectionPart.CAP_SOUTH_BOTTOM_WEST
        );

        mask |= sideFaceMask(
                level,
                pos,
                Direction.WEST,
                Direction.SOUTH,
                Direction.NORTH,
                CorrectionPart.SIDE_WEST_TOP,
                CorrectionPart.SIDE_WEST_BOTTOM,
                CorrectionPart.SIDE_WEST_SOUTH,
                CorrectionPart.SIDE_WEST_NORTH,
                CorrectionPart.JOIN_WEST_LEFT_ABOVE,
                CorrectionPart.JOIN_WEST_RIGHT_ABOVE,
                CorrectionPart.JOIN_WEST_LEFT_BELOW,
                CorrectionPart.JOIN_WEST_RIGHT_BELOW,
                CorrectionPart.CAP_WEST_TOP_SOUTH,
                CorrectionPart.CAP_WEST_TOP_NORTH,
                CorrectionPart.CAP_WEST_BOTTOM_SOUTH,
                CorrectionPart.CAP_WEST_BOTTOM_NORTH
        );

        mask |= sideFaceMask(
                level,
                pos,
                Direction.EAST,
                Direction.NORTH,
                Direction.SOUTH,
                CorrectionPart.SIDE_EAST_TOP,
                CorrectionPart.SIDE_EAST_BOTTOM,
                CorrectionPart.SIDE_EAST_NORTH,
                CorrectionPart.SIDE_EAST_SOUTH,
                CorrectionPart.JOIN_EAST_LEFT_ABOVE,
                CorrectionPart.JOIN_EAST_RIGHT_ABOVE,
                CorrectionPart.JOIN_EAST_LEFT_BELOW,
                CorrectionPart.JOIN_EAST_RIGHT_BELOW,
                CorrectionPart.CAP_EAST_TOP_NORTH,
                CorrectionPart.CAP_EAST_TOP_SOUTH,
                CorrectionPart.CAP_EAST_BOTTOM_NORTH,
                CorrectionPart.CAP_EAST_BOTTOM_SOUTH
        );

        // -------------------------
        // UP / DOWN faces
        // -------------------------
        mask |= horizontalFaceMask(
                level,
                pos,
                Direction.UP,
                CorrectionPart.UP_NORTH,
                CorrectionPart.UP_SOUTH,
                CorrectionPart.UP_WEST,
                CorrectionPart.UP_EAST,
                CorrectionPart.CAP_UP_NORTH_WEST,
                CorrectionPart.CAP_UP_NORTH_EAST,
                CorrectionPart.CAP_UP_SOUTH_WEST,
                CorrectionPart.CAP_UP_SOUTH_EAST
        );

        mask |= horizontalFaceMask(
                level,
                pos,
                Direction.DOWN,
                CorrectionPart.DOWN_NORTH,
                CorrectionPart.DOWN_SOUTH,
                CorrectionPart.DOWN_WEST,
                CorrectionPart.DOWN_EAST,
                CorrectionPart.CAP_DOWN_NORTH_WEST,
                CorrectionPart.CAP_DOWN_NORTH_EAST,
                CorrectionPart.CAP_DOWN_SOUTH_WEST,
                CorrectionPart.CAP_DOWN_SOUTH_EAST
        );

        return mask;
    }

    private static long sideFaceMask(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            Direction left,
            Direction right,
            CorrectionPart topPart,
            CorrectionPart bottomPart,
            CorrectionPart leftPart,
            CorrectionPart rightPart,
            CorrectionPart leftAboveJoin,
            CorrectionPart rightAboveJoin,
            CorrectionPart leftBelowJoin,
            CorrectionPart rightBelowJoin,
            CorrectionPart topLeftCap,
            CorrectionPart topRightCap,
            CorrectionPart bottomLeftCap,
            CorrectionPart bottomRightCap
    ) {
        if (isTank(level, pos.relative(face))) {
            return 0L;
        }

        boolean topCorrection =
                needsDiagonalBoundaryCorrection(
                        level,
                        pos,
                        face,
                        Direction.UP
                );

        boolean bottomCorrection =
                needsDiagonalBoundaryCorrection(
                        level,
                        pos,
                        face,
                        Direction.DOWN
                );

        boolean leftCorrection =
                needsDiagonalBoundaryCorrection(
                        level,
                        pos,
                        face,
                        left
                );

        boolean rightCorrection =
                needsDiagonalBoundaryCorrection(
                        level,
                        pos,
                        face,
                        right
                );

        boolean topBoundary =
                !hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        Direction.UP
                );

        boolean bottomBoundary =
                !hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        Direction.DOWN
                );

        boolean leftBoundary =
                !hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        left
                );

        boolean rightBoundary =
                !hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        right
                );

        long mask = 0L;

        if (topCorrection) {
            mask |= topPart.bit();
        }

        if (bottomCorrection) {
            mask |= bottomPart.bit();
        }

        if (leftCorrection) {
            mask |= leftPart.bit();
        }

        if (rightCorrection) {
            mask |= rightPart.bit();
        }

        /*
         * Historical vertical marker join.
         *
         * The old Tank renderer did not use generic side-corner caps here.
         * Instead, when an exposed side frame continues vertically:
         *
         * - the lower Tank adds a 1x1 extension at its top edge;
         * - the upper Tank adds a 2x1 extension at its bottom edge.
         *
         * Only emit the join on a side that is itself a frame boundary.
         */
        boolean continuesAbove =
                hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        Direction.UP
                );

        boolean continuesBelow =
                hasAdjacentExposedFace(
                        level,
                        pos,
                        face,
                        Direction.DOWN
                );

        if (leftBoundary && continuesAbove) {
            mask |= leftAboveJoin.bit();
        }

        if (rightBoundary && continuesAbove) {
            mask |= rightAboveJoin.bit();
        }

        if (leftBoundary && continuesBelow) {
            mask |= leftBelowJoin.bit();
        }

        if (rightBoundary && continuesBelow) {
            mask |= rightBelowJoin.bit();
        }

        /*
         * Same-face 2x2 cavity corner cap:
         *
         *   XX
         *   X.
         *
         * Each missing quadrant is owned exactly once by the block diagonally
         * opposite it.
         */
        if (
                needsSideConcaveCap(
                        level,
                        pos,
                        Direction.UP,
                        left
                )
                        || needsSideProtrusionBaseCap(
                        level,
                        pos,
                        face,
                        Direction.UP,
                        left
                )
        ) {
            mask |= topLeftCap.bit();
        }

        if (
                needsSideConcaveCap(
                        level,
                        pos,
                        Direction.UP,
                        right
                )
                        || needsSideProtrusionBaseCap(
                        level,
                        pos,
                        face,
                        Direction.UP,
                        right
                )
        ) {
            mask |= topRightCap.bit();
        }

        if (
                needsSideConcaveCap(
                        level,
                        pos,
                        Direction.DOWN,
                        left
                )
                        || needsSideProtrusionBaseCap(
                        level,
                        pos,
                        face,
                        Direction.DOWN,
                        left
                )
        ) {
            mask |= bottomLeftCap.bit();
        }

        if (
                needsSideConcaveCap(
                        level,
                        pos,
                        Direction.DOWN,
                        right
                )
                        || needsSideProtrusionBaseCap(
                        level,
                        pos,
                        face,
                        Direction.DOWN,
                        right
                )
        ) {
            mask |= bottomRightCap.bit();
        }

        return mask;
    }

    private static long horizontalFaceMask(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            CorrectionPart northPart,
            CorrectionPart southPart,
            CorrectionPart westPart,
            CorrectionPart eastPart,
            CorrectionPart northWestCap,
            CorrectionPart northEastCap,
            CorrectionPart southWestCap,
            CorrectionPart southEastCap
    ) {
        if (isTank(level, pos.relative(face))) {
            return 0L;
        }

        long mask = 0L;

        if (needsDiagonalBoundaryCorrection(
                level,
                pos,
                face,
                Direction.NORTH
        )) {
            mask |= northPart.bit();
        }

        if (needsDiagonalBoundaryCorrection(
                level,
                pos,
                face,
                Direction.SOUTH
        )) {
            mask |= southPart.bit();
        }

        if (needsDiagonalBoundaryCorrection(
                level,
                pos,
                face,
                Direction.WEST
        )) {
            mask |= westPart.bit();
        }

        if (needsDiagonalBoundaryCorrection(
                level,
                pos,
                face,
                Direction.EAST
        )) {
            mask |= eastPart.bit();
        }

        /*
         * Top/bottom use the same single-owner corner rule as vertical faces.
         * Also restore the pixel at a raised/lowered diagonal footprint: the
         * diagonal exists but protrudes through this face, and neither of its
         * two neighbors continues through the face. Existing cap models fill
         * only the missing 1x1 square; no enlarged or overlapping rail is added.
         */
        if (needsHorizontalCornerCap(
                level,
                pos,
                face,
                Direction.NORTH,
                Direction.WEST
        )) {
            mask |= northWestCap.bit();
        }

        if (needsHorizontalCornerCap(
                level,
                pos,
                face,
                Direction.NORTH,
                Direction.EAST
        )) {
            mask |= northEastCap.bit();
        }

        if (needsHorizontalCornerCap(
                level,
                pos,
                face,
                Direction.SOUTH,
                Direction.WEST
        )) {
            mask |= southWestCap.bit();
        }

        if (needsHorizontalCornerCap(
                level,
                pos,
                face,
                Direction.SOUTH,
                Direction.EAST
        )) {
            mask |= southEastCap.bit();
        }

        return mask;
    }

    private static boolean needsDiagonalBoundaryCorrection(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            Direction edge
    ) {
        BlockPos adjacent =
                pos.relative(edge);

        if (!isTank(level, adjacent)) {
            /*
             * Direct missing neighbor is already represented by the static
             * BlockState model.
             */
            return false;
        }

        /*
         * The adjacent Tank exists, but its corresponding face is occluded by
         * the Tank diagonally in front of it. This is the exact concave edge
         * that direct-neighbor BlockState properties cannot express.
         */
        return isTank(
                level,
                adjacent.relative(face)
        );
    }

    private static boolean hasAdjacentExposedFace(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            Direction edge
    ) {
        BlockPos adjacent =
                pos.relative(edge);

        return isTank(level, adjacent)
                && !isTank(
                level,
                adjacent.relative(face)
        );
    }

    private static boolean needsHorizontalCornerCap(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            Direction first,
            Direction second
    ) {
        return needsSideConcaveCap(level, pos, first, second)
                || needsSideProtrusionBaseCap(level, pos, face, first, second);
    }

    private static boolean needsSideConcaveCap(
            Set<BlockPos> level,
            BlockPos pos,
            Direction vertical,
            Direction horizontal
    ) {
        return isTank(
                level,
                pos.relative(vertical)
        )
                && isTank(
                level,
                pos.relative(horizontal)
        )
                && !isTank(
                level,
                pos.relative(vertical)
                        .relative(horizontal)
        );
    }

    /**
     * Side-facing equivalent of the old raised-footprint corner-cap rule.
     *
     * Side projection:
     *
     *   [A][current]
     *   [D][C]
     *
     * and one additional Tank P protrudes one block outward from D:
     *
     *   P = D.relative(face)
     *
     * The current Tank owns the 1x1 cap at the corner facing D.
     *
     * Requirements:
     * - both orthogonal backing-wall neighbors A/C exist;
     * - diagonal backing Tank D exists;
     * - D has a Tank protruding outward in the rendered face direction;
     * - the protruding Tank has no continuation toward A or C.
     *
     * This is a strict single-owner rule. It reuses the already-correct
     * same-face CAP_* model, so no new geometry can overlap or z-fight.
     */
    private static boolean needsSideProtrusionBaseCap(
            Set<BlockPos> level,
            BlockPos pos,
            Direction face,
            Direction vertical,
            Direction horizontal
    ) {
        BlockPos verticalNeighbor =
                pos.relative(vertical);

        BlockPos horizontalNeighbor =
                pos.relative(horizontal);

        if (
                !isTank(level, verticalNeighbor)
                        || !isTank(level, horizontalNeighbor)
        ) {
            return false;
        }

        BlockPos diagonalBackingTank =
                verticalNeighbor.relative(horizontal);

        if (!isTank(level, diagonalBackingTank)) {
            return false;
        }

        BlockPos protrudingTank =
                diagonalBackingTank.relative(face);

        if (!isTank(level, protrudingTank)) {
            return false;
        }

        /*
         * The protruding Tank's corner must actually be exposed.
         *
         * These two positions are exactly the protruding Tank's neighbors
         * toward the current Tank along the two side-face axes.
         */
        if (
                isTank(
                        level,
                        verticalNeighbor.relative(face)
                )
                        || isTank(
                        level,
                        horizontalNeighbor.relative(face)
                )
        ) {
            return false;
        }

        return true;
    }

    private static boolean isTank(
            Set<BlockPos> level,
            BlockPos pos
    ) {
        return level.contains(pos);
    }

    private static net.minecraft.world.level.block.state.properties.BooleanProperty connectionProperty(Direction direction) {
        return switch (direction) {
            case NORTH -> FoundryTankBlock.NORTH;
            case SOUTH -> FoundryTankBlock.SOUTH;
            case WEST -> FoundryTankBlock.WEST;
            case EAST -> FoundryTankBlock.EAST;
            case UP -> FoundryTankBlock.UP;
            case DOWN -> FoundryTankBlock.DOWN;
        };
    }

    private enum CorrectionPart {
        SIDE_NORTH_TOP("foundry_tank_correction_side_north_top"),
        SIDE_NORTH_BOTTOM("foundry_tank_correction_side_north_bottom"),
        SIDE_NORTH_WEST("foundry_tank_correction_side_north_west"),
        SIDE_NORTH_EAST("foundry_tank_correction_side_north_east"),

        SIDE_SOUTH_TOP("foundry_tank_correction_side_south_top"),
        SIDE_SOUTH_BOTTOM("foundry_tank_correction_side_south_bottom"),
        SIDE_SOUTH_WEST("foundry_tank_correction_side_south_west"),
        SIDE_SOUTH_EAST("foundry_tank_correction_side_south_east"),

        SIDE_WEST_TOP("foundry_tank_correction_side_west_top"),
        SIDE_WEST_BOTTOM("foundry_tank_correction_side_west_bottom"),
        SIDE_WEST_NORTH("foundry_tank_correction_side_west_north"),
        SIDE_WEST_SOUTH("foundry_tank_correction_side_west_south"),

        SIDE_EAST_TOP("foundry_tank_correction_side_east_top"),
        SIDE_EAST_BOTTOM("foundry_tank_correction_side_east_bottom"),
        SIDE_EAST_NORTH("foundry_tank_correction_side_east_north"),
        SIDE_EAST_SOUTH("foundry_tank_correction_side_east_south"),

        UP_NORTH("foundry_tank_correction_up_north"),
        UP_SOUTH("foundry_tank_correction_up_south"),
        UP_WEST("foundry_tank_correction_up_west"),
        UP_EAST("foundry_tank_correction_up_east"),

        DOWN_NORTH("foundry_tank_correction_down_north"),
        DOWN_SOUTH("foundry_tank_correction_down_south"),
        DOWN_WEST("foundry_tank_correction_down_west"),
        DOWN_EAST("foundry_tank_correction_down_east"),

        JOIN_NORTH_LEFT_ABOVE("foundry_tank_correction_join_north_left_above"),
        JOIN_NORTH_RIGHT_ABOVE("foundry_tank_correction_join_north_right_above"),
        JOIN_NORTH_LEFT_BELOW("foundry_tank_correction_join_north_left_below"),
        JOIN_NORTH_RIGHT_BELOW("foundry_tank_correction_join_north_right_below"),

        JOIN_SOUTH_LEFT_ABOVE("foundry_tank_correction_join_south_left_above"),
        JOIN_SOUTH_RIGHT_ABOVE("foundry_tank_correction_join_south_right_above"),
        JOIN_SOUTH_LEFT_BELOW("foundry_tank_correction_join_south_left_below"),
        JOIN_SOUTH_RIGHT_BELOW("foundry_tank_correction_join_south_right_below"),

        JOIN_WEST_LEFT_ABOVE("foundry_tank_correction_join_west_left_above"),
        JOIN_WEST_RIGHT_ABOVE("foundry_tank_correction_join_west_right_above"),
        JOIN_WEST_LEFT_BELOW("foundry_tank_correction_join_west_left_below"),
        JOIN_WEST_RIGHT_BELOW("foundry_tank_correction_join_west_right_below"),

        JOIN_EAST_LEFT_ABOVE("foundry_tank_correction_join_east_left_above"),
        JOIN_EAST_RIGHT_ABOVE("foundry_tank_correction_join_east_right_above"),
        JOIN_EAST_LEFT_BELOW("foundry_tank_correction_join_east_left_below"),
        JOIN_EAST_RIGHT_BELOW("foundry_tank_correction_join_east_right_below"),

        CAP_NORTH_TOP_WEST("foundry_tank_correction_cap_north_top_west"),
        CAP_NORTH_TOP_EAST("foundry_tank_correction_cap_north_top_east"),
        CAP_NORTH_BOTTOM_WEST("foundry_tank_correction_cap_north_bottom_west"),
        CAP_NORTH_BOTTOM_EAST("foundry_tank_correction_cap_north_bottom_east"),

        CAP_SOUTH_TOP_EAST("foundry_tank_correction_cap_south_top_east"),
        CAP_SOUTH_TOP_WEST("foundry_tank_correction_cap_south_top_west"),
        CAP_SOUTH_BOTTOM_EAST("foundry_tank_correction_cap_south_bottom_east"),
        CAP_SOUTH_BOTTOM_WEST("foundry_tank_correction_cap_south_bottom_west"),

        CAP_WEST_TOP_SOUTH("foundry_tank_correction_cap_west_top_south"),
        CAP_WEST_TOP_NORTH("foundry_tank_correction_cap_west_top_north"),
        CAP_WEST_BOTTOM_SOUTH("foundry_tank_correction_cap_west_bottom_south"),
        CAP_WEST_BOTTOM_NORTH("foundry_tank_correction_cap_west_bottom_north"),

        CAP_EAST_TOP_NORTH("foundry_tank_correction_cap_east_top_north"),
        CAP_EAST_TOP_SOUTH("foundry_tank_correction_cap_east_top_south"),
        CAP_EAST_BOTTOM_NORTH("foundry_tank_correction_cap_east_bottom_north"),
        CAP_EAST_BOTTOM_SOUTH("foundry_tank_correction_cap_east_bottom_south"),

        CAP_UP_NORTH_WEST("foundry_tank_correction_cap_up_north_west"),
        CAP_UP_NORTH_EAST("foundry_tank_correction_cap_up_north_east"),
        CAP_UP_SOUTH_WEST("foundry_tank_correction_cap_up_south_west"),
        CAP_UP_SOUTH_EAST("foundry_tank_correction_cap_up_south_east"),

        CAP_DOWN_NORTH_WEST("foundry_tank_correction_cap_down_north_west"),
        CAP_DOWN_NORTH_EAST("foundry_tank_correction_cap_down_north_east"),
        CAP_DOWN_SOUTH_WEST("foundry_tank_correction_cap_down_south_west"),
        CAP_DOWN_SOUTH_EAST("foundry_tank_correction_cap_down_south_east");

        static final CorrectionPart[] VALUES = values();

        private final ModelResourceLocation location;
        private final long bit;

        static {
            if (values().length > Long.SIZE) {
                throw new IllegalStateException(
                        "CorrectionPart exceeds 64 bits; migrate CORRECTION_MASK past long before adding parts."
                );
            }
        }

        CorrectionPart(
                String modelName
        ) {
            this.location =
                    ModelResourceLocation.standalone(
                            ResourceLocation.fromNamespaceAndPath(
                                    KatzencraftMetalsMod.MODID,
                                    "block/" + modelName
                            )
                    );

            this.bit =
                    1L << ordinal();
        }

        ModelResourceLocation location() {
            return location;
        }

        long bit() {
            return bit;
        }
    }
}
