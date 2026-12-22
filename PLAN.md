# Heirloom Orchards

Fruit and nut trees with grafting and inherited traits.

- Mod id: `heirloomorchards`
- First target: NeoForge 26.3, on Barely Core. Other loaders and versions are ported after the first release, when asked.
- License: MIT

## What it does
Fruit and nut trees with inherited traits, grafting, pollination, aging and sizes.

## Content
32 trees, 10 wood sets, 3D hanging fruit, saplings, produce and processed items, grafting tools, fruit press, drying rack, sap tap.

## How it plays
Plant a sapling, which grows into a tree as fast as a vanilla one; its first fruit takes 4 days to ripen, pick visible fruit. Graft related fruit, up to 3 per tree. Wrong climate yields less. Traits: Yield, Speed, Flavor, Hardiness. Press and rack work in the world with no screen.

Decided 2026-12-22:
- Traits show as 1 to 5 stars. They rise by pollination between good trees (better seeds and cuttings) and by grafting.
- Grafting: knife on a grown tree; a cutting from a related tree always takes and needs time to fruit.
- Harvest: fruit regrows every few days; climate affects yield. No seasons by default, built so seasons can be added later, and following a seasons mod (such as Serene Seasons) when one is installed. Season behavior is always configurable.

## First iteration
Tonight: project scaffold with blocks and items registered with their art. No mechanics.

## Later
All mechanics, recipes, recipe viewers, ModJS and KubeJS, wiki, listing and release.

## Dependencies
Barely Core (required). Arc Effects, Kitted, addon of another mod and guide book: not asked before tonight's scaffold; none assumed, Casey to confirm.

Arc Effects (optional): when it is installed, vanilla particle effects (fire, smoke, steam, sparks, crumbs and the like) and the mod's own animations can be replaced with Arc Effects ones, with a config option to turn this off. This applies only to the Heirloom mods' own blocks, tools and animals; vanilla effects elsewhere in the world are never changed. Without it, everything works as before.

Every number (food values, buffs and their lengths, spoil times and storage rates, station times, growth, breeding, soil, production and trade prices) is a config option; the values in the series numbers table are only defaults.

Config screen: every option is editable in game from the mod list's Config button, through Barely Core's config screen. The mod list shows the mod's icon and banner (`iconFile` and `bannerFile`).

## Look
Detailed 32px textures on normal blocks; vanilla shapes for anything vanilla already has; empty versions of new containers. See art/.

## Questions asked
- Q: What should playing the Heirloom mods feel like? A: Cozy but deep.
- Q: Which mod is built first? A: Orchards, then Fields, Pastures and Kitchen.
- Q: How are traits shown? A: Visible grades.
- Q: Public or private repositories? A: Public.
- Q: How far should each build go tonight? A: Scaffold with art.
- Q: New biomes for the trees? A: No, vanilla biomes and rare ancient trees.
- Q: Minecraft versions newer than NeoForge 26.3? A: Not asked; 26.4 exists and can be a later port.

## Compatibility (required for the first release)

- [ ] BEI, JEI, REI, EMI (whatever this Minecraft version and loader has), or "adds no items, blocks, fluids or recipes"
- [ ] SMWTI or Jade, or "adds no blocks or entities"
- [ ] ModJS global, then the KubeJS bridge and datapack JSON
