# Storage and modpack integrations

Wands checks the offhand first, then inventory slots and the shulker boxes and magic bags in those slots. On Minecraft 1.20.1 Forge and 1.21.1–26.3 NeoForge, Survival placement, replacement, and Paste can also take materials from Sophisticated Backpacks before drawing the remaining cost from a linked network. TNT and bucket actions use their existing local rules. Creative undo and redo change world snapshots without moving materials.

## Linking and compatibility

| Minecraft | Wands loaders | AE2 integration | Refined Storage integration |
| --- | --- | --- | --- |
| 1.20.1 | Fabric, Forge | Fabric, Forge | RS 1.x follow-up on Forge |
| 1.21.1 | Fabric, NeoForge | NeoForge | RS 2.0.9 on NeoForge |
| 1.21.11 | Fabric, NeoForge | | |
| 26.1.2 | Fabric, NeoForge | NeoForge | RS 3.x follow-up |
| 26.2 | Fabric, NeoForge | NeoForge | |
| 26.3 | Fabric, NeoForge | NeoForge | |

For AE2, put the wand into the linking slot of a powered ME Wireless Access Point and take it out. For Refined Storage, crouch and right-click a network device such as the Controller with the wand in your main hand. Build within range of a powered Wireless Transmitter. Refined Storage's wireless context resolves coverage, including compatible extensions. Storage exposed through the linked network follows the provider's storage rules. Linking adds no keybinding or wand upgrade. Wands continues to work with neither storage mod installed.

A wand with both links selects Refined Storage while that integration is installed. Use separate wands to switch between networks.

The linking gestures follow the conventions demonstrated by Applied Construction Sticks and Refined Construction Sticks. The adapters call the storage mods' own APIs. [Applied Construction Sticks](https://www.curseforge.com/minecraft/mc-mods/applied-construction-sticks) · [Refined Construction Sticks](https://www.curseforge.com/minecraft/mc-mods/refined-construction-sticks) · [Refined Storage API](https://refinedmods.com/javadoc/refinedstorage2/com/refinedmods/refinedstorage/common/api/RefinedStorageApi.html)

## Material access

`InventoryManager` counts carried items and opens backpack and network `MaterialSource` instances when a Survival build needs extra materials. A source simulates a bounded request for the exact item and reports actual units extracted at execution. All adapters share the same placement logic. Backpack loot deposits use a separate method. Binding, power, range, permissions, and loader-specific APIs belong in the adapter. Both wireless adapters pin the network for the action, revalidate access on each withdrawal, and report the first access failure to the player. Counts are advisory and every withdrawal goes through the live storage API.

Placement validates claims, collision, tools, and survival rules before requesting the shortfall for that edit. A placement can take material from several backpacks and a linked network. The wand records each withdrawal. If it cannot complete the edit, it refunds to the original source only when that source can guarantee the items are retained. Any remainder goes to the player or drops at the player's position when the inventory is full. AE2 and Refined Storage route refunds to the player because connected storage can accept an item without retaining it. The wand reuses simulated per-item balances within the action and checks actual results at each edit.

Sophisticated Backpacks support covers the offhand, carried slots, chest equipment, and Curios slots. Equip or carry the backpack and use the wand as usual. Each backpack inventory is counted once. An Inception backpack exposes its top-level slots to the wand and applies the backpack's effective I/O filters, including filters from functional nested upgrades. With mine-to-inventory enabled, eligible mined blocks can go to backpacks after the usual containers. Backpack insertion restrictions, upgraded capacities, and the wand's existing stop-on-full behavior apply. Refunds bypass ordinary deposits when an upgrade could void or divert the items. Curios contributes equipment discovery. Future accessory integrations can use the same backpack transfer code.

The backpack integration is optional on Minecraft 1.20.1 Forge and 1.21.1, 1.21.11, 26.1.2, 26.2 and 26.3 NeoForge. The 1.21.1 dependency versions come from the ATM10 8.6 manifest. 1.21.11 and later use the NeoForge transfer API adapter (`SophisticatedBackpacksTransfer`), and 1.20.1 uses the Forge capability adapter (`SophisticatedBackpacksForge`); only the 1.21.1 adapter has been exercised in game. Carried and chest slots work without Curios. Discovery is limited to top-level backpacks with their own storage. [ATM10 8.6](https://www.curseforge.com/minecraft/modpacks/all-the-mods-10/files/9620701)

## Verification and next steps

The backpack fixture runs on ATM10 8.6's Minecraft 1.21.1 and NeoForge 21.1.266 with Sophisticated Backpacks 3.26.21, Sophisticated Core 1.5.35, and Curios 9.5.1. It checks the four backpack locations, exact item matching, duplicate storage IDs, mining overflow, output filters, and failed replacement refunds. It also builds 80 blocks from an upgraded stack of 100 and checks that opening an Inception backpack leaves its nested contents untouched.

The headless integration tests on Minecraft 1.21.1, NeoForge 21.1.219, and Refined Storage 2.0.9 cover native binding, carried priority, remote-only materials, partial placement, range, power, extraction permission, a split-source double slab, and Creative undo. The AE2 19.2.20 integration passed its corresponding regression suite using the same Wands jar. All twelve Wands targets built, and the standalone Fabric suite passed all 38 tests.

A headless Fill/Place fixture measured median server action time over seven samples after two warmups at each size. The same setup and material counts were used for each run.

| Blocks placed | Stock carried blocks | Patched carried blocks | Patched Refined Storage |
| --- | ---: | ---: | ---: |
| 16 | 1.00 ms | 0.94 ms | 1.80 ms |
| 128 | 2.43 ms | 1.12 ms | 3.17 ms |
| 512 | 4.40 ms | 2.59 ms | 4.09 ms |

For a manual smoke test, link a wand to a network with four glass and no glass carried. Place three and verify one remains in storage. Repeat with one carried block and verify two remain. Walk out of range, disable the transmitter or remove wireless permissions, then try again and check that the counts stay put. Check replacement and a denied claim at a boundary with the same starting counts. Test the same version without either optional mod.

1. Validate both integrated networks in the full ATM10 client and dedicated server. Extend the existing FTB Chunks and Open Parties and Claims fixtures to exercise network-backed replacement across a claim boundary and permission changes. Wands already queries protection from its shared world-edit paths, including Creative history.
2. Exercise the backpack integration in the full ATM10 client and dedicated server, including pack-specific upgrades and Curios slot configurations. Verify aliases and recursion before adding nested backpack discovery.
3. Verify ATM11's pinned NeoForge versions and port to its Refined Storage API generation. Evaluate 1.21.1 Fabric and 1.20.1 Forge RS 1.x separately.
4. Add server-side enable and progression settings where pack maintainers need them. Consider opt-in routing of recovered blocks after the destination and overflow behavior are established. Preserve item-neutral Creative history.
5. Evaluate Accessories and Trinkets equipment discovery and portable Sophisticated Storage exposed through a supported inventory API. The linked networks already cover storage their providers expose.

Before modpack submission, repeat the action timings in the full pack at its configured wand limits. Record tick overruns and network calls alongside action time and placed counts. Exercise two players contending for the last block, a full inventory during rollback, and disconnection or permission changes during an action.
