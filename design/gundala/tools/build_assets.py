"""Generate all Gundala art assets for Rzfan's Heroes.

Run:  python3 design/gundala/tools/build_assets.py
Pure image processing -- no Gradle, no Minecraft build.

Sources supplied by the user (never redrawn):
  design/gundala/source-skin.png   the Gundala costume skin (64x64, base + outer layer)
  design/gundala/source-wing.png   the winged emblems used for skill icons / HUD
  design/gundala/source-logo.jpg   the Rzfan's Heroes shield logo

Outputs
  src/main/resources/assets/rzfanheroes/textures/models/armor/gundala_layer_{1,2}.png
  src/main/resources/assets/rzfanheroes/textures/item/armor/gundala_item.png   (3D icon atlas)
  src/main/resources/assets/rzfanheroes/models/item/gundala_*.json             (real 3D models)
  src/main/resources/assets/rzfanheroes/textures/item/*.png
  src/main/resources/assets/rzfanheroes/textures/gui/*.png
"""
import json
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'rzfanheroes')
DESIGN = os.path.join(ROOT, 'design', 'gundala')
SKIN_PATH = os.path.join(DESIGN, 'source-skin.png')
WING_PATH = os.path.join(DESIGN, 'source-wing.png')
LOGO_PATH = os.path.join(DESIGN, 'source-logo.jpg')

