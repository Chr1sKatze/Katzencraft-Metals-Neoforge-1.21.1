# Katzencraft Metals — Project Instructions for Gemini

This file provides durable project context and working rules for future Gemini sessions. Read this alongside [`AGENTS.md`](AGENTS.md) before editing code or running commands.

## 1. Platform & Build Baseline

- **Mod**: Katzencraft Metals (`katzencraftmetals`), main class `net.chriskatze.katzencraftmetals.KatzencraftMetalsMod`.
- **Target**: Minecraft `1.21.1`, NeoForge `21.1.219`, Java `21`, Gradle `9.2.1`, ModDevGradle `2.0.141`.
- **Properties & Build**: `gradle.properties`, `build.gradle`, `src/main/templates/META-INF/neoforge.mods.toml`.
- **Key Preservation Rule**: Never overwrite or alter `src/generated/resources/assets/katzencraftmetals/models/block/foundry_controller_on.json`, existing active Blockbench models/textures (keep `foundry_table_ingot_base.png` as the ingot fallback texture), or the 5 existing specialized docs (`ADDING_METALS.md`, `EQUIPMENT_PROGRESSION.md`, `FOUNDRY_CONTROLS.md`, `FOUNDRY_DISMANTLING.md`, `FOUNDRY_PERFORMANCE.md`).

## 2. Non-Negotiable Architectural Invariants

1. **Controller-Owned Pooled Storage**: `FoundryControllerBlockEntity` (via `FoundryControllerTankStorage`) is the single authoritative owner of active molten metal inventories. `FoundryTankBlock` has **no `BlockEntity`**, no recurring ticker, and no per-cell molten inventory.
2. **Logical Vessel Connectivity**: Two physically adjacent `FoundryTankBlock`s belong to the same vessel **only** when their mutual directional face properties (`NORTH/EAST/SOUTH/WEST/UP/DOWN`) agree (`FoundryTankBlock.areTanksConnected`). Tanks use `PushReaction.BLOCK` (immovable by pistons) and fixed 160-tick Survival break speed (`1/160f`).
3. **Whole-Unit Foundry Accounting**:
   - `6` molten units = `1` ingot / `1` raw ore / `6` nuggets (vanilla Iron/Gold nuggets are aligned `6 <-> 1` via required built-in datapack `datapacks/six_nugget_ingots`).
   - `54` molten units = `1` storage block (`FoundryBasinBlockEntity`).
   - `108` molten units = `1` Foundry Tank (`FoundryTankNetwork.TANK_CAPACITY`).
   - Max vessel bounds: `4 x 4 x 4` (`MAX_TANK_COUNT = 64` tanks = `6,912` units), with every bottom-up Y-prefix face-connected.
   - Overflow always trims from lightest (topmost) metal first (`ModMoltenMetals.lightestFirst()`).
4. **Dimension `SavedData` Escrows**:
   - `FoundryDetachedVessels` (`katzencraftmetals_foundry_vessels`) stores detached vessel snapshots exclusively while no Controller is attached, and atomically removes the escrow on reconnection claim. Never persist empty escrows on brand-new tank breaks.
   - `FoundryControlClaims` (`katzencraftmetals_foundry_controls`) stores durable Foundry Lever exclusive metal/`All` claims and network-wide minimum reserves so unloaded Levers retain protection without force-loading chunks.
5. **Append-Only Metal Catalog Order**: `MetalCatalog.ORDERED` determines compact Foundry sync IDs (`ModMoltenMetals.getSyncId` / `bySyncId`). Append new metals at the **end**; never reorder existing entries.
6. **Dedicated Automation Only**: `FoundryLeverBlock` and `FoundryButtonBlock` are the only automatic pour triggers. Ordinary/Steel Levers and vanilla redstone must not trigger Faucets. Preserved saved control settings (e.g. dimmed `reserve` / `autoOff`) must not be silently wiped when switching contexts.
7. **Removed Systems (Do Not Reintroduce)**: The Crusher, crushed ore/coal intermediates, Steel Charge, standalone Fuel Chamber gameplay (retained only as a one-checkpoint migration bridge), and ordinary/Steel Lever auto-pour have been intentionally removed.

