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
    assets/rzfanheroes/lang/*.json
    data/rzfanheroes/palladium/powers/gundala.json

Costume textures are copied texel-for-texel from the user's Blockbench skin
(design/gundala/source-skin.png = gundala-costum.png): every base cube and its
Layer cube keep their own UV region in the 64x64 layout -- Head/Hat Layer,
Body/Body Layer, Right/Left Arm(+Layer), Right/Left Leg(+Layer) -- exactly as
authored. Nothing is composited, solidified or redrawn. Slim variants only
repack the arm faces to 3-wide boxes (depth stays 4, like the player slim
model), which a slim player model requires.

The costume textures are the armor renderers' textures, drawn on the armor
model (a separate instance from the player model). Helmet/leggings/boots set
hide_second_layer: Palladium hides the wearer's own skin overlay parts for
worn slots only (helmet -> hat, leggings/boots -> pants), while the suit's
hat stays visible on the armor model. Removing a piece brings that slot's
player skin layer back. The chestplate is the exception: vanilla's
setPartVisibility leaves jacket/sleeves disabled on the armor model, and on
the player model their visibility follows the wearer's skin metadata, so its
armor texture base regions carry the layer art (always visible) and a backed
skin_overlay adds the inflated jacket/sleeves whenever the wearer's skin
has those layers enabled.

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


def exact_faces(skin, key, outer=False):
    """One Blockbench cube's faces, texel-for-texel from its own UV region."""
    (bx, by, w, h, d), (ox, oy) = BOXES[key]
    x0, y0 = (ox, oy) if outer else (bx, by)
    out = {}
    for name, (x, y, fw, fh) in face_rects(x0, y0, w, h, d).items():
        out[name] = skin.crop((x, y, x + fw, y + fh))
    return out


def preview_faces(skin, key):
    """Base cube under its Layer cube, as Blockbench renders it (icons only)."""
    base = exact_faces(skin, key, outer=False)
    ovl = exact_faces(skin, key, outer=True)
    return {name: Image.alpha_composite(base[name], ovl[name]) for name in base}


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
    comp = {key: preview_faces(skin, key) for key in BOXES}

    def blank():
        return Image.new('RGBA', (64, 64), (0, 0, 0, 0))

    def fill_exact(canvas, key, slim=False, row_range=None, keep=None, carry_base=False):
        # Base cube into its own UV region, Layer cube into its own UV
        # region, texel-for-texel exactly as authored in Blockbench. With
        # carry_base, the base region instead carries base-under-layer (what
        # Blockbench renders): used by the chestplate, whose jacket/sleeve
        # parts cannot be relied on -- vanilla disables them on the armor
        # model, and on the player model their visibility comes from the
        # wearer's skin metadata.
        (bx, by, w, h, d), (ox, oy) = BOXES[key]
        keep = keep or ('top', 'bottom', 'right', 'front', 'left', 'back')
        base_faces = exact_faces(skin, key, outer=False)
        layer_faces = exact_faces(skin, key, outer=True)
        fw = w
        if slim and key in ('arm_r', 'arm_l'):
            base_faces = slim_arm_faces(base_faces)
            layer_faces = slim_arm_faces(layer_faces)
            fw = 3
        if carry_base:
            base_faces = {name: Image.alpha_composite(base_faces[name], layer_faces[name])
                          for name in base_faces}
        paste_box(canvas, base_faces, (bx, by), fw, h, d, row_range, keep)
        paste_box(canvas, layer_faces, (ox, oy), fw, h, d, row_range, keep)

    # helmet: Head + Hat Layer, exactly as authored in Blockbench
    tex = blank()
    fill_exact(tex, 'head')
    tex.save(os.path.join(out_dir, 'gundala_costume_helmet.png'))

    # chestplate: Body(+Layer) + Right/Left Arm(+Layer), wide & slim; the
    # base regions carry the layer art (see fill_exact carry_base)
    for suffix, slim in (('', False), ('_slim', True)):
        tex = blank()
        fill_exact(tex, 'body', carry_base=True)
        fill_exact(tex, 'arm_r', slim=slim, carry_base=True)
        fill_exact(tex, 'arm_l', slim=slim, carry_base=True)
        tex.save(os.path.join(out_dir, f'gundala_costume_chest{suffix}.png'))

    # chest overlay (jacket + sleeves) for the skin_overlay render layer:
    # backed layer shells only (base texel under transparent layer texels),
    # base regions transparent. Renders the inflated jacket/sleeves whenever
    # the wearer's skin has those layers enabled.
    for suffix, slim in (('', False), ('_slim', True)):
        tex = blank()
        for key in ('body', 'arm_r', 'arm_l'):
            (bx, by, w, h, d), (ox, oy) = BOXES[key]
            base_faces = exact_faces(skin, key, outer=False)
            layer_faces = exact_faces(skin, key, outer=True)
            fw = w
            if slim and key in ('arm_r', 'arm_l'):
                base_faces = slim_arm_faces(base_faces)
                layer_faces = slim_arm_faces(layer_faces)
                fw = 3
            backed = {name: Image.alpha_composite(base_faces[name], layer_faces[name])
                      for name in base_faces}
            paste_box(tex, backed, (ox, oy), fw, h, d)
        tex.save(os.path.join(out_dir, f'gundala_costume_chest_overlay{suffix}.png'))

    # leggings: upper 8 rows of Right/Left Leg(+Layer) side faces + top
    tex = blank()
    for key in ('leg_r', 'leg_l'):
        fill_exact(tex, key, row_range=(0, 8), keep=('top', 'right', 'front', 'left', 'back'))
    tex.save(os.path.join(out_dir, 'gundala_costume_legs.png'))

    # boots: lower 4 rows (foot) of Right/Left Leg(+Layer) side faces + bottom
    tex = blank()
    for key in ('leg_r', 'leg_l'):
        fill_exact(tex, key, row_range=(8, 12), keep=('bottom', 'right', 'front', 'left', 'back'))
    tex.save(os.path.join(out_dir, 'gundala_costume_boots.png'))

    # (No forced player skin: per-slot hide_second_layer on the armor
    # renderers handles the wearer's own skin layers.)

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

    # ---- armor renderers: the costume IS the armor texture, drawn on the
    # armor model (a separate instance from the player model). hide_second_
    # layer hides only the wearer's own skin overlay parts, per worn slot
    # (head -> hat, chest -> jacket/sleeves, legs/feet -> pants); the suit's
    # second layers stay visible because they render on the armor model.
    # Piece removed -> that slot's player skin layer shows again.
    armor_textures = {
        'gundala_helmet': f"{NS}:textures/models/gundala_costume_helmet.png",
        'gundala_chestplate': {
            "normal": f"{NS}:textures/models/gundala_costume_chest.png",
            "slim": f"{NS}:textures/models/gundala_costume_chest_slim.png",
        },
        'gundala_leggings': f"{NS}:textures/models/gundala_costume_legs.png",
        'gundala_boots': f"{NS}:textures/models/gundala_costume_boots.png",
    }
    for item, texture in armor_textures.items():
        renderer = {
            "model_type": "minecraft:player",
            "model_layers": {"normal": "minecraft:player", "slim": "minecraft:player_slim"},
            "textures": texture,
        }
        if item == 'gundala_chestplate':
            # Jacket/sleeves: vanilla setPartVisibility leaves them disabled
            # on the armor model, and on the player model their visibility
            # follows the wearer's skin metadata. The armor texture's base
            # regions carry the layer art (always visible), and this backed
            # skin_overlay adds the inflated shells whenever the wearer's
            # skin has jacket/sleeves enabled. No hide_second_layer here:
            # the backed shells cover the wearer's jacket/sleeves.
            renderer["render_layers"] = [f"{NS}:gundala_costume_chest_overlay"]
        else:
            renderer["hide_second_layer"] = [{"type": "palladium:true"}]
        write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'armor_renderers', f'{item}.json'),
                   renderer)

    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'render_layers',
                            'gundala_costume_chest_overlay.json'), {
        "type": "palladium:skin_overlay",
        "render_type": "solid",
        "texture": {
            "normal": f"{NS}:textures/models/gundala_costume_chest_overlay.png",
            "slim": f"{NS}:textures/models/gundala_costume_chest_overlay_slim.png",
        },
    })

    # (No skin_overlay render layers: the costume textures are the armor
    # textures above, drawn on the armor model.)

    # ---- energy beams (lightning)
    def beam(body_part, size):
        return [{
            "type": "palladium:lightning",
            "body_part": body_part,
            "glow_color": "#3399FF",
            "core_color": "#DFF2FF",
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

    # Blue strike sparks (palladium:particles emitter, all body parts)
    def spark_emitter(body_part, amount, offset, offset_random):
        return {
            "body_part": body_part,
            "amount": amount,
            "offset": offset,
            "offset_random": offset_random,
            "motion": [0, -0.5, 0],
            "motion_random": [2.5, 2.5, 2.5],
            "visible_in_first_person": True,
        }

    write_json(os.path.join(PACK, 'assets', NS, 'palladium', 'particle_emitters',
                            'gundala_spark.json'), [
        spark_emitter('head', 2, [0, 4, 0], [3, 3, 3]),
        spark_emitter('body', 3, [0, 6, 0], [5, 11, 5]),
        spark_emitter('right_arm', 1, [0, 0, 0], [3, 6, 3]),
        spark_emitter('left_arm', 1, [0, 0, 0], [3, 6, 3]),
        spark_emitter('right_leg', 1, [0, -4, 0], [3, 6, 3]),
        spark_emitter('left_leg', 1, [0, -4, 0], [3, 6, 3]),
    ])
    write_json(os.path.join(beams_dir, 'gundala_hands_left.json'), beam('left_arm', [4.0, 1.0]))

    # ---- power (no Daya resource: skills are gated only by the full-set
    # unlock and their own cooldowns)

    def beam_ability(title, icon, beam_id, damage, max_distance, enabling, description,
                     list_index=-1):
        ab = ability_base(title, icon, description=description, list_index=list_index)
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

    # Master toggle: every power below is gated on this being enabled, so
    # pressing its key (bind to R) brings the power list up and makes the
    # skills usable, pressing again removes them.
    ab = ability_base("Gundala Mode", "minecraft:lightning_rod", bar_color='yellow',
                      list_index=0,
                      description="Press R to toggle Gundala powers on/off.")
    ab["type"] = "palladium:dummy"
    ab["conditions"] = {
        "enabling": [{"type": "palladium:toggle", "cooldown": 0, "key_type": "key_bind",
                      "needs_empty_hand": False, "allow_scrolling_when_crouching": True}],
        "unlocking": FULL_SET_UNLOCK,
    }
    abilities["gundala_toggle"] = ab

    TOGGLE_ON = {"type": "palladium:ability_enabled", "ability": "gundala_toggle"}

    # Serapan Petir: lightning immunity while suited and toggled on
    ab = ability_base('null', 'minecraft:lightning_rod', bar_color='light_gray',
                      hidden=True, hidden_in_bar=True)
    ab["type"] = "palladium:damage_immunity"
    # TagKeyListProperty parses plain ids -- a leading '#' is a command-syntax
    # convention and makes the whole power fail to load.
    ab["damage_sources"] = ["minecraft:is_lightning"]
    ab["conditions"] = {"enabling": [TOGGLE_ON], "unlocking": FULL_SET_UNLOCK}
    abilities["serapan_petir"] = ab

    # Blue sparks while burning right after a strike (a lightning hit sets
    # the wearer on fire; Palladium-native particles, no script).
    ab = ability_base('null', 'minecraft:lightning_rod', bar_color='light_gray',
                      hidden=True, hidden_in_bar=True)
    ab["type"] = "palladium:particles"
    ab["emitter"] = [f"{NS}:gundala_spark"]
    ab["particle_type"] = "minecraft:dust"
    ab["options"] = "0.35 0.65 1.0 1.4"
    ab["conditions"] = {"enabling": [{"type": "palladium:is_on_fire"}, TOGGLE_ON],
                        "unlocking": FULL_SET_UNLOCK}
    abilities["gundala_spark"] = ab

    # (No skin_change ability: per-slot hide_second_layer on the armor
    # renderers hides the wearer's own skin layers for worn slots only --
    # helmet off shows the player's hair again, leggings off shows the
    # player's pants again, while the suit's layers render on the armor
    # model and stay visible.)

    abilities["lightning_fist"] = beam_ability(
        "Lightning Fist", "minecraft:lightning_rod", "gundala_fist", 10, 4.5,
        [
            {"type": "palladium:activation", "cooldown": 20, "ticks": 8,
             "key_type": "key_bind", "needs_empty_hand": False,
             "allow_scrolling_when_crouching": True},
            TOGGLE_ON,
        ],
        "One-handed lightning punch.",
        list_index=1,
    )
    abilities["sambaran_dua_tangan_right"] = beam_ability(
        "Sambaran Dua Tangan", "minecraft:lightning_rod", "gundala_hands_right", 9, 13,
        [
            {"type": "palladium:held", "cooldown": 160, "key_type": "key_bind",
             "needs_empty_hand": True},
            TOGGLE_ON,
        ],
        "Two-handed lightning barrage. Needs an empty main hand.",
        list_index=2,
    )
    abilities["sambaran_dua_tangan_left"] = beam_ability(
        "Sambaran Dua Tangan", "minecraft:lightning_rod", "gundala_hands_left", 9, 13,
        [
            {"type": "palladium:held", "cooldown": 160, "key_type": "key_bind",
             "needs_empty_hand": True},
            TOGGLE_ON,
        ],
        "Two-handed lightning barrage. Needs an empty main hand.",
        list_index=3,
    )

    ab = ability_base("Sambaran Badai", "minecraft:lightning_rod", list_index=4,
                      description="Lightning strikes every entity around you.")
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
            TOGGLE_ON,
        ],
        "unlocking": FULL_SET_UNLOCK,
    }
    abilities["sambaran_badai"] = ab

    write_json(os.path.join(PACK, 'data', NS, 'palladium', 'powers', 'gundala.json'), {
        "name": "gundala",
        "persistent_data": True,
        "background": "minecraft:textures/block/white_wool.png",
        "icon": f"{NS}:textures/icon/gundala.png",
        "gui_display_type": "tree",
        "abilities": abilities,
    })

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
