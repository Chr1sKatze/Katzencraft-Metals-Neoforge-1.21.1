package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Controller-owned authoritative molten storage for the Foundry Tank structure.
 *
 * Active vessels use this pooled storage; detached vessels are held once in
 * dimension SavedData until a replacement Controller claims them.
 */
final class FoundryControllerTankStorage {

    private static final String ROOT_TAG =
            "ControllerTankStorage";

    private static final String CONTENTS_TAG =
            "Contents";

    private static final String POSITIONS_TAG =
            "TankPositions";

    private static final Comparator<BlockPos> POSITION_ORDER =
            Comparator
                    .comparingInt((BlockPos pos) -> pos.getY())
                    .thenComparingInt(BlockPos::getX)
                    .thenComparingInt(BlockPos::getZ);

    private final FoundryControllerBlockEntity controller;

    private final Map<ResourceLocation, Integer> contents =
            new LinkedHashMap<>();

    /* Runtime-only mutation revision for cheap same-tick scheduling caches. */
    private long revision;
    private long lightingRevision = -1;
    private BlockPos vesselAnchor;

    /**
     * Exact physical Tank layout represented by the current controller store.
     * It is persisted so capacity and client visual state are deterministic.
     */
    private Set<BlockPos> boundTankPositions =
            Set.of();

    private Set<BlockPos> cachedLayerPositions = Set.of();
    private int cachedLayerMinY;
    private int[] cachedTanksPerLayer = new int[0];
    private long cachedContentsRevision = -1L;
    private Map<ResourceLocation, Integer> cachedContentsSnapshot = Map.of();

    FoundryControllerTankStorage(
            FoundryControllerBlockEntity controller
    ) {
        this.controller = controller;
    }

    // =========================
    // NETWORK BINDING
    // =========================

    void ensureBound(
            FoundryTankNetwork network
    ) {
        Level level = controller.getLevel();

        if (
                level == null
                        || network == null
                        || !controller.getControllerId()
                        .equals(network.getOwnerId())
        ) {
            return;
        }

        /*
         * Client copies are populated exclusively by the Controller update tag.
         * No client-side structure/storage discovery occurs here.
         */
        if (level.isClientSide()) {
            return;
        }

        Set<BlockPos> currentPositions =
                immutablePositions(network.getTankPositions());

        if (currentPositions.isEmpty()) {
            boolean changed =
                    !contents.isEmpty()
                            || !boundTankPositions.isEmpty();

            var previousPositions = boundTankPositions;
            contents.clear();
            boundTankPositions = Set.of();
            FoundryMoltenLighting.update(level, previousPositions, snapshot());

            if (changed) {
                revision++;
                controller.setChanged();
                controller.syncToClient();
            }

            return;
        }

        boolean positionsChanged =
                !boundTankPositions.equals(currentPositions);

        if (positionsChanged) {
            onTankStructureChanged(boundTankPositions, currentPositions);
        }

        boolean normalized =
                normalizeToCapacity(network.getCapacity());

        if (positionsChanged || normalized) {
            revision++;
            controller.setChanged();
            controller.syncToClient();
        }
        // Also reconciles persisted layouts on first access after chunk/world load.
        refreshLighting();
    }

