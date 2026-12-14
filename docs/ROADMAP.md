# Development Roadmap — Katzencraft Metals

Milestones are ordered P0 -> P5 so foundational correctness, persistence, and buildability are rock-solid before polishing visuals or expanding metallurgy content.

---

## P0 — Critical Correctness, Persistence & Data Integrity

### P0.1 — Phase H Core Integrity Fixes *(COMPLETED)*
- **Scope**: Basin/Table full-hopper voiding (`FoundryCapabilities` + same-tick `setItem` rollback), dedicated-server `ModNetworking` registration, same-tick Tank add+remove phantom escrow crash (`FoundryTankDismantling`), Tank piston immovability (`PushReaction.BLOCK`), paused alloy fuel burn freeze (`FoundryControllerAlloying`), incumbent vessel priority (`FoundryControllerTankStructure`), locked-hopper intake guard (`FoundryTankIntakeHatch`), over-capacity load normalization (`FoundryControllerTankStorage`), `STEEL_DOOR` double-drop & `STEEL_HOE` translation fixes, plus `FoundryIntegrityChecks`.
- **Completion Criteria**: Verified in headless `FoundryIntegrityChecks` + full `build`. Still requires live Minecraft verification of hopper/piston/multiplayer behavior.

### P0.2 — Resolve Vanilla 9-Nugget Infinite Duplication Exploit *(NEEDS USER DECISION)*
- **Purpose**: Eliminate the +50% infinite Iron/Gold/Steel/Platinum/Mythril dupe (`1` ingot -> `9` vanilla nuggets -> `9` molten units = `1.5` ingots).
- **Why It Matters**: Breaks survival resource balance across every metal in the mod.
- **Dependencies**: User decision on economy strategy (A: override vanilla Iron/Gold nugget <-> ingot recipes to 6:1 in a required datapack; B: rescale Foundry units to `9` or `18` per ingot; C: adjust vanilla nugget melting yields).
- **Expected Gameplay Impact**: Restores strict metal conservation from nuggets to ingots.
- **Technical Risk**: High if changing internal molten unit scale (`6 -> 9/18`) because existing worlds store integer units; low if overriding Iron/Gold nugget crafting via datapack.
- **Implementation Strategy**: Prefer datapack 6-nugget Iron/Gold recipe alignment (or unit migration if rescaling). Add conservation assertions across all catalog metals in `FoundryIntegrityChecks`.
- **Validation & Completion Criteria**: `1` ingot -> nuggets -> melted units `==` `1` ingot -> melted units for every metal.

### P0.3 — Fix `MobEquipmentEvents` Chunk-Reload Gear Wipe *(NEEDS USER DECISION)*
- **Purpose**: Stop wiping mob equipment on chunk reload and stop turning Wither Skeletons/Illagers/Allays into stripped/bow-wielding mobs.
- **Why It Matters**: Destroys world state (named/geared mobs, Raid mobs, Allays, Piglins, Wither Skeletons) every time a chunk reloads.
- **Dependencies**: User confirmation of intended mob gear behavior.
- **Technical Risk**: Low.
- **Implementation Strategy**: Move logic from `EntityJoinLevelEvent` to `FinalizeSpawnEvent` (or check `!event.loadedFromDisk()`) and restrict replacement strictly to `EntityType.ZOMBIE` / `EntityType.SKELETON` (plus explicitly intended variants).
- **Validation & Completion Criteria**: Regression test verifying chunk reload preserves existing mob gear and leaves Wither Skeletons/Pillagers/Allays untouched.

### P0.4 — Fix `neoforge.mods.toml` Version Range & Required Dependencies *(NEEDS USER DECISION)*
- **Purpose**: Allow the mod to load cleanly on Minecraft `1.21.1` without requiring 11 unrelated RPG mods.
- **Why It Matters**: Currently `[1.21]` excludes `1.21.1` and 11 `required` RPG dependencies prevent standalone NeoForge launch.
- **Dependencies**: User decision on whether RPG mods should become `optional` or be removed, and real mod description text.
- **Technical Risk**: Low.
- **Implementation Strategy**: Set `minecraft_version_range=[1.21.1,1.22)` in `gradle.properties`; remove/optionalize unused RPG dependencies and replace placeholder description in `neoforge.mods.toml`.
- **Validation & Completion Criteria**: Standalone `runClient` and `runServer` launch cleanly with only NeoForge + Katzencraft Metals loaded.

