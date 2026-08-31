#!/usr/bin/env python3
"""Convert EntityModelJson vanilla layer dumps to BlueMap entity model JSON.

The input models are static reference poses from EntityModelJson (MIT).  This
converter intentionally bakes the model-part translations and keeps the
vanilla UV layout; animation is not part of an offline map snapshot.
"""
from __future__ import annotations

import json
import sys
from pathlib import Path


# EntityModelJson layer name -> (BlueMap entity id, texture resource path).
# These are the 1.19 reference models whose geometry is unchanged in 1.21.1.
MODELS = {
    "blaze": ("blaze", "entity/blaze"),
    "cave_spider": ("cave_spider", "entity/spider/cave_spider"),
    "creeper": ("creeper", "entity/creeper/creeper"),
    "elder_guardian": ("elder_guardian", "entity/guardian_elder"),
    "enderman": ("enderman", "entity/enderman/enderman"),
    "endermite": ("endermite", "entity/endermite"),
    "ender_dragon": ("ender_dragon", "entity/enderdragon/dragon"),
    "evoker": ("evoker", "entity/illager/evoker"),
    "ghast": ("ghast", "entity/ghast/ghast"),
    "giant": ("giant", "entity/zombie/zombie"),
    "goat": ("goat", "entity/goat/goat"),
    "hoglin": ("hoglin", "entity/hoglin/hoglin"),
    "illusioner": ("illusioner", "entity/illager/illusioner"),
    "magma_cube": ("magma_cube", "entity/slime/magmacube"),
    "mooshroom": ("mooshroom", "entity/cow/red_mooshroom"),
    "panda": ("panda", "entity/panda/panda"),
    "parrot": ("parrot", "entity/parrot/parrot_red_blue"),
    "phantom": ("phantom", "entity/phantom"),
    "piglin": ("piglin", "entity/piglin/piglin"),
    "piglin_brute": ("piglin_brute", "entity/piglin/piglin_brute"),
    "pillager": ("pillager", "entity/illager/pillager"),
    "polar_bear": ("polar_bear", "entity/bear/polarbear"),
    "rabbit": ("rabbit", "entity/rabbit/brown"),
    "ravager": ("ravager", "entity/illager/ravager"),
    "shulker": ("shulker", "entity/shulker/shulker"),
    "silverfish": ("silverfish", "entity/silverfish"),
    "slime": ("slime", "entity/slime/slime"),
    "spider": ("spider", "entity/spider/spider"),
    "strider": ("strider", "entity/strider/strider"),
    "turtle": ("turtle", "entity/turtle/big_sea_turtle"),
    "villager": ("villager", "entity/villager/villager"),
    "vindicator": ("vindicator", "entity/illager/vindicator"),
    "wandering_trader": ("wandering_trader", "entity/wandering_trader"),
    "warden": ("warden", "entity/warden/warden"),
    "witch": ("witch", "entity/witch"),
    "wither": ("wither", "entity/wither/wither"),
    "wolf": ("wolf", "entity/wolf/wolf"),
    "zoglin": ("zoglin", "entity/hoglin/zoglin"),
    "zombified_piglin": ("zombified_piglin", "entity/piglin/zombified_piglin"),
    "zombie_villager": ("zombie_villager", "entity/zombie_villager/zombie_villager"),
}


def walk_parts(part, translation=(0.0, 0.0, 0.0), cubes=None):
    if cubes is None:
        cubes = []
    pose = part.get("partPose", {})
    offset = (
        translation[0] + pose.get("x", 0.0),
        translation[1] + pose.get("y", 0.0),
        translation[2] + pose.get("z", 0.0),
    )
    for cube in part.get("cubes", []):
        origin = cube.get("origin", [0, 0, 0])
        dimensions = cube.get("dimensions", [0, 0, 0])
        grow = cube.get("grow", 0.0)
        lo = [origin[i] - grow + offset[i] for i in range(3)]
        hi = [origin[i] + dimensions[i] + grow + offset[i] for i in range(3)]
        # A few vanilla models use zero-thickness planes (dragon wings,
        # warden tendrils, strider legs). BlueMap elements are box primitives;
        # give those planes a sub-pixel thickness so their faces survive
        # triangulation and browser back-face culling.
        for axis in range(3):
            if hi[axis] <= lo[axis]:
                hi[axis] = lo[axis] + 0.01
        cubes.append((lo, hi, cube.get("texCoord", {"u": 0, "v": 0}), cube.get("mirror", False)))
    for child in part.get("children", {}).values():
        walk_parts(child, offset, cubes)
    return cubes


