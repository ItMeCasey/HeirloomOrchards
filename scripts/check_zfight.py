"""Finds model faces that lie in the same plane, face the same way, overlap and can be seen: the cause of z-fighting.

python scripts/check_zfight.py

Every block and item model of the mod is read, with element rotations. An overlap buried inside another solid box is not reported.
"""
import itertools
import json
import math
import sys
from pathlib import Path

ASSETS = Path(__file__).resolve().parent.parent / "common/src/main/resources/assets/heirloomorchards"
# how far a clashing face is pushed in, in sixteenths of a block
NUDGE = .02
# corners of each face, as indexes into (from, to) per axis
FACES = {"down": (1, 0), "up": (1, 1), "north": (2, 0), "south": (2, 1), "west": (0, 0), "east": (0, 1)}


def turn(point, rotation):
    """A point after its element's rotation, with vanilla's rescale."""
    if not rotation:
        return point
    origin, angle = rotation["origin"], math.radians(rotation["angle"])
    axis = "xyz".index(rotation["axis"])
    a, b = (axis + 1) % 3, (axis + 2) % 3
    p = [v - o for v, o in zip(point, origin)]
    p[a], p[b] = (p[a] * math.cos(angle) - p[b] * math.sin(angle), p[a] * math.sin(angle) + p[b] * math.cos(angle))
    if rotation.get("rescale"):
        p[a] /= math.cos(angle)
        p[b] /= math.cos(angle)
    return [v + o for v, o in zip(p, origin)]


def unturn(point, rotation):
    if not rotation:
        return point
    origin, angle = rotation["origin"], math.radians(rotation["angle"])
    axis = "xyz".index(rotation["axis"])
    a, b = (axis + 1) % 3, (axis + 2) % 3
    p = [v - o for v, o in zip(point, origin)]
    if rotation.get("rescale"):
        p[a] *= math.cos(angle)
        p[b] *= math.cos(angle)
    p[a], p[b] = (p[a] * math.cos(angle) + p[b] * math.sin(angle), -p[a] * math.sin(angle) + p[b] * math.cos(angle))
    return [v + o for v, o in zip(p, origin)]


def sub(a, b):
    return [x - y for x, y in zip(a, b)]


def dot(a, b):
    return sum(x * y for x, y in zip(a, b))


def cross(a, b):
    return [a[1] * b[2] - a[2] * b[1], a[2] * b[0] - a[0] * b[2], a[0] * b[1] - a[1] * b[0]]


def unit(a):
    length = math.sqrt(dot(a, a))
    return [x / length for x in a] if length > 1e-9 else None


def faces(element):
    rotation = element.get("rotation")
    ends = (element["from"], element["to"])
    for name in element.get("faces", {}):
        axis, side = FACES[name]
        u, v = (axis + 1) % 3, (axis + 2) % 3
        corners = []
        for i, j in ((0, 0), (1, 0), (1, 1), (0, 1)):
            p = [0, 0, 0]
            p[axis], p[u], p[v] = ends[side][axis], ends[i][u], ends[j][v]
            corners.append(turn(p, rotation))
        normal = unit(cross(sub(corners[1], corners[0]), sub(corners[3], corners[0])))
        if normal is None:
            continue
        if not side:
            normal = [-x for x in normal]
        yield name, normal, corners


def clip(subject, window):
    """The overlap of two convex polygons in the plane, both counterclockwise."""
    out = subject
    for i, a in enumerate(window):
        b = window[(i + 1) % len(window)]
        inside = lambda p: (b[0] - a[0]) * (p[1] - a[1]) - (b[1] - a[1]) * (p[0] - a[0])
        previous, out = out, []
        for j, q in enumerate(previous):
            p = previous[j - 1]
            dp, dq = inside(p), inside(q)
            if (dp >= 0) != (dq >= 0):
                t = dp / (dp - dq)
                out.append((p[0] + (q[0] - p[0]) * t, p[1] + (q[1] - p[1]) * t))
            if dq >= 0:
                out.append(q)
        if not out:
            break
    return out


