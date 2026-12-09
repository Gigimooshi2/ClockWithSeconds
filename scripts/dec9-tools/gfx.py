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
def icon_juliandate():
    im, d = canvas('#4B5320')
    # calendar sheet
    d.rounded_rectangle([330, 420, 1718, 1700], 120, fill=(255, 255, 255))
    d.rounded_rectangle([330, 420, 1718, 800], 120, fill=hexc('#FFB300'))
    d.rectangle([330, 680, 1718, 800], fill=hexc('#FFB300'))
    for x in (640, 1408):   # rings
        d.rounded_rectangle([x - 50, 290, x + 50, 580], 50, fill=hexc('#2E3312'))
    t = '343'; f = font(620)
    w = d.textlength(t, font=f)
    d.text(((S - w) / 2, 880), t, font=f, fill=hexc('#2E3312'))
    return im

def icon_cribbage():
    im, d = canvas('#4E342E')
    d.rounded_rectangle([250, 480, 1798, 1568], 150, fill=hexc('#C8A06A'))
    hole = hexc('#5D4037')
    rows = [(720, '#D32F2F'), (1024, '#2E7D32'), (1328, '#1565C0')]
    for y, col in rows:
        for i in range(7):
            x = 430 + i * 198
            d.ellipse([x - 48, y - 48, x + 48, y + 48], fill=hole)
    def peg(x, y, col):
        d.ellipse([x - 108, y - 108, x + 108, y + 108], fill=(255, 255, 255))
        d.ellipse([x - 84, y - 84, x + 84, y + 84], fill=hexc(col))
        d.ellipse([x - 44, y - 50, x - 8, y - 14], fill=(255, 255, 255, 150))
    peg(430 + 5 * 198, 720, '#D32F2F'); peg(430 + 3 * 198, 720, '#D32F2F')
    peg(430 + 4 * 198, 1024, '#2E7D32'); peg(430 + 1 * 198, 1024, '#2E7D32')
    peg(430 + 2 * 198, 1328, '#1565C0'); peg(430 + 0 * 198, 1328, '#1565C0')
    return im

def icon_bingocaller():
    im, d = canvas('#1565C0')
    cx = cy = S / 2
    d.ellipse([cx - 720, cy - 720, cx + 720, cy + 720], fill=hexc('#FFC107'))
    d.ellipse([cx - 500, cy - 500, cx + 500, cy + 500], fill=(255, 255, 255))
    d.ellipse([cx - 500, cy - 500, cx + 500, cy + 500], outline=hexc('#C62828'), width=44)
    f1, f2 = font(250), font(560)
    d.text((cx - d.textlength('B', font=f1) / 2, cy - 440), 'B', font=f1, fill=hexc('#C62828'))
    d.text((cx - d.textlength('12', font=f2) / 2, cy - 250), '12', font=f2, fill=hexc('#0D47A1'))
    d.ellipse([cx - 560, cy - 600, cx - 380, cy - 420], fill=(255, 255, 255, 170))   # shine
    return im

def icon_chovihar():
    im, d = canvas('#E65100')
    d.rectangle([0, 0, S, 1180], fill=hexc('#FB8C00'))
    cx, hy = S / 2, 1180
    for i in range(9):      # rays
        a = math.radians(180 + 22.5 * i)
        d.line([(cx + 620 * math.cos(a), hy + 620 * math.sin(a)), (cx + 860 * math.cos(a), hy + 860 * math.sin(a))], fill=hexc('#FFF59D'), width=56)
    d.pieslice([cx - 520, hy - 520, cx + 520, hy + 520], 180, 360, fill=hexc('#FFEB3B'))
    d.rectangle([0, hy, S, S], fill=hexc('#BF360C'))
    d.rounded_rectangle([260, hy - 24, S - 260, hy + 24], 24, fill=(255, 255, 255))
    for k, w in enumerate((900, 620, 340)):   # reflection
        y = hy + 170 + k * 170
        d.rounded_rectangle([cx - w / 2, y - 30, cx + w / 2, y + 30], 30, fill=hexc('#FFCC80'))
    return im

def icon_headphonealarm():
    im, d = canvas('#00695C')
    cx = S / 2
    white = (255, 255, 255)
    d.arc([cx - 640, 380, cx + 640, 1660], 180, 360, fill=white, width=120)      # headband
    for sx in (-1, 1):                                                              # ear cups
        x = cx + sx * 640
        d.rounded_rectangle([x - 150, 960, x + 150, 1520], 130, fill=white)
    # alarm clock in the middle
    cy, r = 1150, 330
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexc('#FF7043'))
    d.ellipse([cx - r + 60, cy - r + 60, cx + r - 60, cy + r - 60], fill=white)
    d.line([(cx, cy), (cx, cy - 180)], fill=hexc('#004D40'), width=52)
    d.line([(cx, cy), (cx + 130, cy + 70)], fill=hexc('#004D40'), width=52)
    d.ellipse([cx - 40, cy - 40, cx + 40, cy + 40], fill=hexc('#004D40'))
    for sx in (-1, 1):                                                              # bells on top
        d.ellipse([cx + sx * 250 - 95, cy - 400, cx + sx * 250 + 95, cy - 210], fill=hexc('#FF7043'))
    return im

# ---------------------------------------------------------------- outputs
APPS = {
    'juliandate': (icon_juliandate, 'Julian Date\nToday', 'YYDDD, day of the year, widget', '#2E3312', '#FFE082'),
    'cribbage': (icon_cribbage, 'Cribbage Board', 'A pegboard for 2 or 3 players', '#3E2723', '#FFCC80'),
    'bingocaller': (icon_bingocaller, 'Bingo Caller', 'Calls 75 or 90 balls out loud', '#0D47A1', '#FFE082'),
    'chovihar': (icon_chovihar, 'Chovihar and\nNavkarsi Time', 'Sunrise and sunset times for Jains', '#8E2A00', '#FFE0B2'),
    'headphonealarm': (icon_headphonealarm, 'Headphone Alarm', 'Rings only in your headphones', '#004D40', '#FFAB91'),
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
