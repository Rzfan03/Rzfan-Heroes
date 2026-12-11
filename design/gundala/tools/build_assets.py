"""Generate all Gundala art assets for Rzfan's Heroes.

Run:  python3 design/gundala/tools/build_assets.py
Pure image processing -- no Gradle, no Minecraft build.

Outputs
  src/main/resources/assets/rzfanheroes/textures/models/armor/gundala_layer_{1,2}.png
  src/main/resources/assets/rzfanheroes/models/item/gundala_*.json   (real 3D models)
  src/main/resources/assets/rzfanheroes/textures/item/*.png
  src/main/resources/assets/rzfanheroes/textures/gui/*.png
"""
import json
import math
import os
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'rzfanheroes')
SKIN_PATH = os.path.join(ROOT, 'design', 'gundala', 'source-skin.png')

# ---------------------------------------------------------------- skin boxes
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


def composite_box(skin, key):
    (bx, by, w, h, d), (ox, oy) = BOXES[key]
    base = face_rects(bx, by, w, h, d)
    ovl = face_rects(ox, oy, w, h, d)
    out = {}
    for name, r in base.items():
        o = ovl[name]
        b_img = skin.crop((r[0], r[1], r[0] + r[2], r[1] + r[3]))
        o_img = skin.crop((o[0], o[1], o[0] + o[2], o[1] + o[3]))
        out[name] = Image.alpha_composite(b_img, o_img)
    return out


# ------------------------------------------------------------- armor atlases
# Vanilla armor layer 1 layout (64x32): head @0,0 / leg @0,16 / body @16,16 / arm @40,16
ATLAS_ORIGINS = {
    'head':  (0, 0, 8, 8, 8),
    'leg_r': (0, 16, 4, 12, 4),
    'body':  (16, 16, 8, 12, 4),
    'arm_r': (40, 16, 4, 12, 4),
}


def build_atlas(skin):
    atlas = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    for key, (x0, y0, w, h, d) in ATLAS_ORIGINS.items():
        faces = composite_box(skin, key)
        rects = face_rects(x0, y0, w, h, d)
        for name, rect in rects.items():
            atlas.alpha_composite(faces[name], (rect[0], rect[1]))
    return atlas


def lift(img, gamma=0.72, sat=1.18, gain=1.14):
    """Contrast lift used only by the 3D item icons.

    The suit is very dark maroon; without a lift the inventory icon reads as a
    black blob. The worn armor keeps the untouched atlas.
    """
    px = img.load()
    out = Image.new('RGBA', img.size, (0, 0, 0, 0))
    o = out.load()
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            r = 255 * ((r / 255) ** gamma) * gain
            g = 255 * ((g / 255) ** gamma) * gain
            b = 255 * ((b / 255) ** gamma) * gain
            m = (r + g + b) / 3
            r = m + (r - m) * sat
            g = m + (g - m) * sat
            b = m + (b - m) * sat
            o[x, y] = (max(0, min(255, int(r))), max(0, min(255, int(g))),
                       max(0, min(255, int(b))), a)
    return out


# ------------------------------------------------------------ 3D item models
ATLAS_FACES = {}
for _key, (_x0, _y0, _w, _h, _d) in ATLAS_ORIGINS.items():
    ATLAS_FACES[_key] = face_rects(_x0, _y0, _w, _h, _d)

MODEL_FACES = {
    'front': 'north',
    'back': 'south',
    'left': 'east',
    'right': 'west',
    'top': 'up',
    'bottom': 'down',
}


def element(frm, to, part, uv_scale=1.0, uv_offset=(0, 0)):
    """Build a model element using the atlas UV rects of `part`."""
    faces = {}
    for skin_face, model_face in MODEL_FACES.items():
        x, y, w, h = ATLAS_FACES[part][skin_face]
        u1 = x * uv_scale + uv_offset[0]
        v1 = y * uv_scale + uv_offset[1]
        u2 = (x + w) * uv_scale + uv_offset[0]
        v2 = (y + h) * uv_scale + uv_offset[1]
        faces[model_face] = {
            'uv': [round(u1, 2), round(v1, 2), round(u2, 2), round(v2, 2)],
            'texture': '#atlas',
        }
    return {'from': frm, 'to': to, 'faces': faces}


def accent(frm, to, color_uv):
    """Box painted with a flat accent colour sampled from the extra texture."""
    faces = {}
    for model_face in MODEL_FACES.values():
        faces[model_face] = {'uv': list(color_uv), 'texture': '#accent'}
    return {'from': frm, 'to': to, 'faces': faces}


