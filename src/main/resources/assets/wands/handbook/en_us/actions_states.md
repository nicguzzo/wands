# Actions & States {#actions}

Every building mode supports up to **4 Actions** (cycle with {key:wand_action} or via the Wand Menu {key:wand_menu}).

![Four wand actions](actions_overview.webp)

| Action | Behavior |
|---|---|
| **Place** | Place blocks from inventory, bags, or shulkers |
| **Replace** | Swap existing blocks with your offhand block/palette |
| **Destroy** | Mine selected blocks using selected inventory tools |
| **Use** | Apply tool right-click actions across the selection |

---

## Action Details {#action-details}

### Place & Replace Mode {#place}
When **Place** is active, the **Replace** setting in {key:wand_menu} controls what can be overwritten:
- **None:** Only place into empty air.
- **Replaceable:** Overwrite air, fluids, tall grass, and snow layers *(default)*.
- **All:** Break and replace solid blocks (requires an appropriate tool in survival).

### Destroy & Offhand Filter {#destroy}
Select inventory slots containing tools via **Shift** + {key:wand_menu} (highlighted in green). Holding a **block** in your offhand while destroying restricts destruction to only that matching block type!

### Use Action {#use}
Right-clicks tools from your selected inventory slots (or buckets in offhand) across the selection:
- **Axe:** Strip logs, scrape wax, and remove copper oxidation
- **Shovel:** Create dirt paths or extinguish campfires
- **Hoe:** Till dirt into farmland
- **Buckets (offhand):** Place water/lava or pick up sources (survival mud conversion uses 2 water buckets in inventory)

> In Creative mode, **Use** actions work without needing tools.

---

## Block State Controls {#states}

When placing or replacing directional blocks (stairs, slabs, pillars, logs), configure **Block State** in {key:wand_menu}:

- **Clone:** Copy the exact block state (facing, top/bottom half, axis) from the block you clicked.
- **Auto:** Standard Minecraft placement based on your look direction.
- **Adjust:** Manually control **Block Flip** (Bottom / Top), **Block Facing** (0/90/180/270 deg), and **Block Axis** (X / Y / Z).

> Tap {key:toggle_stair_slab} to quickly toggle stair/slab orientation while building.

### Extra Options
- **Target Air:** Aim into mid-air instead of a solid face (requires a block or [Palette](items#palette) in offhand).
- **Reach:** Extend wand reach distance in any mode.
- **Drop On:** Choose whether mined/excess items drop at the **player** or at the **block** location.