# ---------------------------------------------------------------- skin boxes
# Player skin layout (64x64): base layer box + outer (jacket/hat) layer origin.
BOXES = {
    'head':  ((0, 0, 8, 8, 8),    (32, 0)),
    'body':  ((16, 16, 8, 12, 4), (16, 32)),
    'arm_r': ((40, 16, 4, 12, 4), (40, 32)),
    'leg_r': ((0, 16, 4, 12, 4),  (0, 32)),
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
    """Stack the skin's outer layer on its base layer, face by face."""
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


def solidify(img, rects):
    """Make a suit face fully opaque.

    The skin leaves many pixels empty (holes, the face slot, inner limbs). On a
    baked armor layer those read as gaps with the player's own skin showing
    through, which is what made the worn suit look like random blobs. A costume
    has no holes, so every empty texel is grown in from its neighbours.
    """
    out = img.copy()
    for x, y, w, h in rects.values():
        region = out.crop((x, y, x + w, y + h))
        px = region.load()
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
        out.paste(region, (x, y))
    return out


def build_atlas(skin):
    atlas = Image.new('RGBA', (64, 32), (0, 0, 0, 0))
    for key, (x0, y0, w, h, d) in ATLAS_ORIGINS.items():
        faces = composite_box(skin, key)
        rects = face_rects(x0, y0, w, h, d)
        for name, rect in rects.items():
            atlas.alpha_composite(faces[name], (rect[0], rect[1]))
        atlas.paste(solidify(atlas, rects), (0, 0))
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
# Item model atlases are 64x32 texels but block-model UVs are always expressed
# in a 16x16 space, so every texel has to be scaled down by 16/64 and 16/32.
ITEM_TEX_W, ITEM_TEX_H = 64, 32
UV_SCALE_X = 16.0 / ITEM_TEX_W
UV_SCALE_Y = 16.0 / ITEM_TEX_H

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


def element(frm, to, part):
    """Build a model element using the atlas UV rects of `part`."""
    faces = {}
    for skin_face, model_face in MODEL_FACES.items():
        x, y, w, h = ATLAS_FACES[part][skin_face]
        faces[model_face] = {
            'uv': [round(x * UV_SCALE_X, 3), round(y * UV_SCALE_Y, 3),
                   round((x + w) * UV_SCALE_X, 3), round((y + h) * UV_SCALE_Y, 3)],
            'texture': '#atlas',
        }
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


def model(elements, display=None):
    return {
        'credit': "Rzfan's Heroes - Gundala armor",
        'textures': {
            'atlas': 'rzfanheroes:item/armor/gundala_item',
            'particle': 'rzfanheroes:item/armor/gundala_item',
        },
        'elements': elements,
        'display': display or DISPLAY,
    }


def armor_models():
    """Plain costume pieces: exactly the skin's own texels, no invented trim."""
    models = {}

    helmet = [element([4, 0, 4], [12, 8, 12], 'head')]
    models['gundala_helmet'] = model(helmet)

    chest = [element([4, 8, 6], [12, 20, 10], 'body')]
    chest.append(element([0.6, 9, 6.2], [4.0, 19, 9.8], 'arm_r'))
    chest.append(element([12.0, 9, 6.2], [15.4, 19, 9.8], 'arm_r'))
    models['gundala_chestplate'] = model(chest)

    legs = [element([4, 10, 6], [12, 16, 10], 'body')]
    legs.append(element([4.2, 0, 6.2], [7.8, 10, 9.8], 'leg_r'))
    legs.append(element([8.2, 0, 6.2], [11.8, 10, 9.8], 'leg_r'))
    models['gundala_leggings'] = model(legs)

    boots = [element([4.2, 2, 6.2], [7.8, 10, 9.8], 'leg_r')]
    boots.append(element([8.2, 2, 6.2], [11.8, 10, 9.8], 'leg_r'))
    models['gundala_boots'] = model(boots)
    return models


# ------------------------------------------------------------------- emblem
def fit(canvas_size, src, resample=Image.LANCZOS):
    """Scale `src` to fit inside `canvas_size`, centred on transparency."""
    src = src.crop(src.getbbox())
    scale = min(canvas_size[0] / src.width, canvas_size[1] / src.height)
    w = max(1, round(src.width * scale))
    h = max(1, round(src.height * scale))
    out = Image.new('RGBA', canvas_size, (0, 0, 0, 0))
    out.alpha_composite(src.resize((w, h), resample), ((canvas_size[0] - w) // 2,
                                                       (canvas_size[1] - h) // 2))
    return out


def build_emblem(size=(64, 48)):
    """The winged emblem supplied by the user (HUD + every skill row).

    64x48 matches the wing art's own 1.31 aspect, so it is never squashed.
    """
    return fit(size, Image.open(WING_PATH).convert('RGBA'))


def build_mod_logo(size=(64, 64)):
    """The supplied Rzfan's Heroes logo, used as the screen header art."""
    return Image.open(LOGO_PATH).convert('RGBA').resize(size, Image.LANCZOS)


# shield only: the four text rows and the outer frame stay out of the icon
TAB_CROP = (257, 264, 767, 774)


def build_tab_icon(size=(32, 32)):
    return Image.open(LOGO_PATH).convert('RGBA').crop(TAB_CROP).resize(size, Image.LANCZOS)


# ------------------------------------------------------------- flat item art
def build_coil_icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    from PIL import ImageDraw
    d = ImageDraw.Draw(img)
    copper = (196, 118, 66, 255)
    copper_d = (128, 70, 38, 255)
    spark = (255, 226, 120, 255)
    for i, y in enumerate(range(3, 14, 2)):
        d.ellipse([2, y, 12, y + 4], outline=copper_d, width=1)
        d.ellipse([3, y + 1, 11, y + 3], outline=copper, width=1)
    d.line([(8, 2), (8, 13)], fill=spark, width=1)
    d.point((7, 6), spark)
    d.point((9, 9), spark)
    return img


def build_book_icon():
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    from PIL import ImageDraw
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
    layer_dir = os.path.join(RES, 'textures', 'models', 'armor')
    item_dir = os.path.join(RES, 'textures', 'item')
    item_armor_dir = os.path.join(item_dir, 'armor')
    gui_dir = os.path.join(RES, 'textures', 'gui')
    for d in (layer_dir, item_armor_dir, item_dir, gui_dir,
              os.path.join(RES, 'models', 'item')):
        os.makedirs(d, exist_ok=True)

    # retired: sprites outside the block/item atlas directories never get
    # stitched, which is why the 3D icons showed the purple missing texture.
    for stale in ('gundala_item.png', 'gundala_extra.png'):
        path = os.path.join(layer_dir, stale)
        if os.path.exists(path):
            os.remove(path)

    skin = Image.open(SKIN_PATH).convert('RGBA')
    atlas = build_atlas(skin)
    atlas.save(os.path.join(layer_dir, 'gundala_layer_1.png'))
    # leggings use the inner model, which samples the exact same layout
    atlas.save(os.path.join(layer_dir, 'gundala_layer_2.png'))
    # brighter copy for the 3D item icons only
    lift(atlas).save(os.path.join(item_armor_dir, 'gundala_item.png'))

    for name, data in armor_models().items():
        write(os.path.join(RES, 'models', 'item', f'{name}.json'), data)

    build_emblem().save(os.path.join(gui_dir, 'gundala_emblem.png'))
    build_mod_logo().save(os.path.join(gui_dir, 'mod_logo.png'))
    tab = build_tab_icon()
    tab.save(os.path.join(item_dir, 'rzfan_heroes_logo.png'))
    tab.resize((32, 32), Image.LANCZOS).save(os.path.join(ROOT, 'src', 'main', 'resources',
                                                          'rzfanheroes_logo.png'))

    build_coil_icon().save(os.path.join(item_dir, 'charged_coil.png'))
    build_book_icon().save(os.path.join(item_dir, 'sancaka_notes.png'))

    # simple generated models for the non-costume items
    for tex, model_name in (('charged_coil', 'charged_coil'), ('sancaka_notes', 'sancaka_notes'),
                            ('rzfan_heroes_logo', 'rzfan_heroes_logo')):
        write(os.path.join(RES, 'models', 'item', f'{model_name}.json'),
              {'parent': 'minecraft:item/generated',
               'textures': {'layer0': f'rzfanheroes:item/{tex}'}})

    print('assets written to', RES)


if __name__ == '__main__':
    main()