DISPLAY = {
    'gui': {'rotation': [12, -28, 0], 'translation': [0, 0.5, 0], 'scale': [0.95, 0.95, 0.95]},
    'ground': {'rotation': [0, 0, 0], 'translation': [0, 1.5, 0], 'scale': [0.45, 0.45, 0.45]},
    'fixed': {'rotation': [0, -180, 0], 'translation': [0, 0, 0], 'scale': [0.85, 0.85, 0.85]},
    'thirdperson_righthand': {'rotation': [0, -90, 0], 'translation': [0, 5, 4], 'scale': [0.42, 0.42, 0.42]},
    'thirdperson_lefthand': {'rotation': [0, 90, 0], 'translation': [0, 5, 4], 'scale': [0.42, 0.42, 0.42]},
    'firstperson_righthand': {'rotation': [0, -90, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.38, 0.38, 0.38]},
    'firstperson_lefthand': {'rotation': [0, 90, 0], 'translation': [1.13, 3.2, 1.13], 'scale': [0.38, 0.38, 0.38]},
}

# accent swatches in gundala_extra.png (16x16)
ACCENT_HORN = (0, 0, 8, 8)
ACCENT_GOLD = (8, 0, 16, 8)
ACCENT_SEAM = (16, 0, 24, 8)


def model(name, elements, display=None):
    return {
        'credit': "Rzfan's Heroes - Gundala armor",
        'texture_size': [64, 32],
        'textures': {
            'atlas': 'rzfanheroes:models/armor/gundala_item',
            'accent': 'rzfanheroes:models/armor/gundala_extra',
            'particle': 'rzfanheroes:models/armor/gundala_item',
        },
        'elements': elements,
        'display': display or DISPLAY,
    }


def armor_models():
    models = {}

    # helmet: cube + golden visor + two swept horns
    helmet = [element([4, 0, 4], [12, 8, 12], 'head')]
    helmet.append(accent([4.5, 4.2, 3.4], [11.5, 6.2, 4.0], ACCENT_GOLD))
    for x1, x2 in ((2.6, 4.0), (12.0, 13.4)):
        helmet.append(accent([x1, 6.6, 6.4], [x2, 7.4, 7.2], ACCENT_HORN))
        helmet.append(accent([x1 if x1 < 8 else 11.6, 7.4, 6.8],
                            [x2 if x2 < 8 else 13.2, 10.8, 7.6], ACCENT_HORN))
    models['gundala_helmet'] = model('gundala_helmet', helmet)

    # chestplate: torso + both sleeves, separated by a gold shoulder seam
    chest = [element([4, 8, 6], [12, 20, 10], 'body')]
    chest.append(element([0.6, 9, 6.2], [4.0, 19, 9.8], 'arm_r'))
    chest.append(element([12.0, 9, 6.2], [15.4, 19, 9.8], 'arm_r'))
    chest.append(accent([3.6, 18.4, 5.6], [12.4, 19.4, 6.0], ACCENT_GOLD))
    chest.append(accent([3.6, 8.6, 5.6], [12.4, 9.6, 6.0], ACCENT_GOLD))
    models['gundala_chestplate'] = model('gundala_chestplate', chest)

    # leggings: waist + two legs + gold belt
    legs = [element([4, 10, 6], [12, 16, 10], 'body')]
    legs.append(element([4.2, 0, 6.2], [7.8, 10, 9.8], 'leg_r'))
    legs.append(element([8.2, 0, 6.2], [11.8, 10, 9.8], 'leg_r'))
    legs.append(accent([3.6, 13.2, 5.6], [12.4, 14.6, 6.0], ACCENT_GOLD))
    models['gundala_leggings'] = model('gundala_leggings', legs)

    # boots: two sturdy boots with gold cuffs and soles
    boots = [element([4.2, 2, 6.2], [7.8, 10, 9.8], 'leg_r')]
    boots.append(element([8.2, 2, 6.2], [11.8, 10, 9.8], 'leg_r'))
    boots.append(accent([3.6, 8.8, 5.6], [12.4, 10.2, 6.0], ACCENT_GOLD))
    boots.append(accent([3.6, 2.0, 5.6], [12.4, 3.4, 6.0], ACCENT_SEAM))
    models['gundala_boots'] = model('gundala_boots', boots)
    return models


