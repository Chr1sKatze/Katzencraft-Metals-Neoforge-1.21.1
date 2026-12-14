# Architecture — Katzencraft Metals

This document maps package responsibilities, authoritative state ownership, synchronization paths, persistence, capabilities, rendering, and data generation. For subsystem deep-dives, see [FOUNDRY_SYSTEM.md](FOUNDRY_SYSTEM.md), [ADDING_METALS.md](ADDING_METALS.md), [EQUIPMENT_PROGRESSION.md](EQUIPMENT_PROGRESSION.md), [FOUNDRY_CONTROLS.md](FOUNDRY_CONTROLS.md), [FOUNDRY_DISMANTLING.md](FOUNDRY_DISMANTLING.md), and [FOUNDRY_PERFORMANCE.md](FOUNDRY_PERFORMANCE.md).

## 1. Package Layout (`net.chriskatze.katzencraftmetals`)

| Package | Responsibility |
|---|---|
| `(root)` | `KatzencraftMetalsMod` bootstrap, creative tab population, `LevelEvent.Load` world-rule initialization. |
| `metal` | Centralized immutable catalogs (`MetalCatalog`, `MetalDefinition`, `MetalEquipmentProfiles`, `MetalOreGeneration`, `MetalRecyclingRecipes`, `ModMoltenMetals`, `MoltenMetalDefinition`, `StandardMetalForms`, `MetalNames`). |
| `fuel` | `FoundryFuelCatalog` and `FoundryFuelDefinition` (valid Foundry fuels & burn durations). |
| `block` / `block.custom` | Block registrations (`ModBlocks`) and custom block behaviors (Controller, Tank, Faucet, Basin, Table, Foundry Lever/Button, legacy Fuel Chamber). |
| `block.entity` | BlockEntity state, Foundry vessel cache/storage/processing/alloying/fuel/dismantling, casting, control automation, `SavedData` escrows, and `FoundryCapabilities`. |
| `recipe` | `FoundryMeltingRecipe`, `FoundryAlloyRecipe`, `FoundryAlloyCatalog`, `ModRecipes`. |
| `menu` / `screen` | `AbstractContainerMenu` implementations, `ContainerData` sync, and client screens (`FoundryControllerScreen` + panel renderers, `FoundryMetalCardsScreen`, `FoundryControlScreen`, `FoundryFaucetOutputScreen`, `FuelChamberScreen`, `KatzencraftAnvilScreen`, `NameTagRenameScreen`). |
| `network` | Custom NeoForge payloads (`FoundryDetachedPayload`, `RenameNameTagPayload`) and sync hooks (`FoundryDetachedSync`). |
| `client` / `client.renderer` / `client.sound` | Client caches (`FoundryDetachedTankCache`), custom baked tank frame model, BERs, shaders, textures/palettes, and client-driven spatial audio managers. |
| `config` / `repair` / `world` | 8-tier mining requirement & tool level registry (`BlockRequirements`, `MiningLevels`, `ToolLevels`), `KatzencraftAnvilMenu` repair config (`CatoRepairConfig`), `KatzencraftWorldRulesData`, inert legacy `CatoToolTierConfig`. |
| `worldgen` / `mixin` | Catalog-driven ore placement & replacement (`CatalogOreBiomeModifier`, `OreReplacementFilter`, `NoiseOreOverrides`), plus mixins (`NoiseOreGenerationMixin`, `CreativeModeInventoryScreenMixin`). |
| `event` | Server/client interaction, spectator protection, Creeper explosion protection, recovery tooltips, custom anvil/enchanting/XP/mob-gear/tool-requirement handlers. |
| `datagen` / `datagen.recipe` | Data generators for models, blockstates, languages, recipes, tags, loot tables (mod + vanilla overwrites), and worldgen. |
| `compat.jei` | Strictly isolated optional JEI integration (`@JeiPlugin`, custom `MoltenMetalStack` animated ingredient, Melting/Recycling/Alloying/Casting/Fuels categories, and `FoundryControllerScreen` click area). |

## 2. Authoritative State Ownership

