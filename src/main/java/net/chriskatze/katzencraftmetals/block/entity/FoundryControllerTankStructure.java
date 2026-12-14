package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Event-driven logical vessel cache owned by one Foundry Controller.
 *
 * Final invariant:
 * - one logically connected Tank component is one atomic vessel
 * - physically touching Tanks may belong to different vessels
 * - normal placement never allows one logical component to exceed 4 x 4 x 4
 * - a Controller either owns that complete logical component or none of it
 *
 * Tank connection BlockStates are therefore part of structure identity. There
 * is still no Tank BlockEntity and no per-Tank ownership UUID.
 */
final class FoundryControllerTankStructure {

    private static final String ROOT_TAG =
            "ControllerTankStructure";

    private static final String POSITIONS_TAG =
            "TankPositions";

    private static final String REVISION_TAG =
            "Revision";

    private static final Comparator<BlockPos> POSITION_ORDER =
            Comparator
                    .comparingInt(
                            (BlockPos pos) -> pos.getY()
                    )
                    .thenComparingInt(
                            BlockPos::getX
                    )
                    .thenComparingInt(
                            BlockPos::getZ
                    );

    private final FoundryControllerBlockEntity controller;

    private Set<BlockPos> tankPositions =
            Set.of();

    @Nullable
    private FoundryTankNetwork cachedNetwork;

    private int minY;
    private long revision;
    private boolean dirty =
            true;

    FoundryControllerTankStructure(
            FoundryControllerBlockEntity controller
    ) {
        this.controller =
                controller;
    }

    void markDirty() {
        dirty =
                true;
    }

    long getRevision() {
        return revision;
    }

    Set<BlockPos> getTankPositions() {
        ensureResolved();
        return tankPositions;
    }

    /**
     * Returns only the last resolved/synchronized snapshot.
     * Never performs structure discovery.
     */
    Set<BlockPos> peekTankPositions() {
        return tankPositions;
    }

    int getMinY() {
        ensureResolved();
        return minY;
    }

    @Nullable
    FoundryTankNetwork getNetwork() {
        ensureResolved();
        return cachedNetwork;
    }

    boolean contains(
            BlockPos tankPos
    ) {
        return tankPos != null
                && getTankPositions()
                .contains(
                        tankPos
                );
    }

    private void rebuildCachedNetwork() {
        cachedNetwork =
                tankPositions.isEmpty()
                        ? null
                        : new FoundryTankNetwork(
                        controller,
                        tankPositions,
                        minY,
                        revision
                );
    }

    void clearForControllerRemoval() {
        if (
                tankPositions.isEmpty()
                        && !dirty
        ) {
            return;
        }

        tankPositions =
                Set.of();

        minY =
                0;

        dirty =
                false;

        revision++;

        cachedNetwork =
                null;
    }

    /**
     * The only server-side structure resolver.
     *
     * Tank onPlace/onRemove merely marks nearby Controllers dirty. The next
     * Controller server tick observes the final world state and resolves once.
     */
    private void ensureResolved() {
        Level level =
                controller.getLevel();

        if (level == null) {
            return;
        }

        if (level.isClientSide()) {
            return;
        }

        if (!dirty) {
            return;
        }

        Set<BlockPos> oldPositions =
                tankPositions;

        for (BlockPos attachmentPos : controller.getValidTankAttachmentPositions()) {
            if (!level.hasChunkAt(attachmentPos)) {
                return;
            }
        }

        if (!oldPositions.isEmpty() && hasUnloadedBoundary(level, oldPositions)) {
            return;
        }

        @Nullable
        Set<BlockPos> discovered =
                discoverBestLogicalComponent(
                        level
                );

        if (discovered == null) {
            return;
        }

        FoundryTankStructureValidation.ValidationResult validation =
                FoundryTankStructureValidation.validate(
                        discovered
                );

        if (!validation.valid()) {
            discovered =
                    Set.of();

            minY =
                    0;
        } else {
            minY =
                    validation.minY();
        }

        tankPositions =
                Set.copyOf(
                        discovered
                );

        dirty =
                false;

        boolean structureChanged =
                !oldPositions.equals(
                        tankPositions
                );

        if (structureChanged) {
            revision++;
        }

        rebuildCachedNetwork();

        if (!structureChanged) {
            return;
        }

        boolean handoffSent = controller.getTankStorage()
                .onTankStructureChanged(
                        oldPositions,
                        tankPositions
                );

        /*
         * One final Controller packet after structure + storage agree.
         */
        if (!handoffSent) {
            controller.syncToClient();
        }

        Set<BlockPos> changedPositions =
                new HashSet<>(
                        oldPositions
                );

        changedPositions.addAll(
                tankPositions
        );

        markNearbyControllersDirty(
                level,
                changedPositions,
                controller
        );
    }