# -------------------------------------------------------------- extra palette
def build_extra(skin):
    """Small palette texture used by the 3D accents (horns, visor, seams)."""
    img = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle([ACCENT_HORN[0], ACCENT_HORN[1], ACCENT_HORN[2] - 1, ACCENT_HORN[3] - 1], fill=(228, 227, 226, 255))
    d.rectangle([ACCENT_GOLD[0], ACCENT_GOLD[1], ACCENT_GOLD[2] - 1, ACCENT_GOLD[3] - 1], fill=(226, 181, 63, 255))
    d.rectangle([ACCENT_SEAM[0], ACCENT_SEAM[1], ACCENT_SEAM[2] - 1, ACCENT_SEAM[3] - 1], fill=(58, 20, 26, 255))
    return img


# ------------------------------------------------------------------- emblem
def build_emblem(size=(64, 32)):
    """Winged lightning bolt -- Gundala's character emblem."""
    s = 8  # supersample factor
    W, H = size[0] * s, size[1] * s
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cx = W // 2
    u = s

    navy = (12, 18, 32, 255)
    silver = (208, 217, 229, 255)
    silver_dark = (128, 141, 160, 255)
    red = (198, 42, 42, 255)
    red_dark = (128, 22, 28, 255)
    blue = (48, 96, 208, 255)

    def P(x, y):
        return (cx + x * u, y * u)

    def feather(root, tip, w_root, w_tip):
        """Tapered quad from root (near body) to tip (outer)."""
        rx, ry = root
        tx, ty = tip
        dx, dy = tx - rx, ty - ry
        ln = math.hypot(dx, dy) or 1
        nx, ny = -dy / ln, dx / ln
        pts = [
            (rx + nx * w_root / 2, ry + ny * w_root / 2),
            (tx + nx * w_tip / 2, ty + ny * w_tip / 2),
            (tx - nx * w_tip / 2, ty - ny * w_tip / 2),
            (rx - nx * w_root / 2, ry - ny * w_root / 2),
        ]
        return pts

    feathers = [
        ((6, 22), (-24, 3), 7.0, 1.2),
        ((6, 23), (-29, 12), 7.0, 1.2),
        ((6, 24), (-27, 22), 7.0, 1.2),
        ((6, 25), (-19, 29), 6.0, 1.2),
    ]

    def draw_feathers(scale, color, shift=0.0):
        for root, tip, wr, wt in feathers:
            pts = feather((root[0] + shift, root[1]), (tip[0] + shift, tip[1]), wr * scale, max(1.0, wt * scale))
            for sign in (-1, 1):
                d.polygon([P(sign * x, y) for x, y in pts], fill=color)

    draw_feathers(1.0, silver)
    draw_feathers(0.62, red, shift=0.6)
    # blue root glow
    for sign in (-1, 1):
        d.polygon([P(sign * 6, 18), P(sign * 2, 22), P(sign * 6, 27), P(sign * 9, 24)], fill=blue)

    # bolt
    bolt = [(1, 0), (9, 0), (4, 13), (10, 13), (-5, 32), (-1, 16), (-8, 16)]
    d.polygon([P(x, y) for x, y in bolt], fill=red)
    d.line([P(x, y) for x, y in bolt] + [P(*bolt[0])], fill=red_dark, width=u)

    # dark outline
    px = img.load()
    out = img.copy()
    op = out.load()
    for y in range(H):
        for x in range(W):
            if px[x, y][3] > 0:
                continue
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                nx, ny = x + dx, y + dy
                if 0 <= nx < W and 0 <= ny < H and px[nx, ny][3] > 0:
                    op[x, y] = navy
                    break
    return out.resize(size, Image.LANCZOS)


def build_mod_logo(size=(64, 64)):
    """Golden shield + crossed swords emblem (creative tab / branding)."""
    s = 8
    W, H = size[0] * s, size[1] * s
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    u = s

    def P(x, y):
        return (x * u, y * u)

    gold = (222, 178, 62, 255)
    gold_dark = (150, 112, 28, 255)
    gold_light = (255, 232, 150, 255)
    night = (10, 14, 24, 255)

    shield = [(32, 5), (8, 9), (8, 30), (14, 44), (32, 59), (50, 44), (56, 30), (56, 9)]
    d.polygon([P(x, y) for x, y in shield], fill=night)
    d.line([P(x, y) for x, y in shield] + [P(*shield[0])], fill=gold, width=3 * u)
    inner = [(32, 12), (14, 15), (14, 29), (19, 40), (32, 51), (45, 40), (50, 29), (50, 15)]
    d.line([P(x, y) for x, y in inner] + [P(*inner[0])], fill=gold_dark, width=u)

    # crossed swords
    for flip in (1, -1):
        d.line([P(32 - 15 * flip, 51), P(32 + 15 * flip, 15)], fill=gold, width=3 * u)
        d.line([P(32 - 15 * flip, 51), P(32 + 15 * flip, 15)], fill=gold_light, width=u)
        d.line([P(32 - 19 * flip, 20), P(32 - 10 * flip, 13)], fill=gold_dark, width=2 * u)
        d.line([P(32 - 19 * flip, 45), P(32 - 12 * flip, 52)], fill=gold_dark, width=2 * u)

    # central bolt
    d.polygon([P(34, 18), P(27, 34), P(32, 34), P(29, 46), P(38, 28), P(33, 28), P(36, 18)], fill=gold_light)
    return img.resize(size, Image.LANCZOS)