    /**
     * Called by the event-driven structure cache when the physical vessel
     * changes. Existing Controller contents remain authoritative; only capacity
     * may force top-layer overflow.
     */
    boolean onTankStructureChanged(
            Set<BlockPos> oldPositions,
            Set<BlockPos> newPositions
    ) {
        Level level = controller.getLevel();

        if (level == null || level.isClientSide()) {
            return false;
        }

        Set<BlockPos> normalizedNew =
                immutablePositions(newPositions);

        if (!boundTankPositions.isEmpty() && !normalizedNew.containsAll(boundTankPositions)) {
            var old = snapshot();
            var overlap = new java.util.HashSet<>(boundTankPositions); overlap.retainAll(normalizedNew);
            if (overlap.isEmpty() && level instanceof net.minecraft.server.level.ServerLevel server) {
                FoundryDetachedVessels.get(server).put(java.util.UUID.randomUUID(), old);
                contents.clear();
            } else replace(old.retain(overlap));
        }
        boolean visualHandoff=false;
        if (level instanceof net.minecraft.server.level.ServerLevel server && !normalizedNew.isEmpty()) {
            var recovered = FoundryDetachedVessels.get(server).claim(normalizedNew, contents.isEmpty(), false);
            if (recovered.isPresent()) {
                contents.putAll(recovered.get().contents());
                vesselAnchor=recovered.get().anchor();visualHandoff=true;
            }
        }
        boundTankPositions = normalizedNew;
        if(vesselAnchor==null||!boundTankPositions.contains(vesselAnchor))
            vesselAnchor=boundTankPositions.stream().min(FoundryVesselSnapshot.ORDER).orElse(null);

        int capacity =
                normalizedNew.size()
                        * FoundryTankNetwork.TANK_CAPACITY;

        normalizeToCapacity(capacity);

        if (normalizedNew.isEmpty()) {
            contents.clear();
        }

        var lightingPositions = new java.util.HashSet<>(oldPositions);
        lightingPositions.addAll(normalizedNew);
        FoundryMoltenLighting.update(level, lightingPositions, snapshot());
        /*
         * Physical Tank BlockStates are independent from molten-storage state.
         * FoundryControllerTankStructure performs the one Controller sync after
         * both structure positions and pooled contents are final.
         */
        revision++;
        refreshLighting();
        controller.setChanged();
        if(visualHandoff && level instanceof net.minecraft.server.level.ServerLevel server && !server.players().isEmpty()) {
            net.chriskatze.katzencraftmetals.network.FoundryDetachedSync.handoff(server,controller,normalizedNew);
            return true;
        }
        return false;
    }

    private void refreshLighting() {
        if (lightingRevision == revision || controller.getLevel() == null || controller.getLevel().isClientSide()) return;
        FoundryMoltenLighting.update(controller.getLevel(), boundTankPositions, snapshot());
        lightingRevision = revision;
    }

    FoundryVesselSnapshot snapshot() {
        var anchor = vesselAnchor != null && boundTankPositions.contains(vesselAnchor) ? vesselAnchor : boundTankPositions.stream().min(FoundryVesselSnapshot.ORDER).orElse(controller.getBlockPos());
        return new FoundryVesselSnapshot(anchor, boundTankPositions, contents, controller.getBlockPos());
    }
    void replace(FoundryVesselSnapshot snapshot) {
        var previousPositions = boundTankPositions;
        contents.clear();contents.putAll(snapshot.contents());boundTankPositions=snapshot.positions();vesselAnchor=snapshot.anchor();revision++;controller.setChanged();
        var affected = new java.util.HashSet<>(previousPositions); affected.addAll(boundTankPositions);
        FoundryMoltenLighting.update(controller.getLevel(), affected, snapshot());
    }
    void detachForControllerRemoval() {
        if(controller.getLevel() instanceof net.minecraft.server.level.ServerLevel server && !boundTankPositions.isEmpty())
            FoundryDetachedVessels.get(server).put(java.util.UUID.randomUUID(), snapshot());
        clearForControllerRemoval();
    }

    void clearForControllerRemoval() {
        contents.clear();
        boundTankPositions = Set.of();
        revision++;

        controller.setChanged();
    }

    Set<BlockPos> getBoundTankPositions() {
        return boundTankPositions;
    }

    long getRevision() {
        return revision;
    }

    /*
     * Persistence must not resolve structure state. The last resolved
     * boundTankPositions + contents snapshot is internally consistent, and a
     * server load revalidates physical structure on the next Controller tick.
     */

    // =========================
    // AUTHORITATIVE STORAGE API
    // =========================

    Map<ResourceLocation, Integer> getContents(
            FoundryTankNetwork network
    ) {
        ensureBound(network);
        if (cachedContentsRevision != revision) {
            cachedContentsSnapshot = Map.copyOf(contents);
            cachedContentsRevision = revision;
        }
        return cachedContentsSnapshot;
    }

    int getAmount(
            FoundryTankNetwork network,
            ResourceLocation metal
    ) {
        if (metal == null) {
            return 0;
        }

        ensureBound(network);
        return contents.getOrDefault(metal, 0);
    }