    /**
     * Finds complete LOGICAL components touching this Controller and chooses one
     * valid atomic vessel.
     *
     * Two Tank blocks can occupy neighboring positions without belonging to the
     * same component. The six FoundryTankBlock face properties decide whether
     * an edge exists.
     */
    @Nullable
    private Set<BlockPos> discoverBestLogicalComponent(
            Level level
    ) {
        Candidate best =
                Candidate.empty();

        Set<BlockPos> alreadyChecked =
                new HashSet<>();

        for (
                BlockPos attachmentPos :
                controller.getValidTankAttachmentPositions()
        ) {
            if (!level.hasChunkAt(attachmentPos)) {
                return null;
            }

            if (!isTank(
                    level,
                    attachmentPos
            )) {
                continue;
            }

            if (
                    alreadyChecked.contains(
                            attachmentPos
                    )
            ) {
                continue;
            }

            @Nullable
            Set<BlockPos> component =
                    collectLogicalComponentChecked(
                            level,
                            attachmentPos
                    );

            if (component == null) {
                return null;
            }

            alreadyChecked.addAll(
                    component
            );

            FoundryTankStructureValidation.ValidationResult validation =
                    FoundryTankStructureValidation.validate(
                            component
                    );

            if (
                    !validation.valid()
                            || !controller.canOwnTankLayout(
                            component
                    )
                            || !isPreferredControllerForComponent(
                            level,
                            component
                    )
            ) {
                continue;
            }

            Candidate candidate =
                    Candidate.of(
                            component,
                            validation.minY(),
                            intersects(
                                    peekTankPositions(),
                                    component
                            )
                    );

            if (candidate.isBetterThan(best)) {
                best =
                        candidate;
            }
        }

        return best.positions();
    }

    /**
     * Bounded BFS over one logical Tank vessel.
     *
     * A physical Tank neighbor is traversed only if BOTH BlockStates mark their
     * shared face as connected. This is what allows two complete Foundries to
     * sit directly beside each other without merging.
     */
    private static Set<BlockPos> collectLogicalComponent(Level level, BlockPos startPos) {
        return collectLogicalComponent(level,startPos,false);
    }

    @Nullable
    private static Set<BlockPos> collectLogicalComponentChecked(Level level, BlockPos startPos) {
        if (!level.hasChunkAt(startPos)) return null;
        Set<BlockPos> connected = new LinkedHashSet<>();
        if (!isTank(level, startPos)) return connected;
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        BlockPos start = startPos.immutable();
        connected.add(start);
        queue.addLast(start);
        while (!queue.isEmpty()) {
            BlockPos current = queue.removeFirst();
            for (Direction direction : Direction.values()) {
                BlockPos next = current.relative(direction);
                if (!level.hasChunkAt(next)) return null;
                if (!FoundryTankBlock.areTanksConnected(level, current, direction)) continue;
                if (connected.contains(next)) continue;
                BlockPos immutable = next.immutable();
                connected.add(immutable);
                if (connected.size() > FoundryTankNetwork.MAX_TANK_COUNT) return connected;
                queue.addLast(immutable);
            }
        }
        return connected;
    }

    private static boolean hasUnloadedBoundary(Level level, Collection<BlockPos> positions) {
        for (BlockPos pos : positions) {
            if (!level.hasChunkAt(pos)) return true;
            for (Direction direction : Direction.values()) {
                if (!level.hasChunkAt(pos.relative(direction))) return true;
            }
        }
        return false;
    }

