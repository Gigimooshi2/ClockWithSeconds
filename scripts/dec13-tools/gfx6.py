"""Icons and feature graphics for the Dec 13 batch (same look as gfx.py)."""
import math, sys
sys.path.insert(0, '/home/claude/tr5')
import gfx
from gfx import canvas, hexc, font, S
from PIL import Image, ImageDraw

def icon_weathernearme():
    im, d = canvas('#1565C0')
    d.rectangle([0, 0, S, 900], fill=hexc('#1E88E5'))
    cx, cy = 780, 760
    for i in range(12):
        a = math.radians(30 * i)
        d.line([(cx + 430 * math.cos(a), cy + 430 * math.sin(a)), (cx + 600 * math.cos(a), cy + 600 * math.sin(a))], fill=hexc('#FFD54F'), width=64)
    d.ellipse([cx - 360, cy - 360, cx + 360, cy + 360], fill=hexc('#FFC107'))
    w = (255, 255, 255)
    for x, y, r in ((760, 1290, 300), (1130, 1180, 380), (1470, 1320, 270)):
        d.ellipse([x - r, y - r, x + r, y + r], fill=w)
    d.rounded_rectangle([480, 1290, 1740, 1590], 150, fill=w)
    # location pin
    px, py = 1110, 1330
    d.ellipse([px - 150, py - 150, px + 150, py + 150], fill=hexc('#E53935'))
    d.polygon([(px - 128, py + 78), (px + 128, py + 78), (px, py + 330)], fill=hexc('#E53935'))
    d.ellipse([px - 62, py - 62, px + 62, py + 62], fill=w)
    return im

def icon_invisiblechar():
    im, d = canvas('#37474F')
    x0, y0, x1, y1, n, wd = 420, 420, 1628, 1628, 7, 64
    seg = (x1 - x0) / (2 * n - 1)
    c = hexc('#4DD0E1')
    for i in range(n):
        a = x0 + 2 * i * seg
        d.rounded_rectangle([a, y0 - wd / 2, a + seg, y0 + wd / 2], 30, fill=c)
        d.rounded_rectangle([a, y1 - wd / 2, a + seg, y1 + wd / 2], 30, fill=c)
        d.rounded_rectangle([x0 - wd / 2, a, x0 + wd / 2, a + seg], 30, fill=c)
        d.rounded_rectangle([x1 - wd / 2, a, x1 + wd / 2, a + seg], 30, fill=c)
    # text cursor
    d.rounded_rectangle([994, 700, 1054, 1348], 30, fill=(255, 255, 255))
    for y in (700, 1348):
        d.rounded_rectangle([884, y - 30, 1164, y + 30], 30, fill=(255, 255, 255))
    return im

def icon_extradim():
    im, d = canvas('#311B92')
    cx = cy = S / 2
    for i in range(8):
        a = math.radians(45 * i)
        d.line([(cx + 520 * math.cos(a), cy + 520 * math.sin(a)), (cx + 760 * math.cos(a), cy + 760 * math.sin(a))], fill=hexc('#FFB300'), width=90)
    d.ellipse([cx - 420, cy - 420, cx + 420, cy + 420], fill=hexc('#FFB300'))
    d.pieslice([cx - 420, cy - 420, cx + 420, cy + 420], -90, 90, fill=hexc('#5E35B1'))
    d.rectangle([cx, 0, S, S], fill=(26, 15, 92, 150))
    im2 = Image.new('RGBA', (S, S), (0, 0, 0, 0)); d2 = ImageDraw.Draw(im2)
    d2.rectangle([cx, 0, S, S], fill=(20, 10, 70, 150))
    return Image.alpha_composite(im, im2)

