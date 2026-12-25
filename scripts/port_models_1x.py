"""What 1.20.1 and 1.21.1 draw differently: a sign is a block entity with its own entity texture, and its block model only
names the particle. Run after gen_assets.py; needs the 1.21.1 client jar (ForgeGradle's cache has it)."""
import io
import json
import re
from pathlib import Path

from assetlib import Mod

ROOT = Path(__file__).resolve().parent.parent
ID = "heirloomorchards"
JAR = Path.home() / ".gradle/caches/forge_gradle/minecraft_repo/versions/1.21.1/client.jar"


def main():
    import zipfile
    source = (ROOT / "scripts/gen_assets.py").read_text(encoding="utf-8")
    colors = re.search(r"COLORS = dict\(zip\(SETS, \(\((.*?)\)\)\)\)", source, re.S).group(1)
    pairs = re.findall(r'"([0-9a-f]{6})", "([0-9a-f]{6})"', '"' + colors.strip('"') + '"')
    order = re.search(r'SETS = "([a-z ]+)"', source).group(1).split()
    if len(order) != len(pairs):
        raise SystemExit(f"{len(pairs)} colors for {len(order)} wood sets")
    painter = Mod.__new__(Mod)
    painter.id = ID
    painter.out = ROOT / f"common/src/main/resources/assets/{ID}"
    painter.jar = zipfile.ZipFile(JAR)
    for wood, (dark, light) in zip(order, pairs):
        painter.recolor("entity/signs/oak", f"entity/signs/{wood}", dark, light)
        painter.recolor("entity/signs/hanging/oak", f"entity/signs/hanging/{wood}", dark, light)
    # 26.1.2 draws signs as these two do, too
    for version in ("1.20.1", "1.21.1", "26.1.2"):
        out = ROOT / f"version-{version}/src/main/resources/assets/{ID}/models/block"
        out.mkdir(parents=True, exist_ok=True)
        for model in (ROOT / f"common/src/main/resources/assets/{ID}/models/block").glob("*sign*.json"):
            textures = json.loads(model.read_text(encoding="utf-8"))["textures"]
            (out / model.name).write_text(json.dumps({"textures": {"particle": textures["particle"]}}, indent=2) + "\n",
                                          encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