    int getTotalAmount(
            FoundryTankNetwork network
    ) {
        ensureBound(network);
        return total(contents);
    }

    boolean canAccept(
            FoundryTankNetwork network,
            ResourceLocation metal,
            int amount
    ) {
        if (
                metal == null
                        || !ModMoltenMetals.contains(metal)
                        || amount <= 0
        ) {
            return false;
        }

        ensureBound(network);

        return amount <= network.getCapacity() - total(contents);
    }

    int insert(
            FoundryTankNetwork network,
            ResourceLocation metal,
            int requestedAmount
    ) {
        if (
                metal == null
                        || !ModMoltenMetals.contains(metal)
                        || requestedAmount <= 0
        ) {
            return 0;
        }

        ensureBound(network);

        int accepted =
                Math.min(
                        requestedAmount,
                        network.getCapacity()
                                - total(contents)
                );

        if (accepted <= 0) {
            return 0;
        }

        contents.merge(
                metal,
                accepted,
                Integer::sum
        );

        normalizeToCapacity(
                network.getCapacity()
        );

        revision++;
        refreshLighting();
        controller.setChanged();
        controller.syncToClient();
        return accepted;
    }

    int extract(
            FoundryTankNetwork network,
            ResourceLocation metal,
            int requestedAmount
    ) {
        if (
                metal == null
                        || requestedAmount <= 0
        ) {
            return 0;
        }

        ensureBound(network);

        int stored =
                contents.getOrDefault(
                        metal,
                        0
                );

        int extracted =
                Math.min(
                        requestedAmount,
                        stored
                );

        if (extracted <= 0) {
            return 0;
        }

        int remaining =
                stored - extracted;

        if (remaining > 0) {
            contents.put(
                    metal,
                    remaining
            );
        } else {
            contents.remove(metal);
        }

        revision++;
        refreshLighting();
        controller.setChanged();
        controller.syncToClient();
        return extracted;
    }

    boolean applyAlloyBatch(
            FoundryTankNetwork network,
            Map<ResourceLocation, Integer> requiredIngredients,
            ResourceLocation outputMetal,
            int outputAmount
    ) {
        if (
                requiredIngredients == null
                        || requiredIngredients.isEmpty()
                        || outputMetal == null
                        || !ModMoltenMetals.contains(outputMetal)
                        || outputAmount <= 0
        ) {
            return false;
        }

        ensureBound(network);

        long totalInput = 0L;
        for (Map.Entry<ResourceLocation, Integer> entry : requiredIngredients.entrySet()) {
            ResourceLocation metal = entry.getKey();
            int required = entry.getValue() == null ? 0 : entry.getValue();
            if (metal == null || required <= 0 || contents.getOrDefault(metal, 0) < required) {
                return false;
            }
            totalInput += required;
        }

        long resultingTotal = (long) total(contents) - totalInput + outputAmount;
        if (resultingTotal > network.getCapacity()) {
            return false;
        }

        for (Map.Entry<ResourceLocation, Integer> entry : requiredIngredients.entrySet()) {
            ResourceLocation metal = entry.getKey();
            int remaining = contents.getOrDefault(metal, 0) - entry.getValue();
            if (remaining > 0) {
                contents.put(metal, remaining);
            } else {
                contents.remove(metal);
            }
        }

        contents.merge(outputMetal, outputAmount, Integer::sum);
        normalizeToCapacity(network.getCapacity());

        revision++;
        refreshLighting();
        controller.setChanged();
        controller.syncToClient();
        return true;
    }

