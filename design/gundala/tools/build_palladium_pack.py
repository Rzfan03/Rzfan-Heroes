"""Build the Palladium addon pack for Rzfan's Heroes (Gundala) for MC 1.20.1.

Mirrors the layout of the author's RzfanUniverse pack:
  addonpacks/RzfanHeroes/
    pack.mcmeta, fabric.mod.json
    addon/rzfanheroes/items/*.json                  (palladium:armor items)
    addon/rzfanheroes/creative_mode_tabs/*.json
    assets/rzfanheroes/palladium/armor_renderers/*.json
    assets/rzfanheroes/palladium/render_layers/*.json   (skin_overlay, normal+slim)
    assets/rzfanheroes/palladium/energy_beams/*.json    (lightning beams)
    assets/rzfanheroes/textures/models/*.png            (cut from the skin)
    assets/rzfanheroes/textures/item/*.png              (item icons)
    assets/rzfanheroes/textures/icon/*.png              (power icon)
    assets/rzfanheroes/kubejs_scripts/gundala.js        (Daya economy)
    assets/rzfanheroes/lang/*.json
    data/rzfanheroes/tracked_scores.json                (rzfan_daya objective)
    data/rzfanheroes/palladium/powers/gundala.json

Costume textures are cut 1:1 from design/gundala/source-skin.png: base and
outer regions are composited per face, solidified (costume has no holes), then
placed into BOTH the base and outer regions of the 64x64 skin layout, exactly
like the Cyclops textures in RzfanUniverse. Slim variants repack the arm faces
to 3-wide boxes (depth stays 4, like the player slim model).

Run:  python3 design/gundala/tools/build_palladium_pack.py
"""
import json
import os
import shutil
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
SKIN_PATH = os.path.join(ROOT, 'design', 'gundala', 'source-skin.png')
WING_PATH = os.path.join(ROOT, 'design', 'gundala', 'source-wing.png')
INSTANCE = ('/home/void/.var/app/org.freesmlauncher.FreesmLauncher/data/'
            'FreesmLauncher/instances/Fabric 1.20.1/minecraft')
PACK = os.path.join(INSTANCE, 'addonpacks', 'RzfanHeroes')
NS = 'rzfanheroes'
RU_PACK = os.path.join(INSTANCE, 'addonpacks', 'RzfanUniverse')

# Player skin layout: key -> (base box (x,y,w,h,d), outer origin)
BOXES = {
    'head':  ((0, 0, 8, 8, 8),    (32, 0)),
    'body':  ((16, 16, 8, 12, 4), (16, 32)),
    'arm_r': ((40, 16, 4, 12, 4), (40, 32)),
    'arm_l': ((32, 48, 4, 12, 4), (48, 48)),
    'leg_r': ((0, 16, 4, 12, 4),  (0, 32)),
    'leg_l': ((16, 48, 4, 12, 4), (0, 48)),
}


def face_rects(x0, y0, w, h, d):
    return {
        'top':    (x0 + d,         y0,     w, d),
        'bottom': (x0 + d + w,     y0,     w, d),
        'right':  (x0,             y0 + d, d, h),
        'front':  (x0 + d,         y0 + d, w, h),
        'left':   (x0 + d + w,     y0 + d, d, h),
        'back':   (x0 + 2 * d + w, y0 + d, w, h),
    }


