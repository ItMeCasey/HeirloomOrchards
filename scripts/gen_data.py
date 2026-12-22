# Drops, recipes, tags, trades and world generation. Run by gen_assets.py, which gives it m, ART, TREES, SETS and json.
import shutil

DATA = ART.parent / "common/src/main/resources/data"
if DATA.exists():
    shutil.rmtree(DATA)
ID = m.id


def data(path, value):
    target = DATA / path
    target.parent.mkdir(parents=True, exist_ok=True)
    target.write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8")


def own(name):
    return name if ":" in name else f"{ID}:{name}"


# ---- drops
def drop(name, **extra):
    return {"type": "minecraft:item", "name": own(name), **extra}


def pool(*entries, condition=None):
    out = {"rolls": 1, "entries": list(entries)}
    if condition:
        out["condition"] = condition
    return out


def loot(ident, *pools):
    data(f"{ID}/loot_table/blocks/{ident}.json", {"type": "minecraft:block", "pools": list(pools)})


def state(ident, **values):
    return {"type": "minecraft:match_block", "blocks": own(ident), "state": values}


ITEM_OF = {"apple_red": "minecraft:apple", "apple_green": "green_apple", "apple_yellow": "yellow_apple", "apple_russet": "russet_apple",
           "apple_crab": "crab_apple", "chestnut": "chestnut_burr", "cacao": "minecraft:cocoa_beans", "coffee": "coffee_cherry",
           "banana": "banana_bunch", "carob": "carob_pod"}
logs, leaves, sapling_blocks = [], [], []
for b in m.blocks:
    ident, kind = b["id"], b["type"]
    if kind == "pillar":
        logs.append(own(ident))
    if kind == "leaves":
        leaves.append(own(ident))
    if kind == "sapling":
        sapling_blocks.append(own(ident))
    if kind == "fruit":
        fruit = "banana" if ident == "banana_plant" else ident[len("hanging_"):]
        pools = [pool(drop(ITEM_OF.get(fruit, fruit)), condition=state(ident, stage="3"))]
        if ident == "banana_plant":
            pools.insert(0, pool(drop("banana_sapling")))
        loot(ident, *pools)
    elif kind == "slab":
        loot(ident, pool(drop(ident, modifier=[{"type": "minecraft:set_count", "count": 2, "condition": state(ident, type="double")}])))
    elif kind == "door":
        loot(ident, pool(drop(ident, condition=state(ident, half="lower"))))
    elif kind in ("wall_sign", "wall_hanging_sign"):
        loot(ident, pool(drop(ident.replace("_wall", ""))))
    elif kind not in ("leaves", "banana_stem"):
        loot(ident, pool(drop(ident)))
for t in TREES:
    if t == "banana":
        continue
    for ident in (f"{t}_leaves", f"{t}_blossom_leaves"):
        shear = {"type": "minecraft:any_of", "terms": ["minecraft:tool/can_shear", "minecraft:tool/can_silk_touch"]}
        sapling = drop(f"{t}_sapling", condition={"type": "minecraft:table_bonus", "enchantment": "minecraft:fortune",
                                                  "chances": [0.05, 0.0625, 0.083333336, 0.1]})
        loot(ident, pool({"type": "minecraft:alternatives", "children": [drop(ident, condition=shear), sapling]}))


# ---- crafting
def recipe(name, value):
    data(f"{ID}/recipe/{name}.json", value)


def result(name, count=1):
    return {"id": own(name), **({"count": count} if count > 1 else {})}


def shaped(name, pattern, key, count=1, out=None, category="misc"):
    recipe(name, {"type": "minecraft:crafting_shaped", "category": category, "pattern": pattern, "key": key,
                  "result": result(out or name, count)})


def shapeless(name, ingredients, out, count=1, category="misc"):
    recipe(name, {"type": "minecraft:crafting_shapeless", "category": category, "ingredients": ingredients,
                  "result": result(out, count)})