    static Set<BlockPos> collectLogicalComponent(Level level, BlockPos startPos, boolean loadedOnly) {
        if (loadedOnly && !level.hasChunkAt(startPos)) return Set.of();
        Set<BlockPos> connected =
                new LinkedHashSet<>();

        if (!isTank(
                level,
                startPos
        )) {
            return connected;
        }

        ArrayDeque<BlockPos> queue =
                new ArrayDeque<>();

        BlockPos start =
                startPos.immutable();

        connected.add(start);
        queue.addLast(start);

        while (!queue.isEmpty()) {
            BlockPos current =
                    queue.removeFirst();

            for (Direction direction : Direction.values()) {
                if (loadedOnly && !level.hasChunkAt(current.relative(direction))) return Set.of();
                if (
                        !FoundryTankBlock.areTanksConnected(
                                level,
                                current,
                                direction
                        )
                ) {
                    continue;
                }

                BlockPos next =
                        current.relative(
                                direction
                        );

                if (
                        connected.contains(
                                next
                        )
                ) {
                    continue;
                }

                BlockPos immutable =
                        next.immutable();

                connected.add(
                        immutable
                );

                /*
                 * Placement prevents this in normal play. Keep the resolver
                 * bounded for old/bad saves or command-created structures.
                 */
                if (
                        connected.size()
                                > FoundryTankNetwork.MAX_TANK_COUNT
                ) {
                    return connected;
                }

                queue.addLast(
                        immutable
                );
            }
        }

        return connected;
    }

    /**
     * Exactly one Controller may own one complete logical component.
     *
     * Existing ownership wins over a newly placed competing Controller. If two
     * cached incumbents exist, block-position order gives a deterministic
     * winner independent of tick order.
     */
    private boolean isPreferredControllerForComponent(
            Level level,
            Set<BlockPos> component
    ) {
        boolean currentIncumbent =
                intersects(
                        peekTankPositions(),
                        component
                );

        BlockPos currentPos =
                controller.getBlockPos();

        Set<BlockPos> checkedControllerPositions =
                new HashSet<>();

        for (BlockPos tankPos : component) {
            for (Direction direction : Direction.Plane.HORIZONTAL) {
                BlockPos possibleControllerPos =
                        tankPos.relative(
                                direction
                        );

                if (
                        !checkedControllerPositions.add(
                                possibleControllerPos
                        )
                ) {
                    continue;
                }

                if (!level.hasChunkAt(possibleControllerPos)) {
                    continue;
                }

                BlockEntity blockEntity =
                        level.getBlockEntity(
                                possibleControllerPos
                        );

                if (
                        !(blockEntity
                                instanceof FoundryControllerBlockEntity other)
                                || other == controller
                                || !other.canOwnTankLayout(
                                component
                        )
                ) {
                    continue;
                }

                boolean otherIncumbent =
                        intersects(
                                other.getTankStructure()
                                        .peekTankPositions(),
                                component
                        );

                if (currentIncumbent != otherIncumbent) {
                    if (otherIncumbent) {
                        return false;
                    }

                    continue;
                }

                if (
                        POSITION_ORDER.compare(
                                other.getBlockPos(),
                                currentPos
                        ) < 0
                ) {
                    return false;
                }
            }
        }

        return true;
    }

    private static boolean intersects(
            Set<BlockPos> first,
            Set<BlockPos> second
    ) {
        if (
                first == null
                        || second == null
                        || first.isEmpty()
                        || second.isEmpty()
        ) {
            return false;
        }

        Set<BlockPos> smaller =
                first.size() <= second.size()
                        ? first
                        : second;

        Set<BlockPos> larger =
                smaller == first
                        ? second
                        : first;

        for (BlockPos pos : smaller) {
            if (larger.contains(pos)) {
                return true;
            }
        }

        return false;
    }

    private static int countColumns(
            Set<BlockPos> positions
    ) {
        Set<Long> columns =
                new HashSet<>();

        for (BlockPos pos : positions) {
            columns.add(
                    (((long) pos.getX()) << 32)
                            ^ (
                            pos.getZ()
                                    & 0xFFFFFFFFL
                    )
            );
        }

        return columns.size();
    }

    static boolean isTank(
            Level level,
            BlockPos pos
    ) {
        return level != null
                && pos != null
                && level.getBlockState(
                pos
        ).is(
                ModBlocks.FOUNDRY_TANK.get()
        );
    }

    static void markNearbyControllersDirty(
            Level level,
            BlockPos changedTankPos
    ) {
        markNearbyControllersDirty(
                level,
                changedTankPos,
                null
        );
    }

    private static void markNearbyControllersDirty(
            Level level,
            BlockPos changedTankPos,
            @Nullable FoundryControllerBlockEntity excludedController
    ) {
        if (changedTankPos == null) {
            return;
        }
        markNearbyControllersDirty(level, Set.of(changedTankPos), excludedController);
    }

