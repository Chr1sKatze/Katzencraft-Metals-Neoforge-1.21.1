# Foundry System Reference

This document traces the complete execution of the Foundry from physical construction through melting, alloying, pouring, casting, automation, and dismantling.

## 1. Physical Structure & Vessel Rules

- **Logical Connectivity (`FoundryTankBlock`)**:
  - Aiming at an existing Tank extends that Tank's logical component.
  - Shift-placing without aiming at a Tank starts a new independent component (`all faces = false`), allowing two vessels to touch physically while keeping separate walls and inventories.
  - Otherwise, placement joins a single adjacent component or rejects ambiguous multi-component adjacency.
  - `updateShape` performs an OR-handshake so newly placed edges propagate to neighboring Tanks.
- **Validation (`FoundryTankStructureValidation`, `FoundryTankNetwork`)**:
  - Max bounding box: `4 × 4 × 4` (`MAX_TANK_COUNT = 64` tanks).
  - Must be 3D face-connected, AND every bottom-up Y-prefix (`y <= Y`) must be face-connected (permits overhangs/C-shapes while forbidding disconnected lower pockets/upside-down cups).
  - Tanks break at a fixed `160` ticks in Survival (`getDestroyProgress = 1/160f`), resist Creeper explosions (`FoundryExplosionProtection`), and are immovable by pistons (`PushReaction.BLOCK`).