for s in SETS:
    planks = own(f"{s}_planks")
    stripped = own(f"stripped_{s}_log")
    shapeless(f"{s}_planks", [f"#{ID}:{s}_logs"], f"{s}_planks", 4, "building")
    shaped(f"{s}_stairs", ["#  ", "## ", "###"], {"#": planks}, 4, category="building")
    shaped(f"{s}_slab", ["###"], {"#": planks}, 6, category="building")
    shaped(f"{s}_fence", ["#X#", "#X#"], {"#": planks, "X": "minecraft:stick"}, 3, category="misc")
    shaped(f"{s}_fence_gate", ["X#X", "X#X"], {"#": planks, "X": "minecraft:stick"}, category="redstone")
    shapeless(f"{s}_button", [planks], f"{s}_button", category="redstone")
    shaped(f"{s}_pressure_plate", ["##"], {"#": planks}, category="redstone")
    shaped(f"{s}_door", ["##", "##", "##"], {"#": planks}, 3, category="redstone")
    shaped(f"{s}_trapdoor", ["###", "###"], {"#": planks}, 2, category="redstone")
    shaped(f"{s}_sign", ["###", "###", " X "], {"#": planks, "X": "minecraft:stick"}, 3)
    shaped(f"{s}_hanging_sign", ["X X", "###", "###"], {"#": stripped, "X": "minecraft:iron_chain"}, 6)
    shaped(f"{s}_boat", ["# #", "###"], {"#": planks}, category="misc")
    shapeless(f"{s}_chest_boat", ["minecraft:chest", own(f"{s}_boat")], f"{s}_chest_boat")

IRON, STICK = "minecraft:iron_ingot", "minecraft:stick"
shaped("grafting_knife", ["I", "S"], {"I": IRON, "S": STICK}, category="equipment")
shaped("pruning_shears", ["I I", " I ", "S S"], {"I": IRON, "S": STICK}, category="equipment")
shaped("nut_cracker", ["I I", "I I", " S "], {"I": IRON, "S": STICK}, category="equipment")
shaped("sap_tap", ["SI", " B"], {"S": STICK, "I": IRON, "B": "minecraft:bucket"})
shaped("fruit_press", [" I ", "PPP", "S S"], {"I": IRON, "P": "#minecraft:planks", "S": STICK})
shaped("drying_rack", ["SSS", "S S", "SSS"], {"S": STICK})
shapeless("empty_olive_oil", ["minecraft:glass_bottle", STICK], "empty_olive_oil")
shapeless("empty_coconut_oil", ["minecraft:glass_bottle", "minecraft:string"], "empty_coconut_oil")
shapeless("empty_maple_syrup", ["minecraft:glass_bottle", "minecraft:honeycomb"], "empty_maple_syrup")
shapeless("empty_perry", ["minecraft:glass_bottle", "minecraft:green_dye"], "empty_perry")
shaped("empty_apple_cider", ["C C", " C "], {"C": "minecraft:clay_ball"})
shapeless("dwarf_rootstock", [STICK, STICK, "#minecraft:dirt"], "dwarf_rootstock")
shapeless("giant_rootstock", [STICK, STICK, "minecraft:bone_block"], "giant_rootstock")
for nut in ("almond", "hazelnut", "pecan", "pistachio", "walnut", "chestnut"):
    shapeless(f"shelled_{nut}", [own("chestnut_burr" if nut == "chestnut" else nut), own("nut_cracker")], f"shelled_{nut}")
shapeless("pomegranate_split", [own("pomegranate")], "pomegranate_split")
shapeless("ground_cinnamon", [own("cinnamon_bark")] * 3 + ["minecraft:bowl"], "ground_cinnamon")
shapeless("maple_syrup", [own("maple_sap_bucket"), own("empty_maple_syrup"), own("empty_maple_syrup"), "#minecraft:coals"], "maple_syrup", 2)