# ------------------------------------------------------------- flat item art
def build_coil_icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    copper = (196, 118, 66, 255)
    copper_d = (128, 70, 38, 255)
    spark = (255, 226, 120, 255)
    # coil of wire
    for i, y in enumerate(range(3, 14, 2)):
        d.ellipse([2, y, 12, y + 4], outline=copper_d, width=1)
        d.ellipse([3, y + 1, 11, y + 3], outline=copper, width=1)
    # spark core
    d.line([(8, 2), (8, 13)], fill=spark, width=1)
    d.point((7, 6), spark)
    d.point((9, 9), spark)
    return img


def build_book_icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    cover = (74, 28, 36, 255)
    cover_l = (122, 44, 56, 255)
    page = (226, 220, 198, 255)
    gold = (214, 170, 60, 255)
    d.rectangle([2, 2, 12, 14], fill=cover)
    d.rectangle([2, 2, 4, 14], fill=cover_l)
    d.rectangle([5, 3, 12, 13], fill=page)
    d.line([(6, 5), (11, 5)], fill=(168, 160, 142, 255))
    d.line([(6, 7), (11, 7)], fill=(168, 160, 142, 255))
    d.line([(6, 9), (10, 9)], fill=(168, 160, 142, 255))
    d.line([(8, 10), (8, 13)], fill=gold)
    d.point((7, 11), gold)
    return img


# ------------------------------------------------------------------- writers
def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2)
        f.write('\n')


def main():
    os.makedirs(os.path.join(RES, 'textures', 'models', 'armor'), exist_ok=True)
    os.makedirs(os.path.join(RES, 'textures', 'item'), exist_ok=True)
    os.makedirs(os.path.join(RES, 'textures', 'gui'), exist_ok=True)
    os.makedirs(os.path.join(RES, 'models', 'item'), exist_ok=True)

    skin = Image.open(SKIN_PATH).convert('RGBA')
    atlas = build_atlas(skin)
    atlas.save(os.path.join(RES, 'textures', 'models', 'armor', 'gundala_layer_1.png'))
    # leggings use the inner model, which samples the exact same layout
    atlas.save(os.path.join(RES, 'textures', 'models', 'armor', 'gundala_layer_2.png'))
    # brighter copy for the 3D item icons only
    lift(atlas).save(os.path.join(RES, 'textures', 'models', 'armor', 'gundala_item.png'))

    build_extra(skin).save(os.path.join(RES, 'textures', 'models', 'armor', 'gundala_extra.png'))

    for name, data in armor_models().items():
        write(os.path.join(RES, 'models', 'item', f'{name}.json'), data)

    build_emblem().save(os.path.join(RES, 'textures', 'gui', 'gundala_emblem.png'))
    logo = build_mod_logo()
    logo.save(os.path.join(RES, 'textures', 'gui', 'mod_logo.png'))
    logo.save(os.path.join(RES, 'textures', 'item', 'rzfan_heroes_logo.png'))

    build_coil_icon().save(os.path.join(RES, 'textures', 'item', 'charged_coil.png'))
    build_book_icon().save(os.path.join(RES, 'textures', 'item', 'sancaka_notes.png'))

    # simple generated models for the non-costume items
    for tex, model_name in (('charged_coil', 'charged_coil'), ('sancaka_notes', 'sancaka_notes'),
                            ('rzfan_heroes_logo', 'rzfan_heroes_logo')):
        write(os.path.join(RES, 'models', 'item', f'{model_name}.json'),
              {'parent': 'minecraft:item/generated',
               'textures': {'layer0': f'rzfanheroes:item/{tex}'}})

    # tab icon at 32x32 for the mcmeta logo (also used as mod logo)
    logo.resize((32, 32), Image.LANCZOS).save(os.path.join(ROOT, 'src', 'main', 'resources', 'rzfanheroes_logo.png'))

    print('assets written to', RES)


if __name__ == '__main__':
    main()
