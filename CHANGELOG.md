# Changelog

## 3.3.4

### New features
- **Sophisticated Backpacks on more versions** — backpack material support now covers 1.20.1 Forge and 1.21.11, 26.1.2, 26.2 and 26.3 NeoForge, in addition to 1.21.1 NeoForge
- **Magic bags inside backpacks** — wands can take blocks from magic bags stored inside Sophisticated Backpacks. Turn it on or off per wand with **Access magic bags** under Tools → Backpack in the wand menu (on by default; the Backpack entry only appears when Sophisticated Backpacks is installed)
- **Faster test environment updates** — `makeTestEnv.sh --update-only` copies a freshly built jar into existing test instances without downloading anything; `--help` lists all options

### Bug fixes
- Fixed the block in your offhand being used up while the same block was still available in your inventory, backpacks or linked storage. Materials now come from the inventory first, then backpacks and linked storage, and the offhand last

## 3.3.3

### Bug fix
- Palette and Blueprint can't set ghost blocks, Minecraft 26.3 changed how mouse buttons are numbered: left is now 1, middle 2 and right 3 (before, left was 0 and right 1)

## 3.3.2

### New features
- **AE2, Refined Storage, and Sophisticated Backpacks integrations** — link wands to Applied Energistics 2 ME wireless networks (1.20.1 Fabric/Forge, 1.21.1–26.3 NeoForge) or Refined Storage 2 wireless networks (1.21.1 NeoForge) to draw placement materials wirelessly, and pull or deposit materials with carried, chest-equipped, or Curios-slotted Sophisticated Backpacks (1.21.1 NeoForge), with refund preservation and disconnection notices (#163)
- **Modded tool, multi-tool, and powered tool support** — unified tool classification via item tags (`#minecraft:*`, `#c:tools/*`, `#forge:tools/*`), Forge `ToolActions` / NeoForge `ItemAbilities`, `DataComponents.TOOL`, and generic Forge/NeoForge Energy (`FE`) tool mining (`enable_powered_tools` and `powered_tool_energy_per_block` config options) so paxels, AIOTs, multi-tools, and energy tools work across Destroy and Use modes
- **Tag support in config lists** — `extra_*` tool lists, `*_allowed` block lists, and the `denied` block list now accept `#namespace:tag` entries alongside item and block IDs
- **Mod-compat test environments** — added `--mod-compat` and `--instance` options to `makeTestEnv.sh` with mod-compatibility instance presets in `instances.json`

### Bug fixes
- Fixed a Minecraft 26.3 client crash (`IndexOutOfBoundsException` in `InputConstants.isKeyDown` / `KeyMapping.setAll`) when opening a world caused by initializing `key.wands.handbook` with `-1` instead of `InputConstants.UNKNOWN` (`0` under SDL3), automatically migrated legacy `key.keyboard.-1` bindings in `options.txt`, and guarded `Compat.getKeyCode` / `Compat.isKeyDown` against mouse button scancode collisions and out-of-bounds keyboard indices
- Fixed `str_shears_allowed` defaulting to `default_hoe_allowed` instead of `default_shears_allowed`, added `has_shear` to Use-mode outline highlighting, enforced `extra_*` `can_break` and unbreakable tool durability checks accurately, and ensured config reloads refresh live tool and block lists

## 3.3.1

### New features
- **In-game Handbook** — added a built-in illustrated handbook with animated guides for all wand modes, actions & states, items & crafting recipes, controls, and config tips, with full-text search (`Ctrl+F`), accessible from the Wand Settings menu, per-mode help button, or the configurable Open Handbook keybind

### Bug fixes
- Fixed a server hang (`ServerHangWatchdog`) in Copy mode caused by 32-bit volume overflow and synchronous loading of unloaded chunks (such as when copying across distant coordinates or mod sublevels like Sable), and hardened all wand modes, packet handlers, and claim checks to skip unloaded chunks
- Fixed client wand preview and cached state not resetting when switching levels or dimensions
- Fixed translucent block and fluid previews rendering with a doubled view matrix when mods such as Sable/Veil register `RenderType.translucentMovingBlock()` as a fixed buffer
- Fixed Copy mode preview ticks clearing the client's active blueprint selection while P1/P2 remained set (which caused Paste mode preview to show original copied blocks instead of blueprint replacements), and fixed blueprint/player data syncing on container updates and player respawn
- Fixed Mekanism Atomic Disassembler and Meka-Tool support for Survival mining and replacement — checks per-block energy cost (including Meka-Tool Silk Touch) and charges once per edited block, falls back to other selected tools when low on charge, and notifies the player when a powered tool needs recharging (#162)
- Fixed Paste mode with the Replace action filling empty air cells when **Target air** is disabled (#162)
- Fixed Minecraft 1.20.1 Forge CI compilation for placement contexts and blueprint replacement slots (#162)

## 3.3

### New features
- **Minecraft 26.3 support** — added Fabric and NeoForge support for Minecraft 26.3
- **Blueprint item** — craftable Blueprint item (4 Paper + Blue Dye + White Dye) to save, rename, store (including in shulker boxes), and reuse copied structures
- **Blueprint selector & carousel UI** — tap B to cycle blueprints, hold B to open the carousel selector, or press Shift+B (or use the wand settings menu) to manage blueprints and save your copy buffer
- **Blueprint block replacement** — inspect block counts and map replacement blocks directly inside the Blueprint menu before pasting
- **Incremental pinned pasting** — Paste mode skips already-placed blocks and resumes across multiple clicks when a structure exceeds the wand's block limit (works for both placing and destroying)
- **Expanded claim mod support** — added claim protection for Cadmus, YAWP, and Fabric Factions (including on MC 26.1.2), and enforced claim permissions for Blast mode explosions, Undo/Redo, multipart blocks (doors, beds, tall plants, pistons), and separate place/break/replace actions
- **Improved Creative Undo/Redo** — action history now preserves container/block-entity contents without spilling items, handles both halves of doors, skips modified/protected/unloaded blocks, warns when in another dimension, and reports applied/skipped counts
- **Auto-sizing Wand Settings menu** — wand settings screen width now automatically adjusts to fit longer and localized labels

### Bug fixes
- Fixed dedicated server startup crashes on Forge and NeoForge caused by registering client-only event handlers on the server
- Fixed wand preview rendering view matrix on Minecraft 1.20.1
- Fixed `TARGET` placement state resolution so placing or replacing slabs and snow layers no longer cascades into unintended double slabs or extra layers
- Fixed survival material costs for multi-item blocks (double slabs, snow layers, candles, sea pickles, turtle eggs, pink petals/segmentable blocks, and multiface blocks)
- Fixed survival inventory accounting, storage matching, and XP charging — shulker boxes and magic bags now match item components and custom names, offhand shulker capacity is checked before mining when "stop on full inventory" is enabled, detailed material shortage messages are shown, and `blocks_per_xp` deduction/client sync is accurate across level boundaries
- Fixed server-side wand settings sync (`WandPacket`) to verify a wand is held, preserve unrelated item data, and enforce wand limits and server config restrictions
- Fixed Blast mode TNT consumption in survival to scale with blast radius
- Fixed Use mode dirt-to-mud conversion with water potions in survival (now checks for 2 water buckets in inventory and properly supports mud conversion)
- Fixed rotated Grid mode losing independent row/column spacing
- Fixed Vein mode block limit counting to include the starting block and stop accurately at the configured limit
- Fixed empty Paste mode behavior after using other modes
- Fixed blueprint saving for blank blueprints from the selector screen, shulker-stored blueprints overwriting wrong slots, wide-coordinate storage, 26.2 packed-format compatibility, and survival incremental paste/destroy progress (including resuming past water left by waterlogged blocks)
- Fixed `wooden_wand` crafting recipe tag (`#minecraft:logs`) on Minecraft 1.21.11
- Fixed `pack.mcmeta` compatibility by adding `min_format` and `max_format` fields

## 3.2
- Support for MC 26.2

## 3.1
- Support for MC 26.1.2
- Dropped Architectury Api mod dependency
- Removed Manifold preprocessor plugin
- Moved to Modstitch+Stonecutter

## 3.0.5
- v3.0.5
- fix keybind crash when wand menu was pressed without wand or palette

## 3.0.4
- fix empty buckets bug

- v3.0.3
- reworked interaction code
- fix palette opening on extended reach
- fix use tools on 1.20.1
- include selected block true by default

## 3.0.2
- 1.20.1 (Fabric, Forge)
- 1.21.1 (Fabric, NeoForge)
- 1.21.11 (Fabric, NeoForge)

### New features
- Script to make a test environment using portablemc launcher
- Update all modloaders and dependencies to latest versions
- Consolidate claim mod integrations into shared compat layer; add CurseForge support to test env

### Bug fixes
- Keybinds now respect user remapping in Minecraft settings
- Prevent JEI from attaching to wand settings screen

## 3.0.1

### Supported Minecraft versions
- 1.20.1 (Fabric, Forge)
- 1.21, 1.21.1 (Fabric, NeoForge)
- 1.21.11 (Fabric, NeoForge)

### Bug fixes
- Fixed Forge crash

## 3.0

### Supported Minecraft versions
- 1.20.1 (Fabric, Forge)
- 1.21, 1.21.1 (Fabric, NeoForge)
- 1.21.11 (Fabric, NeoForge)

### New features
- **Palette cycling** — press N to quickly swap between palettes in your hotbar or shulker boxes into your offhand
- **Keep building in all pin modes** — pin your position and keep placing in any pin-capable mode, including single-click modes like Box and Rock
- **"Shape complete" notification** — shows an action bar message when a pinned shape has nothing left to place
- **Plane setting in Fill mode** — the current plane is now visible in both the Fill mode settings screen and the full HUD
- **Rotate/Randomize hints in HUD** — minimal and full HUD now show the Rotate keybind hint for Grid, Paste, and Rock modes (Rock shows "Randomize" instead)
- **Translated HUD labels** — all HUD text is now translatable for localization support
- **New wand settings screen** — redesigned settings UI with better organization and tooltips
- **Quick mode switching** — hold V to open a mode selector grid, tap V to cycle through modes
- **Pin position** — lock the wand's target position in place (replaces the old Alt-freeze and Anchor system)
- **Action-level undo/redo** — undo and redo now operate on entire wand actions instead of individual blocks (creative mode)
- **Reach distance** — new setting to extend wand reach beyond the default range, works in all modes
- **Use mode: axe actions** — strip logs, scrape wax, and remove oxidation with axes
- **Use mode: creative support** — Use actions no longer require tools in creative mode
- **Fluid preview** — water and lava bucket placement now shows a ghost block preview
- **Row/Col direction** — row or column direction is now based on the player's facing direction
- **Rotate and flip controls** — block state split into independent rotate and flip settings
- **Add "Replace blocks"** — tri-state setting for Place action
### Bug fixes
- Fixed dark inventory screen on MC 1.21.1
- Fixed Use mode showing wrong tool warning when block has no use action
- Fixed replace action not applying block placement, flip, and rotation
- Fixed magic bag item duplication on MC 1.21+
- Fixed magic bag load/unload/clear
- Fixed hand-mineable blocks requiring a tool to break with wand
- Fixed vein mode affected by clear position setting
- Fixed empty bucket showing red outline on fluid source blocks
- Fixed server side crashing on client code
- Fixed fill hollow mode axis, it now calculates axis from plane
- Fixed missing translation keys lost during merge (Randomize, shape complete, mode selector title, tooltips)
- Fixed HUD showing generic "Rotation" label instead of contextual "Rotate 90°" or "Randomize"
- Fixed Forge build crash
