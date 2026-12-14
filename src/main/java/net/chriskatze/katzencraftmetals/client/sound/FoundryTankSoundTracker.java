package net.chriskatze.katzencraftmetals.client.sound;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import java.util.*;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Client-only reconciliation: vessel footprints survive attached/detached ownership changes. */
final class FoundryTankSoundTracker {
    record Source(Set<BlockPos> cells, boolean molten, float fillRatio, int tankCount) {
        Source {
            cells = Set.copyOf(cells);
            fillRatio = molten ? Mth.clamp(fillRatio, 0.0F, 1.0F) : 0.0F;
            tankCount = Math.max(1, tankCount);
        }
        Source(Set<BlockPos> cells, boolean molten) {
            this(cells, molten, molten ? 1.0F : 0.0F, Math.max(1, cells.size()));
        }
        Source(Set<BlockPos> cells, boolean molten, float fillRatio) {
            this(cells, molten, fillRatio, Math.max(1, cells.size()));
        }
    }

    private static final class Binding {
        Set<BlockPos> cells;
        float fillRatio;
        int minY;
        int maxY;
        final FoundryTankLoopSoundInstance sound;
        Binding(Source source) {
            cells = source.cells();
            fillRatio = source.fillRatio();
            recomputeYBounds();
            sound = new FoundryTankLoopSoundInstance(center(cells), source.fillRatio(), source.tankCount());
        }
        void updateLayout(Source source) {
            fillRatio = source.fillRatio();
            sound.updateFill(source.fillRatio(), source.tankCount());
            if (cells.equals(source.cells())) return;
            cells = source.cells();
            recomputeYBounds();
            sound.moveTo(center(cells));
        }
        private void recomputeYBounds() {
            int lo = Integer.MAX_VALUE;
            int hi = Integer.MIN_VALUE;
            for (BlockPos pos : cells) {
                if (pos.getY() < lo) lo = pos.getY();
                if (pos.getY() > hi) hi = pos.getY();
            }
            minY = lo;
            maxY = hi;
        }
    }

    /** Equal-sized Tank volumes: centroid of their centers, not their bounding box or molten distribution. */
    private static Vec3 center(Set<BlockPos> cells) {
        long x=0, y=0, z=0;
        for (BlockPos pos : cells) { x+=pos.getX(); y+=pos.getY(); z+=pos.getZ(); }
        return new Vec3((double)x/cells.size()+0.5D, (double)y/cells.size()+0.5D, (double)z/cells.size()+0.5D);
    }

    private final List<Binding> bindings = new ArrayList<>();

    void update(List<Source> sources, Predicate<BlockPos> loadedTank,
                Consumer<FoundryTankLoopSoundInstance> play, Consumer<FoundryTankLoopSoundInstance> stop) {
        bindings.removeIf(binding -> binding.sound.isStopped());
        var used = new HashSet<Binding>();
        var occupied = new HashSet<BlockPos>();
        for (Source source : sources) {
            // Attached sources are supplied first. A stale detached view cannot double-play
            // or override an authoritative empty attached vessel during ordered handoff.
            if (!Collections.disjoint(occupied, source.cells())) continue;
            occupied.addAll(source.cells());
            if (!source.molten()) continue;
            if (source.cells().stream().noneMatch(loadedTank)) continue;
            Binding binding = bindings.stream().filter(b -> !used.contains(b)
                    && !Collections.disjoint(b.cells, source.cells())).findFirst().orElse(null);
            if (binding == null) {
                binding = new Binding(source);
                bindings.add(binding);
                play.accept(binding.sound);
            }
            binding.updateLayout(source);
            binding.sound.setMolten(true);
            used.add(binding);
        }
        for (var iterator = bindings.iterator(); iterator.hasNext();) {
            Binding binding = iterator.next();
            if (used.contains(binding)) continue;
            // Merges must retire redundant loops immediately, rather than overlap fades.
            boolean merged = used.stream().anyMatch(b -> !Collections.disjoint(b.cells, binding.cells));
            if (merged || binding.cells.stream().noneMatch(loadedTank)) {
                binding.sound.cancel(); stop.accept(binding.sound); iterator.remove();
            } else {
                binding.fillRatio = 0.0F;
                binding.sound.setMolten(false);
            }
        }
    }

    void updateListener(Vec3 listenerPos) {
        for (Binding binding : bindings) {
            if (binding.sound.isStopped() || binding.fillRatio <= 0.0F || binding.cells.isEmpty()) {
                continue;
            }
            binding.sound.updateEmitterPosition(closestMoltenPoint(binding, listenerPos));
        }
    }

    private static Vec3 closestMoltenPoint(Binding binding, Vec3 listenerPos) {
        double liquidTopY = binding.minY + Math.max(0.15D, (binding.maxY - binding.minY + 1) * (double) binding.fillRatio);
        double bestDistSq = Double.POSITIVE_INFINITY;
        double bestX = listenerPos.x;
        double bestY = listenerPos.y;
        double bestZ = listenerPos.z;
        boolean found = false;

        for (BlockPos cell : binding.cells) {
            if (cell.getY() >= liquidTopY) continue;
            double cellTop = Math.min(cell.getY() + 1.0D, liquidTopY);
            double cx = Mth.clamp(listenerPos.x, cell.getX(), cell.getX() + 1.0D);
            double cy = Mth.clamp(listenerPos.y, cell.getY(), cellTop);
            double cz = Mth.clamp(listenerPos.z, cell.getZ(), cell.getZ() + 1.0D);
            double dx = cx - listenerPos.x;
            double dy = cy - listenerPos.y;
            double dz = cz - listenerPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                bestX = cx;
                bestY = cy;
                bestZ = cz;
                found = true;
            }
        }

        if (found) {
            return new Vec3(bestX, bestY, bestZ);
        }

        for (BlockPos cell : binding.cells) {
            double cx = Mth.clamp(listenerPos.x, cell.getX(), cell.getX() + 1.0D);
            double cy = Mth.clamp(listenerPos.y, cell.getY(), cell.getY() + 1.0D);
            double cz = Mth.clamp(listenerPos.z, cell.getZ(), cell.getZ() + 1.0D);
            double dx = cx - listenerPos.x;
            double dy = cy - listenerPos.y;
            double dz = cz - listenerPos.z;
            double distSq = dx * dx + dy * dy + dz * dz;
            if (distSq < bestDistSq) {
                bestDistSq = distSq;
                bestX = cx;
                bestY = cy;
                bestZ = cz;
            }
        }
        return new Vec3(bestX, bestY, bestZ);
    }

    void clear(Consumer<FoundryTankLoopSoundInstance> stop) {
        bindings.forEach(binding -> { binding.sound.cancel(); stop.accept(binding.sound); });
        bindings.clear();
    }
}
