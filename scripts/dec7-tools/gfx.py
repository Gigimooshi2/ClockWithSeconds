"""Draws the launcher icon, the 512px Play icon and the 1024x500 feature graphic for each new app."""
import math, os, sys
from PIL import Image, ImageDraw, ImageFont
R = '/home/claude/clockwithseconds'
F = '/usr/share/fonts/opentype/inter/'
S = 2048  # icons are drawn big and scaled down for smooth edges

def font(size, weight='Bold'):
    return ImageFont.truetype(f'{F}InterDisplay-{weight}.otf', size)

def hexc(h):
    h = h.lstrip('#'); return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))

def canvas(bg):
    im = Image.new('RGBA', (S, S), hexc(bg) + (255,)); return im, ImageDraw.Draw(im)

# ---------------------------------------------------------------- icon art (on a 2048 square)
def icon_widevine():
    im, d = canvas('#4527A0')
    # shield
    cx, top, wid, hgt = S / 2, 330, 1180, 1420
    pts = [(cx - wid / 2, top + 150), (cx, top), (cx + wid / 2, top + 150), (cx + wid / 2, top + 760)]
    for i in range(0, 91, 3):  # rounded point at the bottom
        a = math.radians(i)
        pts.append((cx + wid / 2 * math.cos(a), top + 760 + (hgt - 760) * math.sin(a)))
    for i in range(90, 181, 3):
        a = math.radians(i)
        pts.append((cx + wid / 2 * math.cos(a), top + 760 + (hgt - 760) * math.sin(a)))
    d.polygon(pts, fill=(255, 255, 255, 255))
    # play triangle
    t = 330
    d.polygon([(cx - t * 0.62, 1000 - t), (cx - t * 0.62, 1000 + t), (cx + t * 1.0, 1000)], fill=hexc('#00BFA5'))
    return im

def icon_tolagram():
    im, d = canvas('#5F3D00')
    gold, light = hexc('#F5C542'), hexc('#FFE08A')
    cx = S / 2
    d.rounded_rectangle([cx - 36, 520, cx + 36, 1500], 36, fill=gold)          # post
    d.rounded_rectangle([cx - 420, 1470, cx + 420, 1570], 50, fill=gold)        # foot
    d.rounded_rectangle([cx - 640, 520, cx + 640, 590], 35, fill=gold)          # beam
    d.ellipse([cx - 90, 440, cx + 90, 620], fill=light)                          # pivot
    for sx in (-1, 1):
        px = cx + sx * 600
        d.line([(px, 560), (px - 250, 1060)], fill=gold, width=22)
        d.line([(px, 560), (px + 250, 1060)], fill=gold, width=22)
        d.pieslice([px - 290, 800, px + 290, 1300], 0, 180, fill=light)          # pan
    # a small pile of gold on the left pan, a weight on the right
    for dx, dy in ((-90, 0), (90, 0), (0, -110)):
        d.ellipse([cx - 600 + dx - 100, 900 + dy - 60, cx - 600 + dx + 100, 900 + dy + 60], fill=gold, outline=hexc('#B8860B'), width=14)
    d.rounded_rectangle([cx + 600 - 130, 800, cx + 600 + 130, 1030], 30, fill=hexc('#C62828'))
    return im

def icon_camera2():
    im, d = canvas('#263238')
    cx = cy = S / 2
    for r, c in ((700, '#ECEFF1'), (610, '#37474F'), (470, '#101A1F'), (330, '#1E88E5'), (200, '#0D47A1')):
        d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexc(c))
    d.ellipse([cx - 210, cy - 250, cx - 70, cy - 110], fill=(255, 255, 255, 230))  # glint
    # orange badge with a tick
    bx, by, br = cx + 520, cy + 520, 300
    d.ellipse([bx - br - 40, by - br - 40, bx + br + 40, by + br + 40], fill=hexc('#263238'))
    d.ellipse([bx - br, by - br, bx + br, by + br], fill=hexc('#FF6D00'))
    d.line([(bx - 150, by + 10), (bx - 40, by + 120), (bx + 160, by - 110)], fill=(255, 255, 255), width=70, joint='curve')
    return im