| Domain | Authoritative Owner (Server) | Consumers |
|---|---|---|
| Active Tank vessel geometry | `FoundryControllerTankStructure` (cached event-driven BFS over mutual `FoundryTankBlock` face flags) | `FoundryTankNetwork`, `FoundryControllerTankStorage`, `FoundryFaucetBlockEntity`, `FoundryControlAutomation`, Controller BER |
| Active molten metal pool & anchor | `FoundryControllerTankStorage` (`Map<ResourceLocation, Integer>`, `boundTankPositions`, `vesselAnchor`) | `FoundryTankNetwork`, Processing, Alloying, Faucet extraction, `FoundryMoltenLighting`, Controller Menu & BER |
| Detached molten vessels | `FoundryDetachedVessels` (`DimensionDataStorage` `katzencraftmetals_foundry_vessels`) | `FoundryControllerTankStorage` (reclaim), `FoundryTankDismantling`, `FoundryDetachedSync` -> `FoundryDetachedTankCache` |
| Melting, alloying, fuel & discovery | `FoundryControllerProcessing`, `FoundryControllerAlloying`, `FoundryControllerFuelSystem`, `FoundryControllerMetalDiscovery` | `FoundryControllerBlockEntity.serverTick`, `FoundryControllerMenuData`, `FoundryControllerScreen` |
| Faucet pouring & output lock | `FoundryFaucetBlockEntity` (`pouring`, `pouringMetal`, `selectedOutputMetal`, `streamAnimationStep`, server-only `controlJob`) | `FoundryFaucetBlock`, `FoundryControlAutomation`, `FoundryFaucetOutputMenu`, `FoundryFaucetBlockEntityRenderer`, `FoundryFaucetSoundManager` |
| Basin / Table casting & fluids | `FoundryBasinBlockEntity` / `FoundryTableBlockEntity` (`storedMetal`, `moltenAmount`, `coolingProgress`, `coolingDuration`, `cooled`, `castingIdentity`) + `FoundryBasinBlock` state (`CAST_STATE`, `CONTAINED_WATER`, `CONTAINED_LAVA`, `FLUID_LEVEL`) | `FoundryFaucetBlockEntity`, `FoundryCapabilities` (`IItemHandler`), `WorldlyContainer` hoppers, Basin/Table BERs |
| Automation controls & durable claims | `FoundryControlBlockEntity` (`controlIdentity`, `settings`, `pourBudget`, `limitEditRevision`) + `FoundryControlClaims` (`katzencraftmetals_foundry_controls` `SavedData`) | `FoundryControlAutomation` (cached `Topology` per level/controller), `FoundryControlMenu` / `FoundryControlScreen` |
| Metal, equipment, fuel & recycling catalogs | `MetalCatalog`, `MetalEquipmentProfiles`, `ModMoltenMetals`, `FoundryFuelCatalog`, `MetalRecyclingRecipes` | Registration, datagen, runtime recipe resolution, tooltips, rendering palettes, network sync IDs |

## 3. Data Flow & Client-Server Synchronization

- **Controller Sync**: `FoundryControllerTankStorage`, `FoundryControllerTankStructure`, and `FoundryControllerAlloying`/`Processing` trigger `controller.syncToClient()` (`ClientboundBlockEntityDataPacket` carrying `FoundryControllerPersistence.save`) on structural/storage mutations. `FoundryControllerBlock.LIT` and `FoundryTankBlock.MOLTEN_LIT` sync via `Block.UPDATE_CLIENTS`.
- **Detached Vessel Sync**: `FoundryDetachedSync` sends `FoundryDetachedPayload` (`katzencraftmetals:detached_foundry`) per watched chunk (`ChunkWatchEvent.Sent` / `UnWatch` and `FoundryDetachedVessels.changed`). Reconnection handoffs send Controller blockstate + BE update packets *before* sending the removal `FoundryDetachedPayload` so molten liquid does not flicker.
- **Open Menus (`ContainerData` + `clickMenuButton`)**:
  - `FoundryControllerMenuData` exposes 28 `int` slots (`14 + 2 * 7` metals) over vanilla 16-bit `short` sync slots.
  - `FoundryControlMenu` exposes 8 control header slots + per-metal discovery/availability bitmasks, splitting 32-bit `reserve` into two 16-bit slots and tagging limit edits with `limitEditRevision`.
  - `FoundryFaucetOutputMenu` exposes per-metal lockability flags and reads `selectedOutputMetal` from the synced client BE.
  - All menu actions use validated server-side `AbstractContainerMenu.clickMenuButton` handlers (plus `RenameNameTagPayload` for `NameTagRenameScreen`).
