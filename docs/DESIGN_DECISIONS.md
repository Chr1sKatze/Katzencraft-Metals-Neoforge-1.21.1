# Design Decisions & Project State Classification

This document classifies observed behaviors across the codebase into confirmed design decisions, technical limitations, temporary implementations, unfinished features, genuine bugs, abandoned concepts, and explicitly labeled inferences.

---

## 1. Clearly Intentional Design Decisions (Confirmed)

- **Controller-Owned Storage + Dumb Tank Blocks**: Molten pools live solely in `FoundryControllerTankStorage` (or `FoundryDetachedVessels` when detached). Tanks store only 6 directional face booleans, `HATCH_OPEN`, and `MOLTEN_LIT`, avoiding per-block inventory migration and ticking overhead.
- **Logical Face-Flag Vessel Boundaries**: Mutual directional agreement (`FoundryTankBlock.areTanksConnected`) lets players place two independent Foundries side by side without merging, using Shift-placement.
- **Whole-Unit Metallurgy (`6 / 54 / 108`) & Uniform 6-Nugget Ingots**: `1` nugget = `1` unit, `1` ingot/ore = `6` units, `1` block = `54` units, `1` tank = `108` units. Faucets transfer `6` units per step so stopped pours never leave fractional ingots. Vanilla `minecraft:iron_ingot`/`minecraft:gold_ingot` nugget recipes are aligned to `6:1` via the required built-in datapack `datapacks/six_nugget_ingots` so Iron/Gold share exact foundry conservation with Steel, Platinum, Mythril, and Netherite.
- **Configurable RPG-Pack Overrides (`katzencraftmetals-common.toml`)**: Global gameplay tweaks (`disableExperience`, `forceDefaultGamerules`, `overrideVanillaAnvil`, `disableEnchantingTable`, `overrideMobEquipment`, `disableHeroOfTheVillage`) are gated behind `KatzencraftCommonConfig` (default `true` to preserve existing Katzencraft saves while letting standalone users/modpacks opt out).
- **Density Stratification & Lightest-First Overflow**: `MetalCatalog` assigns explicit densities; heavier metals sit below lighter ones, and tank shrinkage trims lightest (topmost) metals first.
- **Fixed 160-Tick Tank Break Time & Creeper Protection**: `FoundryTankBlock.getDestroyProgress` prevents accidental instant breaks with efficiency picks, and `FoundryExplosionProtection` protects Controllers/Tanks from Creeper blasts.
- **Dedicated Automation Controls Only**: `FoundryLeverBlock` and `FoundryButtonBlock` replaced ordinary/Steel Lever auto-pour; saved `reserve` and `autoOff` settings are intentionally preserved when dimmed/uneditable in the UI (`FOUNDRY_CONTROLS.md`).
- **Explicit Batch Alloying & Discovery Unlock**: `FoundryAlloyRecipe` never auto-fires on `matches()`; players discover ingredient metals first, then start 1–99 batches explicitly in the Controller.
- **Append-Only `MetalCatalog` Sync Order**: `ModMoltenMetals` derives compact sync IDs from `MetalCatalog.ORDERED` iteration order; entries are only appended.
- **Basin Dual-Purpose Fluid Support**: Basins accept water/lava (including dripstone filling) when empty of molten metal, while Tables disable contained fluids.
- **Netherite Progression Overhaul**: `minecraft:netherite` uses Foundry melting of `ancient_debris` / `netherite_scrap` (`1` ore/scrap -> `6` units = `1` ingot) and direct ingot crafting, with vanilla smithing/blasting disabled via `datapacks/netherite_progression`.
- **Disabled Diamond Equipment & Separated Gem Roles**: Diamond tool/armor crafting recipes are suppressed via `datapacks/disabled_diamond_equipment` and hidden in Creative tabs (`CatoDisableItemsEvents` + `CreativeModeInventoryScreenMixin`), while saved/existing Diamond pickaxes retain legacy access to `legacy_diamond_access` blocks (`<= 7`). Metals are dedicated to equipment/structures/metallurgy, while gems (`Diamond`, `Emerald`, `Sapphire`, `Amethyst`, and future gems) are reserved for a planned specialized gem-socketing system.
- **Intentional Vanilla-Mechanics Overhaul**: Owner-confirmed dual identity combining Foundry metallurgy with deliberate vanilla rewrites (no XP, percent-based material repair Anvil, Foundry-only direct-crafted Netherite, planned complete vanilla loot redesign). Alloying speed stays `1.0×` (slower than `1.75×` melting).

