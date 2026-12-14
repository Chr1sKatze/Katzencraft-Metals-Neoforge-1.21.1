# Development Roadmap — Katzencraft Metals

Milestones are ordered P0 -> P5 so foundational correctness, persistence, and buildability are rock-solid before polishing visuals or expanding metallurgy content.

---

## P0 — Critical Correctness, Persistence & Data Integrity

### P0.1 — Phase H Core Integrity Fixes *(COMPLETED)*
- **Scope**: Basin/Table full-hopper voiding (`FoundryCapabilities` + same-tick `setItem` rollback), dedicated-server `ModNetworking` registration, same-tick Tank add+remove phantom escrow crash (`FoundryTankDismantling`), Tank piston immovability (`PushReaction.BLOCK`), paused alloy fuel burn freeze (`FoundryControllerAlloying`), incumbent vessel priority (`FoundryControllerTankStructure`), locked-hopper intake guard (`FoundryTankIntakeHatch`), over-capacity load normalization (`FoundryControllerTankStorage`), `STEEL_DOOR` double-drop & `STEEL_HOE` translation fixes, plus `FoundryIntegrityChecks`.
- **Completion Criteria**: Verified in headless `FoundryIntegrityChecks` + full `build`. Still requires live Minecraft verification of hopper/piston/multiplayer behavior.

### P0.2 — Resolve Vanilla 9-Nugget Infinite Duplication Exploit *(COMPLETED)*
- **Scope**: Added required high-priority built-in datapack `src/main/resources/datapacks/six_nugget_ingots` overriding vanilla `iron_nugget`, `iron_ingot_from_nuggets`, `gold_nugget`, and `gold_ingot_from_nuggets` to `6 <-> 1`, registered in `CatoDisableItemsEvents.addEquipmentRecipePack`.
- **Completion Criteria**: Verified via `FoundryIntegrityChecks.checkSixNuggetVanillaIngotParity` (crafting round-trips, `3x3` non-match, and `1:6` Foundry melt conservation).

### P0.3 — Fix `MobEquipmentEvents` Chunk-Reload Gear Wipe *(COMPLETED)*
- **Scope**: Added `!event.loadedFromDisk()`, restricted overrides strictly to Zombies/Husks/ZombieVillagers & Skeletons/Strays/Bogged, made Zombie sword rolls mutually exclusive, and gated behind `KatzencraftCommonConfig.overrideMobEquipment()`.
- **Completion Criteria**: Verified via `FoundryIntegrityChecks.checkMobEquipmentPreservation`. Live survival spawning still requires in-game check.

### P0.4 — Fix `neoforge.mods.toml` Version Range & Required Dependencies *(COMPLETED)*
- **Scope**: Updated `minecraft_version_range=[1.21.1,1.22)` in `gradle.properties`, changed all 11 RPG dependencies in `neoforge.mods.toml` to `type="optional"`, replaced placeholder description, and gated global RPG overrides behind `KatzencraftCommonConfig` (`katzencraftmetals-common.toml`).
- **Completion Criteria**: Verified via `FoundryIntegrityChecks.checkPackagingAndDeletedArtifacts` + full `build`. Standalone `runClient` / `runServer` launch remains recommended for live smoke check.

### P0.5 — Worldgen Tag Cleanup, `HeroOfTheVillageEvents`, `CatoRepairConfig` & `experience_level` *(COMPLETED)*
- **Scope**: Deleted malformed `monster_room*.json` tags and dormant `datapacks/katzencraft_overrides`; fixed `HeroOfTheVillageEvents` with `MobEffectEvent.Applicable` (`DO_NOT_APPLY`) + `.is(...)` check; populated `CatoRepairConfig` for Steel, Mythril, Netherite, Gold, Diamond, Stone, Wood, Leather, Chainmail, Turtle Helmet, Elytra, Shield, and Mace; cancelled `experience_level` alongside `experience_bar` in `ClientEvents`.
- **Completion Criteria**: Verified via `FoundryIntegrityChecks`; Anvil UI, HUD rendering, and village raids still require live in-game verification.

---

## P1 — Architectural Weaknesses & Essential Reliability

### P1.1 — Controller `IItemHandler` Fuel/Input Automation *(COMPLETED)*
- **Scope**: Registered `Capabilities.ItemHandler.BLOCK` for `FOUNDRY_CONTROLLER` in `FoundryCapabilities` exposing 12 insert-only slots (`0..7` melting inputs, `8..11` fuel) respecting unlock counts and item filters (`canMelt` / `FoundryFuelCatalog.isFuel`).
- **Completion Criteria**: Verified via `FoundryIntegrityChecks.checkControllerItemHandler`. Live hopper/pipe attachment requires in-game verification.

