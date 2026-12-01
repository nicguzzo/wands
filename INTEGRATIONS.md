# Storage and modpack integrations

Wands keeps its existing carried-material order. It checks the offhand first, then inventory slots and the shulker boxes and magic bags in those slots. Survival placement, replacement, and Paste use the linked network only for the remaining cost. TNT and bucket actions use their existing local rules. Mining and replacement drops still follow the wand's configured drop behavior, and Creative undo and redo change world snapshots without moving materials.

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

A wand with both links selects Refined Storage while that integration is installed. Use separate wands to switch between networks. This keeps each build and any rollback on the selected network.

The linking gestures follow the conventions demonstrated by Applied Construction Sticks and Refined Construction Sticks. The adapters call the storage mods' own APIs. [Applied Construction Sticks](https://www.curseforge.com/minecraft/mc-mods/applied-construction-sticks) · [Refined Construction Sticks](https://www.curseforge.com/minecraft/mc-mods/refined-construction-sticks) · [Refined Storage API](https://refinedmods.com/javadoc/refinedstorage2/com/refinedmods/refinedstorage/common/api/RefinedStorageApi.html)

## Material access

`InventoryManager` counts carried items and opens one `MaterialSource` only when a Survival build needs extra materials. A source simulates a bounded request for the exact item and reports actual units moved at execution. Both network adapters share the same placement logic. Binding, power, range, permissions, and loader-specific APIs belong in the adapter. AE2 resolves its access point once per action. Refined Storage pins the network for the action and revalidates wireless access and permissions on each transfer. Counts are advisory and every withdrawal goes through the live storage API.

Placement validates claims, collision, tools, and survival rules before requesting the shortfall for that edit. If extraction is partial or the world write fails, the wand returns the amount it withdrew to the original source. If that source refuses the return, the remainder goes to the player or drops at the player's position when the inventory is full. Network calls remain per affected edit to preserve these failure boundaries. Any future batching needs a reservation ledger that accounts for the original source, exact key, quantity, and unused remainder.

Keep equipment discovery separate from material access. A backpack adapter should discover carried and equipped inventories through supported APIs, deduplicate by logical inventory identity, and honor insertion filters and upgraded stack sizes. Curios, Accessories, and Trinkets can contribute equipment discovery without implementing extraction themselves. Add nested discovery only after cycle and duplicate tests cover aliases of the same inventory.

## Verification and next steps

The headless integration tests on Minecraft 1.21.1, NeoForge 21.1.219, and Refined Storage 2.0.9 cover native binding, carried priority, remote-only materials, partial placement, range, power, extraction permission, a split-source double slab, and Creative undo. The AE2 19.2.20 integration passed its corresponding regression suite using the same Wands jar. All twelve Wands targets built, and the standalone Fabric suite passed all 38 tests.

A headless Fill/Place fixture measured median server action time over seven samples after two warmups at each size. The same setup and material counts were used for each run.

| Blocks placed | Stock carried blocks | Patched carried blocks | Patched Refined Storage |
| --- | ---: | ---: | ---: |
| 16 | 1.00 ms | 0.94 ms | 1.80 ms |
| 128 | 2.43 ms | 1.12 ms | 3.17 ms |
| 512 | 4.40 ms | 2.59 ms | 4.09 ms |

For a manual smoke test, link a wand to a network with four glass and no glass carried. Place three and verify one remains in storage. Repeat with one carried block and verify two remain. Walk out of range, disable the transmitter or remove wireless permissions, then try again and check that the counts stay put. Check replacement and a denied claim at a boundary with the same starting counts. Test the same version without either optional mod.

1. Validate both integrated networks in the full ATM10 client and dedicated server. Extend the existing FTB Chunks and Open Parties and Claims fixtures to exercise network-backed replacement across a claim boundary and permission changes. Wands already queries protection from its shared world-edit paths, including Creative history.
2. Add Sophisticated Backpacks on 1.21.1 NeoForge. Cover carried, chest, and Curios slots first, including full and filtered inventories. Pin the supported runtime API or capability and verify deduplication before supporting nested containers.
3. Verify ATM11's pinned NeoForge versions and port to its Refined Storage API generation. Evaluate 1.21.1 Fabric and 1.20.1 Forge RS 1.x separately.
4. Add server-side enable and progression settings where pack maintainers need them. Consider opt-in routing of recovered blocks after the destination and overflow behavior are established. Preserve item-neutral Creative history.
5. Evaluate Accessories and Trinkets equipment discovery and portable Sophisticated Storage exposed through a supported inventory API. The linked networks already cover storage their providers expose.

Before modpack submission, repeat the action timings in the full pack at its configured wand limits. Record tick overruns and network calls alongside action time and placed counts. Exercise two players contending for the last block, a full inventory during rollback, and disconnection or permission changes during an action.
