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
- **Disabled Diamond Equipment**: Diamond tool/armor crafting recipes are suppressed via `datapacks/disabled_diamond_equipment` and hidden in Creative tabs (`CatoDisableItemsEvents` + `CreativeModeInventoryScreenMixin`), while saved/existing Diamond pickaxes retain legacy access to `legacy_diamond_access` blocks (`<= 7`).

## 2. Technical Limitations

- **No Registered Minecraft World `Fluid`s**: Molten metals are mod definitions (`MoltenMetalDefinition`), not NeoForge/Minecraft `Fluid` blocks or buckets. Tank/pipe interoperability with external fluid mods would require an `IFluidHandler` adapter or fluid registration later.
- **16-Bit `ContainerData` Sync Precision**: Vanilla `AbstractContainerMenu` synchronizes `ContainerData` as signed 16-bit `short`s (`-32768..32767`). Current tank capacities (`<= 6,912`) and fuel times (`<= 1,200`) fit safely; `FoundryControlMenu` already splits 32-bit `reserve` across two slots, but custom datapack `processing_time > 32767` would truncate in `FoundryControllerMenuData`.
- **64-Bit `CorrectionPart` Enum Ceiling**: `FoundryTankConnectedFrameModel.CorrectionPart` encodes `64` enum values into a single `long` bitmask (`1L << ordinal()`), leaving zero headroom for a 65th part without migrating to two `long`s or `BitSet`.
- **1.21.1 `ModifyDefaultComponentsEvent` Constraints**: Vanilla tools/armor cannot mutate enchantability, repair ingredient, equip sound, or armor layer paths via item components without replacing items or using mixins (`EQUIPMENT_PROGRESSION.md`).
- **Block-Cracking Overlay Bypass in Controller BER**: `FoundryControllerBlockEntityRenderer` uses `Minecraft.getInstance().renderBuffers().bufferSource()` directly so Controller breaking cracks aren't painted onto remote tanks/hatches, which can bypass shader/render-mod buffer wrappers (Iris/Sodium).

## 3. Temporary Implementations (Confirmed)

- **Copper Equipment Placeholder Art**: All 9 Copper tools/armor reuse `minecraft:item/iron_*` models and `minecraft:iron` armor layers pending authored Copper sprites (`EQUIPMENT_PROGRESSION.md`).
- **Universal Base Ingot Fallback on Foundry Table**: `foundry_table_ingot_<metal>.png` does not exist for any of the 7 metals; every cooled ingot renders using untinted `foundry_table_ingot_base.png` (`FoundryIngotTextures`).
- **Missing `FoundryControlScreen` Icon Textures**: All 8 `textures/gui/foundry_control_{full,complete,auto_off,together}_{on,off}.png` files are absent, causing buttons to render `F` / `C` / `O` / `W` ASCII fallbacks.
- **Legacy `FuelChamberBlockEntity` Migration Bridge**: Kept loadable so existing worlds migrate Coal and active burn time into `FoundryControllerFuelSystem`.
- **Inert Legacy `CatoToolTierConfig`**: `katzencraftmetals-tooltiers.toml` remains registered as a deprecated stub with zero runtime consumers.

## 4. Unfinished Features

- **Incomplete Recycling Catalog**: `MetalRecyclingRecipes` currently registers only `minecraft:iron_pickaxe` and `minecraft:iron_chestplate`. Copper, Gold, Steel, Mythril, and Netherite gear cannot be recycled.
- **Uncraftable Registered Items/Blocks & Unused Gems**: Steel building blocks (`steel_door`, `steel_trapdoor`, `steel_bars`, `steel_chain`, `steel_lever`, `steel_button`, `steel_pressure_plate`, `steel_ladder`), `steel_horse_armor`, and `fuel_chamber` have no crafting recipes. `sapphire_gem` and `amethyst_gem` drop from ores/loot with zero crafting or progression uses.
- **Stub Custom Enchantments**: `data/katzencraftmetals/enchantment/*.json` contains 10 empty-effect, untranslated enchantment stubs while enchanting is disabled.
- **Incomplete German (`de_de`) Localization**: `ModLanguageProvider` has partial `de_de` entries, but `MetalCatalog` declares no `de_de` names, so `de_de.json` is never generated.
- **No Controller Automation Capability**: `FoundryControllerBlockEntity` has no `IItemHandler`, so fuel cannot be automated via hoppers/pipes (only meltable inputs can enter via top tank Intake Hatches).
- **Missing Steel/Mythril Equipment Tags & Common `c:` Material Tags**: `MetalEquipmentItemTagsProvider` tags Copper tools/armor and `c:nuggets/*`, omitting Steel/Mythril equipment and `c:ingots/*`, `c:storage_blocks/*`, `c:ores/*`, `c:raw_materials/*`.
- **Missing Gold Ore Melting Recipes**: `ModFoundryRecipeProvider.buildGoldMeltingRecipes` melts raw gold/raw gold blocks but omits `gold_ore`, `deepslate_gold_ore`, and `nether_gold_ore`.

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

