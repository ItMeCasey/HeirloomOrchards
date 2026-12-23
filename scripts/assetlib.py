"""Turns art/ into the mod's resources and content.json, the list the mod registers from. Run through gen_assets.py."""
import io
import json
import re
import shutil
import zipfile
from pathlib import Path

from check_zfight import separate

ROOT = Path(__file__).resolve().parent.parent
ART = ROOT / "art"
JAR = Path.home() / ".gradle/caches/fabric-loom/26.3/minecraft-client.jar"
# the blocks whose outline is not vanilla's: theirs comes from their own models, in shapes.json
SHAPED = ("press", "rack", "sap_tap", "fruit", "sapling", "banana_stem")
# how far an outline may leave its block; the server turns down a click farther than this from the block's middle
REACH = (-8, 24)
WOOD_PARTS = ("stairs", "slab", "fence", "fence_gate", "button", "pressure_plate", "door", "trapdoor")


def box(elements, turn, reach):
    """One [x0, y0, z0, x1, y1, z1] box in sixteenths around the body of the model, turned as a blockstate's y turns it.

    One box per state, because every box costs collision and picking time. Twigs, spikes and leaves (under half a sixteenth
    thick) do not count towards it.
    """
    body = [e for e in elements if min(t - f for f, t in zip(e["from"], e["to"])) > .45] or elements
    low = [min(e["from"][i] for e in body) for i in range(3)]
    high = [max(e["to"][i] for e in body) for i in range(3)]
    for _ in range(turn // 90):
        low, high = [16 - high[2], low[1], low[0]], [16 - low[2], high[1], high[0]]
    # to a tenth, which undoes the nudges that keep faces from clashing
    out = [round(min(max(v, reach[0]), reach[1]), 1) for v in low + high]
    # a full cube would make a station conduct redstone, suffocate and shade like a solid block
    if out == [0, 0, 0, 16, 16, 16]:
        out[4] = 15.9
    return out


class Mod:
    def __init__(self, mod_id, name):
        self.id, self.name = mod_id, name
        self.out = ROOT / "common/src/main/resources/assets" / mod_id
        if self.out.exists():
            shutil.rmtree(self.out)
        self.blocks, self.items, self.lang = [], [], {f"itemGroup.{mod_id}": name}
        self.jar = zipfile.ZipFile(JAR)

    def write(self, path, data):
        target = self.out / path
        target.parent.mkdir(parents=True, exist_ok=True)
        if path.startswith("models/") and "elements" in data:
            separate(data["elements"])
        target.write_text(json.dumps(data, indent=1) + "\n", encoding="utf-8")

    def texture(self, source, name):
        """Copies art/<source> to textures/<name>.png and returns the texture id."""
        target = self.out / f"textures/{name}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy(ART / source, target)
        return f"{self.id}:{name}"

    def recorded(self):
        """Copies the clips in art/sounds to sounds/ and returns each event's list for sounds.json."""
        events = json.loads((ART / "sounds/volumes.json").read_text(encoding="utf-8"))
        for name in [n for clips in events.values() for n in clips]:
            target = self.out / f"sounds/{name}.ogg"
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(ART / f"sounds/{name}.ogg", target)
        return {event: [{"name": f"{self.id}:{name}", "volume": volume} for name, volume in clips.items()] for event, clips in events.items()}

    def title(self, key, ident, label=None):
        self.lang[f"{key}.{self.id}.{ident}"] = label or ident.replace("_", " ").title()

    def item_model(self, ident, model):
        self.write(f"items/{ident}.json", {"model": {"type": "minecraft:model", "model": model}})

    def sprite(self, ident, source):
        tex = self.texture(source, f"item/{ident}")
        self.write(f"models/item/{ident}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": tex}})
        self.item_model(ident, f"{self.id}:item/{ident}")

    def item(self, ident, source, label=None):
        self.sprite(ident, source)
        self.items.append(ident)
        self.title("item", ident, label)

    def block(self, ident, kind, sprite=None, model=None, has_item=True, label=None, **extra):
        self.blocks.append({"id": ident, "type": kind, "item": has_item, **extra})
        self.title("block", ident, label)
        if has_item:
            if sprite:
                self.sprite(ident, sprite)
            elif model:
                self.item_model(ident, model)

    def variants(self, ident, mapping):
        self.write(f"blockstates/{ident}.json", {"variants": mapping})

    def model(self, name, parent, textures):
        self.write(f"models/block/{name}.json", {"parent": parent, "textures": textures})
        return f"{self.id}:block/{name}"

    def cube(self, ident, source, **kw):
        m = self.model(ident, "minecraft:block/cube_all", {"all": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "cube", model=m, **kw)

    def leaves(self, ident, source):
        m = self.model(ident, "minecraft:block/leaves", {"all": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "leaves", model=m)

    def cross(self, ident, source, sprite=None, has_item=True):
        m = self.model(ident, "minecraft:block/cross", {"cross": self.texture(source, f"block/{ident}")})
        self.variants(ident, {"": {"model": m}})
        self.block(ident, "plant", sprite=sprite or source, has_item=has_item)

    def pillar(self, ident, side, top):
        tex = {"side": self.texture(side, f"block/{ident}"), "end": self.texture(top, f"block/{ident}_top")}
        m = self.model(ident, "minecraft:block/cube_column", tex)
        h = self.model(f"{ident}_horizontal", "minecraft:block/cube_column_horizontal", tex)
        self.variants(ident, {"axis=y": {"model": m}, "axis=z": {"model": h, "x": 90}, "axis=x": {"model": h, "x": 90, "y": 90}})
        self.block(ident, "pillar", model=m)

    def staged(self, ident, models, sprite=None, has_item=True, label=None):
        """A block with a stage property, one model id per stage."""
        self.variants(ident, {(f"stage={i}" if len(models) > 1 else ""): {"model": m} for i, m in enumerate(models)})
        self.block(ident, "staged", sprite=sprite, model=models[0], has_item=has_item, label=label, stages=len(models))

    def vanilla(self, path):
        return self.jar.read(f"assets/minecraft/{path}").decode("utf-8")

    def wood_parts(self, set_name, textures, sprites):
        """Stairs, slab, fence and the rest, copied from vanilla oak's definitions with this set's textures."""
        planks = f"{self.id}:block/{set_name}_planks"
        door_top, door_bottom, trapdoor = (self.texture(textures[k], f"block/{set_name}_{k}") for k in ("door_top", "door_bottom", "trapdoor"))
        for part in WOOD_PARTS:
            ident = f"{set_name}_{part}"
            raw = self.vanilla(f"blockstates/oak_{part}.json")
            for model_name in sorted(set(re.findall(rf"minecraft:block/(oak_{part}[a-z_]*)", raw))):
                body = self.vanilla(f"models/block/{model_name}.json")
                self.write(f"models/block/{model_name.replace('oak_', set_name + '_')}.json", json.loads(self._swap(body, planks, door_top, door_bottom, trapdoor)))
            self.write(f"blockstates/{ident}.json", json.loads(raw.replace("minecraft:block/oak_", f"{self.id}:block/{set_name}_")))
            item = self.vanilla(f"items/oak_{part}.json")
            if part == "door":
                self.block(ident, part, sprite=sprites["door"])
                continue
            model = json.loads(item)["model"]["model"].split("/")[1]
            if model.endswith("_inventory"):
                body = self.vanilla(f"models/block/{model}.json")
                self.write(f"models/block/{model.replace('oak_', set_name + '_')}.json", json.loads(self._swap(body, planks, door_top, door_bottom, trapdoor)))
            self.block(ident, part, model=f"{self.id}:block/{model.replace('oak_', set_name + '_')}")

    def recolor(self, vanilla_path, name, dark, light):
        """A vanilla texture repainted in a wood's colors, leaving gray metal (chains) alone. Returns the texture id."""
        from PIL import Image
        import colorsys
        im = Image.open(io.BytesIO(self.jar.read(f"assets/minecraft/textures/{vanilla_path}.png"))).convert("RGBA")
        px = im.load()
        dark, light = (tuple(int(h[i:i + 2], 16) for i in (0, 2, 4)) for h in (dark, light))
        lum = lambda p: .3 * p[0] + .6 * p[1] + .1 * p[2]
        points = [(x, y) for y in range(im.height) for x in range(im.width)
                  if px[x, y][3] and colorsys.rgb_to_hsv(*[q / 255 for q in px[x, y][:3]])[1] > .18]
        low, high = min(lum(px[p]) for p in points), max(lum(px[p]) for p in points)
        for p in points:
            t = (lum(px[p]) - low) / (high - low or 1)
            px[p] = tuple(int(a + (b - a) * t) for a, b in zip(dark, light)) + (px[p][3],)
        target = self.out / f"textures/{name}.png"
        target.parent.mkdir(parents=True, exist_ok=True)
        im.save(target)
        return f"{self.id}:{name}"

    def signs(self, set_name, colors, sprites):
        """Standing, wall, hanging and wall hanging signs, copied from vanilla oak's definitions."""
        for kind in ("sign", "hanging_sign"):
            tex = self.recolor(f"block/oak_{kind}", f"block/{set_name}_{kind}", *colors)
            for part, item in ((kind, True), (f"wall_{kind}", False)):
                raw = self.vanilla(f"blockstates/oak_{part}.json")
                for model_name in sorted(set(re.findall(r"minecraft:block/(oak_[a-z_0-9]*)", raw))):
                    body = self.vanilla(f"models/block/{model_name}.json")
                    body = body.replace(f"minecraft:block/oak_{kind}", tex).replace("minecraft:block/oak_planks", f"{self.id}:block/{set_name}_planks")
                    self.write(f"models/block/{model_name.replace('oak_', set_name + '_')}.json", json.loads(body))
                ident = f"{set_name}_{part}"
                self.variants_from(ident, raw.replace("minecraft:block/oak_", f"{self.id}:block/{set_name}_"))
                self.block(ident, part, sprite=sprites[kind] if item else None, has_item=item)

    def variants_from(self, ident, text):
        self.write(f"blockstates/{ident}.json", json.loads(text))

    def _swap(self, body, planks, door_top, door_bottom, trapdoor):
        for old, new in (("minecraft:block/oak_planks", planks), ("minecraft:block/oak_door_top", door_top),
                         ("minecraft:block/oak_door_bottom", door_bottom), ("minecraft:block/oak_trapdoor", trapdoor)):
            body = body.replace(f'"{old}"', f'"{new}"')
        return body

    def read(self, ident, folder):
        """One of the written files, by resource id."""
        return json.loads((self.out / folder / f"{ident.split(':')[1]}.json").read_text(encoding="utf-8"))

    def shapes(self):
        """Every shaped block's one box for each blockstate variant, taken from the model that variant shows."""
        shapes = {}
        for block in self.blocks:
            if block["type"] not in SHAPED:
                continue
            variants = self.read(f"{self.id}:{block['id']}", "blockstates")["variants"]
            states = shapes[block["id"]] = {}
            for key, variant in variants.items():
                model = self.read(variant["model"], "models")
                if block["type"] == "sapling":
                    states[key] = self.plant_box(model["textures"]["cross"])
                    continue
                # flat or tilted elements are the banana's blades, which nothing bumps into or points at
                solid = [e for e in model["elements"] if "rotation" not in e]
                states[key] = box(solid, variant.get("y", 0), REACH)
                if block["id"] == "banana_plant":
                    # only the stalk through the middle of the crown is solid
                    stalk = [e for e in solid if all(f["texture"] == "#stem" for f in e["faces"].values())
                             and all(e["from"][i] <= 8 <= e["to"][i] for i in (0, 2))]
                    shapes.setdefault("banana_plant#collision", {})[key] = box(stalk, 0, REACH)
        return shapes

    def plant_box(self, texture):
        """The box around what a cross model draws, from the ground up: its planes reach 0.9 of a sixteenth for each sixteenth of texture."""
        from PIL import Image
        image = Image.open(self.out / f"textures/{texture.split(':')[1]}.png").convert("RGBA")
        left, top, right, bottom = image.getchannel("A").point(lambda a: 255 if a > 127 else 0).getbbox()
        scale = 16 / image.width
        half = round(max(abs(left * scale - 8), abs(right * scale - 8)) * .9, 1)
        return [8 - half, 0, 8 - half, 8 + half, round(16 - top * scale, 1), 8 + half]

    def finish(self):
        self.write("shapes.json", self.shapes())
        self.write("lang/en_us.json", dict(sorted(self.lang.items())))
        self.write("content.json", {"blocks": self.blocks, "items": self.items})
        ids = [b["id"] for b in self.blocks] + self.items
        dupes = sorted({i for i in ids if ids.count(i) > 1})
        assert not dupes, f"registered twice: {dupes}"
        missing = set()
        for model in (self.out / "models").rglob("*.json"):
            for ref in json.loads(model.read_text(encoding="utf-8")).get("textures", {}).values():
                if ref.startswith(self.id + ":") and not (self.out / f"textures/{ref.split(':')[1]}.png").exists():
                    missing.add(ref)
        assert not missing, f"models point at textures that do not exist: {sorted(missing)}"
        print(f"{self.id}: {len(self.blocks)} blocks, {len(self.items)} items")
