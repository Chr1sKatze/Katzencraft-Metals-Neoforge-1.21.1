# Validation & Testing Baseline

## 1. Baseline Record

- **Baseline Commit**: `af83deb7fa1b331e16db069faedbdd5e079f9bf1` on `feature/gemini-takeover` (clean working tree matching `main` / `origin/main` at takeover start).
- **Build & Tooling**:
  - `.\gradlew.bat build` (outside sandbox on Windows due to `~/.gradle/wrapper/dists` lock): `BUILD SUCCESSFUL` (`test NO-SOURCE`, because `src/test` does not exist).
  - `.\gradlew.bat --no-configuration-cache -I verification/equipment.init.gradle runData`: `BUILD SUCCESSFUL` — executes `EquipmentChecks` and all registered Foundry/Equipment/Worldgen check suites inside NeoForge's `forgedatadev` runtime.
  - **Python Tooling Note**: `tools/performance/test_summarize_foundry_jfr.py` exists for JFR summary aggregation checks, but Python is not installed in this environment (Microsoft Store alias only), so Python unit tests could not run locally.

## 2. Automated Verification Suite (`verification/equipment/`)

The opt-in Gradle init script (`verification/equipment.init.gradle`) compiles `verification/equipment/*.java` into an isolated `equipmentChecks` source set (never shipped in the release JAR) and triggers `EquipmentChecks.gather` during `GatherDataEvent`:

| Check Suite | Coverage |
|---|---|
| `EquipmentChecks` + `baseline.json` | 79 baseline item stats/attributes/repair checks, 8×8 pickaxe capability/block-requirement matrix, `MetalEquipmentProfiles`, Copper crafting & anvil repair, `ToolRequirementEvents` |
| `DiamondEquipmentChecks` & `NetheriteProgressionChecks` | Required datapack precedence, disabled Diamond/Netherite recipes, direct crafting, `ancient_debris` loot rolls, `en_us` renames, Foundry refining/casting |
| `OreGenerationChecks` | 400k seeded height samples, dimension clipping, `CatalogOreBiomeModifier`, `NoiseOreOverrides` |
| `FoundryCraftingChecks` & `FoundryFuelChecks` | Four Foundry crafting recipes, 3 fuels (`800/800/1200`), slot preservation, BE sync packets, 21 fuel/metal pairings |
| `FoundryDismantlingChecks` & `FoundryDetachedExpansionChecks` | Hatch obstructions, 648 capacity-retention cases, split/invalid shapes, rapid removals, escrow save/reload/claim, consecutive expansions, wire codec round-trips |
| `FoundryControlChecks`, `FoundryControlAutomationChecks`, `FoundryControlInteractionChecks`, `FoundryControlQuantityInputChecks` | Control menu/settings/claims, 126 server action contexts, continuous/button/budget/reserve/together automation, 192 `useItemOn` interaction cases, EditBox `∞` crash regression |
| `FoundryBasinWaterChecks`, `FoundryWaterloggingChecks`, `FoundryLightingChecks` | Basin water/lava/dripstone states, `MOLTEN_LIT` occupancy & chunk-load reconciliation |
| `FoundryAutomationCacheChecks`, `FoundryRenderCacheChecks`, `FoundrySideAllocationChecks`, `FoundrySharedReturnMaterialChecks`, `FoundryFrameExposureChecks`, `FoundryFrameReturnChecks`, `FoundryFaucetHatchChecks`, `FoundryBasinGeometryChecks`, `FoundryHorizontalSeamChecks`, `FoundryDetachedRenderingChecks` | Layout/allocation/lever cache equivalence, 680 vertex emission comparisons, connected frame exposure/return masks, Basin/Faucet/Hatch geometry, detached render handoffs |
| `FoundryTankSoundChecks`, `FoundryPouringSoundChecks` | Tank sound centroid & tracking lifecycle, pouring audio stream state & mono downmix |
| `FoundryIntegrityChecks` *(added in Phase H, extended in P0–P3)* | Basin/Table & Controller `IItemHandler` simulation/insert-only + rollback, same-tick add+remove dismantling safety, Tank `PushReaction.BLOCK`, paused alloy burn-down, incumbent vessel priority, locked-hopper intake guard, over-capacity attached & detached NBT normalization, Faucet sync IDs & rotate/mirror, dedicated-server `ModNetworking` registration, `STEEL_HOE` lang & `STEEL_DOOR` loot checks, `six_nugget_ingots` vanilla Iron/Gold 6:1 parity, full `CatoRepairConfig` + `KatzencraftAnvilMenu` checks, `HeroOfTheVillageEvents` blocking, `MobEquipmentEvents` reload/type preservation, alloy hardening, budget expansion, melting tag safety, `ModArmorMaterials` `DeferredRegister`, `NoiseOreOverrides` fast-path, Gold ore melting, 54-item recycling + 1-durability shovel guard, Steel block/horse-armor recipes & tags, axe/hardness/dungeon balance, dead-asset cleanup, Basin cooling sync throttling, P3 16×16 Lever/Button textures + custom button models (`!uvlock`), cross-block `Y = 1.0` interface UV bounds, smoother cache reuse, `FaucetBER` culling/bounds, `FoundryControllerScreen` `E`-key guard, and P3.3 optional JEI plugin/isolation/displays/translations |

