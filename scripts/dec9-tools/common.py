"""Shared helpers for writing Android string files and Play listing files for the Dec 7 batch."""
import os, re
R = '/home/claude/clockwithseconds'
LANGS = ['es', 'pt', 'de', 'ru', 'iw', 'it', 'tr', 'in', 'ar', 'ja', 'ko', 'pl', 'nl', 'ro', 'th', 'uk', 'vi']
# Play Console language names/codes used in the translation import file.
PLAY = {'es': ('Spanish (Latin America)', 'es-419'), 'pt': ('Portuguese (Brazil)', 'pt-BR'), 'de': ('German', 'de-DE'),
        'ru': ('Russian', 'ru-RU'), 'iw': ('Hebrew', 'iw-IL'), 'it': ('Italian', 'it-IT'), 'tr': ('Turkish', 'tr-TR'),
        'in': ('Indonesian', 'id'), 'ar': ('Arabic', 'ar'), 'ja': ('Japanese', 'ja-JP'), 'ko': ('Korean', 'ko-KR'),
        'pl': ('Polish', 'pl-PL'), 'nl': ('Dutch', 'nl-NL'), 'ro': ('Romanian', 'ro'), 'th': ('Thai', 'th'),
        'uk': ('Ukrainian', 'uk'), 'vi': ('Vietnamese', 'vi'), 'hi': ('Hindi', 'hi-IN'), 'mr': ('Marathi', 'mr-IN'),
        'gu': ('Gujarati', 'gu'), 'ur': ('Urdu', 'ur')}

def esc(s):
    s = s.replace('&', '&amp;').replace('<', '&lt;').replace("'", "\\'").replace('"', '\\"')
    return s.replace('\n', '\\n')

def privacy(lang):
    """Reuses the 'Privacy settings' wording already shipped in WiFi QR."""
    x = open(f'{R}/wifiqr/src/main/res/values-{lang}/strings.xml', encoding='utf-8').read()
    return re.search(r'name="privacy_settings">(.*?)</string>', x).group(1)

def write_strings(mod, lang, pairs, raw_extra=''):
    d = f'{R}/{mod}/src/main/res/values' + (f'-{lang}' if lang else '')
    os.makedirs(d, exist_ok=True)
    body = '\n'.join(f'    <string name="{k}">{esc(v)}</string>' for k, v in pairs)
    if lang and lang in LANGS:
        body += f'\n    <string name="privacy_settings">{privacy(lang)}</string>'
    open(f'{d}/strings.xml', 'w', encoding='utf-8').write(
        f'<?xml version="1.0" encoding="utf-8"?>\n<resources>\n{raw_extra}{body}\n</resources>\n')

# Real AdMob IDs (created 7 Dec 2026 in the pub-3328090379611973 account): app ID, banner unit.
ADS = {'widevine': ('1302974698', '3737566348'), 'tolagram': ('5980586308', '2041341294'),
       'camera2': ('5789014617', '6911679546'), 'poojabell': ('5382975450', '5446554635'),
       'headphonealarm': ('4426090778', '7953117298'), 'juliandate': ('7119702728', '2921437419'),
       'cribbage': ('6182025576', '1608355744'), 'chovihar': ('8239670714', '3180457712'),
       'bingocaller': ('4868943906', '1867376040'),
       # created 13 Dec 2026
       'weathernearme': ('1827524195', '8692315442'), 'invisiblechar': ('8745779623', '5455457212'),
       'redlight': ('3082389402', '9456226061'), 'compasscoords': ('1635952507', '8819987151'),
       'colorpicker': ('5516981054', '3376088783'), 'extradim': ('4203899389', '2890817713')}

def write_all(mod, keys, en, tr, base_extra):
    """en: list of English values; tr: {lang: list}; base_extra: raw XML lines for the default file."""
    problems = []
    if mod in ADS:
        base_extra = (base_extra.replace('ca-app-pub-3940256099942544~3347511713', 'ca-app-pub-3328090379611973~' + ADS[mod][0])
                      .replace('ca-app-pub-3940256099942544/6300978111', 'ca-app-pub-3328090379611973/' + ADS[mod][1])
                      .replace("AdMob IDs: Google's public test IDs until the real AdMob app exists. Replace before release.",
                               'AdMob IDs in the talieveandgigi AdMob account'))
    write_strings(mod, '', list(zip(keys, en)) + [('privacy_settings', 'Privacy settings')], base_extra)
    for lang, vals in tr.items():
        if len(vals) != len(keys):
            problems.append((mod, lang, 'count', len(vals), len(keys))); continue
        for k, e, v in zip(keys, en, vals):
            if sorted(re.findall(r'%\d\$[sd]', e)) != sorted(re.findall(r'%\d\$[sd]', v)):
                problems.append((mod, lang, k, 'placeholders'))
        write_strings(mod, lang, list(zip(keys, vals)))
    return problems

def set_languages(mod, langs):
    p = f'{R}/{mod}/build.gradle.kts'; s = open(p).read()
    s = re.sub(r'resourceConfigurations \+= listOf\([^)]*\)',
               'resourceConfigurations += listOf(' + ', '.join(f'"{l}"' for l in ['en'] + langs) + ')', s)
    open(p, 'w').write(s)

def write_listing(path, listing, foot=None):
    """listing: {lang: (title, short, full)} -> the text file pasted into Play's translation import."""
    out, problems = [], []
    for lang, (title, short, full) in listing.items():
        name, code = PLAY[lang]
        if len(title) > 30: problems.append((lang, 'title', len(title)))
        if len(short) > 80: problems.append((lang, 'short', len(short)))
        if foot and lang in foot: full = full + '\n\n' + foot[lang]
        if len(full) > 4000: problems.append((lang, 'full', len(full)))
        out.append(f'=== Language: {name} ({code}) ===\nApp name: {title}\nShort description: {short}\nFull description:\n{full}\n')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, 'w', encoding='utf-8').write('\n'.join(out))
    return problems
