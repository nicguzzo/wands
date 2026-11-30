# Config & Tips {#config}

Open client settings anytime from **Wand Menu** ({key:wand_menu}) -> **Tools** -> **Config...** (or via Mod Menu / Mods list).

## Using Shaders? {#shaders}

> If the wand's ghost preview doesn't appear while using shader packs (Iris / Oculus), enable **`Render Last`** (`"render_last": true`) in the client config!

## Client HUD & Preview {#client-config}

- **Wand HUD:** Switch between `Off`, `Minimal` (key hints), and `Full` (dimensions, counts, P1/P2 coordinates).
- **Fancy Preview:** Toggle translucent block rendering vs. fast outline-only mode.
- **Colors & Opacity:** Customize Place, Destroy, Replace, Use, Paste, and Outline colors plus line thickness.

---

## Server Config (`wands.json`) {#server-config}

Server admins and singleplayer worlds can tune gameplay rules in `config/wands.json`:

- **Wand Limits & Durability:** Customize block limits and durability for every wand tier.
- **XP Cost (`blocks_per_xp`):** Currently `{config:blocks_per_xp}` (`0` = disabled; `2` = 2 blocks per XP point).
- **Block Denylist (`str_denied`):** Prevent wands from placing or breaking specific blocks.
- **Extra Tools:** Register modded pickaxes, axes, shovels, hoes, and shears.
- **Feature Toggles:** Enable/disable Vein mode, Blast mode, or Destroy/Replace actions.

---

## Claim Mod Support {#claims}

Building Wands automatically respects chunk protection and claim permissions across:

- **FTB Chunks** (Fabric, Forge, NeoForge)
- **Flan** (Fabric, Forge, NeoForge)
- **Open Parties & Claims (OPAC)** (Fabric, Forge, NeoForge)
- **Get Off My Lawn (GOML)** (Fabric)
- **Cadmus**, **YAWP**, and **Fabric Factions**

Protection is enforced for placing, breaking, replacing, Blast explosions, and Creative Undo/Redo.

> Press **F3 + T** after editing a handbook resource pack to reload Markdown pages and `.webp` media live!