def icon_poojabell():
    im, d = canvas('#BF360C')
    gold, dark, light = hexc('#FFC107'), hexc('#C79100'), hexc('#FFE082')
    cx = S / 2
    d.ellipse([cx - 110, 300, cx + 110, 520], outline=gold, width=60)            # ring on top
    d.rounded_rectangle([cx - 70, 480, cx + 70, 640], 30, fill=gold)             # handle
    # bell body: dome plus flared skirt
    pts = []
    for i in range(180, 361, 4):
        a = math.radians(i); pts.append((cx + 430 * math.cos(a), 1050 + 470 * math.sin(a)))
    pts += [(cx + 430, 1050), (cx + 470, 1300), (cx + 640, 1500), (cx - 640, 1500), (cx - 470, 1300), (cx - 430, 1050)]
    d.polygon(pts, fill=gold)
    d.rounded_rectangle([cx - 680, 1480, cx + 680, 1580], 50, fill=dark)          # rim
    d.ellipse([cx - 120, 1560, cx + 120, 1800], fill=light)                       # clapper
    d.polygon([(cx - 300, 760), (cx - 210, 720), (cx - 330, 1250), (cx - 400, 1250)], fill=light)  # shine
    return im

# ---------------------------------------------------------------- outputs
APPS = {
    'widevine': (icon_widevine, 'Widevine Checker', 'L1 or L3? See if your phone can stream HD', '#311B92', '#B2DFDB'),
    'tolagram': (icon_tolagram, 'Tola Gram\nConverter', 'Tola, masha, ratti and grams', '#3E2700', '#FFE08A'),
    'camera2': (icon_camera2, 'Camera2 API\nLevel Checker', 'Legacy, Limited, Full or Level 3?', '#101A1F', '#FFCC80'),
    'poojabell': (icon_poojabell, 'Pooja Bell', 'Ring the aarti bell on your phone', '#870000', '#FFE082'),
}

def rounded(im, radius):
    mask = Image.new('L', im.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, im.size[0] - 1, im.size[1] - 1], radius, fill=255)
    out = Image.new('RGBA', im.size, (0, 0, 0, 0)); out.paste(im, (0, 0), mask); return out

def build(mod):
    art, title, tagline, bg, tagc = APPS[mod]
    big = art()
    up = f'/home/claude/up/{mod}'; os.makedirs(up, exist_ok=True)
    big.resize((512, 512), Image.LANCZOS).convert('RGB').save(f'{up}/icon-512.png')
    res = f'{R}/{mod}/src/main/res/drawable-xxxhdpi'; os.makedirs(res, exist_ok=True)
    rounded(big, 460).resize((192, 192), Image.LANCZOS).save(f'{res}/iconapp.webp', quality=95)
    # feature graphic
    W, H = 1024, 500
    f = Image.new('RGB', (W, H), hexc(bg)); d = ImageDraw.Draw(f)
    ic = rounded(big, 460).resize((310, 310), Image.LANCZOS)
    f.paste(ic, (70, 72), ic)
    lines = title.split('\n'); size = 84 if len(lines) == 2 else 92
    while max(d.textlength(l, font=font(size)) for l in lines) > W - 440 - 50: size -= 2
    y = 150 - (size * 0.55 if len(lines) == 2 else 0) + (10 if len(lines) == 1 else 0)
    for l in lines:
        d.text((440, y), l, font=font(size), fill=(255, 255, 255)); y += size * 1.08
    ts = 36
    while d.textlength(tagline, font=font(ts, 'Medium')) > W - 440 - 40: ts -= 1
    d.text((440, y + 18), tagline, font=font(ts, 'Medium'), fill=hexc(tagc))
    d.rectangle([0, 455, W, H], fill=tuple(int(c * 0.72) for c in hexc(bg)))
    foot = 'SUIT · Simple, Useful, Immediate Tools'
    d.text((W - 30 - d.textlength(foot, font=font(20, 'Medium')), 466), foot, font=font(20, 'Medium'), fill=(230, 230, 230))
    f.save(f'{up}/feature.png'); f.save(f'{R}/store/graphics/feature-{mod}.png')

if __name__ == '__main__':
    for m in (sys.argv[1:] or APPS): build(m)
    # contact sheet to look at
    sheet = Image.new('RGB', (1024 + 512, 500 * len(APPS)), 'white')
    for i, m in enumerate(APPS):
        sheet.paste(Image.open(f'/home/claude/up/{m}/feature.png'), (0, 500 * i))
        sheet.paste(Image.open(f'/home/claude/up/{m}/icon-512.png').resize((500, 500)), (1030, 500 * i))
    sheet.thumbnail((1500, 1900)); sheet.save('/tmp/gfx-sheet.png')