def cooked(source, out):
    for kind, ticks, suffix in (("smelting", 200, ""), ("smoking", 100, "_from_smoking"), ("campfire_cooking", 600, "_from_campfire_cooking")):
        recipe(out + suffix, {"type": f"minecraft:{kind}", "cookingtime": ticks, "experience": 0.1, "ingredient": own(source),
                              "result": {"id": own(out)}})


cooked("coffee_cherry", "roasted_coffee_beans")
recipe("rubber", {"type": "minecraft:smelting", "cookingtime": 200, "experience": 0.1, "ingredient": own("rubber_resin"),
                  "result": {"id": own("rubber")}})


# ---- press and drying rack
def press(name, ingredient, count, container, out=None, amount=1):
    recipe(f"pressing/{name}", {"type": f"{ID}:pressing", "ingredient": ingredient, "count": count, "container": container,
                                "result": result(out or name, amount)})


def dry(out, ingredient, amount=1):
    recipe(f"drying/{out}", {"type": f"{ID}:drying", "ingredient": ingredient, "result": result(out, amount)})


APPLES, PEARS, CHERRIES = f"#{ID}:apples", own("pear"), f"#{ID}:cherries"
BOTTLE, OIL = "minecraft:glass_bottle", own("empty_olive_oil")
for fruit in ("plum", "peach", "apricot", "orange", "lemon", "lime", "grapefruit", "mulberry", "mango", "pomegranate"):
    press(f"{fruit}_juice", own(fruit), 2, BOTTLE)
press("apple_juice", APPLES, 2, BOTTLE)
press("pear_juice", PEARS, 2, BOTTLE)
press("cherry_juice", CHERRIES, 2, BOTTLE)
press("apple_cider", APPLES, 4, own("empty_apple_cider"))
press("perry", PEARS, 4, own("empty_perry"))
press("olive_oil", own("olive"), 4, OIL)
press("avocado_oil", own("avocado"), 3, OIL)
press("coconut_oil", own("coconut"), 2, own("empty_coconut_oil"))
for nut in ("walnut", "almond", "hazelnut"):
    press(f"{nut}_oil", own(f"shelled_{nut}"), 4, OIL)
dry("dried_apple", APPLES)
dry("dried_cherry", CHERRIES)
for fruit in ("apricot", "date", "fig", "mango", "peach", "pear", "persimmon"):
    dry(f"dried_{fruit}", own(fruit))
dry("prune", own("plum"))
dry("banana_chips", own("banana_bunch"), 3)

# ---- tags
def tag(kind, name, values, namespace="minecraft"):
    data(f"{namespace}/tags/{kind}/{name}.json", {"values": values})


def both(name, values, namespace="minecraft"):
    tag("block", name, values, namespace)
    tag("item", name, values, namespace)


def of(kind):
    return [own(b["id"]) for b in m.blocks if b["type"] == kind]


for s in SETS:
    both(f"{s}_logs", [own(f"{s}_log"), own(f"stripped_{s}_log"), own(f"ancient_{s}_log")], ID)
both("logs", logs)
both("logs_that_burn", logs)
both("planks", [own(f"{s}_planks") for s in SETS])
for kind, name in (("stairs", "wooden_stairs"), ("slab", "wooden_slabs"), ("fence", "wooden_fences"), ("fence_gate", "fence_gates"),
                   ("button", "wooden_buttons"), ("pressure_plate", "wooden_pressure_plates"), ("door", "wooden_doors"),
                   ("trapdoor", "wooden_trapdoors")):
    both(name, of(kind))
for kind, name in (("sign", "standing_signs"), ("wall_sign", "wall_signs"), ("hanging_sign", "ceiling_hanging_signs"),
                   ("wall_hanging_sign", "wall_hanging_signs")):
    tag("block", name, of(kind))
tag("item", "signs", of("sign"))
tag("item", "hanging_signs", of("hanging_sign"))
tag("item", "boats", [own(f"{s}_boat") for s in SETS])
tag("item", "chest_boats", [own(f"{s}_chest_boat") for s in SETS])
both("saplings", sapling_blocks)
both("leaves", leaves)
wood = [own(b["id"]) for b in m.blocks if b["type"] not in ("leaves", "sapling", "fruit")] + [own("banana_plant")]
tag("block", "mineable/axe", wood)
tag("block", "mineable/hoe", leaves)