## 3. Verification & Build Commands

On Windows, run Gradle wrapper commands from the repository root (`BypassSandbox: true` when sandbox denies access to `~/.gradle/wrapper/dists/`). Never run `clean` unnecessarily.

```powershell
# 1. Regenerate datagen resources (only when datagen inputs/providers changed)
.\gradlew.bat runData

# 2. Run the full opt-in headless verification suite (Equipment, Progression, Worldgen, Foundry Integrity)
.\gradlew.bat --no-configuration-cache -I verification/equipment.init.gradle runData

# 3. Compile and build the mod JAR (build/libs/katzencraftmetals-<version>.jar)
.\gradlew.bat build
```

- Note: `.\gradlew.bat test` currently reports `NO-SOURCE`; runtime gameplay, rendering, shaders, GUI interaction, and live multiplayer still require in-game Minecraft verification.
- After every coding task, check Git completeness per `AGENTS.md`: `git status --short` and `git check-ignore -v <new-paths>`. Never stage, commit, or push automatically without explicit user permission.

## 4. Approval Boundaries (Consult User Before Changing)

Ask the user before making changes that affect:
- Core progression, mining tiers, alloy recipes (keep `1.0×` alloying speed), unit scale (`6` units/ingot), or `datapacks/six_nugget_ingots` parity.
- `neoforge.mods.toml` dependencies (currently NeoForge/MC required, 11 RPG mods `type="optional"`) or `gradle.properties` `minecraft_version_range` (`[1.21.1,1.22)`).
- Global vanilla overrides gated by `KatzencraftCommonConfig` (`katzencraftmetals-common.toml`), `ModVanilla*LootTableProvider` replacements (kept for planned loot redesign), or `ModPlacedFeatures` `100×` monster rooms.
- Artistic direction, Copper/Table/Control placeholder textures (keep `foundry_table_ingot_base.png` fallback).
- Removing legacy compatibility bridges (`FuelChamberBlockEntity`, `CatoToolTierConfig`) or changing persisted NBT/SavedData schemas incompatibly.

## 5. Documentation Map

- [PROJECT_VISION.md](docs/PROJECT_VISION.md) — Identity, pillars, gameplay loop, and dual Foundry/RPG-pack heritage.
- [ARCHITECTURE.md](docs/ARCHITECTURE.md) — State ownership, networking, persistence, capabilities, rendering pipeline, and datagen.
- [FOUNDRY_SYSTEM.md](docs/FOUNDRY_SYSTEM.md) — End-to-end mechanics of Tanks, Controller, Melting, Recycling, Alloying, Fuel, Hatches, Faucets, Basin/Table, Controls, and Dismantling.
- [DESIGN_DECISIONS.md](docs/DESIGN_DECISIONS.md) — Intentional decisions, limitations, temporary art/code, unfinished features, bugs, removed concepts, and labeled inferences.
- [TECHNICAL_AUDIT.md](docs/TECHNICAL_AUDIT.md) — Engineering audit across architecture, correctness, performance, presentation, gameplay, plus Phase F assessment.
- [VALIDATION.md](docs/VALIDATION.md) — Baseline record, automated verification coverage, gaps, and in-game checklist.
- [ROADMAP.md](docs/ROADMAP.md) — Prioritized P0–P5 milestones with dependencies, risks, and completion criteria.
- Specialized references: [ADDING_METALS.md](docs/ADDING_METALS.md), [EQUIPMENT_PROGRESSION.md](docs/EQUIPMENT_PROGRESSION.md), [FOUNDRY_CONTROLS.md](docs/FOUNDRY_CONTROLS.md), [FOUNDRY_DISMANTLING.md](docs/FOUNDRY_DISMANTLING.md), [FOUNDRY_PERFORMANCE.md](docs/FOUNDRY_PERFORMANCE.md).
