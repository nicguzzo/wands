# Building Wands {#welcome}

**Building Wands** lets you place, replace, destroy, and use tools on hundreds of blocks at once — with a real-time ghost preview before you commit.

- **14 modes** for walls, floors, shapes, terrain, copy/paste, and mining
- **Survival & Creative** support (pulls from inventory, shulkers, and [Magic Bags](items#magic-bags))
- **Selectable inventory tool slots** for survival mining & breaking

> Press {key:wand_menu} while holding a wand to open the Wand Menu, or tap {key:wand_mode} (hold for the Mode Grid).

---

## Quick Start {#quick-start}

1. Craft any wand (e.g. a Stone or Iron Wand).
2. Aim at a block face to see the **ghost preview** of what will change.
3. **Right-click** to apply! Two-click modes (like [Fill](modes#fill) or [Circle](modes#circle)) set Point 1 on click 1 and finish on click 2.
4. Hold a block or [Palette](items#palette) in your **offhand** to place that specific block instead of matching the aimed block.

```recipe
id: wands:stone_wand
title: Stone Wand Recipe
```

---

## Wand Tiers {#tiers}

Higher tiers raise the block limit, durability, and special capabilities. Craft Wooden through Diamond with the diagonal recipe (`2 Sticks + Material`), or upgrade Diamond in a **Smithing Table** with a Netherite Upgrade Template + Netherite Ingot.

| Wand | Limit | Durability |
|---|---|---|
| Wooden | {config:wooden_wand_limit} | {config:wooden_wand_durability} |
| Stone | {config:stone_wand_limit} | {config:stone_wand_durability} |
| Copper | {config:copper_wand_limit} | {config:copper_wand_durability} |
| Iron | {config:iron_wand_limit} | {config:iron_wand_durability} |
| Gold | {config:gold_wand_limit} | {config:gold_wand_durability} |
| Diamond | {config:diamond_wand_limit} | {config:diamond_wand_durability} |
| Netherite | {config:netherite_wand_limit} | {config:netherite_wand_durability} |
| Creative | {config:creative_wand_limit} | Infinite |

- **Water removal:** Gold, Diamond, Netherite, Creative
- **Lava removal:** Netherite, Creative
- **Blast mode:** Gold, Netherite, Creative

```recipe
id: wands:diamond_wand
title: Diamond Wand Recipe
```

---

## Pin Position & Nudge {#pin}

Lock the wand's target in place so you can step back, inspect your build, or fine-tune its exact alignment before placing.

![Pin and nudge preview](pin_nudge.webp)

- Press {key:pin} to **Pin / Unpin** the target position.
- While pinned, tap {key:m_dec} {key:m_inc} {key:n_inc} {key:n_dec} to nudge horizontally, or **Shift** + {key:n_inc} {key:n_dec} to move up/down.
- Keep clicking while pinned to build incrementally across large shapes!

---

## Tool Slots & Undo {#tools-undo}

### Wand Tool Slots
Press **Shift** + {key:wand_menu} (or **Tools -> Select wand tools**) to select inventory slots containing pickaxes, axes, shovels, hoes, or shears so the wand can use them for [Destroy](actions#destroy), [Replace](actions#place), and [Use](actions#use) actions in survival.

### Creative Undo & Redo
In Creative mode, press {key:wand_undo} to **Undo** your last wand operation, or **Shift** + {key:wand_undo} to **Redo** it. Action history restores block-entity contents and both halves of doors in the same dimension.

> Press {key:clear} anytime to clear P1/P2 selection and unpin.