## 2. Technical Limitations

- **No Registered Minecraft World `Fluid`s**: Molten metals are mod definitions (`MoltenMetalDefinition`), not NeoForge/Minecraft `Fluid` blocks or buckets. Tank/pipe interoperability with external fluid mods would require an `IFluidHandler` adapter or fluid registration later.
- **16-Bit `ContainerData` Sync Precision**: Vanilla `AbstractContainerMenu` synchronizes `ContainerData` as signed 16-bit `short`s (`-32768..32767`). Current tank capacities (`<= 6,912`) and fuel times (`<= 1,200`) fit safely; `FoundryControlMenu` already splits 32-bit `reserve` across two slots, but custom datapack `processing_time > 32767` would truncate in `FoundryControllerMenuData`.
- **64-Bit `CorrectionPart` Enum Ceiling**: `FoundryTankConnectedFrameModel.CorrectionPart` encodes `64` enum values into a single `long` bitmask (`1L << ordinal()`), leaving zero headroom for a 65th part without migrating to two `long`s or `BitSet`.
- **1.21.1 `ModifyDefaultComponentsEvent` Constraints**: Vanilla tools/armor cannot mutate enchantability, repair ingredient, equip sound, or armor layer paths via item components without replacing items or using mixins (`EQUIPMENT_PROGRESSION.md`).
- **Block-Cracking Overlay Bypass in Controller BER**: `FoundryControllerBlockEntityRenderer` uses `Minecraft.getInstance().renderBuffers().bufferSource()` directly so Controller breaking cracks aren't painted onto remote tanks/hatches, which can bypass shader/render-mod buffer wrappers (Iris/Sodium).

## 3. Temporary Implementations (Confirmed)

- **Copper Equipment Placeholder Art**: All 9 Copper tools/armor reuse `minecraft:item/iron_*` models and `minecraft:iron` armor layers pending authored Copper sprites (`EQUIPMENT_PROGRESSION.md`).
- **Universal Base Ingot Fallback on Foundry Table**: `foundry_table_ingot_<metal>.png` does not exist for any of the 7 metals; every cooled ingot intentionally uses `foundry_table_ingot_base.png` as its fallback texture until authored metal ingot sprites are supplied (`FoundryIngotTextures`).
- **Missing `FoundryControlScreen` Icon Textures**: All 8 `textures/gui/foundry_control_{full,complete,auto_off,together}_{on,off}.png` files are absent, causing buttons to render `F` / `C` / `O` / `W` ASCII fallbacks.
- **Legacy `FuelChamberBlockEntity` Migration Bridge**: Kept loadable so existing worlds migrate Coal and active burn time into `FoundryControllerFuelSystem`.
- **Inert Legacy `CatoToolTierConfig`**: `katzencraftmetals-tooltiers.toml` remains registered as a deprecated stub with zero runtime consumers.

## 4. Unfinished Features

- **Gem Socketing System & Additional Metals/Alloys**: `sapphire_gem` and `amethyst_gem` currently drop from ores/loot awaiting the planned gem-socketing mechanic and additional catalog metals/alloys.
- **Redesigned Vanilla Loot Tables**: Wholesale vanilla loot overrides (`ModVanilla*LootTableProvider`) will be redesigned cleanly in a dedicated loot pass.
- **Incomplete German (`de_de`) Localization**: `ModLanguageProvider` has partial `de_de` entries, but `MetalCatalog` declares no `de_de` names, so `de_de.json` is never generated.
- **Uncraftable Legacy `fuel_chamber`**: Retained solely as an in-world migration bridge for older saves.

## 5. Genuine Bugs

