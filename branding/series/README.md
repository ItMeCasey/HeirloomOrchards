# Heirloom series branding

Picked by Casey on 2026-12-22: direction A (almanac plate), rebuilt Minecraft-style, with the tree-style icon.

## Shared system
- Frame: pomewood plank border with notched corner squares, on parchment made of square speckles.
- Lettering: blocky 5x7 pixel capitals with a drop shadow. "HEIRLOOM" sits on a plate in the mod's color; the mod name below.
- Art: one isometric block scene per icon, two per banner.
- No loader names or Minecraft versions on any image.

| Mod | Color | Icon art |
|---|---|---|
| Orchards | `#962A24` | apple tree |
| Fields | `#AA7014` | tilled bed with wheat and tomatoes |
| Pastures | `#366830` | highland cow |
| Kitchen | `#2A5480` | brick oven, pot and pie |

## Files
- `../<mod>/icon.png` (512x512) and `../<mod>/banner.png` (1600x300).
- `series_sheet.png`: all four side by side.
- `python make_series.py` redraws everything (Python and Pillow).
- `make_directions.py` and `directions/`: the first three directions, kept for reference.
- `art/`: PixelLab images and copies of Orchards textures used by the scripts.

## Page art
`python make_pages.py` draws `../<mod>/wallpaper.png` (1920x1080, for the gallery) and `../<mod>/headers/h_*.png` (1600x92):
the mod's own section (Trees, Crops, Animals, Food), Features, Settings, Compatibility, FAQ and More Heirloom.
