# Items & Storage {#items}

Building Wands includes supporting items designed for complex survival and creative workflows.

- [Palette](#palette) — multi-block patterns & vertical gradients
- [Blueprints](#blueprints) — save, share, and remap copied builds
- [Magic Bags & Shulkers](#magic-bags) — portable bulk storage

---

## Palette {#palette}

```spotlight
item: wands:palette
title: Palette
subtitle: Mix multiple blocks in Random, Sequential, or Gradient patterns.
```

Hold a {item:wands:palette} in your **offhand** while building with a wand. Press {key:palette_menu} to open the Palette inventory and add blocks; press {key:wand_palette_mode} to switch modes.

![Palette modes comparison](palette_modes.webp)

- **Random:** Picks randomly (add duplicate stacks to increase weight).
- **Sequential:** Cycles through slots in order.
- **Gradient:** Maps rows vertically by height (great for Fill, Sphere, Box, Rock, and vertical Lines).
- Press {key:cycle_palette} to quickly swap between palettes in your hotbar or shulker boxes!

```recipe
id: wands:palette
title: Palette Recipe
```

---

## Blueprints {#blueprints}

```spotlight
item: wands:blueprint
title: Blueprint
subtitle: Save copied structures as reusable items with live block swapping.
```

![Blueprint workflow](blueprint_workflow.webp)

1. Copy a structure with [Copy Mode](modes#copy).
2. Right-click a {item:wands:blueprint} (or press **Shift** + {key:blueprint}) to name it and click **Save Copy**.
3. Inside the Blueprint menu, inspect block counts and drop replacement blocks into any row to swap materials before pasting!

### Quick Blueprint Controls
- **Tap** {key:blueprint}: Cycle active blueprint (includes blueprints inside shulker boxes!)
- **Hold** {key:blueprint}: Open the visual Blueprint Carousel
- **Shift** + {key:blueprint}: Open the Blueprint Selector screen

> **Incremental Pinned Pasting:** If a blueprint exceeds your wand's block limit, pin it with {key:pin} and click repeatedly — Paste skips already-placed blocks automatically!

```recipe
id: wands:blueprint
title: Blueprint Recipe
```

---

## Magic Bags & Shulkers {#magic-bags}

**Magic Bags** and vanilla **Shulker Boxes** integrate seamlessly with wands:

- **Building:** Wands automatically pull matching blocks from shulker boxes and magic bags in your inventory.
- **Mining:** Mined drops route automatically into your bags/shulkers instead of filling your inventory.
- **Offhand Priority:** A bag or shulker in your offhand is checked first.

| Bag | Capacity | Core Item |
|---|---|---|
| Tier 1 | ~17,280 | Ender Pearl |
| Tier 2 | ~172,800 | Eye of Ender |
| Tier 3 | Unlimited | Nether Star |

```recipe
id: wands:magic_bag_1
title: Magic Bag Tier 1
```

```recipe
id: wands:magic_bag_2
title: Magic Bag Tier 2
```

```recipe
id: wands:magic_bag_3
title: Magic Bag Tier 3
```