    static void markNearbyControllersDirty(
            Level level,
            Collection<BlockPos> changedPositions,
            @Nullable FoundryControllerBlockEntity excludedController
    ) {
        if (
                level == null
                        || level.isClientSide()
                        || changedPositions == null
                        || changedPositions.isEmpty()
        ) {
            return;
        }

        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        int maxZ = Integer.MIN_VALUE;
        for (BlockPos pos : changedPositions) {
            if (pos.getX() < minX) minX = pos.getX();
            if (pos.getY() < minY) minY = pos.getY();
            if (pos.getZ() < minZ) minZ = pos.getZ();
            if (pos.getX() > maxX) maxX = pos.getX();
            if (pos.getY() > maxY) maxY = pos.getY();
            if (pos.getZ() > maxZ) maxZ = pos.getZ();
        }

        int horizontalRadius = FoundryTankNetwork.MAX_LONG_SIDE;
        int verticalRadius = FoundryTankNetwork.MAX_HEIGHT - 1;
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (int y = minY - verticalRadius; y <= maxY + verticalRadius; y++) {
            for (int x = minX - horizontalRadius; x <= maxX + horizontalRadius; x++) {
                for (int z = minZ - horizontalRadius; z <= maxZ + horizontalRadius; z++) {
                    cursor.set(x, y, z);
                    if (!level.hasChunkAt(cursor)) {
                        continue;
                    }
                    BlockEntity blockEntity = level.getBlockEntity(cursor);
                    if (
                            blockEntity instanceof FoundryControllerBlockEntity foundryController
                                    && foundryController != excludedController
                    ) {
                        foundryController.markTankStructureDirty();
                    }
                }
            }
        }
    }

    @Nullable
    static FoundryControllerBlockEntity findControllerForTank(
            Level level,
            BlockPos tankPos
    ) {
        return findControllerForTank(level,tankPos,false);
    }

    static FoundryControllerBlockEntity findControllerForTank(Level level,BlockPos tankPos,boolean loadedOnly) {
        if (
                level == null
                        || tankPos == null
        ) {
            return null;
        }

        int horizontalRadius =
                FoundryTankNetwork.MAX_LONG_SIDE;

        int verticalRadius =
                FoundryTankNetwork.MAX_HEIGHT
                        - 1;

        FoundryControllerBlockEntity best =
                null;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (
                int y =
                tankPos.getY()
                        - verticalRadius;
                y <= tankPos.getY()
                        + verticalRadius;
                y++
        ) {
            for (
                    int x =
                    tankPos.getX()
                            - horizontalRadius;
                    x <= tankPos.getX()
                            + horizontalRadius;
                    x++
            ) {
                for (
                        int z =
                        tankPos.getZ()
                                - horizontalRadius;
                    z <= tankPos.getZ()
                            + horizontalRadius;
                    z++
            ) {
                    cursor.set(x, y, z);
                    if (loadedOnly && !level.hasChunkAt(cursor)) continue;
                    BlockEntity blockEntity =
                            level.getBlockEntity(cursor);

                    if (
                            !(blockEntity
                                    instanceof FoundryControllerBlockEntity
                                    candidate)
                    ) {
                        continue;
                    }

                    FoundryTankNetwork network =
                            candidate
                                    .getOwnedTankNetwork();

                    if (
                            network == null
                                    || !network
                                    .getTankPositions()
                                    .contains(
                                            tankPos
                                    )
                    ) {
                        continue;
                    }

                    if (
                            best == null
                                    || POSITION_ORDER.compare(
                                    candidate.getBlockPos(),
                                    best.getBlockPos()
                            ) < 0
                    ) {
                        best =
                                candidate;
                    }
                }
            }
        }

        return best;
    }

    @Nullable
    static FoundryControllerBlockEntity findControllerByIdNear(
            Level level,
            BlockPos around,
            java.util.UUID controllerId
    ) {
        if (
                level == null
                        || around == null
                        || controllerId == null
        ) {
            return null;
        }

        int horizontalRadius =
                FoundryTankNetwork.MAX_LONG_SIDE
                        + 1;

        int verticalRadius =
                FoundryTankNetwork.MAX_HEIGHT;

        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();

        for (
                int y =
                around.getY()
                        - verticalRadius;
                y <= around.getY()
                        + verticalRadius;
                y++
        ) {
            for (
                    int x =
                    around.getX()
                            - horizontalRadius;
                x <= around.getX()
                        + horizontalRadius;
                x++
            ) {
                for (
                        int z =
                        around.getZ()
                                - horizontalRadius;
                    z <= around.getZ()
                            + horizontalRadius;
                    z++
            ) {
                    cursor.set(x, y, z);
                    if (!level.hasChunkAt(cursor)) {
                        continue;
                    }
                    BlockEntity blockEntity =
                            level.getBlockEntity(cursor);

                    if (
                            blockEntity
                                    instanceof FoundryControllerBlockEntity
                                    candidate
                                    && controllerId.equals(
                                    candidate
                                            .getControllerId()
                            )
                    ) {
                        return candidate;
                    }
                }
            }
        }

        return null;
    }

