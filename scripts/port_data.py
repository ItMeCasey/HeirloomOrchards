"""Writes the datapack of Minecraft 26.1.2 and 26.2 from the 26.3 one. Run after gen_assets.py."""
import json
import shutil
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FROM = ROOT / "version-26.3/src/main/resources/data"
TO = ROOT / "version-26.1/src/main/resources/data"

# the named tool checks of 26.3, spelled out as vanilla does before it
TOOLS = {
    "minecraft:tool/can_shear": {"condition": "minecraft:match_tool", "predicate": {"items": "minecraft:shears"}},
    "minecraft:tool/can_silk_touch": {"condition": "minecraft:match_tool", "predicate": {"predicates": {
        "minecraft:enchantments": [{"enchantments": "minecraft:silk_touch", "levels": {"min": 1}}]}}},
}


def condition(value):
    if isinstance(value, str):
        return TOOLS[value]
    value = dict(value)
    kind = value.pop("type")
    if kind == "minecraft:match_block":
        return {"condition": "minecraft:block_state_property", "block": value["blocks"], "properties": value.get("state", {})}
    if "terms" in value:
        value["terms"] = [condition(term) for term in value["terms"]]
    return {"condition": kind, **value}


def loot(value):
    """Pools, entries and functions: the conditions and functions become lists under their older names."""
    if isinstance(value, list):
        return [loot(each) for each in value]
    if not isinstance(value, dict):
        return value
    out = {}
    for key, each in value.items():
        if key == "condition":
            out["conditions"] = [condition(each)]
        elif key == "modifier":
            out["functions"] = []
            for function in each if isinstance(each, list) else [each]:
                function = loot(function)
                out["functions"].append({"function": function.pop("type"), **function})
        else:
            out[key] = loot(each)
    return out


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=1) + "\n", encoding="utf-8", newline="\n")


def forge_modifiers():
    """Forge reads its own folder and type names for what NeoForge calls biome modifiers."""
    for source in sorted(FROM.glob("*/neoforge/biome_modifier/*.json")):
        value = json.loads(source.read_text(encoding="utf-8"))
        value["type"] = value["type"].replace("neoforge:", "forge:")
        write(source.parents[2] / "forge/biome_modifier" / source.name, value)


def fabric_spawns():
    """Fabric adds world features in code: the same placed features, biomes and steps, through Barely Core."""
    calls = []
    for source in sorted(FROM.glob("*/neoforge/biome_modifier/*.json")):
        value = json.loads(source.read_text(encoding="utf-8"))
        biomes = value["biomes"] if isinstance(value["biomes"], list) else [value["biomes"]]
        features = value["features"] if isinstance(value["features"], list) else [value["features"]]
        for feature in features:
            listed = ", ".join(f'"{biome}"' for biome in biomes)
            calls.append(f'        BarelyCoreFlora.addBiomeFeature(Identifier.parse("{feature}"), List.of({listed}),\n'
                         f'                GenerationStep.Decoration.{value["step"].upper()});\n')
    path = ROOT / "version-26/src/fabric/java/com/itmecasey/heirloomorchards/fabric/WildSpawns.java"
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text("""package com.itmecasey.heirloomorchards.fabric;

import com.itmecasey.barelycore.api.flora.BarelyCoreFlora;
import java.util.List;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Written by scripts/port_data.py from the NeoForge biome modifier files. */
final class WildSpawns {
    private WildSpawns() {
    }

    static void add() {
""" + "".join(calls) + "    }\n}\n", encoding="utf-8", newline="\n")


def main():
    forge_modifiers()
    fabric_spawns()
    shutil.rmtree(TO, ignore_errors=True)
    saplings, leaves = set(), set()
    for source in sorted(FROM.rglob("*.json")):
        relative = source.relative_to(FROM)
        value = json.loads(source.read_text(encoding="utf-8"))
        parts = relative.parts
        if parts[1] == "loot_table":
            value = loot(value)
        elif parts[1:3] == ("worldgen", "feature"):
            relative = Path(parts[0], "worldgen", "configured_feature", *parts[3:])
            value = {"type": value.pop("type"), "config": value}
        write(TO / relative, value)
    # fuel comes from the vanilla wood tags; what can be composted is a data map
    content = json.loads(next((ROOT / "common/src/main/resources").rglob("content.json")).read_text(encoding="utf-8"))
    compost = {"heirloomorchards:" + block["id"]: {"chance": 0.3}
               for block in content["blocks"] if block["type"] in ("sapling", "leaves")}
    write(TO / "neoforge/data_maps/item/compostables.json", {"values": compost})


main()
