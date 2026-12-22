# Heirloom Orchards: locked art style (2026-12-22)

Reference tree: `trees/pomegranate/hd` (`preview_blocks.png`).

- **Resolution:** 32px textures on normal cube blocks.
- **Logs, planks, stripped logs:** close to vanilla: calm vertical bark, square end rings, four plank boards, straight stripped grain, no knots.
- **Wood sets:** each of the 10 sets has its own color and grain.
- **Leaves:** small pointed leaves in three greens with see-through gaps, wrapping at every edge so neighboring blocks flow together. No custom rendering code.
- **Blossoms:** small separate flowers on the leaf texture.
- **Fruit on the tree:** a small 3D model with stem and leaf, unripe and ripe, never a flat sprite.
- **Items and saplings:** detailed 32px sprites with soft shading and outlines.

## How the reference was made
- PixelLab `create_tiles_pro` (32px, segmentation outline) for wood; it returns several near-copies per prompt, keep one.
- PixelLab `create_image_pixen` (32px) for items, sapling and juice.
- `scripts/leaves.py` draws the leaf textures; `scripts/fruit.py` builds the fruit model and sheets.
- `scripts/preview.py` renders the mock tree. All three run from the tree's `hd` folder.

## Hanging fruit and stations (added with the full art pass)
- Anything vanilla already has (bottles, bucket, bowl, shears, apples, boats, signs, doors) follows the vanilla shape, recolored (`scripts/vanilla_shapes.py`).
- Each new container has an empty version in `items/empty`.
- Rebuild order from `art/`: `all_leaves.py`, `all_wood.py`, `vanilla_shapes.py`, `all_fruit.py`, `stations.py`, `banana.py`.