### Resolved in Phase H
- Full Hopper / Hopper Minecart cast voiding on `FoundryBasinBlockEntity` / `FoundryTableBlockEntity` (fixed via `FoundryCapabilities` `IItemHandler` + same-tick `setItem` rollback).
- `ModNetworking` `Dist.CLIENT` restriction blocking `RenameNameTagPayload` on dedicated servers.
- Same-tick Tank add+remove phantom overlapping escrow crash in `FoundryTankDismantling.removed`.
- `FoundryTankBlock` missing `PushReaction.BLOCK` allowing piston corruption.
- Paused alloy jobs freezing active fuel burn indefinitely in `FoundryControllerAlloying.tick`.
- Active Controller abandoning its incumbent vessel for a larger adjacent vessel in `FoundryControllerTankStructure`.
- Intake hatch falling through redstone-locked Hoppers to loose-item suction and missing general obstruction checks.
- Over-capacity NBT load crash in `FoundryControllerTankStorage.load()`.
- `FoundryControlScreen` scrolled row tooltip off-by-`scrollOffset`.
- `FoundryIntakeItemVisualEvents.VISUAL_STATES` static map leak.
- `FoundryControllerSoundManager` missing mute/pause/reload/level-switch cleanup and `LAST_MELTING_STATE` pruning.
- `FoundryFaucetBlock.rotate()`/`mirror()` ignoring horizontal facings & `FoundryFaucetBlockEntity` defensive rollback flaws.
- `FoundryControlMenu` unchecked client cast & `FuelChamber` spectator interaction bypass.
- `STEEL_DOOR` double-drop loot bug & `STEEL_HOE` `"Steel Sword"` translation bug.

### Resolved in P0 Pass
- **Infinite Iron/Gold (and alloy) duplication exploit**: Fixed via required high-priority built-in datapack `datapacks/six_nugget_ingots` (`1` ingot <-> `6` nuggets for Iron and Gold).
- **`MobEquipmentEvents`**: Guarded `!event.loadedFromDisk()` + `KatzencraftCommonConfig.overrideMobEquipment()`, restricted to Zombies/Husks/Zombie Villagers & Skeletons/Strays/Bogged (preserving Wither Skeletons, Drowned, Pillagers, Allays, reloaded gear), and made Zombie sword rolls mutually exclusive.
- **`neoforge.mods.toml` & `gradle.properties`**: Expanded `minecraft_version_range` to `[1.21.1,1.22)`, marked all 11 RPG deps `type="optional"`, replaced placeholder description.
- **Malformed `tags/worldgen/placed_feature/monster_room*.json`** & **dormant `datapacks/katzencraft_overrides`**: Deleted cleanly.
- **`HeroOfTheVillageEvents`**: Added `MobEffectEvent.Applicable` rejection (`DO_NOT_APPLY`) + fixed server-side `.is(MobEffects.HERO_OF_THE_VILLAGE)` check.
- **`CatoRepairConfig`**: Populated Copper, Iron, Gold, Steel, Mythril, Diamond, Netherite, Wood, Stone, Leather, Chainmail, Turtle Helmet, Elytra, Shield, and Mace entries.
- **`ClientEvents`**: Cancelled both `experience_bar` and `experience_level` overlays under `KatzencraftCommonConfig.disableExperience()`.

### Resolved in P1, P2 & P3 Passes
- **P1 Hardening & Capability Fixes**: Registered insert-only Controller `IItemHandler`, switched `FoundryFaucetOutputMenu`/`Screen` to compact sync IDs, rejected duplicate alloy ingredients & normalized alloy/detached loads, dynamically expanded active `FoundryControlPourBudget` claims, guarded hatch/faucet permissions (`mayBuild`/`mayInteract`), fixed tag-safe melting validation, bounded structure/dismantling scans with `hasChunkAt`, migrated `ModArmorMaterials` to `DeferredRegister`, added `@WrapOperation` + fast-path in `NoiseOreGenerationMixin`, guarded `FoundryDetachedNetworking`, and excluded `.cache/**` from `build.gradle`.
- **P2 Completeness, Balance & Polish**: Added Gold ore melting, all 54 recycling recipes (6 metals × 9 pieces), all 9 Steel block/horse armor recipes, full equipment/`c:` item tags, empty-detached intake hatch rendering + AABB fix, `isFull()` Basin cooling blend guard, `FoundryTableBlock` message alignment, throttled Basin/Table cooling syncs (`1/20` ticks + client interpolation), Steel/Mythril axe rebalance (`9`/`11`), Nether Platinum/Mythril ore hardness (`3.0`/`4.5`), `100` extra monster rooms, and removal of dead Java classes + unused LopyLuna `casting_table*`, `coke*.png`, and empty enchantment stubs.
- **P3 Rendering Optimization, UI & Control Artwork**: Split cross-block molten interface seams cleanly at `Y = 1.0`, grouped `FoundryControllerTankLiquidRenderer` vertex emission by pass (`Depth`, `Surface`, `Interface`, `JunctionFrame`, `SurfaceEffects`) and metal/pair via `LayerCache`, cached `ControllerBER` AABB per network revision, enabled `FaucetBER` frustum culling (`shouldRenderOffScreen=false`) + fixed `DOWN` bounds, eliminated smoother/hotspot/surface-count per-frame allocations, added 64-bit `CorrectionPart` guard, guarded `E` (`keyInventory`) in `FoundryControllerScreen` while editing `alloyQuantityBox`, and upgraded `foundry_lever.png` + `foundry_button.png` + custom button models (`!uvlock`) to match `foundry_controller` and `foundry_table`.