### P0.5 — Fix Malformed `tags/worldgen/placed_feature/monster_room*.json` *(NEEDS USER DECISION)*
- **Purpose**: Eliminate datapack tag loading errors on server startup.
- **Why It Matters**: `PlacedFeature` JSONs placed in `tags/worldgen/placed_feature/` fail tag parsing.
- **Dependencies**: User decision to delete obsolete files (superseded by `ModBiomeModifiers.add_extra_monster_room`) or relocate them.
- **Validation & Completion Criteria**: Zero worldgen tag parse errors in `runServer` / `runData` logs.

---

## P1 — Architectural Weaknesses & Essential Reliability

### P1.1 — Controller `IItemHandler` Fuel/Input Automation & `CatoRepairConfig` Completion
- **Purpose**: Enable hopper/pipe fuel automation on the Controller and allow repairing Steel, Mythril, Netherite, Gold, and vanilla gear in `KatzencraftAnvilMenu`.
- **Why It Matters**: Fuel currently has zero automation path, and mid/end-game mod tools/armor cannot be repaired at all.
- **Dependencies**: P0.
- **Technical Risk**: Low-Medium (ensure Controller `IItemHandler` respects `canMelt`/`isFuel` and doesn't bypass slot-index preservation).
- **Implementation Strategy**: Register sided `IItemHandler` on `FOUNDRY_CONTROLLER` (e.g. bottom/side fuel, top/side input) in `FoundryCapabilities`; populate `CatoRepairConfig` from `MetalEquipmentProfiles` + standard vanilla gear.
- **Validation & Completion Criteria**: Automated hopper fuel insertion + full repair tests in `EquipmentChecks` / `FoundryIntegrityChecks`.

### P1.2 — Harden Alloying, Faucet Menus, Detached Normalization & `FoundryControlPourBudget`
- **Purpose**: Close remaining state/validation edge cases: `FoundryFaucetOutputMenu` stable sync IDs; `FoundryAlloyRecipe` duplicate-ingredient rejection + post-batch output normalization + single-packet batch commit + `FoundryAlloyJobState` output validation; `FoundryDetachedVessels.load()` over-capacity normalization; `FoundryControlPourBudget` dynamic claim expansion; `FoundryTankIntakeHatchInteractionEvents` `mayBuild`/`mayInteract` guards; `FoundryMeltingRecipe` tag-safe validation & dynamic `unitsPerOre`.
- **Why It Matters**: Prevents multiplayer menu desyncs, NBT/reload stalls, and adventure/spawn-protection bypasses.
- **Technical Risk**: Low.
- **Validation & Completion Criteria**: Headless regression tests for each condition + `FoundryControlChecks` & `FoundryDismantlingChecks` passing.

### P1.3 — Structure Scan Bounding, `ModArmorMaterials` `DeferredRegister`, `HeroOfTheVillageEvents`, `NoiseOreGenerationMixin` & `build.gradle` `.cache`
- **Purpose**: Fix `HeroOfTheVillageEvents` `Holder` comparison; migrate `ModArmorMaterials` to `DeferredRegister`; collapse `FoundryControllerTankStructure` / `FoundryTankDismantling` per-tank neighbor scans into single AABB scans with `hasChunkAt`; bound `FoundryTankBlock.collectLogicalComponent`; switch `NoiseOreGenerationMixin` to `@WrapOperation` + ore fast-path; fix `exclude(".cache/**")` in `build.gradle`.
- **Dependencies**: User approval for `HeroOfTheVillageEvents` (if keeping RPG rule).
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