## 3. Reproducible Commands

```powershell
# Regenerate resources (only when datagen providers/inputs change)
.\gradlew.bat runData

# Run full registry-loaded verification suite
.\gradlew.bat --no-configuration-cache -I verification/equipment.init.gradle runData

# Build release JAR (writes to build/libs/katzencraftmetals-<version>.jar)
.\gradlew.bat build
```

## 4. Known Coverage Gaps & Required In-Game Verification

Headless `forgedatadev` checks **do not** prove client rendering, shader compilation, live networking, or interactive gameplay.

### Untested by Headless Suite
- Standard JUnit tests (`src/test` absent) and NeoForge `GameTestServer` end-to-end world tests.
- Live dedicated server connection & multiplayer client synchronization (`RenameNameTagPayload`, `FoundryDetachedPayload`, concurrent GUI edits).
- Actual GPU shader compilation and visual rendering (`foundry_tank_surface`, `foundry_metal_blend`, `foundry_casting`, cross-block seams, Table/Basin/Faucet/Hatch visuals, Copper/Table/Control textures).
- Live spatial audio playback and OpenAL attenuation/reload behavior (`F3+T`, volume sliders, dimension travel).
- Real worldgen chunk inspection, mob spawning/equipment (`MobEquipmentEvents`), and vanilla loot table drops in survival play.
- Full-hopper / hopper-minecart interaction in live world ticks, piston push immunity, and same-tick Creative break + place edge cases.

### Manual In-Game Checklist
1. **Multiblock & Dismantling**: Build 4×4×4 and adjacent Shift-placed vessels; verify piston push rejection, 160-tick break speed, Creeper protection, Controller break -> detached escrow rendering -> reconnection handoff, and rapid tank place+break.
2. **Processing & Casting**: Melt raw/ingots/nuggets/damaged iron gear; run multi-batch Steel/Platinum/Mythril alloys; verify fuel burn-down when alloy pauses; test side/down Faucets into Basins & Tables, water/lava/dripstone in Basins, and extraction into **full** hoppers/hopper minecarts.
3. **Automation Controls**: Test `FoundryLever` & `FoundryButton` placement, Shift-right-click GUI, scrolled row tooltips, `∞` pour limit edits, network-wide reserves across chunk unloads, `Wait Together`, and `Auto-off`.
4. **Visuals & Audio**: Inspect tank waves/rim glow/hotspots/smoke, Faucet stream/sparks, Controller `LIT` animation + startup/loop audio, mute/unmute & `F3+T` sound reload, and dimension switching.
5. **Multiplayer**: Verify dedicated server startup, client join, NameTag renaming, and two players viewing/editing the same Foundry.