apples = ["minecraft:apple"] + [own(f"{c}_apple") for c in ("green", "yellow", "russet", "crab")]
cherries = [own("sweet_cherry"), own("sour_cherry")]
tag("item", "apples", apples, ID)
tag("item", "cherries", cherries, ID)
FRUIT = apples + cherries + [own(f) for f in ("pear plum peach apricot orange lemon lime grapefruit fig pomegranate persimmon mulberry "
                                              "avocado mango banana_bunch coconut date olive carob_pod").split()]
tag("item", "foods/fruit", FRUIT, "c")
tag("item", "fruits", FRUIT, "c")
tag("item", "nuts", [own(f"shelled_{n}") for n in ("almond", "chestnut", "hazelnut", "pecan", "pistachio", "walnut")], "c")
juices = [own(i) for i in m.items if i.endswith("_juice")]
tag("item", "drinks/juice", juices, "c")
tag("item", "drinks", juices + [own("apple_cider"), own("perry")], "c")
tag("item", "drinks/alcoholic", [own("apple_cider"), own("perry")], "c")

# ---- wandering trader
saplings = [f"{t}_sapling" for t in TREES]
for name in saplings:
    data(f"{ID}/villager_trade/wandering_trader/{name}.json",
         {"wants": {"id": "minecraft:emerald", "count": {"type": f"{ID}:config", "number": "price"}}, "gives": {"id": own(name)},
          "max_uses": {"type": f"{ID}:config", "number": "uses"}, "reputation_discount": 0.05})
data("minecraft/tags/villager_trade/wandering_trader/common.json",
     {"values": [own(f"wandering_trader/{name}") for name in saplings]})

# ---- wild and ancient trees
GROUPS = {
    "temperate": (["#minecraft:is_forest", "#c:is_plains"],
                  "apple pear plum cherry peach apricot walnut hazelnut chestnut maple mulberry persimmon pecan"),
    "warm": (["#minecraft:is_savanna", "#minecraft:is_badlands"], "orange lemon fig pomegranate olive almond pistachio carob date"),
    "tropical": (["#minecraft:is_jungle"], "avocado mango banana cacao coffee cinnamon rubber orange lime grapefruit lemon"),
    "beach": (["#minecraft:is_beach"], "coconut"),
    "desert": (["#c:is_desert"], "date"),
}
tag("block", "red_sand_saplings", [own(f"{t}_sapling") for t in GROUPS["warm"][1].split()], ID)
for group, (biomes, species) in GROUPS.items():
    for prefix, ancient in (("wild", False), ("ancient", True)):
        name = f"{prefix}_{group}"
        data(f"{ID}/worldgen/feature/{name}.json", {"type": f"{ID}:wild_tree", "species": species.split(), "ancient": ancient})
        data(f"{ID}/worldgen/placed_feature/{name}.json", {"feature": own(name), "placement": [
            {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
            {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"}, {"type": "minecraft:biome"}]})
        for i, biome in enumerate(biomes):
            data(f"{ID}/neoforge/biome_modifier/{name}_{i}.json", {"type": "neoforge:add_features", "biomes": biome,
                                                                  "features": own(name), "step": "vegetal_decoration"})

for trait in ("yield", "speed", "flavor", "hardiness"):
    m.lang[f"trait.{ID}.{trait}"] = f"{trait.title()} %s"
m.lang[f"recipe.{ID}.pressing"] = "Fruit Press"
m.lang[f"recipe.{ID}.drying"] = "Drying Rack"
m.lang[f"recipe.{ID}.harvest"] = "Orchard Harvest"
for word in ("ripe", "unripe", "young", "prime", "old"):
    m.lang[f"info.{ID}.{word}"] = word.title()