### Remaining Open Bugs
- **Infinite Iron/Gold (and alloy) duplication exploit**: Vanilla 9-nugget crafting + 1-unit/nugget Foundry melting yields `9` units (`1.5` ingots) per crafted ingot.
- **`MobEquipmentEvents`**: Strips all mob gear on chunk reload (`EntityJoinLevelEvent` without `!loadedFromDisk()`) and breaks Wither Skeletons/Illagers/Allays/Piglins.
- **`neoforge.mods.toml`**: `minecraft_version_range=[1.21]` excludes `1.21.1`; 11 unreferenced RPG mods marked `type="required"`.
- **Malformed `tags/worldgen/placed_feature/monster_room*.json`** causing tag load errors.
- **`HeroOfTheVillageEvents`**: Broken `MobEffect == Holder<MobEffect>` comparison never fires.
- **Cross-block molten interface UV bleed**, **per-cell `RenderType` draw-call thrashing**, **Basin premature cooling blend (`!isFull()`)**, **dead renderer/datagen classes**, and **`ModVanilla*LootTableProvider` missing drops** (Wither Skeleton Skull, Breeze Rod, Heart of the Sea, Potion data, etc.) — see [TECHNICAL_AUDIT.md](TECHNICAL_AUDIT.md).

## 6. Abandoned / Removed Concepts

- **Crusher, Crushed Materials (`crushed_coal`, `crushed_*_ore`), and Steel Charge** (removed in commit `4315928` / `fc9739a`; Steel moved to Foundry alloying).
- **Standalone Fuel Chamber Gameplay** (consolidated into Controller in `80101ea`).
- **Ordinary/Steel Lever Auto-Pour** (removed in `af83deb` in favor of `FoundryLeverBlock` / `FoundryButtonBlock`).
- **Dormant `datapacks/katzencraft_overrides`** (unregistered, missing `pack.mcmeta`, broken 1.20 `"conditions"` syntax — deleted in P0).
- **Unused Legacy Assets & Code**: LopyLuna/`slag:` `casting_table.json` and `casting_table_*` textures; `coke.png`/`coke_block.png`; `steel_chains.png`; `foundry_controller.png`; `foundry_surface_contact_rim.png`; `FoundryControllerTankFrameCorrectionRenderer` (1,364 lines); `FoundryControllerTankFaucetOverlayRenderer` (82 lines); `ModToolTiers`; `datagen/FoundryMeltingRecipeBuilder`; `NamedDataProvider`; unused `FoundryMetalBuilder` fluent methods; broken root `.ps1` patch scripts.

## 7. Inferences & Open Questions (Explicitly Labeled)

- **Inference — Modpack Heritage**: Because `neoforge.mods.toml` requires 11 RPG mods (`spell_engine`, `bettercombat`, `accessories`, etc.) with zero references in Java/resources, while `ModEvents`, `onLevelLoad`, `ModPlacedFeatures` (`200` extra monster rooms/chunk), `CatoEnchantingTableEvents`, and `ModVanilla*LootTableProvider` globally overhaul vanilla rules (zero XP, forced `keepInventory=true` / `doFireTick=false`, disabled enchanting), we **infer** Katzencraft Metals originally doubled as the core progression/tweaks mod for a personal RPG modpack ("Katzencraft"). Separating the modpack overrides from the standalone Foundry & Metallurgy mod is recommended before a public release.
- **Inference — Alloying Speed (`1.0×`) vs Melting Speed (`1.75×`)**: `FoundryControllerProcessing` applies `175%` speed (`ceil(base * 100 / 175)`) while `FoundryControllerAlloying` uses raw `recipe.processingTime()`. We **infer** `175%` was tuned iteratively for melting feel (historical commit `3d770cb` "Speed up foundry melting by tier") and alloying simply retained raw recipe ticks rather than sharing the multiplier intentionally.
- **Inference — Steel/Mythril Axe Damage (`5.5` / `7.5`)**: Steel and Mythril axes have the exact same damage as their shovels (`5.5` and `7.5`), lower than Wooden/Iron axes (`7.0` / `9.0`). We **infer** this was an accidental stat entry during equipment tuning rather than a deliberate combat nerf.
- **Inference — 6-Nugget Ratio vs Vanilla 9-Nugget Iron/Gold**: Mod ingots craft from 6 nuggets (`ModMetalRecipeProvider`) to match `6` units/ingot, and `katzencraft_overrides` attempted to disable vanilla furnace smelting, but no datapack override exists for vanilla 9-nugget Iron/Gold crafting. We **infer** the 50% nugget dupe was simply overlooked because `MetalCatalog` reused vanilla Iron/Gold nuggets directly.
