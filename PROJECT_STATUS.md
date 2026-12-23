# Project Status
<!-- status-format: 1 -->
Updated: 2026-12-23
Summary: Porting to every loader and version: the 26.x builds compile and load on NeoForge, Forge and Fabric; two Barely Core gaps remain, and 1.21.1 and 1.20.1 are not started.
Spend: none

## Design
- [x] First-release feature decisions (w:2)

## Artwork
- [x] Art list: every tree, fruit, block, item and screen (w:2)
- [x] Style concepts approved (w:2)
- [x] Trees: logs, leaves, shapes and ancient trees for all 32, checked in a hidden client (w:5)
- [x] Hanging fruit and saplings (w:4)
- [x] Wood blocks (w:3)
- [x] Tool, station and food items and models (w:4)
- [x] Screens: none needed (w:2)
- [x] Icon and banner (w:1)

## Build
- [x] Repository, scaffold and Command Center through modflow (w:2)
- [x] Blocks and items registered with art, every model and texture present, checked in a hidden client (w:3)
- [x] Tree growth, fruit picking and regrowing, climate and config, self tested (w:3)
- [x] Traits and pollination, self tested (w:3)
- [x] Harvesting sap, bark and resin, self tested (w:2)
- [x] Grafting, self tested (w:2)
- [x] Aging and sizes, self tested (w:2)
- [x] Press, drying rack, nut cracker, shears and shaking, self tested (w:3)
- [x] Wild and ancient trees, wandering trader saplings, self tested (w:3)
- [x] Crafting, cooking and processing recipes, wood signs and boats, self tested (w:3)
- [x] BEI, JEI and REI pages, SMWTI lines, ModJS global and KubeJS helper, checked in a dev client and self test (w:4)
- [x] First playthrough fixes: angled block item icons, fruit growth sizes, tall banana plant, sap tap post, checked in a hidden client and self test (w:3)

- [x] Hoppers and pipes on the press, rack and sap tap, self tested with real hoppers (w:2)
- [x] Cinnamon bark, sand and red sand planting, ancient logs, broken press and recipe viewer harvest pages checked in a hidden client (w:2)
- [x] Sounds: our own clips, picked by Casey, for the press, grafting, pruning, shaking and sap, with subtitles, self tested (w:2)
- [x] Outlines and collision taken from the models and z-fighting faces removed, self tested, checked in a hidden client (w:2)
- [x] One box per block state for outline and collision to keep lag down, self tested (w:1)
- [x] Press, rack and sap tap show the real items, juice and sap they hold, synced to players, self tested, checked in a hidden client (w:3)
- [x] Banana plants come only from their sapling: the crown has no item, self tested (w:1)

## Branding and listing
- [x] Banners, CurseForge description and listing kit (w:2)
- [x] Gallery pictures rendered with Diorama, with the press, rack, tap and banana plant as they look now (w:2)
- [x] Gallery pictures uploaded to CurseForge and the first ones featured (w:1)
- [x] CurseForge project created and id recorded (w:1)
- [x] Wiki built (w:2)
- [x] Wiki live (w:1)

## Testing and release
- [x] Shared CI installed and green (w:1)
- [~] First release on CurseForge: uploaded, waiting for approval (w:1)
- [x] Jade lines and a KubeJS bridge, checked with and without Jade; KubeJS has no 26.3 build (w:2)
- [ ] Release 2026.12.2 with Jade and KubeJS, with its description and wiki updates (w:1)

## Ports
- [x] NeoForge 26.1.2, 26.2, 26.3 and 26.4 pass the self test (w:4)
- [~] Forge 26.x passes except pipes overfilling a slot, which needs a Barely Core fix (w:3)
- [~] Fabric 26.x passes except wild trees, which need a public Barely Core method (26.1.2 also has the pipe fault) (w:3)
- [ ] NeoForge, Forge and Fabric 1.21.1 (w:4)
- [ ] Forge and Fabric 1.20.1 (w:4)
- [ ] Recipe viewers, Jade, SMWTI, ModJS and KubeJS checked on every build (w:3)