def solidify(face):
    """Grow opaque pixels over transparent texels (same fix as the NeoForge atlas)."""
    out = face.copy()
    px = out.load()
    w, h = out.size
    filled = [[False] * w for _ in range(h)]
    for j in range(h):
        for i in range(w):
            r, g, b, a = px[i, j]
            if a > 0:
                px[i, j] = (r, g, b, 255)
                filled[j][i] = True
    for _ in range(max(w, h) * 2):
        changed = False
        for j in range(h):
            for i in range(w):
                if filled[j][i]:
                    continue
                acc = [0, 0, 0]
                n = 0
                for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    ni, nj = i + di, j + dj
                    if 0 <= ni < w and 0 <= nj < h and filled[nj][ni]:
                        c = px[ni, nj]
                        acc[0] += c[0]
                        acc[1] += c[1]
                        acc[2] += c[2]
                        n += 1
                if n:
                    px[i, j] = (acc[0] // n, acc[1] // n, acc[2] // n, 255)
                    filled[j][i] = True
                    changed = True
        if not changed:
            break
    return out


def composite_faces(skin, key):
    (bx, by, w, h, d), (ox, oy) = BOXES[key]
    base = face_rects(bx, by, w, h, d)
    ovl = face_rects(ox, oy, w, h, d)
    out = {}
    for name, r in base.items():
        o = ovl[name]
        b_img = skin.crop((r[0], r[1], r[0] + r[2], r[1] + r[3]))
        o_img = skin.crop((o[0], o[1], o[0] + o[2], o[1] + o[3]))
        out[name] = solidify(Image.alpha_composite(b_img, o_img))
    return out


def paste_box(canvas, faces, origin, w, h, d, row_range=None, keep=('top', 'bottom', 'right', 'front', 'left', 'back')):
    rects = face_rects(origin[0], origin[1], w, h, d)
    for name, (x, y, fw, fh) in rects.items():
        if name not in keep:
            continue
        img = faces[name]
        if row_range is not None and name in ('right', 'front', 'left', 'back'):
            canvas.paste(img.crop((0, row_range[0], img.width, row_range[1])), (x, y + row_range[0]))
        else:
            canvas.paste(img, (x, y))


def slim_arm_faces(faces):
    """Repack wide (4-wide) arm faces into slim (3-wide, depth 4) faces."""
    return {
        'right': faces['right'],
        'left': faces['left'],
        'front': faces['front'].crop((0, 0, 3, faces['front'].height)),
        'back': faces['back'].crop((0, 0, 3, faces['back'].height)),
        'top': faces['top'].crop((0, 0, 3, faces['top'].height)),
        'bottom': faces['bottom'].crop((0, 0, 3, faces['bottom'].height)),
    }


def build_textures(skin, out_dir):
    os.makedirs(out_dir, exist_ok=True)
    comp = {key: composite_faces(skin, key) for key in BOXES}

    def blank():
        return Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def fill_pair(canvas, key, faces=None, slim=False, row_range=None, keep=None, only=None):
        (bx, by, w, h, d), (ox, oy) = BOXES[key]
        faces = faces or comp[key]
        keep = keep or ('top', 'bottom', 'right', 'front', 'left', 'back')
        if slim and key in ('arm_r', 'arm_l'):
            faces = slim_arm_faces(faces)
            w = 3
        if only != 'outer':
            paste_box(canvas, faces, (bx, by), w, h, d, row_range, keep)
        if only != 'base':
            paste_box(canvas, faces, (ox, oy), w, h, d, row_range, keep)

    # helmet: hat region only, like the Cyclops visor. Painting the base head
    # too stacks two shells (exact head + inflated hat) and reads as an
    # oversized helmet; the hat shell alone is the vanilla helmet fit.
    tex = blank()
    fill_pair(tex, 'head', only='outer')
    tex.save(os.path.join(out_dir, 'gundala_costume_helmet.png'))

    # chestplate: body + both arms (wide & slim)
    for suffix, slim in (('', False), ('_slim', True)):
        tex = blank()
        fill_pair(tex, 'body')
        fill_pair(tex, 'arm_r', slim=slim)
        fill_pair(tex, 'arm_l', slim=slim)
        tex.save(os.path.join(out_dir, f'gundala_costume_chest{suffix}.png'))

    # leggings: upper 8 rows of the leg side faces + top
    tex = blank()
    for key in ('leg_r', 'leg_l'):
        fill_pair(tex, key, row_range=(0, 8), keep=('top', 'right', 'front', 'left', 'back'))
    tex.save(os.path.join(out_dir, 'gundala_costume_legs.png'))

    # boots: lower 4 rows of the leg side faces + bottom
    tex = blank()
    for key in ('leg_r', 'leg_l'):
        fill_pair(tex, key, row_range=(8, 12), keep=('bottom', 'right', 'front', 'left', 'back'))
    tex.save(os.path.join(out_dir, 'gundala_costume_boots.png'))

    # vanilla armor texture replacement (transparent) -- copied from RzfanUniverse
    src_empty = os.path.join(RU_PACK, 'assets', 'ru', 'textures', 'models', 'empty.png')
    if os.path.exists(src_empty):
        shutil.copy(src_empty, os.path.join(out_dir, 'empty.png'))
    return comp


def build_icons(comp, item_dir, icon_dir):
    os.makedirs(item_dir, exist_ok=True)
    os.makedirs(icon_dir, exist_ok=True)

    def icon(img, name):
        canvas = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
        scale = min(16 / img.width, 16 / img.height)
        w = max(1, round(img.width * scale))
        h = max(1, round(img.height * scale))
        canvas.alpha_composite(img.resize((w, h), Image.NEAREST), ((16 - w) // 2, (16 - h) // 2))
        canvas.save(os.path.join(item_dir, name))

    def join_wide(a, b):
        out = Image.new('RGBA', (a.width + b.width, max(a.height, b.height)), (0, 0, 0, 0))
        out.alpha_composite(a, (0, 0))
        out.alpha_composite(b, (a.width, 0))
        return out

    icon(comp['head']['front'], 'gundala_helmet.png')
    icon(comp['body']['front'], 'gundala_chestplate.png')
    icon(join_wide(comp['leg_r']['front'].crop((0, 0, 4, 8)),
                   comp['leg_l']['front'].crop((0, 0, 4, 8))), 'gundala_leggings.png')
    icon(join_wide(comp['leg_r']['front'].crop((0, 8, 4, 12)),
                   comp['leg_l']['front'].crop((0, 8, 4, 12))), 'gundala_boots.png')

    wing = Image.open(WING_PATH).convert('RGBA')
    wing = wing.crop(wing.getbbox())
    scale = min(64 / wing.width, 64 / wing.height)
    w = max(1, round(wing.width * scale))
    h = max(1, round(wing.height * scale))
    canvas = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    canvas.alpha_composite(wing.resize((w, h), Image.LANCZOS), ((64 - w) // 2, (64 - h) // 2))
    canvas.save(os.path.join(icon_dir, 'gundala.png'))
    canvas.save(os.path.join(PACK, 'logo.png'))


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=4)
        f.write('\n')


FULL_SET_UNLOCK = [
    {"type": "palladium:item_in_slot", "item": {"item": f"{NS}:gundala_helmet"}, "slot": "head"},
    {"type": "palladium:item_in_slot", "item": {"item": f"{NS}:gundala_chestplate"}, "slot": "chest"},
    {"type": "palladium:item_in_slot", "item": {"item": f"{NS}:gundala_leggings"}, "slot": "legs"},
    {"type": "palladium:item_in_slot", "item": {"item": f"{NS}:gundala_boots"}, "slot": "feet"},
]


def ability_base(title, icon, bar_color='yellow', hidden=False, hidden_in_bar=False,
                 list_index=-1, description='null'):
    return {
        "icon": icon,
        "title": title,
        "bar_color": bar_color,
        "hidden": hidden,
        "hidden_in_bar": hidden_in_bar,
        "list_index": list_index,
        "gui_position": "null",
        "gui_frame_type": "task",
        "description": description,
    }


def build_pack():
    skin = Image.open(SKIN_PATH).convert('RGBA')
    models_dir = os.path.join(PACK, 'assets', NS, 'textures', 'models')
    item_dir = os.path.join(PACK, 'assets', NS, 'textures', 'item')
    icon_dir = os.path.join(PACK, 'assets', NS, 'textures', 'icon')
    comp = build_textures(skin, models_dir)
    build_icons(comp, item_dir, icon_dir)

    # ---- pack metadata
    write_json(os.path.join(PACK, 'pack.mcmeta'), {
        "pack": {
            "id": NS,
            "pack_format": 15,
            "description": "Rzfan's Heroes - Gundala (Palladium addon)",
            "version": "1.0.0",
        },
        "dependencies": {"common": {}, "fabric": {}, "forge": {}},
    })
    write_json(os.path.join(PACK, 'fabric.mod.json'), {
        "schemaVersion": 1,
        "authors": ["rzfan03"],
        "environment": "*",
        "id": NS,
        "version": "1.0.0",
        "name": "rzfan-heroes",
        "description": "Rzfan's Heroes - Gundala (Palladium addon)",
        "icon": "logo.png",
        "license": "All rights reserved",
    })
    with open(os.path.join(PACK, '.palladiumignore'), 'w', encoding='utf-8') as f:
        f.write('.github\n.palladiumignore\n')

    # ---- creative tab
    write_json(os.path.join(PACK, 'addon', NS, 'creative_mode_tabs', 'rzfan_heroes.json'), {
        "icon": f"{NS}:gundala_helmet",
        "title": f"itemGroup.{NS}.rzfan_heroes",
        "items": [],
    })

    # ---- items (iron tier, exactly like the working Cyclops set)
    for piece, slot in (('gundala_helmet', 'helmet'), ('gundala_chestplate', 'chestplate'),
                        ('gundala_leggings', 'leggings'), ('gundala_boots', 'boots')):
        write_json(os.path.join(PACK, 'addon', NS, 'items', f'{piece}.json'), {
            "type": "palladium:armor",
            "slot": slot,
            "armor_material": "minecraft:iron",
            "max_stack_size": 1,
            "creative_mode_tab": f"{NS}:rzfan_heroes",
        })
        write_json(os.path.join(PACK, 'assets', NS, 'models', 'item', f'{piece}.json'), {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"{NS}:item/{piece}"},
        })

    # ---- armor renderers + render layers (costume)
    renderers = {
        'gundala_helmet': 'gundala_costume_helmet',
        'gundala_chestplate': 'gundala_costume_chest',
        'gundala_leggings': 'gundala_costume_legs',
        'gundala_boots': 'gundala_costume_boots',
    }
    for item, layer in renderers.items():
        renderer = {
            "model_type": "minecraft:player",
            "model_layers": {"normal": "minecraft:player", "slim": "minecraft:player_slim"},
            "textures": f"{NS}:textures/models/empty.png",
            "render_layers": [f"{NS}:{layer}"],
        }
        if item == 'gundala_helmet':
            # The costume lives only in the hat region, so the wearer's own
            # skin hat must not poke out around it.
            renderer["hide_second_layer"] = [{"type": "palladium:true"}]
        write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'armor_renderers', f'{item}.json'),
                   renderer)

    def skin_layer(texture):
        return {"type": "palladium:skin_overlay", "render_type": "solid", "texture": texture}

    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'render_layers',
                            'gundala_costume_helmet.json'),
               skin_layer(f"{NS}:textures/models/gundala_costume_helmet.png"))
    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'render_layers',
                            'gundala_costume_chest.json'),
               skin_layer({
                   "normal": f"{NS}:textures/models/gundala_costume_chest.png",
                   "slim": f"{NS}:textures/models/gundala_costume_chest_slim.png",
               }))
    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'render_layers',
                            'gundala_costume_legs.json'),
               skin_layer(f"{NS}:textures/models/gundala_costume_legs.png"))
    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'render_layers',
                            'gundala_costume_boots.json'),
               skin_layer(f"{NS}:textures/models/gundala_costume_boots.png"))

    # ---- energy beams (lightning)
    def beam(body_part, size):
        return [{
            "type": "palladium:lightning",
            "body_part": body_part,
            "glow_color": "#FFDD44",
            "core_color": "#FFF6C0",
            "rainbow": False,
            "glow_opacity": 1,
            "core_opacity": 1,
            "bloom": 2,
            "size": size,
            "segments": 12,
            "frequency": 2.0,
            "spread": 0.6,
            "normal_transparency": False,
            "rotation": 0,
            "rotation_speed": 0,
            "visibility": {"first_person": True, "third_person": True},
            "offset": {
                "first_person": ["0.0", "0.0", "-4"],
                "third_person": ["0.0", "0.0", "-4"],
            },
        }]

    beams_dir = os.path.join(PACK, 'assets', NS, 'palladium', 'energy_beams')
    write_json(os.path.join(beams_dir, 'gundala_fist.json'), beam('right_arm', [2.5, 0.7]))
    write_json(os.path.join(beams_dir, 'gundala_hands_right.json'), beam('right_arm', [4.0, 1.0]))
    write_json(os.path.join(beams_dir, 'gundala_hands_left.json'), beam('left_arm', [4.0, 1.0]))

    # ---- tracked score + power
    write_json(os.path.join(PACK, 'data', NS, 'tracked_scores.json'), {
        "objectives": ["rzfan_daya"],
    })

    def daya_gate(min_score):
        # The JSON key is `objective_name` (the wiki says `objective`).
        return {
            "type": "palladium:objective_score",
            "objective_name": "rzfan_daya",
            "min_score": min_score,
        }

    def spend_ability(name, cost, source_ability):
        ab = ability_base('null', 'minecraft:lightning_rod', bar_color='light_gray',
                          hidden=True, hidden_in_bar=True)
        ab["type"] = "palladium:command"
        ab["first_tick_commands"] = [f"scoreboard players remove @s rzfan_daya {cost}"]
        ab["commands"] = []
        ab["last_tick_commands"] = []
        ab["conditions"] = {
            "enabling": [{"type": "palladium:ability_first_tick", "ability_id": source_ability}],
            "unlocking": FULL_SET_UNLOCK,
        }
        return name, ab

    def beam_ability(title, icon, beam_id, damage, max_distance, enabling, description):
        ab = ability_base(title, icon, description=description)
        ab["type"] = "palladium:energy_beam"
        ab["energy_beam"] = f"{NS}:{beam_id}"
        ab["damage_type"] = "minecraft:lightning_bolt"
        ab["damage"] = damage
        ab["max_distance"] = max_distance
        ab["speed"] = 0
        ab["set_on_fire_seconds"] = 0.0
        ab["cause_fire"] = False
        ab["smelt_blocks"] = False
        ab["commands_on_block_hit"] = []
        ab["commands_on_entity_hit"] = []
        ab["conditions"] = {"enabling": enabling, "unlocking": FULL_SET_UNLOCK}
        return ab

    abilities = {}

    # Serapan Petir: lightning immunity while suited (Daya gain is in the KubeJS script)
    ab = ability_base('null', 'minecraft:lightning_rod', bar_color='light_gray',
                      hidden=True, hidden_in_bar=True)
    ab["type"] = "palladium:damage_immunity"
    # TagKeyListProperty parses plain ids -- a leading '#' is a command-syntax
    # convention and makes the whole power fail to load.
    ab["damage_sources"] = ["minecraft:is_lightning"]
    ab["conditions"] = {"enabling": [], "unlocking": FULL_SET_UNLOCK}
    abilities["serapan_petir"] = ab

    abilities["lightning_fist"] = beam_ability(
        "Lightning Fist", "minecraft:lightning_rod", "gundala_fist", 10, 4.5,
        [
            {"type": "palladium:activation", "cooldown": 20, "ticks": 8,
             "key_type": "key_bind", "needs_empty_hand": False,
             "allow_scrolling_when_crouching": True},
            daya_gate(15),
        ],
        "One-handed lightning punch. Needs 15 Daya.",
    )
    abilities["sambaran_dua_tangan_right"] = beam_ability(
        "Sambaran Dua Tangan", "minecraft:lightning_rod", "gundala_hands_right", 9, 13,
        [
            {"type": "palladium:held", "cooldown": 160, "key_type": "key_bind",
             "needs_empty_hand": True},
            daya_gate(30),
        ],
        "Two-handed lightning barrage. Needs 30 Daya and an empty main hand.",
    )
    abilities["sambaran_dua_tangan_left"] = beam_ability(
        "Sambaran Dua Tangan", "minecraft:lightning_rod", "gundala_hands_left", 9, 13,
        [
            {"type": "palladium:held", "cooldown": 160, "key_type": "key_bind",
             "needs_empty_hand": True},
            daya_gate(30),
        ],
        "Two-handed lightning barrage. Needs 30 Daya and an empty main hand.",
    )

    ab = ability_base("Sambaran Badai", "minecraft:lightning_rod",
                      description="Lightning strikes every entity around you. Needs 40 Daya.")
    ab["type"] = "palladium:command"
    ab["first_tick_commands"] = [
        "execute as @e[distance=1..7,type=!minecraft:player,type=!minecraft:item,"
        "type=!minecraft:experience_orb,type=!minecraft:arrow,type=!minecraft:spectral_arrow,"
        "type=!minecraft:trident,type=!minecraft:firework_rocket] at @s "
        "run summon minecraft:lightning_bolt ~ ~ ~"
    ]
    ab["commands"] = []
    ab["last_tick_commands"] = []
    ab["conditions"] = {
        "enabling": [
            {"type": "palladium:activation", "cooldown": 200, "ticks": 1,
             "key_type": "key_bind", "needs_empty_hand": False,
             "allow_scrolling_when_crouching": True},
            daya_gate(40),
        ],
        "unlocking": FULL_SET_UNLOCK,
    }
    abilities["sambaran_badai"] = ab

    for name, ab in (
        spend_ability("fist_spend", 15, "lightning_fist"),
        spend_ability("hands_spend", 30, "sambaran_dua_tangan_right"),
        spend_ability("storm_spend", 40, "sambaran_badai"),
    ):
        abilities[name] = ab

    write_json(os.path.join(PACK, 'data', NS, 'palladium', 'powers', 'gundala.json'), {
        "name": "gundala",
        "persistent_data": True,
        "background": "minecraft:textures/block/white_wool.png",
        "icon": f"{NS}:textures/icon/gundala.png",
        "gui_display_type": "tree",
        "abilities": abilities,
    })

    # ---- KubeJS Daya economy (the only Daya source in the port)
    script_dir = os.path.join(PACK, 'assets', NS, 'kubejs_scripts')
    os.makedirs(script_dir, exist_ok=True)
    shutil.copyfile(os.path.join(HERE, '..', 'palladium', 'gundala.js'),
                    os.path.join(script_dir, 'gundala.js'))

    # ---- lang
    write_json(os.path.join(PACK, 'assets', NS, 'lang', 'en_us.json'), {
        f"pack.{NS}.name": "rzfan-heroes",
        f"itemGroup.{NS}.rzfan_heroes": "Rzfan's Heroes",
        f"item.{NS}.gundala_helmet": "Gundala Helmet",
        f"item.{NS}.gundala_chestplate": "Gundala Chestplate",
        f"item.{NS}.gundala_leggings": "Gundala Leggings",
        f"item.{NS}.gundala_boots": "Gundala Boots",
    })

    print('palladium pack written to', PACK)


if __name__ == '__main__':
    build_pack()