- **Controller Attachment (`FoundryControllerNetwork`)**:
  - A Controller attaches only to horizontal neighbor Tanks at the same `Y` on its back, left, or right faces (never in front; no tank in the vessel may occupy the Controller's direct front block).
  - One Controller owns one complete logical component. Incumbent controllers retain ownership over newly placed competitors (`isPreferredControllerForComponent` + `Candidate.incumbent`), with lowest `(Y, X, Z)` breaking ties.

## 2. Molten Storage, Density Layering & Lighting

- **Registered Molten Metals (`MetalCatalog`, `ModMoltenMetals`)**:

| Sync ID | Metal | Density (kg/m³) | Units/Ore | Melt Base (ticks) | Ingot Cool | Block Cool | Alloy Formula (6 output units) |
|---:|---|---:|---:|---:|---:|---:|---|
| 0 | `minecraft:iron` | 7,874 | 6 | 100 | 100 | 100 | — |
| 1 | `minecraft:copper` | 8,960 | 6 | 100 | 100 | 100 | — |
| 2 | `katzencraftmetals:steel` | 7,850 | 6 | 100 | 100 | 100 | `6` Iron (100 ticks) |
| 3 | `katzencraftmetals:mythril` | 9,500 | 6 | 160 | 120 | 240 | `6` Steel + `6` Platinum (160 ticks) |
| 4 | `minecraft:gold` | 19,300 | 6 | 100 | 100 | 100 | — |
| 5 | `katzencraftmetals:platinum` | 21,450 | 6 | 100 | 100 | 100 | `6` Iron + `6` Gold (100 ticks) |
| 6 | `minecraft:netherite` | 20,000 | 6 | 100 | 100 | 100 | — |

- **Capacity & Stratification**:
  - Each Tank contributes `108` units (`18` ingots). Total vessel capacity = `tankCount * 108` (max `6,912` units).
  - Pooled contents are distributed bottom-up across horizontal Y-slices (`heaviestFirst()` on bottom, `lightestFirst()` on top).
  - Overflow (e.g. vessel shrinkage) removes from the lightest/topmost metal first (`FoundryControllerTankStorage.normalizeContents`).
  - `FoundryMoltenLighting` sets `FoundryTankBlock.MOLTEN_LIT = true` (light level `12`) on every Y-slice containing molten volume, reconciling via `ChunkEvent.Load` without forcing chunk loads.

## 3. Melting, Recycling & Alloying

- **Melting (`FoundryControllerProcessing`, `FoundryMeltingJobState`, `FoundryMeltingRecipes`)**:
  - Scans the Controller's `8` input slots lowest-index first.
  - Permanent `175%` speed (`effectiveTicks = max(1, ceil(baseTicks * 100 / 175))`; e.g., `100` -> `58` ticks).
  - Captures an `ActiveInput` 1-item component snapshot; changing item, damage, or components resets progress.
  - Completion inserts `moltenAmount` into `FoundryTankNetwork` (rolling back if incomplete) before shrinking the input stack by `1`.
- **Durability-Scaled Recycling (`MetalRecyclingRecipes`, `FoundryRecoveryTooltipEvents`)**:
  - Explicit recycling metadata takes precedence over ordinary melting recipes in `FoundryMeltingRecipes.resolve`.
  - Yield formula: `ore = clamp(minOre + Math.round((maxOre - minOre) * remainingFraction), minOre, maxOre)`; `molten = ore * 6`. Zero-yield stacks cannot melt.
  - Synchronized recipes show `Foundry Recovery: N Metal Ore` in item tooltips for whole-ore yields (`>= 6`, divisible by `6`).
- **Alloying (`FoundryControllerAlloying`, `FoundryAlloyStarter`)**:
  - Explicitly started from the Controller GUI (`1..99` batches) once `FoundryControllerMetalDiscovery` has observed all ingredient metals.
  - Mutually exclusive with melting while active; runs at `1.0×` base `processingTime`.
  - Processes one batch at a time: ingredients remain in the tank until a batch finishes, then `completeCurrentBatch` delegates to `FoundryControllerTankStorage.applyAlloyBatch` for single-packet transactional extraction, insertion, capacity normalization, and lighting update. Cancelling keeps completed batches without refund.

## 4. Fuel & Intake Hatches

- **Fuel (`FoundryControllerFuelSystem`, `FoundryFuelCatalog`, `FoundryCapabilities`)**:
  - `4` fuel slots accepting `minecraft:coal` (`800` ticks), `minecraft:charcoal` (`800` ticks), `minecraft:blaze_rod` (`1,200` ticks). Both unlocked fuel slots and unlocked melting input slots accept automated insertion via `FOUNDRY_CONTROLLER`'s insert-only `IItemHandler` capability.
  - Active burn time ticks down even if melting/alloying stalls (vanilla furnace behavior), driving `FoundryControllerBlock.LIT`; new fuel ignites only when a valid operation is ready to advance.
  - Legacy `FuelChamberBlockEntity` coal/burn time migrates automatically every 20 melting ticks.
- **Top Intake Hatches (`FoundryTankIntakeHatch`, `FoundryTankIntakeHatchInteractionEvents`)**:
  - Shift+right-click the top face of an active Tank (without a solid obstruction above; Hoppers allowed) to toggle `HATCH_OPEN`.
  - Every `8` game ticks (`gameTime % 8 == 0`), each unobstructed open hatch pulls `1` meltable item from a downward-enabled `HopperBlock` above (never falling through a Hopper to loose items), or otherwise pulls `1` loose `ItemEntity` from `[+0.125..+0.875, +1.0..+1.45, +0.125..+0.875]`, spawning falling `ItemDisplay` visuals (`FoundryIntakeItemVisualEvents`).

## 5. Faucets, Casting & Controls

- **Faucets (`FoundryFaucetBlockEntity`, `FoundryFaucetBlock`)**:
  - Attachable to Tank sides or undersides (`FACING == DOWN` with `DOWN_ROTATION` for Table mold alignment).
  - Requires liquid to reach the faucet's attached Tank Y (`hasMoltenReachedFaucetHeight`), `>= 6` units of the resolved metal (per-faucet lock or Controller selected/lightest default), and a `FoundryBasinBlockEntity`/`FoundryTableBlockEntity` within `4` clear air/non-colliding blocks below.
  - Stream extends in `16` ticks (`8` steps × `2` ticks), transfers `6` units immediately at step `8`, then `6` units every `12` ticks.
- **Casting (`FoundryBasinBlockEntity`, `FoundryTableBlockEntity`)**:
  - **Basin**: `54` units -> `STORAGE_BLOCK` (default `100` ticks cooling once full). Also holds `water` (`1..3`) or `lava` (`3`) via buckets or pointed dripstone (`FoundryBasinDripstone`); fluid-filled Basins reject molten metal.
  - **Table**: `6` units -> `INGOT` (default `100` ticks cooling once full; emits impact sparks via `EVENT_POUR_SPARK`).
  - Output extraction via right-click, `WorldlyContainer`, or `FoundryCapabilities` `IItemHandler` (with full-hopper rollback protection).
- **Automation Controls (`FoundryControlBlockEntity`, `FoundryControlAutomation`, `FoundryControlClaims`)**:
  - **Foundry Lever**: Continuous pouring while `POWERED`; claims exclusive metal or `All` per connected tank group in `FoundryControlClaims` and enforces network-wide `Minimum Reserve` (`0..999` ingots) even when OFF or unloaded. Optional `Turn OFF when depleted`.
  - **Foundry Button**: One-shot rising-edge trigger into completely empty Basins/Tables; claims no exclusive lock or network-wide reserve.
  - Both support `Full Foundry`, `Complete Casting`, `Wait Together`, and shared `Pour Limit` (`-1` = unlimited `∞`, or `0..999` ingots tracked to exact sixths via `FoundryControlPourBudget`). See [FOUNDRY_CONTROLS.md](FOUNDRY_CONTROLS.md) for full rules.

## 6. Safe Dismantling & Visual/Audio Loop

- **Dismantling (`FoundryTankDismantling`, `FoundryDetachedVessels`)**: Breaking a Controller transfers the pooled vessel into `FoundryDetachedVessels` `SavedData`. Breaking a Tank keeps one valid surviving component (`FoundryVesselSnapshot.survivors`), retains contents up to `survivorCount * 108` (trimming lightest first only on overflow), and drops invalid detached siblings via `destroyBlock`. See [FOUNDRY_DISMANTLING.md](FOUNDRY_DISMANTLING.md).
- **Audio (`client/sound/*`)**: `FoundryControllerSoundManager` (startup + 52-tick-delayed smelting loop), `FoundryFaucetSoundManager` (mono-downmixed pouring loop), and `FoundryTankSoundManager` (ambient molten vessel loop at centroid across attached/detached states) operate client-side with zero audio network traffic.