- **Spatial Audio**: Completely client-driven from synced `LIT`, `FoundryFaucetStreamAnimation`, Controller storage, and `FoundryDetachedTankCache` — zero custom sound packets.

## 4. Capabilities & External Automation

- **Basin & Table**: Implement `WorldlyContainer` (output-only slot `0`, rejecting item insertion) **and** register `Capabilities.ItemHandler.BLOCK` via `FoundryCapabilities` so NeoForge's `VanillaInventoryCodeHooks` / pipe mods simulate extraction before committing. `FoundryBasinBlockEntity.setItem` also implements same-tick rollback protection against raw `Container` callers (e.g. full hopper minecarts).
- **Controller & Fuel Chamber**: Controller exposes an insert-only 12-slot `Capabilities.ItemHandler.BLOCK` via `FoundryCapabilities` (`0..7` unlocked input slots filtered by `canMelt`, `8..11` unlocked fuel slots filtered by `FoundryFuelCatalog.isFuel`) for hopper/pipe automation, while melting inputs can also enter through top `FoundryTankBlock` `HATCH_OPEN` intake hatches (`FoundryTankIntakeHatch`). Legacy `FuelChamber` has no active gameplay capability.

## 5. Rendering & Shader Pipeline

- **Chunk-Baked Tank Casing**: `ModClientEvents` wraps `FoundryTankBlock` models in `FoundryTankConnectedFrameModel`, which runs a 3×3×3 logical BFS in `getModelData` to emit a 64-bit `CORRECTION_MASK` + `INTERIOR_JOINS` bitmask and caches coplanar-culled cutout frame quads in `FoundryTankFrameQuadJoiner`.
- **Single-Pass Vessel Liquid Rendering**: `FoundryControllerBlockEntityRenderer` delegates all connected cells to `FoundryControllerTankLiquidRenderer` (320-block render distance, `LayerCache` keyed by structure + smoothed float amounts). `FoundryDetachedTankRenderer` renders non-empty detached snapshots via `RenderLevelStageEvent.AFTER_BLOCK_ENTITIES`, skipping any vessel already claimed by an active Controller in the same frame.
- **Custom Core Shaders (`assets/katzencraftmetals/shaders/core/`)**:
  - `foundry_tank_surface`: Renders molten top faces with multi-cell rim glow (`FoundryMetalEffectPalette`) and optional side surface glow encoded in `UV1`/`UV2`.
  - `foundry_metal_blend`: Renders carved wavy exterior multi-metal boundaries with smoothstep crossfading between two molten textures.
  - `foundry_casting`: Renders `FoundryTableBlockEntityRenderer` ingot cooling in a single dual-textured pass (animated molten + `FoundryIngotTextures` cold texture).
  - `FoundryTankLiquidDepthRenderType` wraps liquid types with `glPolygonOffset(0, 2)` so tank walls/frames sit cleanly in front of near-coplanar molten slabs.

## 6. Datagen, Built-in Packs & Mixins

- **Datagen (`DataGenerators.gatherData`)**: Generates `src/generated/resources/` (item models, blockstates/block models including `FoundryBasinModelAdapter`, `en_us` lang, standard/Foundry/equipment recipes, block tags, mod + vanilla-override loot tables, and worldgen features/modifiers).
- **Required High-Priority Datapacks (`CatoDisableItemsEvents`)**: `datapacks/disabled_diamond_equipment` (9 disabled Diamond gear recipes), `datapacks/netherite_progression` (13 disabled vanilla Netherite refining/smithing recipes), and `datapacks/six_nugget_ingots` (aligns vanilla Iron/Gold nugget crafting to `6:1`).
- **Mixins (`katzencraftmetals.mixins.json`)**: `CreativeModeInventoryScreenMixin` (removes disabled items from search/scroll lists) and `NoiseOreGenerationMixin` (filters large vanilla Iron/Copper noise veins when `NoiseOreOverrides.SCOPES` is populated).