### P1.2 — Harden Alloying, Faucet Menus, Detached Normalization & `FoundryControlPourBudget` *(COMPLETED)*
- **Scope**: Switched `FoundryFaucetOutputMenu`/`Screen` to compact `ModMoltenMetals` sync IDs; rejected duplicate alloy ingredients (`FoundryAlloyRecipe`); validated alloy output/input IDs on load (`FoundryAlloyJobState`); unified batch extract+insert+normalize+single-sync in `applyAlloyBatch`; normalized over-capacity `FoundryDetachedVessels.load()`; expanded active `FoundryControlPourBudget` claims when budget increases mid-pour; added `mayBuild`/`mayInteract` guards in `FoundryTankIntakeHatchInteractionEvents`; made `FoundryMeltingRecipe` validation tag-safe and dynamic (`unitsPerOre`).
- **Completion Criteria**: Verified via `FoundryIntegrityChecks` + `FoundryControlAutomationChecks` + `FoundryControlChecks`.

### P1.3 — Structure Scan Bounding, `ModArmorMaterials` `DeferredRegister`, `NoiseOreGenerationMixin` & `build.gradle` `.cache` *(COMPLETED)*
- **Scope**: Migrated `ModArmorMaterials` to `DeferredRegister<ArmorMaterial>` registered in `KatzencraftMetalsMod`; guarded `FoundryDetachedNetworking` client cache dispatch with `FMLEnvironment.dist.isClient()`; collapsed per-tank controller/dismantling scans into single expanded bounding-box scans with `MutableBlockPos` + `hasChunkAt`; bounded `FoundryTankBlock.collectLogicalComponent`; switched `NoiseOreGenerationMixin` to `@WrapOperation` + `NoiseOreOverrides.isTargetBlock` fast-path; excluded `.cache/**` and `**/.cache/**` in `build.gradle`.
- **Completion Criteria**: Verified via `OreGenerationChecks`, `FoundryDismantlingChecks`, `FoundryIntegrityChecks`, and JAR inspection confirming zero `.cache/` entries.

---

## P2 — Completing & Polishing Existing Foundry Mechanics

### P2.1 — Recipe, Tag, Recycling & Balance Completeness *(COMPLETED)*
- **Scope**: Added `gold_ore`/`deepslate_gold_ore`/`nether_gold_ore` melting; expanded `MetalRecyclingRecipes` to 54 recipes across Copper, Iron, Gold, Steel, Mythril, and Netherite; added crafting recipes for all 8 Steel building/redstone blocks + `steel_horse_armor`; added Steel/Mythril equipment item tags + `c:ingots/*`, `c:storage_blocks/*`, `c:ores/*`, `c:raw_materials/*` tags; rebalanced Steel Axe (`9`), Mythril Axe (`11`), Nether Platinum (`3.0`) & Nether Mythril (`4.5`) ore hardness, and reduced `EXTRA_MONSTER_ROOM_PLACED` from `200` to `100`.
- **Completion Criteria**: Verified via regenerated datagen, `EquipmentChecks` (`baseline.json` updated), and `FoundryIntegrityChecks`.

### P2.2 — Casting & Detached Rendering Polish + Dead Code Cleanup *(COMPLETED)*
- **Scope**: Rendered open intake hatches on empty detached tanks & expanded detached AABB bounds; gated `FoundryBasinBlockEntityRenderer` cooling blend on `basin.isFull()`; aligned `FoundryTableBlock.useWithoutItem` messages/drop fallback with `FoundryBasinBlock`; throttled Basin/Table cooling syncs (`1/20` ticks + client-side interpolation); deleted dead Java files (`FoundryControllerTankFrameCorrectionRenderer`, `FoundryControllerTankFaucetOverlayRenderer`, `NamedDataProvider`, `ModToolTiers`, duplicate `datagen/FoundryMeltingRecipeBuilder`), third-party `casting_table*` (`slag:`), `coke*.png`, and 10 empty enchantment JSON stubs.
- **Completion Criteria**: Verified via `FoundryIntegrityChecks`, `FoundryFaucetHatchChecks`, `FoundryLightingChecks`, and full `build`.

---

## P3 — Rendering Optimization, Polish & JEI Discoverability

