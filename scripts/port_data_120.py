#!/usr/bin/env python3
"""Writes the 1.20.1 data from the 1.21.1 data: folders are plural there, and results and tool checks are written differently."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'version-1.21.1/src/main/resources'
OUT = ROOT / 'version-1.20.1/src/main/resources'
FOLDERS = {'recipe': 'recipes', 'loot_table': 'loot_tables'}
TAGS = {'item': 'items', 'block': 'blocks'}


def predicates(value):
    """Rewrites every match_tool predicate, wherever it sits."""
    if isinstance(value, list):
        return [predicates(v) for v in value]
    if not isinstance(value, dict):
        return value
    if value.get('condition') == 'minecraft:match_tool':
        predicate = value['predicate']
        if isinstance(predicate.get('items'), str):
            predicate['items'] = [predicate['items']]
        inner = predicate.pop('predicates', {}).get('minecraft:enchantments')
        if inner:
            predicate['enchantments'] = [{'enchantment': e['enchantments'], 'levels': e['levels']} for e in inner]
    return {k: predicates(v) for k, v in value.items()}


def recipe(data):
    result = data.get('result')
    if isinstance(result, dict) and 'id' in result:
        if data['type'] in ('minecraft:smelting', 'minecraft:smoking', 'minecraft:campfire_cooking'):
            data['result'] = result['id']
        elif data['type'].startswith('minecraft:'):
            result['item'] = result.pop('id')
    return data


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    for source in SOURCE.rglob('*.json'):
        parts = list(source.relative_to(SOURCE).parts)
        if 'data_maps' in parts:
            continue
        text = source.read_text(encoding='utf-8')
        # Forge names these biome tags its own way on this version
        if 'biome_modifier' in parts:
            text = text.replace('#c:is_', '#forge:is_')
        data = json.loads(text)
        if parts[0] == 'data':
            if parts[2] == 'recipe':
                data = recipe(data)
            elif parts[2] == 'loot_table':
                data = predicates(data)
            elif parts[2] == 'tags':
                parts[3] = TAGS.get(parts[3], parts[3])
            parts[2] = FOLDERS.get(parts[2], parts[2])
        path = OUT.joinpath(*parts)
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8', newline='\n')


def forge_tags():
    """Forge names these tags its own way on this version."""
    common = OUT / 'data/c/tags/items'
    for path in common.rglob('*.json'):
        name = path.relative_to(common)
        out = OUT / 'data/forge/tags/items' / name
        out.parent.mkdir(parents=True, exist_ok=True)
        out.write_text(path.read_text(encoding='utf-8').replace('#c:', '#forge:'), encoding='utf-8', newline='\n')


if __name__ == '__main__':
    main()
    forge_tags()
    import port_models_1x
    port_models_1x.main()
    import see_through
    see_through.main()
