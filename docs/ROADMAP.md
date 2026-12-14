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

### P1.1 — Controller `IItemHandler` Fuel/Input Automation
- **Purpose**: Enable hopper/pipe fuel automation on the Controller.
- **Why It Matters**: Fuel currently has zero automation path (only meltable inputs can enter via top tank Intake Hatches).
- **Dependencies**: P0.
- **Technical Risk**: Low-Medium (ensure Controller `IItemHandler` respects `canMelt`/`isFuel` and doesn't bypass slot-index preservation).
- **Implementation Strategy**: Register sided `IItemHandler` on `FOUNDRY_CONTROLLER` (e.g. bottom/side fuel, top/side input) in `FoundryCapabilities`.
- **Validation & Completion Criteria**: Automated hopper fuel insertion tests in `FoundryIntegrityChecks`.

### P1.2 — Harden Alloying, Faucet Menus, Detached Normalization & `FoundryControlPourBudget`
- **Purpose**: Close remaining state/validation edge cases: `FoundryFaucetOutputMenu` stable sync IDs; `FoundryAlloyRecipe` duplicate-ingredient rejection + post-batch output normalization + single-packet batch commit + `FoundryAlloyJobState` output validation; `FoundryDetachedVessels.load()` over-capacity normalization; `FoundryControlPourBudget` dynamic claim expansion; `FoundryTankIntakeHatchInteractionEvents` `mayBuild`/`mayInteract` guards; `FoundryMeltingRecipe` tag-safe validation & dynamic `unitsPerOre`.
- **Why It Matters**: Prevents multiplayer menu desyncs, NBT/reload stalls, and adventure/spawn-protection bypasses.
- **Technical Risk**: Low.
- **Validation & Completion Criteria**: Headless regression tests for each condition + `FoundryControlChecks` & `FoundryDismantlingChecks` passing.

### P1.3 — Structure Scan Bounding, `ModArmorMaterials` `DeferredRegister`, `NoiseOreGenerationMixin` & `build.gradle` `.cache`
- **Purpose**: Migrate `ModArmorMaterials` to `DeferredRegister`; collapse `FoundryControllerTankStructure` / `FoundryTankDismantling` per-tank neighbor scans into single AABB scans with `hasChunkAt`; bound `FoundryTankBlock.collectLogicalComponent`; switch `NoiseOreGenerationMixin` to `@WrapOperation` + ore fast-path; fix `exclude(".cache/**")` in `build.gradle`.
- **Dependencies**: None (unblocked).
- **Technical Risk**: Low-Medium.
- **Validation & Completion Criteria**: `OreGenerationChecks`, `FoundryDismantlingChecks`, JAR inspection showing no `.cache/**`, and `runServer` clean boot.

---

## P2 — Completing & Polishing Existing Foundry Mechanics

### P2.1 — Recipe, Tag & Survival Completeness
- **Purpose**: Add Gold ore melting recipes; expand `MetalRecyclingRecipes` to all Copper/Iron/Gold/Steel/Mythril/Netherite tools & armor; add crafting recipes for Steel building blocks & Steel horse armor; add Steel/Mythril equipment to `ItemTags` and standard `c:` material tags.
- **Why It Matters**: Makes every registered block/item obtainable, tag-compatible, and recyclable inside the core Foundry loop.
- **Dependencies**: P0.2 (for Gold/Iron nugget consistency).
- **Validation & Completion Criteria**: Datagen diff verification + `FoundryCraftingChecks` / recycling / tag assertions.

### P2.2 — Casting & Detached Rendering Polish + Dead Code Cleanup
- **Purpose**: Render open intake hatches on empty detached tanks & expand detached AABB height; gate `FoundryBasinBlockEntityRenderer` cooling blend on `basin.isFull()`; align `FoundryTableBlock.useWithoutItem` empty/full-inventory handling with `FoundryBasinBlock`; throttle `FoundryBasinBlockEntity` per-tick cooling syncs; fix `FoundryDetachedNetworking` dist boundary; audit and remove confirmed dead classes (`FoundryControllerTankFrameCorrectionRenderer`, `FoundryControllerTankFaucetOverlayRenderer`, `NamedDataProvider`, `ModToolTiers`, `datagen/FoundryMeltingRecipeBuilder`, broken root `.ps1` scripts, and third-party `slag:` assets with user permission).
- **Validation & Completion Criteria**: `FoundryDetachedRenderingChecks`, `FoundryBasinGeometryChecks`, `FoundryRenderCacheChecks`, and in-game inspection.

---

## P3 — Gameplay Depth, Usability, Performance & Presentation

### P3.1 — Molten Renderer Draw-Call Batching & UV-Bleed Fix
- **Purpose**: Fix cross-block interface UV bleed at `Y = 1.0`; group `FoundryControllerTankLiquidRenderer` vertex emission by pass/metal to eliminate per-cell `endBatch()` thrashing; eliminate per-frame smoother/AABB/surface-count allocations; fix `FoundryFaucetBlockEntityRenderer.shouldRenderOffScreen` and `FoundryControllerBlockEntityRenderer` buffer unwrapping; migrate `CorrectionPart` past 64 bits before adding new frame parts.
- **Why It Matters**: Improves FPS/frame-time consistency on large 4×4×4 multi-metal vessels and fixes visual seam artifacts.
- **Technical Risk**: Medium (shader/vertex winding precision); protect with `FoundryHorizontalSeamChecks` + `FoundrySideAllocationChecks` + JFR before/after captures (`FOUNDRY_PERFORMANCE.md`).
- **Validation & Completion Criteria**: Bit-for-bit regression checks + paired JFR/FPS & visual inspection in-game.

### P3.2 — Final Artwork, UI Polish & Equipment Balance
- **Purpose**: Supply authored Copper tool/armor sprites, 8 `foundry_control_*` toggle icons, and per-metal `foundry_table_ingot_<metal>.png` textures (or shader tinting for base fallback); wire `foundry_button.png`; fix `FoundryControllerScreen` `E`-key focus trap and unlocalized screen strings (`"untl"` typo once test contract updates); cancel `VanillaGuiLayers.EXPERIENCE_LEVEL`; rebalance Steel/Mythril axe damage (`5.5/7.5` -> tier-appropriate) and Nether/Overworld ore hardness.
- **Dependencies**: User/artist asset authoring & balance approval.
- **Validation & Completion Criteria**: `EquipmentChecks` + `FoundryControlChecks` + in-game visual verification.

---

## P4 — New Metallurgy & Processing Systems

### P4.1 — Expand Catalog Metals, Alloys & Gem Utility
- **Purpose**: Introduce classic foundry alloys (e.g., Bronze, Brass, Electrum, Invar) using the 3-phase `MetalCatalog` pipeline, and give `SAPPHIRE_GEM` and `AMETHYST_GEM` meaningful metallurgical/tool/catalyst uses.
- **Why It Matters**: Expands mid-game alloying choices and rewards mining Platinum/Mythril beyond raw ingots.
- **Dependencies**: P0–P2 complete.
- **Technical Risk**: Low-Medium (must append only to `MetalCatalog.ORDERED` to preserve sync IDs).

### P4.2 — Deepen Foundry Mechanics
- **Purpose**: Explore richer foundry mechanics aligned with physical metallurgy: additional fuel tiers (e.g., Coal Coke / Blaze Cake / Lava heat tiers affecting alloy/high-temp metals), new casting molds on the Table (nugget/rod/plate/gear molds), and faucet height-tapping mechanics that leverage density stratification directly in gameplay.
- **Dependencies**: Design approval from user before implementation.

---

## P5 — Compatibility, Release Preparation & Long-Term Expansion

### P5.1 — Decouple Katzencraft Modpack Overrides & Migrate to Global Loot Modifiers
- **Purpose**: Move XP suppression, forced gamerules, enchanting disabling, mob gear overrides, 25× dungeon spawns, and custom anvil lock behind explicit config flags (defaulting appropriately for standalone release), and replace wholesale `ModVanilla*LootTableProvider` overwrites with NeoForge `IGlobalLootModifier`s.
- **Why It Matters**: Essential for modpack compatibility and ensuring vanilla progression (Wither, Conduit, Breeze, Archaeology) works cleanly alongside other mods.
- **Dependencies**: Explicit user approval on standalone vs modpack packaging.

### P5.2 — Recipe Viewer Integration, Localization & Public Release Prep
- **Purpose**: Add optional JEI / EMI recipe categories for Foundry Melting, Recycling, and Alloying; add Jade / WTHIT tooltips for molten tank contents & basin/table progress; complete `de_de` translations; update `README.md` and `neoforge.mods.toml`; run full dedicated-server multiplayer soak tests.
- **Completion Criteria**: Clean dedicated-server & client playtest across Survival progression, JEI/EMI browsing, and multiplayer synchronization.