### Remaining Open Bugs / Planned Extensions
- **Per-metal Table ingots / Control GUI icons / Copper sprites**, **P4 metallurgy & gem socketing**, and **incomplete `ModVanilla*LootTableProvider` drops** (pending planned loot redesign) — see [TECHNICAL_AUDIT.md](TECHNICAL_AUDIT.md). *(P3.3 optional JEI recipe viewer integration is now implemented under `compat/jei/`.)*

## 6. Abandoned / Removed Concepts

- **Crusher, Crushed Materials (`crushed_coal`, `crushed_*_ore`), and Steel Charge** (removed in commit `4315928` / `fc9739a`; Steel moved to Foundry alloying).
- **Standalone Fuel Chamber Gameplay** (consolidated into Controller in `80101ea`).
- **Ordinary/Steel Lever Auto-Pour** (removed in `af83deb` in favor of `FoundryLeverBlock` / `FoundryButtonBlock`).
- **Removed Leftover Experiments & Dead Code (P0/P2)**: Dormant `datapacks/katzencraft_overrides`, malformed `monster_room*.json` worldgen tags, LopyLuna/`slag:` `casting_table.json` & textures, `coke.png`/`coke_block.png`, 10 empty custom enchantment stubs, `FoundryControllerTankFrameCorrectionRenderer`, `FoundryControllerTankFaucetOverlayRenderer`, `ModToolTiers`, `datagen/FoundryMeltingRecipeBuilder`, and `NamedDataProvider`. Still present unused textures: `steel_chains.png`, `foundry_controller.png`, `foundry_surface_contact_rim.png`, plus broken root `.ps1` patch scripts.

## 7. Inferences & Open Questions (Explicitly Labeled)

- **Inference — Modpack Heritage**: Because `neoforge.mods.toml` requires 11 RPG mods (`spell_engine`, `bettercombat`, `accessories`, etc.) with zero references in Java/resources, while `ModEvents`, `onLevelLoad`, `ModPlacedFeatures` (`200` extra monster rooms/chunk), `CatoEnchantingTableEvents`, and `ModVanilla*LootTableProvider` globally overhaul vanilla rules (zero XP, forced `keepInventory=true` / `doFireTick=false`, disabled enchanting), we **infer** Katzencraft Metals originally doubled as the core progression/tweaks mod for a personal RPG modpack ("Katzencraft"). Separating the modpack overrides from the standalone Foundry & Metallurgy mod is recommended before a public release.
- **Inference — Alloying Speed (`1.0×`) vs Melting Speed (`1.75×`)**: `FoundryControllerProcessing` applies `175%` speed (`ceil(base * 100 / 175)`) while `FoundryControllerAlloying` uses raw `recipe.processingTime()`. We **infer** `175%` was tuned iteratively for melting feel (historical commit `3d770cb` "Speed up foundry melting by tier") and alloying simply retained raw recipe ticks rather than sharing the multiplier intentionally.
- **Inference — Steel/Mythril Axe Damage (`5.5` / `7.5`)**: Steel and Mythril axes have the exact same damage as their shovels (`5.5` and `7.5`), lower than Wooden/Iron axes (`7.0` / `9.0`). We **infer** this was an accidental stat entry during equipment tuning rather than a deliberate combat nerf.
- **Inference — 6-Nugget Ratio vs Vanilla 9-Nugget Iron/Gold**: Mod ingots craft from 6 nuggets (`ModMetalRecipeProvider`) to match `6` units/ingot, and `katzencraft_overrides` attempted to disable vanilla furnace smelting, but no datapack override exists for vanilla 9-nugget Iron/Gold crafting. We **infer** the 50% nugget dupe was simply overlooked because `MetalCatalog` reused vanilla Iron/Gold nuggets directly.
