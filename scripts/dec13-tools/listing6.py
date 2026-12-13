import sys, json, os, shutil
sys.path.insert(0, '/home/claude/tr5'); sys.path.insert(0, '/home/claude'); sys.path.insert(0, '/home/claude/tr6')
from common import *
from tr3_listing import FOOT
SUIT = "Made by SUIT – Simple, Useful, Immediate Tools: one app, one job, done well."
def F(intro, bullets, note=''):
    return intro + "\n\n" + "\n".join("• " + b for b in bullets) + ("\n\n" + note if note else "")

def build(mod, en, tr, ui):
    listing = {}
    for l, (s, f) in tr.items():
        title = ui.TR[l][0] if len(ui.TR[l][0]) <= 30 else en[0]
        listing[l] = (title, s, f)
    probs = write_listing(f'/home/claude/up/{mod}/translations.txt', listing, FOOT)
    open(f'/home/claude/up/{mod}/short.txt', 'w').write(en[1]); open(f'/home/claude/up/{mod}/full.txt', 'w').write(en[2])
    os.makedirs(f'{R}/store/kits-dec13/{mod}', exist_ok=True)
    for f in ('translations.txt', 'icon-512.png', 'feature.png'):
        shutil.copy(f'/home/claude/up/{mod}/{f}', f'{R}/store/kits-dec13/{mod}/{f}')
    p = f'{R}/store/listings.json'; d = json.load(open(p)); d[mod] = {'title': en[0], 'short': en[1], 'full': en[2]}
    json.dump(d, open(p, 'w'), indent=1, ensure_ascii=False)
    if len(en[0]) > 30 or len(en[1]) > 80: probs.append(('en', len(en[0]), len(en[1])))
    print(mod, 'langs', len(listing), 'en short', len(en[1]), 'full', len(en[2]), 'problems', probs, 'missing', [l for l in ui.TR if l not in tr],
          'english titles kept for', [l for l in tr if len(ui.TR[l][0]) > 30])
