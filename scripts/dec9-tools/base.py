import sys; sys.path.insert(0, '/home/claude/tr5'); from common import *
BASE = ('    <!-- AdMob IDs: Google\'s public test IDs until the real AdMob app exists. Replace before release. -->\n'
        '    <string name="admob_app_id" translatable="false">ca-app-pub-3940256099942544~3347511713</string>\n'
        '    <string name="banner_id" translatable="false">ca-app-pub-3940256099942544/6300978111</string>\n')
def run(mod, keys, en, tr, extra_langs=()):
    probs = write_all(mod, keys, en, tr, BASE)
    set_languages(mod, LANGS + list(extra_langs))
    missing = [l for l in LANGS + list(extra_langs) if l not in tr]
    print(mod, 'languages', len(tr), 'problems', probs, 'missing', missing)