### P3.1 — Molten Renderer Draw-Call Batching & UV-Bleed Fix *(COMPLETED)*
- **Scope**: Split cross-block metal interface bands at `Y = 1.0` across lower and upper cells (`[1 - bandHalfExtent, 1]` and `[0, bandHalfExtent]`) so texture UVs never bleed past `[frameMinV, frameMaxV]`; grouped `FoundryControllerTankLiquidRenderer` vertex emission by pass (`Depth`, `Surface`, `Interface`, `JunctionFrame`, `SurfaceEffects`) and metal/pair via `LayerCache` batches; cached `FoundryControllerBlockEntityRenderer.getRenderBoundingBox` per network snapshot; changed `FoundryFaucetBlockEntityRenderer.shouldRenderOffScreen` to `false` and fixed `DOWN` Faucet bounds; switched `FoundryControllerLiquidSmoother` to primitive arrays + settled map caching; passed cached `surfaceCellCounts` & used `MutableBlockPos` in `FoundryControllerSurfaceEffectsRenderer`; added 64-bit `CorrectionPart` guard in `FoundryTankConnectedFrameModel`.
- **Validation**: Verified via `FoundryHorizontalSeamChecks`, `FoundrySideAllocationChecks`, `FoundryRenderCacheChecks`, and `FoundryIntegrityChecks` (`build` + headless `runData`). Live in-game FPS/visual confirmation required.

### P3.2 — UI Polish & Control Artwork *(COMPLETED)*
- **Scope**: Fixed `FoundryControllerScreen` `E`-key (`keyInventory`) focus trap while editing `alloyQuantityBox`; upgraded `foundry_lever.png` and `foundry_button.png` to match the forged-iron + basalt-slate palette of `foundry_controller` / `foundry_table`, added custom button models (`custom_foundry_button*`), and rewired `ModBlockStateProvider` with `.uvLock(false)`.
- **Future Art Follow-Up (User Assets)**: Await user-authored Copper tool/armor sprites, 8 `foundry_control_*` toggle icons, and per-metal Table ingot textures (keeping `foundry_table_ingot_base.png` fallback).

### P3.3 — Optional JEI Recipe Viewer Integration *(COMPLETED)*
- **Scope**: Added optional JEI (`19.21.0.247`, `compileOnly` + `localRuntime`, isolated inside `compat/jei/`) with animated `MoltenMetalStack` ingredient rendering, density & ore-equivalent tooltips, 5 custom JEI categories (**Foundry Melting**, **Foundry Recycling**, **Foundry Alloying**, **Foundry Casting** [Table ingots & Basin blocks], **Foundry Fuels**), Controller/Tank/Table/Basin/Faucet catalysts, `FoundryControllerScreen` progress-bar click area, and `en_us`/`de_de` localization.
- **Validation**: Verified standalone optionality (zero `mezz.jei.` imports outside `compat/jei/`, zero JEI bundled into JAR) and recipe/language parity via `FoundryIntegrityChecks`. Live in-game JEI inspection (`.\gradlew.bat runClient`) still required.

---

## P4 — New Metallurgy, Gem Socketing & Vanilla Loot Redesign

### P4.1 — Expand Catalog Metals & Alloys
- **Purpose**: Introduce additional foundry alloys and metals using the append-only 3-phase `MetalCatalog` pipeline (user's primary Foundry expansion direction; alloying speed stays `1.0×`).
- **Technical Risk**: Low-Medium (must append only to `MetalCatalog.ORDERED` to preserve sync IDs).

### P4.2 — Gem Socketing & Loot Redesign
- **Purpose**: Design and implement the specialized **gem socketing** system (`Diamond`, `Emerald`, `Sapphire`, `Amethyst`, plus new gems) replacing enchanting, alongside the complete vanilla loot table redesign (`ModVanilla*LootTableProvider`).
- **Dependencies**: Design approval from user before implementation.

---

## P5 — Localization, Multiplayer Testing & Release Preparation

### P5.1 — Localization, Documentation & Public Release Prep
- **Purpose**: Complete `de_de` translations via `MetalCatalog`, add optional Jade / WTHIT HUD tooltips for molten tank contents & basin/table progress, review standalone vs modpack default `katzencraftmetals-common.toml` values, update `README.md`, and run full dedicated-server multiplayer soak tests.
- **Completion Criteria**: Clean dedicated-server & client playtest across Survival progression, JEI browsing, and multiplayer synchronization.