def area(polygon):
    return sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(polygon, polygon[1:] + polygon[:1])) / 2


def covered(point, solids):
    for element in solids:
        p = unturn(point, element.get("rotation"))
        if all(element["from"][i] - 1e-6 <= p[i] <= element["to"][i] + 1e-6 for i in range(3)):
            return True
    return False


def seen(overlap, origin, u, v, normal, solids):
    """True when some of the overlap is not inside a solid box."""
    xs, ys = [p[0] for p in overlap], [p[1] for p in overlap]
    steps = 24
    for i in range(steps):
        for j in range(steps):
            x = min(xs) + (max(xs) - min(xs)) * (i + .5) / steps
            y = min(ys) + (max(ys) - min(ys)) * (j + .5) / steps
            if all((b[0] - a[0]) * (y - a[1]) - (b[1] - a[1]) * (x - a[0]) > 1e-9 for a, b in zip(overlap, overlap[1:] + overlap[:1])):
                if not covered([origin[k] + u[k] * x + v[k] * y + normal[k] * .002 for k in range(3)], solids):
                    return True
    return False


def clashes(elements):
    # a box hides what is inside it only if it is a volume with no see-through faces (the banana's blades are flat)
    solids = [e for e in elements if all(e["to"][i] - e["from"][i] > 1e-6 for i in range(3))]
    every = [(n, name, normal, corners) for n, e in enumerate(elements) for name, normal, corners in faces(e)]
    for (n, name, normal, corners), (m, other, normal2, corners2) in itertools.combinations(every, 2):
        if n == m or dot(normal, normal2) < .99999 or abs(dot(normal, sub(corners2[0], corners[0]))) > 1e-4:
            continue
        origin = corners[0]
        u = unit(sub(corners[1], corners[0]))
        v = cross(normal, u)
        flat = []
        for polygon in (corners, corners2):
            points = [(dot(sub(p, origin), u), dot(sub(p, origin), v)) for p in polygon]
            flat.append(points if area(points) > 0 else points[::-1])
        overlap = clip(*flat)
        if len(overlap) > 2 and area(overlap) > 1e-3 and seen(overlap, origin, u, v, normal, solids):
            yield n, name, m, other, area(overlap)


def separate(elements):
    """Pushes one face of every visible clash just inside, the smaller box's, until none is left. gen_assets.py runs this."""
    size = lambda e: math.prod(max(e["to"][i] - e["from"][i], .01) for i in range(3))
    for _ in range(12):
        moves = set()
        for n, name, m, other, _ in clashes(elements):
            moves.add((n, name) if (size(elements[n]), -n) < (size(elements[m]), -m) else (m, other))
        if not moves:
            return
        for n, name in sorted(moves):
            axis, side = FACES[name]
            ends = [list(elements[n]["from"]), list(elements[n]["to"])]
            step = -NUDGE if side else NUDGE
            # a flat element moves whole
            for end in (0, 1) if ends[1][axis] - ends[0][axis] < 2 * NUDGE else (side,):
                ends[end][axis] = round(ends[end][axis] + step, 4)
            elements[n]["from"], elements[n]["to"] = ends
    raise AssertionError(f"faces still clash: {list(clashes(elements))[:3]}")


def main():
    bad = models = 0
    for path in sorted((ASSETS / "models").rglob("*.json")):
        elements = json.loads(path.read_text(encoding="utf-8")).get("elements")
        if not elements:
            continue
        models += 1
        found = list(clashes(elements))
        if found:
            bad += len(found)
            print(f"{path.relative_to(ASSETS / 'models').as_posix()}: {len(found)}")
            for n, name, m, other, size in found[:6]:
                a, b = elements[n], elements[m]
                print(f"  {name} {a['from']}-{a['to']}  vs  {other} {b['from']}-{b['to']}  ({size:.2f})")
    print(f"{models} models with elements, {bad} visible overlapping faces")
    return 1 if bad else 0


if __name__ == "__main__":
    sys.exit(main())
