from PIL import Image

SKIN = '/home/void/Downloads/gundala-costum.png'

# 64x64 skin box origins: (x0, y0, w, h, d)
BOXES = {
    'head':   ((0, 0, 8, 8, 8),   (32, 0)),
    'body':   ((16, 16, 8, 12, 4), (16, 32)),
    'arm_r':  ((40, 16, 4, 12, 4), (40, 32)),
    'arm_l':  ((32, 48, 4, 12, 4), (48, 48)),
    'leg_r':  ((0, 16, 4, 12, 4),  (0, 32)),
    'leg_l':  ((16, 48, 4, 12, 4), (0, 48)),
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

def load_skin():
    return Image.open(SKIN).convert('RGBA')

def composite_box(skin, key):
    """Return dict face -> composited RGBA image (base with overlay on top)."""
    (bx, by, w, h, d), (ox, oy) = BOXES[key]
    base = face_rects(bx, by, w, h, d)
    ovl = face_rects(ox, oy, w, h, d)
    out = {}
    for name in base:
        bxr = base[name]
        oxr = ovl[name]
        b = skin.crop((bxr[0], bxr[1], bxr[0] + bxr[2], bxr[1] + bxr[3]))
        o = skin.crop((oxr[0], oxr[1], oxr[0] + oxr[2], oxr[1] + oxr[3]))
        out[name] = Image.alpha_composite(b, o)
    return out