def face_uv(u, v, dx, dy, dz, side, tw, th):
    # Vanilla ModelPart's six-face net, converted to the 0..16 BlueMap UV range.
    if side == "north": p = (u + dz, v + dz, u + dz + dx, v + dz + dy)
    elif side == "east": p = (u, v + dz, u + dz, v + dz + dy)
    elif side == "south": p = (u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy)
    elif side == "west": p = (u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy)
    elif side == "up": p = (u + dz, v, u + dz + dx, v + dz)
    else: p = (u + dz + dx, v, u + dz + dx + dx, v + dz)
    return [p[0] * 16.0 / tw, p[1] * 16.0 / th, p[2] * 16.0 / tw, p[3] * 16.0 / th]


def convert(source, entity, texture):
    data = json.loads(source.read_text())
    material = data.get("material", {})
    tw = float(material.get("xTexSize", 64))
    th = float(material.get("yTexSize", 32))
    root = data.get("mesh", {}).get("root", {})
    cubes = walk_parts(root)
    if not cubes:
        raise ValueError(f"{source} has no cubes")

    # EntityModelJson uses a downward-positive model Y. BlueMap uses feet=0.
    baseline = max(hi[1] for _lo, hi, _uv, _mirror in cubes)
    elements = []
    for index, (lo, hi, tex, mirror) in enumerate(cubes):
        u, v = float(tex.get("u", 0)), float(tex.get("v", 0))
        x0, x1 = lo[0], hi[0]
        y0, y1 = baseline - hi[1], baseline - lo[1]
        z0, z1 = lo[2], hi[2]
        dx, dy, dz = hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]
        faces = {}
        for side in ("north", "east", "south", "west", "up", "down"):
            uv = face_uv(u, v, dx, dy, dz, side, tw, th)
            if mirror:
                uv[0], uv[2] = uv[2], uv[0]
            faces[side] = {"uv": uv, "texture": "#0"}
        elements.append({
            "name": f"part_{index}",
            "from": [x0, y0, z0],
            "to": [x1, y1, z1],
            "faces": faces,
        })
    return {
        "credit": "Static reference geometry from EntityModelJson (MIT); converted for ReBlueMap.",
        "texture_size": [int(tw), int(th)],
        "textures": {"0": texture},
        "elements": elements,
    }


def main():
    if len(sys.argv) not in (3, 4):
        raise SystemExit("usage: convert_entity_model_json.py <source-dir> <output-dir> [entitystate-dir]")
    source_dir, output_dir = map(Path, sys.argv[1:3])
    state_dir = Path(sys.argv[3]) if len(sys.argv) == 4 else None
    output_dir.mkdir(parents=True, exist_ok=True)
    for source_name, (entity, texture) in MODELS.items():
        source = source_dir / f"{source_name}.json"
        if not source.exists():
            print(f"warning: missing source {source}", file=sys.stderr)
            continue
        output = output_dir / f"{entity}.json"
        output.write_text(json.dumps(convert(source, entity, texture), indent=2) + "\n")
        if state_dir is not None:
            state_dir.mkdir(parents=True, exist_ok=True)
            state = state_dir / f"{entity}.json"
            if not state.exists():
                state.write_text(json.dumps({"parts": [{"model": f"minecraft:entity/generated/{entity}"}]}, indent=2) + "\n")
        print(output)


if __name__ == "__main__":
    main()
