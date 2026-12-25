#!/usr/bin/env python3
"""Writes the 1.21.1 data and item models from the 26.1 ones: ingredients are objects there, and each item has a models/item file."""
import json
import pathlib
import shutil

ROOT = pathlib.Path(__file__).resolve().parent.parent
SOURCE = ROOT / 'version-26.1/src/main/resources/data'
OUT = ROOT / 'version-1.21.1/src/main/resources'
ASSETS = ROOT / 'common/src/main/resources/assets/heirloomorchards'


def ingredient(value):
    if isinstance(value, list):
        return [ingredient(v) for v in value]
    if isinstance(value, str):
        value = 'minecraft:chain' if value == 'minecraft:iron_chain' else value
        return {'tag': value[1:]} if value.startswith('#') else {'item': value}
    return value


def recipe(data):
    for key in ('ingredient', 'container'):
        if key in data:
            data[key] = ingredient(data[key])
    if 'ingredients' in data:
        data['ingredients'] = [ingredient(v) for v in data['ingredients']]
    if 'key' in data:
        data['key'] = {k: ingredient(v) for k, v in data['key'].items()}
    return data


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=1) + '\n', encoding='utf-8', newline='\n')


def main():
    shutil.rmtree(OUT, ignore_errors=True)
    for source in SOURCE.rglob('*.json'):
        name = source.relative_to(SOURCE)
        # trades are code on this version
        if 'villager_trade' in name.parts:
            continue
        data = json.loads(source.read_text(encoding='utf-8'))
        write(OUT / 'data' / name, recipe(data) if 'recipe' in name.parts else data)
    for item in (ASSETS / 'items').glob('*.json'):
        model = json.loads(item.read_text(encoding='utf-8'))['model']['model']
        if model != 'heirloomorchards:item/' + item.stem:
            write(OUT / 'assets/heirloomorchards/models/item' / item.name, {'parent': model})


def drop_old_tags():
    """c:fruits is the old name of c:foods/fruit, and Fabric says so."""
    (OUT / 'data/c/tags/item/fruits.json').unlink(missing_ok=True)


if __name__ == '__main__':
    main()
    drop_old_tags()
    import port_models_1x
    port_models_1x.main()
    import see_through
    see_through.main()