    boolean hasMetalAtHeight(
            FoundryTankNetwork network,
            int tankY,
            ResourceLocation metal
    ) {
        if (metal == null) {
            return false;
        }

        ensureBound(network);

        if (contents.getOrDefault(metal, 0) <= 0) {
            return false;
        }

        ensureLayerCache(network.getTankPositions());

        Map<ResourceLocation, Integer> remaining =
                new HashMap<>(contents);

        for (int i = 0; i < cachedTanksPerLayer.length; i++) {
            int count = cachedTanksPerLayer[i];
            if (count <= 0) continue;
            int layerY = cachedLayerMinY + i;
            int freeInLayer = count * FoundryTankNetwork.TANK_CAPACITY;

            for (
                    MoltenMetalDefinition definition :
                    ModMoltenMetals.heaviestFirst()
            ) {
                if (freeInLayer <= 0) {
                    break;
                }

                int available =
                        remaining.getOrDefault(
                                definition.id(),
                                0
                        );

                if (available <= 0) {
                    continue;
                }

                int placed =
                        Math.min(
                                freeInLayer,
                                available
                        );

                if (
                        layerY == tankY
                                && definition.id().equals(metal)
                                && placed > 0
                ) {
                    return true;
                }

                int left =
                        available - placed;

                if (left > 0) {
                    remaining.put(
                            definition.id(),
                            left
                    );
                } else {
                    remaining.remove(
                            definition.id()
                    );
                }

                freeInLayer -=
                        placed;
            }
        }

        return false;
    }

    float getLocalVisualMoltenAmount(
            FoundryTankNetwork network,
            BlockPos tankPos
    ) {
        if (
                tankPos == null
                        || !network.getTankPositions()
                        .contains(tankPos)
        ) {
            return 0.0f;
        }

        ensureBound(network);

        ensureLayerCache(network.getTankPositions());

        int remaining =
                total(contents);

        for (int i = 0; i < cachedTanksPerLayer.length; i++) {
            int count = cachedTanksPerLayer[i];
            if (count <= 0) continue;
            int layerY = cachedLayerMinY + i;
            int layerCapacity = count * FoundryTankNetwork.TANK_CAPACITY;

            int amountInLayer =
                    Math.min(
                            remaining,
                            layerCapacity
                    );

            if (layerY == tankPos.getY()) {
                return Mth.clamp(
                        (float) amountInLayer
                                / count,
                        0.0f,
                        FoundryTankNetwork.TANK_CAPACITY
                );
            }

            remaining -=
                    amountInLayer;
        }

        return 0.0f;
    }

    // =========================
    // PERSISTENCE
    // =========================

    void save(
            CompoundTag parent
    ) {
        CompoundTag storageTag =
                new CompoundTag();

        storageTag.put(
                CONTENTS_TAG,
                FoundryAlloyAmounts.writeAmounts(
                        contents
                )
        );

        long[] positions =
                boundTankPositions
                        .stream()
                        .sorted(POSITION_ORDER)
                        .mapToLong(BlockPos::asLong)
                        .toArray();

        storageTag.putLongArray(
                POSITIONS_TAG,
                positions
        );
        if(!boundTankPositions.isEmpty())storageTag.putLong("Anchor",snapshot().anchor().asLong());

        parent.put(
                ROOT_TAG,
                storageTag
        );
    }

    void saveClientUpdate(CompoundTag parent) {
        CompoundTag storageTag = new CompoundTag();
        storageTag.put(CONTENTS_TAG, FoundryAlloyAmounts.writeAmounts(contents));
        if (!boundTankPositions.isEmpty()) {
            storageTag.putLong("Anchor", snapshot().anchor().asLong());
        }
        parent.put(ROOT_TAG, storageTag);
    }

    void load(
            CompoundTag parent
    ) {
        contents.clear();
        boundTankPositions = Set.of();
        vesselAnchor = null;
        cachedContentsRevision = -1L;
        cachedContentsSnapshot = Map.of();
        revision++;

        if (!parent.contains(ROOT_TAG, Tag.TAG_COMPOUND)) {
            return;
        }

        CompoundTag storageTag = parent.getCompound(ROOT_TAG);

        if (storageTag.contains(CONTENTS_TAG, Tag.TAG_COMPOUND)) {
            FoundryAlloyAmounts.readAmounts(
                    storageTag.getCompound(CONTENTS_TAG),
                    contents
            );
        }

        if (storageTag.contains(POSITIONS_TAG, Tag.TAG_LONG_ARRAY)) {
            Set<BlockPos> loadedPositions = new LinkedHashSet<>();

            for (long packedPos : storageTag.getLongArray(POSITIONS_TAG)) {
                loadedPositions.add(BlockPos.of(packedPos).immutable());
            }

            boundTankPositions = Set.copyOf(loadedPositions);
        } else {
            boundTankPositions = controller.getTankStructureForPersistence().peekTankPositions();
        }

        if (!boundTankPositions.isEmpty()) {
            vesselAnchor=storageTag.contains("Anchor")?BlockPos.of(storageTag.getLong("Anchor")):boundTankPositions.stream().min(FoundryVesselSnapshot.ORDER).orElse(null);
        }

        normalizeToCapacity(
                boundTankPositions.size()
                        * FoundryTankNetwork.TANK_CAPACITY
        );
    }

