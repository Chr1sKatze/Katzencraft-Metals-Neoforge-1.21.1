# Project Vision — Katzencraft Metals

## 1. Identity & Long-Term Ambition

**Katzencraft Metals** aims to be a comprehensive, cohesive, and deeply tactile foundry and metallurgy mod for Minecraft `1.21.1` (NeoForge). Rather than acting as a generic ore-doubling machine or replicating Tinkers' Construct, Create, GregTech, or Mekanism, the mod centers on building and operating a physically legible foundry where structure, material density, thermal/fluid state, and automation interact predictably.

## 2. Defining Principles

1. **Physical Legibility Over Abstract GUIs**: The multiblock vessel itself communicates state. Molten metals fill the glass tank structure from the bottom up, stratify visibly by physical density, shimmer with heat hotspots and rim glow, blend across wavy shader boundaries, emit light (`MOLTEN_LIT = 12`) and smoke, and pour as visible streams into Basins and Tables.
2. **Mechanical Depth Without Needless Micromanagement**:
   - Integer whole-unit accounting (`1` nugget = `1`, `1` ingot/ore = `6`, `1` block = `54`, `1` tank = `108`) keeps quantities crisp and eliminates tiny mB remainders on normal pours.
   - Multi-metal coexistence inside one shared pool eliminates the frustration of building a dedicated tank per metal while keeping alloying explicit and intentional.
   - Modular `4 × 4 × 4` vessels (including L-shapes, C-shapes, vertical arches, and physically touching but logically isolated neighboring vessels) reward thoughtful foundry layout.
3. **Interconnected Gameplay Loop**:
   - **Mining & Progression** (8-tier pickaxe/block requirement scale across Copper, Iron, Gold, Steel, Platinum, Netherite, and Mythril) drives players to build a Foundry to refine Steel (`Iron -> Steel`), Platinum (`Iron + Gold -> Platinum`), Netherite (`Ancient Debris / Scrap -> Netherite`, with vanilla furnace/smithing disabled), and Mythril (`Steel + Platinum -> Mythril`).
   - **Melting & Recycling**: Raw ores, ingots, nuggets, blocks, and supported damaged gear melt in an 8-slot Controller at 175% speed, with durability-scaled recovery tooltips.
   - **Explicit Alloying**: Discovered metals unlock alloy recipes in the Controller GUI, processed one batch at a time with full intermediate conservation.
   - **Casting & Utility**: Faucets pour 6-unit ingot batches into **Foundry Tables** (6 units -> 1 ingot) or **Foundry Basins** (54 units -> 1 block; also functioning as dual-purpose water/lava/dripstone cauldrons).
   - **Tactile Automation**: Top **Intake Hatches** accept hoppers or dropped items with falling `ItemDisplay` visuals, while **Foundry Levers** and **Foundry Buttons** provide continuous/one-shot casting with exclusive metal claims, network-wide minimum reserves, shared pour budgets, and coordinated multi-faucet starts.
4. **Data-Driven Extensibility**: `MetalCatalog`, `MetalEquipmentProfiles`, `FoundryFuelCatalog`, and `MetalRecyclingRecipes` serve as centralized registries feeding registration, worldgen, recipes, loot, tags, models, and localization without per-metal switches across storage or rendering.
5. **Vanilla-Compatible Aesthetic**: Blocky vanilla-aligned textures, smooth custom GLSL shaders (`foundry_tank_surface`, `foundry_metal_blend`, `foundry_casting`), and non-intrusive spatial audio (`ModSounds`) integrate naturally with vanilla Minecraft.

## 3. Current Scope & Dual Heritage

Codebase inspection reveals two distinct layers currently coexisting inside the repository:

- **Core Metallurgy & Foundry Layer**: The `MetalCatalog`, 8-tier mining/equipment progression, Foundry multiblock, casting, automation controls, shaders, and spatial audio.
- **Katzencraft Modpack / RPG Layer** *(inferred from `neoforge.mods.toml`, `ModEvents`, `ModVanilla*LootTableProvider`, and `KatzencraftMetalsMod.onLevelLoad`)*: Eleven external RPG/combat mod dependencies (`spell_engine`, `bettercombat`, `accessories`, etc.), global XP suppression, forced Overworld `doFireTick=false` and `keepInventory=true`, disabled Diamond equipment & Enchanting Tables, mob gear stripping, 25× dungeon density, and wholesale vanilla loot table replacements.

Clarifying whether Katzencraft Metals should remain tightly coupled to that RPG pack or decouple modpack overrides behind configuration/optional datapacks is an essential strategic milestone before a broad public release (see [ROADMAP.md](ROADMAP.md)).
