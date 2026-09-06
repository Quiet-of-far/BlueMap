#!/usr/bin/env python3
"""Convert EntityModelJson vanilla layer dumps to BlueMap entity model JSON.

The input models are static reference poses from EntityModelJson (MIT).  This
converter intentionally bakes the model-part translations and keeps the
vanilla UV layout; animation is not part of an offline map snapshot.
"""
from __future__ import annotations

import json
import math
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

# Non-living entity layers from EntityModelJson. Boat geometry is shared by
# wood families but each output keeps the matching version/resource-pack
# texture binding. Bamboo uses the dedicated atlas even on clients whose NBT
# still calls the entity simply `boat`.
STATIC_ENTITY_MODELS = {
    "minecart.json": ("vehicles/minecart", "entity/minecart"),
    "end_crystal.json": ("vehicles/end_crystal", "entity/end_crystal/end_crystal"),
    "armor_stand.json": ("armor_stand", "entity/armorstand/wood"),
}
for _wood in ("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo"):
    _source = _wood if _wood not in {"cherry", "bamboo"} else "oak"
    STATIC_ENTITY_MODELS[f"boat/{_source}.json#{_wood}"] = (
        f"vehicles/boat/{_wood}", f"entity/boat/{_wood}"
    )
    STATIC_ENTITY_MODELS[f"chest_boat/{_source}.json#{_wood}"] = (
        f"vehicles/chest_boat/{_wood}", f"entity/chest_boat/{_wood}"
    )

# Geometry snapshots emitted by minecraft-library/asset-renderer's build-time
# ASM extractor (Apache-2.0). These entries need runtime-generated bones or
# corrected modern layer poses that the older EntityModelJson dump does not
# contain. The manifest path is supplied explicitly; it is never a runtime
# dependency and no extractor/library code is shipped in the server plugins.
ASSET_RENDERER_MODELS = {
    "SpiderModel#createSpiderBodyLayer": ("spider", "entity/spider/spider"),
    "ParrotModel#createBodyLayer": ("parrot", "entity/parrot/parrot_red_blue"),
    "DolphinModel#createBodyLayer": ("dolphin", "entity/dolphin"),
    "SnifferModel#createBodyLayer": ("sniffer", "entity/sniffer/sniffer"),
    "EnderDragonModel#createBodyLayer": ("ender_dragon", "entity/enderdragon/dragon"),
    "HumanoidModel#createMesh": ("zombie", "entity/zombie/zombie"),
    "BreezeModel#createBodyLayer": ("breeze", "entity/breeze/breeze"),
}

# Optional vanilla render layers use their own geometry.  They are emitted
# below entity/generated/layers and selected at runtime only when the matching
# texture exists in the active resource pack.
ASSET_RENDERER_LAYERS = {
    "SlimeModel#createOuterBodyLayer": ("slime_outer", "entity/slime/slime"),
    "BreezeModel#createWindLayer": ("breeze_wind", "entity/breeze/breeze_wind"),
    "WardenModel#createPulsatingSpotsLayer": (
        "warden_pulsating_spots", "entity/warden/warden_pulsating_spots_1"
    ),
    "WitherBossModel#createBodyLayer@inflate=0.5": (
        "wither_armor", "entity/wither/wither_armor"
    ),
    "HumanoidModel#createMesh@grow=0.25": ("stray_clothing", "entity/skeleton/stray_overlay"),
    "HumanoidModel#createMesh@grow=0.2": ("bogged_clothing", "entity/skeleton/bogged_overlay"),
    "DrownedModel#createBodyLayer@inflate=0.25": ("drowned_clothing", "entity/zombie/drowned_outer_layer"),
}

ASSET_RENDERER_VARIANTS = (
    ("SkeletonModel#createBodyLayer", "skeleton", "entity/skeleton/skeleton"),
    ("SkeletonModel#createBodyLayer", "stray", "entity/skeleton/stray"),
    ("SkeletonModel#createBodyLayer@scaled=1.2", "wither_skeleton", "entity/skeleton/wither_skeleton"),
    ("BoggedModel#createBodyLayer", "bogged", "entity/skeleton/bogged"),
    ("DrownedModel#createBodyLayer", "drowned", "entity/zombie/drowned"),
    ("HumanoidModel#createMesh", "husk", "entity/zombie/husk"),
)


def identity():
    return [[1.0, 0.0, 0.0, 0.0], [0.0, 1.0, 0.0, 0.0],
            [0.0, 0.0, 1.0, 0.0], [0.0, 0.0, 0.0, 1.0]]


def multiply(a, b):
    return [[sum(a[r][k] * b[k][c] for k in range(4)) for c in range(4)] for r in range(4)]


