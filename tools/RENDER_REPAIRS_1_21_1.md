# Static rendering repairs — Minecraft 1.21.1

Source audit performed on 2026-09-06 against the official client, not against
the generated model JSON as a behavioral oracle:

- Client SHA-1: `30c73b1c5da787909b2f73340419fdf13b9def88`
- Official client mappings SHA-1: `2244b6f072256667bcd9a73df124d6c58de77992`
- Cached artifacts: `$GRADLE_USER_HOME/caches/rebluemap/vanilla-render/objects/`

The client and decompiled source are not redistributed. Method bodies were
checked using `javap -c -p` on the official client with these mappings:

| Behavior | Mapped class / obfuscated class | Relevant result |
| --- | --- | --- |
| Zombie rest arms | `AnimationUtils` / `fuh` | At attack=0, time=0, not aggressive: X=-pi/2.25, Y=±0.1, Z=±0.1. |
| Held item attachment | `ItemInHandLayer` / `goo` | Hand bone, Rx(-90), Ry(180), T(±1/16,1/8,-5/8), item display transform. |
| Slim skeleton arms | `SkeletonModel` / `fxf` | `translateToHand` adjusts arm.x by one model pixel, then restores it. |
| Mooshroom mushrooms | `MushroomCowMushroomLayer` / `goq` | Block models, not item models. Two back transforms, one head-bone transform. |
| Breeze body and wind | `BreezeModel` / `fut`, `BreezeRenderer` / `gjp` | Shared origin 24 model pixels; head.y=4.25 at time 0, rods at y=5; wind child offsets compose. Eyes are a separate layer. |
| Wither skin, scale and armor | `WitherBossRenderer` / `gnk`, `WitherBossModel` / `fya`, `WitherBoss` / `ciu` | Invul controls skin flashing and scale, health <= maxHealth/2 controls armor. Copy pose to inflated armor. |
| Arrows | `ArrowRenderer` / `gji` | Two opposite end quads and four rotated shaft quads; UV regions 0..0.5 / 0..0.3125; scale .05625. |
| Vindicator arms | `VindicatorRenderer` / `gnf`, `IllagerModel` / `fvy` | Crossed-arm child `left_shoulder` belongs to the crossed group, not the independent-arm group. |

Generated cuboid coordinates already include a Y reflection. Their bone
transform has the form `C * P * Fy`, where `C = T(0,24/16,0) * Fy` and `P` is
the source bone pose. An item or block is not a reflected cuboid. Its source
attachment transform must be followed by `Fy` **before** applying the baked
bone matrix. Fixing only the item center leaves its basis mirrored.

`TileModelView` transformations operate on existing vertices (reverse order of
PoseStack calls). Its range is mutable: every layer renderer can change it.
Record the start index and restore the whole entity range before applying
renderer scale. The equipment pass uses the same age/renderer scale.

## Reproduction and checks

```sh
python tools/convert_entity_model_json.py --source-rest-1.21.1 \
  core/src/main/resourceExtensions/assets/minecraft/models/entity/generated
python tools/create_render_regression_world.py ./test /tmp/NEW-EMPTY-PARENT/test
./gradlew :core:test :cli:test :cli:shadowJar
npm test --prefix common/webapp
npm run build --prefix common/webapp
```

The regression world generator refuses an existing destination. It copies
only two bounded windows plus their necessary neighbor chunks; it never edits
the input world. Export that fixture, not the complete save, for local checks.

The in-app browser can run `test/browser/render-repairs.html` through the Vite
development server. This runs the production lowres shaders in WebGL and checks:

1. Negative metadata heights survive a real Canvas round trip.
2. Loaded highres coverage discards lowres at near and far distances.
3. When highres is not loaded, the terrain still renders (detects shader failure).

Do not replace these checks with shader string matching alone. The local
showcase and negative-coordinate boundary were also visually inspected in the
in-app browser. These checks establish the targeted 1.21.1 fixes, not full
pixel parity across every Minecraft release.

The saved showcase wither has Health=100 and Invul=220. It should legitimately
show both the invulnerable skin and half-health armor; removing its armor
would be a regression. Exactly 50% is powered in the official source.
