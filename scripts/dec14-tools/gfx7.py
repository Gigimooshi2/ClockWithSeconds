"""Icons and feature graphics for eSIM Checker and 64 Bit Checker (same look as gfx.py)."""
import sys
sys.path.insert(0, '/home/claude/tr5')
import gfx
from gfx import canvas, hexc, font, S
from PIL import Image, ImageDraw

def check_badge(d, cx, cy, r, ring):
    d.ellipse([cx - r - 44, cy - r - 44, cx + r + 44, cy + r + 44], fill=hexc(ring))
    d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=hexc('#43A047'))
    d.line([(cx - r * 0.48, cy + r * 0.02), (cx - r * 0.12, cy + r * 0.38), (cx + r * 0.5, cy - r * 0.34)], fill=(255, 255, 255), width=int(r * 0.2), joint='curve')

def icon_esimchecker():
    im, d = canvas('#00838F')
    d.rectangle([0, 0, S, 760], fill=hexc('#0097A7'))
    # SIM card with its cut corner
    x0, y0, x1, y1, cut, rad = 520, 330, 1528, 1718, 330, 110
    d.rounded_rectangle([x0, y0, x1, y1], rad, fill=(255, 255, 255))
    d.polygon([(x1 - cut, y0 - 2), (x1 + 2, y0 - 2), (x1 + 2, y0 + cut)], fill=hexc('#0097A7'))
    # the gold contact plate
    gx0, gy0, gx1, gy1 = 700, 800, 1348, 1500
    d.rounded_rectangle([gx0, gy0, gx1, gy1], 90, fill=hexc('#FFB300'))
    line = hexc('#B26A00')
    for y in (gy0 + 233, gy0 + 466):
        d.line([(gx0, y), (gx0 + 210, y)], fill=line, width=26); d.line([(gx1 - 210, y), (gx1, y)], fill=line, width=26)
    d.rounded_rectangle([gx0 + 210, gy0 + 130, gx1 - 210, gy1 - 130], 50, outline=line, width=26)
    d.line([((gx0 + gx1) / 2, gy0), ((gx0 + gx1) / 2, gy0 + 130)], fill=line, width=26)
    d.line([((gx0 + gx1) / 2, gy1 - 130), ((gx0 + gx1) / 2, gy1)], fill=line, width=26)
    f = font(250)
    d.text((x0 + 150, y0 + 130), 'e', font=f, fill=hexc('#00838F'))
    check_badge(d, 1500, 1560, 250, '#00838F')
    return im

def icon_bit64checker():
    im, d = canvas('#283593')
    cx = cy = S / 2
    pin = hexc('#9FA8DA')
    for i in range(5):                      # pins on all four sides
        p = 560 + i * 232
        d.rounded_rectangle([p - 44, 250, p + 44, 520], 40, fill=pin); d.rounded_rectangle([p - 44, S - 520, p + 44, S - 250], 40, fill=pin)
        d.rounded_rectangle([250, p - 44, 520, p + 44], 40, fill=pin); d.rounded_rectangle([S - 520, p - 44, S - 250, p + 44], 40, fill=pin)
    d.rounded_rectangle([420, 420, S - 420, S - 420], 150, fill=hexc('#1A237E'))
    d.rounded_rectangle([510, 510, S - 510, S - 510], 100, fill=(255, 255, 255))
    f = font(640)
    w = d.textlength('64', font=f)
    box = d.textbbox((0, 0), '64', font=f)
    d.text((cx - w / 2, cy - (box[1] + box[3]) / 2), '64', font=f, fill=hexc('#283593'))
    d.rounded_rectangle([cx - 250, S - 690, cx + 250, S - 640], 25, fill=hexc('#00C853'))
    return im

gfx.APPS = {
    'esimchecker': (icon_esimchecker, 'eSIM Checker', 'Does your phone support eSIM?', '#005662', '#FFCCBC'),
    'bit64checker': (icon_bit64checker, '64 Bit Checker', 'Is your phone 64-bit or 32-bit?', '#1A237E', '#B9F6CA'),
}
if __name__ == '__main__':
    for m in (sys.argv[1:] or gfx.APPS): gfx.build(m)
    sheet = Image.new('RGB', (1024 + 512, 500 * len(gfx.APPS)), 'white')
    for i, m in enumerate(gfx.APPS):
        sheet.paste(Image.open(f'/home/claude/up/{m}/feature.png'), (0, 500 * i))
        sheet.paste(Image.open(f'/home/claude/up/{m}/icon-512.png').resize((500, 500)), (1030, 500 * i))
    sheet.save('/tmp/gfx7-sheet.png')