def translation(x, y, z):
    result = identity()
    result[0][3], result[1][3], result[2][3] = x, y, z
    return result


def scaling(x, y, z):
    result = identity()
    result[0][0], result[1][1], result[2][2] = x, y, z
    return result


def rotation_x(angle):
    c, s = math.cos(angle), math.sin(angle)
    return [[1, 0, 0, 0], [0, c, -s, 0], [0, s, c, 0], [0, 0, 0, 1]]


def rotation_y(angle):
    c, s = math.cos(angle), math.sin(angle)
    return [[c, 0, s, 0], [0, 1, 0, 0], [-s, 0, c, 0], [0, 0, 0, 1]]


def rotation_z(angle):
    c, s = math.cos(angle), math.sin(angle)
    return [[c, -s, 0, 0], [s, c, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]


def transform_point(matrix, point):
    value = [point[0], point[1], point[2], 1.0]
    return [sum(matrix[r][c] * value[c] for c in range(4)) for r in range(3)]


def part_matrix(pose):
    # ModelPart uses Quaternionf.rotationZYX(zRot, yRot, xRot). With column
    # vectors this is T * Rz * Ry * Rx, not T * Rx * Ry * Rz. The distinction
    # matters for fins, horns and other parts that rotate on multiple axes.
    result = translation(pose.get("x", 0.0), pose.get("y", 0.0), pose.get("z", 0.0))
    result = multiply(result, rotation_z(pose.get("zRot", 0.0)))
    result = multiply(result, rotation_y(pose.get("yRot", 0.0)))
    result = multiply(result, rotation_x(pose.get("xRot", 0.0)))
    scale = pose.get("scale", [1.0, 1.0, 1.0])
    return multiply(result, scaling(*scale))


def deformation(grow):
    """Return ModelPart CubeDeformation's independent XYZ growth."""
    if isinstance(grow, dict):
        return [float(grow.get("growX", 0.0)), float(grow.get("growY", 0.0)),
                float(grow.get("growZ", 0.0))]
    value = float(grow or 0.0)
    return [value, value, value]


def walk_parts(part, name="root", parent="", parent_matrix=None, cubes=None):
    if cubes is None:
        cubes = []
    if parent_matrix is None:
        parent_matrix = identity()
    pose = part.get("partPose", {})
    matrix = multiply(parent_matrix, part_matrix(pose))
    for cube in part.get("cubes", []):
        origin = cube.get("origin", [0, 0, 0])
        dimensions = cube.get("dimensions", [0, 0, 0])
        grow = deformation(cube.get("grow", 0.0))
        lo = [origin[i] - grow[i] for i in range(3)]
        hi = [origin[i] + dimensions[i] + grow[i] for i in range(3)]
        cubes.append({
            "name": name,
            "parent": parent,
            "pose": pose,
            "matrix": matrix,
            "lo": lo,
            "hi": hi,
            # Cube deformation changes positions, never the authored UV net.
            "dimensions": [float(value) for value in dimensions],
            "deformation": grow,
            "uv": cube.get("texCoord", {"u": 0, "v": 0}),
            "mirror": cube.get("mirror", False),
        })
    for child_name, child in part.get("children", {}).items():
        walk_parts(child, child_name, name, matrix, cubes)
    return cubes


def face_uv(u, v, dx, dy, dz, side, tw, th, mirror=False):
    """Exact ModelPart.Cube UVs in BlueMap's reflected polygon corner order.

    Vanilla's strip is WEST, NORTH, EAST, SOUTH on the second row.  BlueMap's
    permanent ModelPart Y reflection swaps the geometric UP/DOWN strips and
    reverses their corner phase, while the four side polygons retain the
    TR,TL,BL,BR phase.  A mirrored cube swaps its E/W strips and reverses U.
    """
    strips = {
        "north": (u + dz, v + dz, u + dz + dx, v + dz + dy),
        "east": (u + dz + dx, v + dz, u + dz + dx + dz, v + dz + dy),
        "south": (u + dz + dx + dz, v + dz, u + dz + dx + dz + dx, v + dz + dy),
        "west": (u, v + dz, u + dz, v + dz + dy),
        # Reflected geometry: BlueMap DOWN samples vanilla UP and vice versa.
        "down": (u + dz + dx, v, u + dz + dx + dx, v + dz),
        "up": (u + dz, v, u + dz + dx, v + dz),
    }
    strip_side = side
    if mirror and side == "east": strip_side = "west"
    elif mirror and side == "west": strip_side = "east"
    p = strips[strip_side]

    u1, v1, u2, v2 = (p[0] * 16.0 / tw, p[1] * 16.0 / th,
                       p[2] * 16.0 / tw, p[3] * 16.0 / th)
    tl = (u2 if mirror else u1, v1)
    bl = (u2 if mirror else u1, v2)
    br = (u1 if mirror else u2, v2)
    tr = (u1 if mirror else u2, v1)
    slots = {
        "down": (bl, br, tr, tl),
        "up": (tl, tr, br, bl),
    }.get(side, (br, bl, tl, tr))
    corners = [coordinate for corner in slots for coordinate in corner]
    return [u1, v1, u2, v2], corners


def repair_generated_model(path):
    """Migrate models emitted by the old swapped-strip implementation in place."""
    data = json.loads(path.read_text())
    if data.get("entity_uv_layout") == 2:
        return False
    changed = False
    for element in data.get("elements", []):
        faces = element.get("faces", {})
        old = {}
        for side, face in faces.items():
            rect = face.get("uv")
            if rect and len(rect) == 4:
                old[side] = (min(rect[0], rect[2]), min(rect[1], rect[3]),
                             max(rect[0], rect[2]), max(rect[1], rect[3]))
        mirror = bool(element.get("mirror", False))
        for side, face in faces.items():
            source = side
            if side == "up": source = "down"
            elif side == "down": source = "up"
            elif not mirror and side == "east": source = "west"
            elif not mirror and side == "west": source = "east"
            rect = old.get(source)
            if rect is None: continue
            u1, v1, u2, v2 = rect
            tl = (u2 if mirror else u1, v1)
            bl = (u2 if mirror else u1, v2)
            br = (u1 if mirror else u2, v2)
            tr = (u1 if mirror else u2, v1)
            slots = {"down": (bl, br, tr, tl), "up": (tl, tr, br, bl)}.get(
                side, (br, bl, tl, tr))
            face["uv"] = [u1, v1, u2, v2]
            face["uv_vertices"] = [coordinate for corner in slots for coordinate in corner]
            changed = True
    if changed:
        data["entity_uv_layout"] = 2
        path.write_text(json.dumps(data, indent=2) + "\n")
    return changed


def convert(source, entity, texture):
    data = json.loads(source.read_text())
    return convert_data(data, entity, texture,
                        "Static reference geometry from EntityModelJson (MIT); converted for ReBlueMap.")


def convert_data(data, entity, texture, credit, baseline_override=None):
    material = data.get("material", {})
    tw = float(material.get("xTexSize", 64))
    th = float(material.get("yTexSize", 32))
    root = data.get("mesh", {}).get("root", {})
    apply_static_pose(entity, root)
    cubes = walk_parts(root)
    if not cubes:
        raise ValueError(f"{entity} has no cubes")

    # EntityModelJson uses a downward-positive model Y. Find the transformed
    # lowest point so the final BlueMap model remains anchored at its feet.
    baseline = baseline_override if baseline_override is not None else max(
        transform_point(cube["matrix"], corner)[1]
        for cube in cubes
        for corner in (
            (cube["lo"][0], cube["lo"][1], cube["lo"][2]),
            (cube["lo"][0], cube["lo"][1], cube["hi"][2]),
            (cube["lo"][0], cube["hi"][1], cube["lo"][2]),
            (cube["lo"][0], cube["hi"][1], cube["hi"][2]),
            (cube["hi"][0], cube["lo"][1], cube["lo"][2]),
            (cube["hi"][0], cube["lo"][1], cube["hi"][2]),
            (cube["hi"][0], cube["hi"][1], cube["lo"][2]),
            (cube["hi"][0], cube["hi"][1], cube["hi"][2]),
        )
    )
    elements = []
    reflect_y = [[1, 0, 0, 0], [0, -1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]
    to_bluemap = multiply(translation(0, baseline, 0), reflect_y)
    for cube in cubes:
        lo, hi, tex, mirror = cube["lo"], cube["hi"], cube["uv"], cube["mirror"]
        u, v = float(tex.get("u", 0)), float(tex.get("v", 0))
        x0, x1 = lo[0], hi[0]
        y0, y1 = -hi[1], -lo[1]
        z0, z1 = lo[2], hi[2]
        dx, dy, dz = cube["dimensions"]
        faces = {}
        for side in ("north", "east", "south", "west", "up", "down"):
            uv, uv_vertices = face_uv(u, v, dx, dy, dz, side, tw, th, mirror)
            faces[side] = {"uv": uv, "uv_vertices": uv_vertices, "texture": "#0"}
        baked_transform = multiply(multiply(to_bluemap, cube["matrix"]), reflect_y)
        pose = cube["pose"]
        elements.append({
            "name": cube["name"],
            "parent": cube["parent"],
            "visibility_group": cube["name"],
            "pivot": [pose.get("x", 0.0), pose.get("y", 0.0), pose.get("z", 0.0)],
            "part_rotation": [pose.get("xRot", 0.0), pose.get("yRot", 0.0), pose.get("zRot", 0.0)],
            "deformation": cube["deformation"],
            "mirror": mirror,
            "transform": [value for row in baked_transform for value in row],
            "from": [x0, y0, z0],
            "to": [x1, y1, z1],
            "faces": faces,
        })
    return {
        "entity_uv_layout": 2,
        "credit": credit,
        "texture_size": [int(tw), int(th)],
        "textures": {"0": texture},
        "elements": elements,
    }


def enchanting_book_model():
    """1.21.1 BookModel at time=0, open=1, page phases .1/.9."""
    spread = 1.25
    page_x = math.sin(spread)
    def part(origin, size, u, v, **pose):
        return {"partPose": pose, "cubes": [{"origin": origin, "dimensions": size,
                "texCoord": {"u": u, "v": v}}], "children": {}}
    children = {
        "left_lid": part([-6, -5, -.005], [6, 10, .005], 0, 0,
                         x=0, y=0, z=-1, yRot=math.pi + spread),
        "right_lid": part([0, -5, -.005], [6, 10, .005], 16, 0,
                          x=0, y=0, z=1, yRot=-spread),
        "seam": part([-1, -5, 0], [2, 10, .005], 12, 0,
                     x=0, y=0, z=0, yRot=math.pi / 2),
        "left_pages": part([0, -4, -.99], [5, 8, 1], 0, 10,
                           x=page_x, y=0, z=0, yRot=spread),
        "right_pages": part([0, -4, -.01], [5, 8, 1], 12, 10,
                            x=page_x, y=0, z=0, yRot=-spread),
        "flip_page1": part([0, -4, 0], [5, 8, .005], 24, 10,
                           x=page_x, y=0, z=0, yRot=1.0),
        "flip_page2": part([0, -4, 0], [5, 8, .005], 24, 10,
                           x=page_x, y=0, z=0, yRot=-1.0),
    }
    return {"material": {"xTexSize": 64, "yTexSize": 32},
            "mesh": {"root": {"children": children}}}


def wind_charge_model():
    """1.21.1 WindChargeModel at the deterministic zero-time phase."""
    children = {"bone": {"partPose": {}, "cubes": [], "children": {
        "wind": {"partPose": {"yRot": 0.0}, "cubes": [
            {"origin": [-4, -1, -4], "dimensions": [8, 2, 8], "texCoord": {"u": 15, "v": 20}},
            {"origin": [-3, -2, -3], "dimensions": [6, 4, 6], "texCoord": {"u": 0, "v": 9}},
        ], "children": {}},
        "wind_charge": {"partPose": {"yRot": 0.0}, "cubes": [
            {"origin": [-2, -2, -2], "dimensions": [4, 4, 4], "texCoord": {"u": 0, "v": 0}},
        ], "children": {}},
    }}}
    return {"material": {"xTexSize": 64, "yTexSize": 32},
            "mesh": {"root": {"children": children}}}


def generate_special_models(root):
    overlay = root / "overlays" / "enchanting_table_book.json"
    overlay.parent.mkdir(parents=True, exist_ok=True)
    overlay.write_text(json.dumps(convert_data(
        enchanting_book_model(), "enchanting_table_book", "entity/enchanting_table_book",
        "Minecraft 1.21.1 BookModel geometry and deterministic setupAnim pose from Mojang mappings.", 0.0
    ), indent=2) + "\n")
    projectile = root / "projectiles" / "wind_charge.json"
    projectile.parent.mkdir(parents=True, exist_ok=True)
    projectile.write_text(json.dumps(convert_data(
        wind_charge_model(), "wind_charge", "entity/projectiles/wind_charge",
        "Minecraft 1.21.1 WindChargeModel geometry and zero-time pose from Mojang mappings.", 0.0
    ), indent=2) + "\n")

    # EndCrystalModel is not a living model: its origin stays at y=0 and the
    # renderer supplies the complete nested transform.
    crystal = root / "vehicles" / "end_crystal.json"
    data = json.loads(crystal.read_text())
    for element in data.get("elements", []):
        element["transform"][7] = 0.0
    crystal.write_text(json.dumps(data, indent=2) + "\n")

    # Breeze main and wind-layer models share the normal living-model origin.
    # The old per-file floor alignment lowered only the solid body by this
    # amount while the wind model happened to retain its correct foot anchor.
    breeze = root / "breeze.json"
    data = json.loads(breeze.read_text())
    anchor = next(element["transform"][7] for element in data.get("elements", [])
                  if element.get("name") == "head" and element.get("parent") == "root")
    delta = 24.0 - anchor
    for element in data.get("elements", []):
        element["transform"][7] += delta
    breeze.write_text(json.dumps(data, indent=2) + "\n")

    # BoatModel.setupAnim at zero rowing time. The method updates X/Y while
    # retaining the layer's small Z tilt.
    paddle_x = (-math.pi / 3 + -math.pi / 12) / 2
    paddle_y = (-math.pi / 4) + (math.pi / 2) * ((math.sin(1.0) + 1.0) / 2.0)
    for path in sorted((root / "vehicles").glob("**/*boat/*.json")):
        data = json.loads(path.read_text())
        for element in data.get("elements", []):
            name = element.get("name")
            if name not in {"left_paddle", "right_paddle"}:
                continue
            pivot = element["pivot"]
            old = element["transform"]
            baseline = old[7] + pivot[1]
            pose = {"x": pivot[0], "y": pivot[1], "z": pivot[2],
                    "xRot": paddle_x,
                    "yRot": paddle_y if name == "left_paddle" else math.pi - paddle_y,
                    "zRot": element["part_rotation"][2]}
            baked = multiply(multiply(translation(0, baseline, 0),
                                      [[1, 0, 0, 0], [0, -1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]),
                             multiply(part_matrix(pose),
                                      [[1, 0, 0, 0], [0, -1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]))
            element["part_rotation"] = [pose["xRot"], pose["yRot"], pose["zRot"]]
            element["transform"] = [value for row in baked for value in row]
        path.write_text(json.dumps(data, indent=2) + "\n")
    print(overlay)
    print(projectile)
    print(crystal)
    print(breeze)


def apply_static_pose(entity, root):
    """Fill deterministic setupAnim defaults absent from older layer dumps."""
    rotations = {}
    if entity == "cave_spider":
        rotations = {
            "right_hind_leg": (0.0, math.pi / 4.0, -math.pi / 4.0),
            "left_hind_leg": (0.0, -math.pi / 4.0, math.pi / 4.0),
            "right_middle_hind_leg": (0.0, math.pi / 8.0, -0.58119464),
            "left_middle_hind_leg": (0.0, -math.pi / 8.0, 0.58119464),
            "right_middle_front_leg": (0.0, -math.pi / 8.0, -0.58119464),
            "left_middle_front_leg": (0.0, math.pi / 8.0, 0.58119464),
            "right_front_leg": (0.0, -math.pi / 4.0, -math.pi / 4.0),
            "left_front_leg": (0.0, math.pi / 4.0, math.pi / 4.0),
        }
    # Attack state is not persisted for zombies or skeletons. Their static
    # snapshot consequently retains the neutral layer pose; holding a weapon
    # alone must not be interpreted as an active attack animation.
    elif entity == "pillager":
        rotations = {
            "right_arm": (-1.20, -0.35, 0.0),
            "left_arm": (-1.20, 0.55, 0.0),
        }
    if not rotations:
        return

    def visit(part):
        for name, child in part.get("children", {}).items():
            if name in rotations:
                x, y, z = rotations[name]
                child.setdefault("partPose", {}).update({"xRot": x, "yRot": y, "zRot": z})
            visit(child)
    visit(root)


def asset_geometry_as_model(geometry):
    """Adapt asset-renderer's flat build-time bone table to the EMJ tree shape."""
    nodes = {}
    for name, bone in geometry.get("bones", {}).items():
        rotation = bone.get("rotation", [0.0, 0.0, 0.0])
        pivot = bone.get("pivot", [0.0, 0.0, 0.0])
        bone_scale = bone.get("scale", [1.0, 1.0, 1.0])
        if isinstance(bone_scale, (int, float)):
            bone_scale = [bone_scale, bone_scale, bone_scale]
        pose = {
            "x": float(pivot[0]), "y": float(pivot[1]), "z": float(pivot[2]),
            "xRot": math.radians(float(rotation[0])),
            "yRot": math.radians(float(rotation[1])),
            "zRot": math.radians(float(rotation[2])),
            "scale": [float(value) for value in bone_scale],
        }
        cubes = []
        for cube in bone.get("cubes", []):
            uv = cube.get("uv", [0, 0])
            cubes.append({
                "origin": cube.get("origin", [0, 0, 0]),
                "dimensions": cube.get("size", [0, 0, 0]),
                "texCoord": {"u": uv[0], "v": uv[1]},
                "grow": cube.get("grow", 0.0),
                "mirror": cube.get("mirror", False),
            })
        nodes[name] = {"partPose": pose, "cubes": cubes, "children": {}}

    root = {"children": {}}
    for name, bone in geometry.get("bones", {}).items():
        parent = bone.get("parent")
        if parent and parent in nodes:
            nodes[parent]["children"][name] = nodes[name]
        else:
            root["children"][name] = nodes[name]
    return {
        "mesh": {"root": root},
        "material": {
            "xTexSize": geometry.get("texture_size", [64, 32])[0],
            "yTexSize": geometry.get("texture_size", [64, 32])[1],
        },
    }


def raft_model(chest=False):
    """1.21.1 RaftModel/ChestRaftModel static layer in EMJ-compatible form."""
    children = {
        "bottom": {
            "partPose": {"x": 0.0, "y": -2.1, "z": 1.0, "xRot": 1.5708},
            "cubes": [
                {"origin": [-14.0, -11.0, -4.0], "dimensions": [28.0, 20.0, 4.0],
                 "texCoord": {"u": 0, "v": 0}},
                {"origin": [-14.0, -9.0, -8.0], "dimensions": [28.0, 16.0, 4.0],
                 "texCoord": {"u": 0, "v": 0}},
            ], "children": {}
        },
        "left_paddle": {
            "partPose": {"x": 3.0, "y": -4.0, "z": 9.0, "zRot": 0.19634955},
            "cubes": [
                {"origin": [-1.0, 0.0, -5.0], "dimensions": [2.0, 2.0, 18.0],
                 "texCoord": {"u": 0, "v": 24}},
                {"origin": [-1.001, -3.0, 8.0], "dimensions": [1.0, 6.0, 7.0],
                 "texCoord": {"u": 0, "v": 24}},
            ], "children": {}
        },
        "right_paddle": {
            "partPose": {"x": 3.0, "y": -4.0, "z": -9.0,
                         "yRot": math.pi, "zRot": 0.19634955},
            "cubes": [
                {"origin": [-1.0, 0.0, -5.0], "dimensions": [2.0, 2.0, 18.0],
                 "texCoord": {"u": 40, "v": 24}},
                {"origin": [0.001, -3.0, 8.0], "dimensions": [1.0, 6.0, 7.0],
                 "texCoord": {"u": 40, "v": 24}},
            ], "children": {}
        },
    }
    if chest:
        children.update({
            "chest_bottom": {
                "partPose": {"x": -2.0, "y": -10.1, "z": -6.0, "yRot": -math.pi / 2},
                "cubes": [{"origin": [0, 0, 0], "dimensions": [12, 8, 12],
                           "texCoord": {"u": 0, "v": 76}}], "children": {}
            },
            "chest_lid": {
                "partPose": {"x": -2.0, "y": -14.1, "z": -6.0, "yRot": -math.pi / 2},
                "cubes": [{"origin": [0, 0, 0], "dimensions": [12, 4, 12],
                           "texCoord": {"u": 0, "v": 59}}], "children": {}
            },
            "chest_lock": {
                "partPose": {"x": -1.0, "y": -11.1, "z": -1.0, "yRot": -math.pi / 2},
                "cubes": [{"origin": [0, 0, 0], "dimensions": [2, 4, 1],
                           "texCoord": {"u": 0, "v": 59}}], "children": {}
            },
        })
    return {
        "material": {"xTexSize": 128, "yTexSize": 128 if chest else 64},
        "mesh": {"root": {"children": children}}
    }


def convert_asset_renderer(manifest, output_dir):
    table = json.loads(manifest.read_text())
    geometries = table.get("geometries", table)
    output_dir.mkdir(parents=True, exist_ok=True)
    source_version = table.get("source_version", "unknown")
    for geometry_name, (entity, texture) in ASSET_RENDERER_MODELS.items():
        geometry = geometries.get(geometry_name)
        if geometry is None:
            print(f"warning: missing asset-renderer geometry {geometry_name}", file=sys.stderr)
            continue
        data = asset_geometry_as_model(geometry)
        converted = convert_data(
            data, entity, texture,
            f"Static vanilla {source_version} geometry extracted by asset-renderer (Apache-2.0); converted for ReBlueMap."
        )
        output = output_dir / f"{entity}.json"
        output.write_text(json.dumps(converted, indent=2) + "\n")
        print(output)
    for geometry_name, entity, texture in ASSET_RENDERER_VARIANTS:
        geometry = geometries.get(geometry_name)
        if geometry is None:
            print(f"warning: missing asset-renderer geometry {geometry_name}", file=sys.stderr)
            continue
        converted = convert_data(
            asset_geometry_as_model(geometry), entity, texture,
            f"Static vanilla {source_version} geometry extracted by asset-renderer (Apache-2.0); converted for ReBlueMap."
        )
        output = output_dir / f"{entity}.json"
        output.write_text(json.dumps(converted, indent=2) + "\n")
        print(output)
    layer_dir = output_dir / "layers"
    layer_dir.mkdir(parents=True, exist_ok=True)
    for geometry_name, (layer, texture) in ASSET_RENDERER_LAYERS.items():
        geometry = geometries.get(geometry_name)
        if geometry is None:
            print(f"warning: missing asset-renderer geometry {geometry_name}", file=sys.stderr)
            continue
        data = asset_geometry_as_model(geometry)
        converted = convert_data(
            data, layer, texture,
            f"Static vanilla {source_version} layer extracted by asset-renderer (Apache-2.0); converted for ReBlueMap."
        )
        output = layer_dir / f"{layer}.json"
        output.write_text(json.dumps(converted, indent=2) + "\n")
        print(output)


def neutralize_static_poses(root):
    """Remove guesses for transient attack poses from already generated catalogs.

    This migration is deliberately deterministic so checked-in catalogs and a
    fresh conversion receive the same neutral snapshot.
    """
    neutral_entities = {
        "skeleton", "stray", "bogged", "wither_skeleton", "zombie",
        "zombie_villager", "zombified_piglin", "husk", "drowned",
    }
    for entity in sorted(neutral_entities):
        path = root / f"{entity}.json"
        if not path.exists():
            continue
        data = json.loads(path.read_text())
        changed = False
        for element in data.get("elements", []):
            if element.get("name") not in {"right_arm", "left_arm"}:
                continue
            matrix = element.get("transform")
            if not matrix or len(matrix) != 16:
                continue
            sx = math.sqrt(matrix[0] ** 2 + matrix[4] ** 2 + matrix[8] ** 2)
            sy = math.sqrt(matrix[1] ** 2 + matrix[5] ** 2 + matrix[9] ** 2)
            sz = math.sqrt(matrix[2] ** 2 + matrix[6] ** 2 + matrix[10] ** 2)
            element["transform"] = [
                sx, 0.0, 0.0, matrix[3],
                0.0, sy, 0.0, matrix[7],
                0.0, 0.0, sz, matrix[11],
                0.0, 0.0, 0.0, 1.0,
            ]
            element["part_rotation"] = [0.0, 0.0, 0.0]
            changed = True
        if changed:
            path.write_text(json.dumps(data, indent=2) + "\n")
            print(path)

    # Inflated humanoid layers were formerly bottom-aligned independently.
    # Restore their shared vanilla 24-pixel model origin.
    for layer, offset in {"drowned_clothing": 0.25, "stray_clothing": 0.25,
                          "bogged_clothing": 0.2, "wither_armor": 0.5}.items():
        path = root / "layers" / f"{layer}.json"
        if not path.exists():
            continue
        data = json.loads(path.read_text())
        for element in data.get("elements", []):
            matrix = element.get("transform")
            if matrix and len(matrix) == 16:
                matrix[7] -= offset
        path.write_text(json.dumps(data, indent=2) + "\n")
        print(path)

    # Use a shared named bone to remove any remaining geometry-dependent
    # baseline difference (notably WitherBossModel's rotated inflated tail).
    for layer, base, anchor in (
            ("drowned_clothing", "drowned", "right_arm"),
            ("stray_clothing", "skeleton", "right_arm"),
            ("bogged_clothing", "bogged", "right_arm"),
            ("wither_armor", "wither", "shoulders")):
        layer_path = root / "layers" / f"{layer}.json"
        base_path = root / f"{base}.json"
        layer_data = json.loads(layer_path.read_text())
        base_data = json.loads(base_path.read_text())
        base_y = next(e["transform"][7] for e in base_data["elements"] if e.get("name") == anchor)
        layer_y = next(e["transform"][7] for e in layer_data["elements"] if e.get("name") == anchor)
        delta = layer_y - base_y
        for element in layer_data["elements"]:
            element["transform"][7] -= delta
        layer_path.write_text(json.dumps(layer_data, indent=2) + "\n")


def main():
    if len(sys.argv) == 3 and sys.argv[1] == "--source-rest-1.21.1":
        source_rest_1211(Path(sys.argv[2]))
        return
    if len(sys.argv) == 3 and sys.argv[1] == "--generate-special-models":
        generate_special_models(Path(sys.argv[2]))
        return
    if len(sys.argv) == 3 and sys.argv[1] == "--neutralize-static-poses":
        neutralize_static_poses(Path(sys.argv[2]))
        return
    if len(sys.argv) == 3 and sys.argv[1] == "--repair-generated":
        root = Path(sys.argv[2])
        for path in sorted(root.rglob("*.json")):
            if repair_generated_model(path): print(path)
        return
    if len(sys.argv) == 4 and sys.argv[1] == "--asset-renderer":
        convert_asset_renderer(Path(sys.argv[2]), Path(sys.argv[3]))
        return
    if len(sys.argv) not in (3, 4):
        raise SystemExit(
            "usage: convert_entity_model_json.py <source-dir> <output-dir> [entitystate-dir]\n"
            "   or: convert_entity_model_json.py --asset-renderer <entity_geometry.json> <output-dir>\n"
            "   or: convert_entity_model_json.py --repair-generated <generated-model-dir>"
            "\n   or: convert_entity_model_json.py --neutralize-static-poses <generated-model-dir>"
            "\n   or: convert_entity_model_json.py --generate-special-models <generated-model-dir>"
        )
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
    for source_spec, (model_path, texture) in STATIC_ENTITY_MODELS.items():
        source_name = source_spec.split("#", 1)[0]
        source = source_dir / source_name
        if not source.exists():
            print(f"warning: missing source {source}", file=sys.stderr)
            continue
        output = output_dir / f"{model_path}.json"
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(convert(source, model_path, texture), indent=2) + "\n")
        print(output)
    for chest in (False, True):
        model_path = "vehicles/chest_boat/bamboo" if chest else "vehicles/boat/bamboo"
        converted = convert_data(
            raft_model(chest), model_path, "entity/chest_boat/bamboo" if chest else "entity/boat/bamboo",
            "Static vanilla 1.21.1 RaftModel geometry from Mojang mappings; converted for ReBlueMap."
        )
        output = output_dir / f"{model_path}.json"
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(converted, indent=2) + "\n")
        print(output)


def source_rest_1211(root):
    """Idempotent 1.21.1 setupAnim(attack=0,time=0) corrections.

    Constants checked against official client 30c73b1, classes fut/fuh/fya.
    Never compute origins from bounding boxes: layers share source pivots.
    """
    fy = [[1, 0, 0, 0], [0, -1, 0, 0], [0, 0, 1, 0], [0, 0, 0, 1]]

    def set_pose(element, xyz, rotation, baseline=24):
        pose = dict(zip(('x', 'y', 'z', 'xRot', 'yRot', 'zRot'), [*xyz, *rotation]))
        m = multiply(multiply(translation(0, baseline, 0), fy), multiply(part_matrix(pose), fy))
        element['pivot'] = list(xyz)
        element['part_rotation'] = list(rotation)
        element['transform'] = [v for row in m for v in row]

    for name in ('zombie', 'husk', 'drowned', 'zombie_villager', 'zombified_piglin',
                 'layers/drowned_clothing'):
        path = root / (name + '.json')
        model = json.loads(path.read_text())
        for e in model['elements']:
            if e['name'] in ('right_arm', 'left_arm'):
                right = e['name'] == 'right_arm'
                # AnimationUtils.animateZombieArms(false,0,0): 80deg raised,
                # 0.1 yaw and 0.1 bob Z. The left/right arguments are swapped.
                set_pose(e, e['pivot'], [-math.pi / 2.25, -.1 if right else .1, .1 if right else -.1])
        path.write_text(json.dumps(model, indent=2) + '\n')

    for name in ('breeze', 'layers/breeze_wind'):
        path = root / (name + '.json')
        model = json.loads(path.read_text())
        for e in model['elements']:
            m = e['transform']
            if e['name'].startswith('rod_'):
                m[7] = 19.0  # body(0), rods(8), rod(-3): 24 - 5
            elif e['name'] in ('head', 'eyes'):
                m[7] = 19.75  # setupAnim sets head.y = 4 + cos(0)/4
            elif e['name'] == 'wind_bottom':
                m[3], m[7], m[11] = -.25, 0., 0.
            elif e['name'] == 'wind_mid':
                m[3], m[7], m[11] = -.25, 7., .8
            elif e['name'] == 'wind_top':
                m[3], m[7], m[11] = .35, 13., .8
        path.write_text(json.dumps(model, indent=2) + '\n')

    for name in ('wither', 'layers/wither_armor'):
        path = root / (name + '.json')
        model = json.loads(path.read_text())
        for e in model['elements']:
            xyz, rot = e['pivot'], e['part_rotation']
            if e['name'] == 'ribcage': rot = [.115 * math.pi, 0, 0]
            elif e['name'] == 'tail':
                xyz = [-2., 6.9 + 10 * math.cos(.115 * math.pi), -.5 + 10 * math.sin(.115 * math.pi)]
                rot = [.365 * math.pi, 0, 0]
            set_pose(e, xyz, rot)
        path.write_text(json.dumps(model, indent=2) + '\n')


if __name__ == "__main__":
    main()