def icon_compasscoords():
    im, d = canvas('#00695C')
    cx = cy = S / 2
    d.ellipse([cx - 760, cy - 760, cx + 760, cy + 760], fill=(255, 255, 255))
    d.ellipse([cx - 660, cy - 660, cx + 660, cy + 660], fill=hexc('#E0F2F1'))
    for i in range(12):
        a = math.radians(30 * i)
        r0 = 540 if i % 3 else 500
        d.line([(cx + r0 * math.cos(a), cy + r0 * math.sin(a)), (cx + 630 * math.cos(a), cy + 630 * math.sin(a))], fill=hexc('#004D40'), width=36 if i % 3 else 54)
    def needle(angle, col):
        a = math.radians(angle); b = a + math.pi / 2
        tip = (cx + 470 * math.cos(a), cy + 470 * math.sin(a))
        d.polygon([tip, (cx + 120 * math.cos(b), cy + 120 * math.sin(b)), (cx - 120 * math.cos(b), cy - 120 * math.sin(b))], fill=hexc(col))
    needle(-60, '#D32F2F'); needle(120, '#455A64')
    d.ellipse([cx - 70, cy - 70, cx + 70, cy + 70], fill=(255, 255, 255))
    return im

def icon_colorpicker():
    im, d = canvas('#4A148C')
    cx = cy = S / 2
    cols = ['#F44336', '#FF9800', '#FFEB3B', '#4CAF50', '#00BCD4', '#2196F3', '#9C27B0', '#E91E63']
    for i, c in enumerate(cols):
        d.pieslice([cx - 740, cy - 740, cx + 740, cy + 740], i * 45 - 90, (i + 1) * 45 - 90, fill=hexc(c))
    d.ellipse([cx - 500, cy - 500, cx + 500, cy + 500], fill=hexc('#212121'))
    d.ellipse([cx - 400, cy - 400, cx + 400, cy + 400], fill=hexc('#00BFA5'))
    d.ellipse([cx - 400, cy - 400, cx + 400, cy + 400], outline=(255, 255, 255), width=40)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        d.line([(cx + dx * 130, cy + dy * 130), (cx + dx * 300, cy + dy * 300)], fill=(255, 255, 255), width=44)
    d.ellipse([cx - 260, cy - 300, cx - 140, cy - 180], fill=(255, 255, 255, 120))
    return im

def icon_redlight():
    im, d = canvas('#3E0000')
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0)); g = ImageDraw.Draw(glow)
    for i in range(14):
        r = 1000 - i * 40
        g.ellipse([S / 2 - r, S / 2 - r, S / 2 + r, S / 2 + r], fill=(255, 23, 23, 14))
    im = Image.alpha_composite(im, glow); d = ImageDraw.Draw(im)
    d.rounded_rectangle([600, 300, 1448, 1748], 150, fill=hexc('#1B0000'))
    d.rounded_rectangle([660, 420, 1388, 1628], 60, fill=hexc('#FF1744'))
    d.rounded_rectangle([924, 340, 1124, 380], 20, fill=hexc('#5D1010'))
    # small moon
    d.ellipse([850, 820, 1250, 1220], fill=hexc('#FFCDD2'))
    d.ellipse([960, 770, 1330, 1140], fill=hexc('#FF1744'))
    return im

gfx.APPS = {
    'weathernearme': (icon_weathernearme, 'Weather\nNear Me', 'Now, next hours and next days', '#0D47A1', '#FFE082'),
    'invisiblechar': (icon_invisiblechar, 'Invisible\nCharacter', 'Copy blank text in one tap', '#263238', '#80DEEA'),
    'extradim': (icon_extradim, 'Extra Dim', 'Darker than the lowest brightness', '#1A0F5C', '#FFD54F'),
    'compasscoords': (icon_compasscoords, 'Compass with\nCoordinates', 'Heading, latitude and longitude', '#004D40', '#FFAB91'),
    'colorpicker': (icon_colorpicker, 'Color Picker\nfrom Camera', 'Point at a color, get its HEX code', '#4A148C', '#A7FFEB'),
    'redlight': (icon_redlight, 'Red Light\nScreen', 'A red night light that keeps your night vision', '#5D0000', '#FFCDD2'),
}
if __name__ == '__main__':
    for m in (sys.argv[1:] or gfx.APPS): gfx.build(m)
    sheet = Image.new('RGB', (1024 + 512, 500 * len(gfx.APPS)), 'white')
    for i, m in enumerate(gfx.APPS):
        sheet.paste(Image.open(f'/home/claude/up/{m}/feature.png'), (0, 500 * i))
        sheet.paste(Image.open(f'/home/claude/up/{m}/icon-512.png').resize((500, 500)), (1030, 500 * i))
    sheet.thumbnail((1100, 2200)); sheet.save('/tmp/gfx6-sheet.png')