    /**
     * Persistence is deliberately PURE.
     *
     * Never call ensureResolved() here. A save/update packet must not be able to
     * consume the dirty flag while a block mutation is in flight.
     */
    void save(
            CompoundTag parent
    ) {
        CompoundTag tag =
                new CompoundTag();

        long[] positions =
                tankPositions.stream()
                        .sorted(
                                POSITION_ORDER
                        )
                        .mapToLong(
                                BlockPos::asLong
                        )
                        .toArray();

        tag.putLongArray(
                POSITIONS_TAG,
                positions
        );

        tag.putLong(
                REVISION_TAG,
                revision
        );

        parent.put(
                ROOT_TAG,
                tag
        );
    }

    void load(
            CompoundTag parent
    ) {
        tankPositions =
                Set.of();

        cachedNetwork =
                null;

        minY =
                0;

        dirty =
                true;

        if (
                !parent.contains(
                        ROOT_TAG,
                        Tag.TAG_COMPOUND
                )
        ) {
            return;
        }

        CompoundTag tag =
                parent.getCompound(
                        ROOT_TAG
                );

        Set<BlockPos> loaded =
                new LinkedHashSet<>();

        if (
                tag.contains(
                        POSITIONS_TAG,
                        Tag.TAG_LONG_ARRAY
                )
        ) {
            for (
                    long packed :
                    tag.getLongArray(
                            POSITIONS_TAG
                    )
            ) {
                loaded.add(
                        BlockPos.of(
                                packed
                        ).immutable()
                );
            }
        }

        tankPositions =
                Set.copyOf(
                        loaded
                );

        revision =
                Math.max(
                        revision,
                        tag.getLong(
                                REVISION_TAG
                        )
                );

        FoundryTankStructureValidation.ValidationResult validation =
                FoundryTankStructureValidation.validate(
                        tankPositions
                );

        if (validation.valid()) {
            minY =
                    validation.minY();
        } else {
            tankPositions =
                    Set.of();

            minY =
                    0;
        }

        rebuildCachedNetwork();
    }

    private record Candidate(
            Set<BlockPos> positions,
            int columnCount,
            int minX,
            int minZ,
            int baseY,
            boolean incumbent
    ) {
        static Candidate empty() {
            return new Candidate(
                    Set.of(),
                    0,
                    Integer.MAX_VALUE,
                    Integer.MAX_VALUE,
                    Integer.MAX_VALUE,
                    false
            );
        }

        static Candidate of(
                Set<BlockPos> positions,
                int baseY,
                boolean incumbent
        ) {
            int minX =
                    positions.stream()
                            .mapToInt(
                                    BlockPos::getX
                            )
                            .min()
                            .orElse(
                                    Integer.MAX_VALUE
                            );

            int minZ =
                    positions.stream()
                            .mapToInt(
                                    BlockPos::getZ
                            )
                            .min()
                            .orElse(
                                    Integer.MAX_VALUE
                            );

            return new Candidate(
                    Set.copyOf(
                            positions
                    ),
                    countColumns(
                            positions
                    ),
                    minX,
                    minZ,
                    baseY,
                    incumbent
            );
        }

        boolean isBetterThan(
                Candidate other
        ) {
            if (
                    other == null
                            || other.positions.isEmpty()
            ) {
                return !positions.isEmpty();
            }

            if (positions.isEmpty()) {
                return false;
            }

            if (incumbent != other.incumbent) {
                return incumbent;
            }

            if (
                    positions.size()
                            != other.positions.size()
            ) {
                return positions.size()
                        > other.positions.size();
            }

            if (
                    columnCount
                            != other.columnCount
            ) {
                return columnCount
                        > other.columnCount;
            }

            if (
                    baseY
                            != other.baseY
            ) {
                return baseY
                        < other.baseY;
            }

            if (
                    minX
                            != other.minX
            ) {
                return minX
                        < other.minX;
            }

            return minZ
                    < other.minZ;
        }
    }
}