    // =========================
    // INTERNAL HELPERS
    // =========================

    /*
     * No Tank BlockState mutation belongs in molten storage.
     *
     * The Controller renderer already renders molten metal full-bright. More
     * importantly, storage/structure changes must not rewrite physical Tank
     * states, because those blocks are intentionally dumb vessel geometry.
     */

    private boolean normalizeToCapacity(
            int capacity
    ) {
        Map<ResourceLocation, Integer> normalized =
                normalizeContents(
                        contents,
                        capacity
                );

        if (contents.equals(normalized)) {
            return false;
        }

        contents.clear();
        contents.putAll(normalized);
        return true;
    }

    /** Overflow leaves from the physical top/lightest metal first. */
    static Map<ResourceLocation, Integer> normalizeContents(
            Map<ResourceLocation, Integer> requestedContents,
            int capacity
    ) {
        Map<ResourceLocation, Integer> normalized =
                new LinkedHashMap<>();

        if (requestedContents != null) {
            for (
                    MoltenMetalDefinition definition :
                    ModMoltenMetals.heaviestFirst()
            ) {
                int amount =
                        Math.max(
                                0,
                                requestedContents.getOrDefault(
                                        definition.id(),
                                        0
                                )
                        );

                if (amount > 0) {
                    normalized.put(
                            definition.id(),
                            amount
                    );
                }
            }
        }

        int overflow =
                Math.max(
                        0,
                        total(normalized)
                                - Math.max(0, capacity)
                );

        if (overflow > 0) {
            for (
                    MoltenMetalDefinition definition :
                    ModMoltenMetals.lightestFirst()
            ) {
                if (overflow <= 0) {
                    break;
                }

                int stored =
                        normalized.getOrDefault(
                                definition.id(),
                                0
                        );

                int removed =
                        Math.min(
                                stored,
                                overflow
                        );

                int remaining =
                        stored - removed;

                if (remaining > 0) {
                    normalized.put(
                            definition.id(),
                            remaining
                    );
                } else {
                    normalized.remove(
                            definition.id()
                    );
                }

                overflow -=
                        removed;
            }
        }

        return normalized;
    }

    private static int total(
            Map<ResourceLocation, Integer> source
    ) {
        long total =
                0L;

        if (source == null) {
            return 0;
        }

        for (Integer amount : source.values()) {
            if (amount != null && amount > 0) {
                total += amount;

                if (total >= Integer.MAX_VALUE) {
                    return Integer.MAX_VALUE;
                }
            }
        }

        return (int) total;
    }

    private void ensureLayerCache(Set<BlockPos> positions) {
        if (positions == cachedLayerPositions) {
            return;
        }
        if (positions == null || positions.isEmpty()) {
            cachedLayerPositions = Set.of();
            cachedLayerMinY = 0;
            cachedTanksPerLayer = new int[0];
            return;
        }
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (BlockPos position : positions) {
            int y = position.getY();
            if (y < minY) minY = y;
            if (y > maxY) maxY = y;
        }
        int[] counts = new int[maxY - minY + 1];
        for (BlockPos position : positions) {
            counts[position.getY() - minY]++;
        }
        cachedLayerPositions = positions;
        cachedLayerMinY = minY;
        cachedTanksPerLayer = counts;
    }

    private static Set<BlockPos> immutablePositions(
            Set<BlockPos> positions
    ) {
        if (
                positions == null
                        || positions.isEmpty()
        ) {
            return Set.of();
        }

        Set<BlockPos> result =
                new LinkedHashSet<>();

        for (BlockPos position : positions) {
            if (position != null) {
                result.add(
                        position.immutable()
                );
            }
        }

        return Set.copyOf(result);
    }
}
