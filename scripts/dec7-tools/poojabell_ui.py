import sys; sys.path.insert(0, '/home/claude/tr4'); from common import *
import widevine_ui
KEYS = ['app_name','hint_tap','bell_hand','bell_temple','shake','aarti','minutes','start','stop']
EN = ["Pooja Bell", "Tap the bell to ring it", "Hand bell (ghanti)", "Temple bell (ghanta)", "Shake the phone to ring", "Aarti: ring by itself", "%1$d min", "Start", "Stop"]
TR = {
'hi': ["पूजा घंटी", "घंटी बजाने के लिए उसे छुएँ", "हाथ की घंटी", "मंदिर का घंटा", "फ़ोन हिलाकर बजाएँ", "आरती: अपने आप बजे", "%1$d मिनट", "शुरू", "रोकें"],
'mr': ["पूजा घंटा", "घंटा वाजवण्यासाठी त्यावर टॅप करा", "हातातील घंटी", "देवळातील घंटा", "फोन हलवून वाजवा", "आरती: आपोआप वाजू द्या", "%1$d मिनिटे", "सुरू", "थांबवा"],
'gu': ["પૂજા ઘંટડી", "ઘંટડી વગાડવા તેના પર ટૅપ કરો", "હાથની ઘંટડી", "મંદિરનો ઘંટ", "ફોન હલાવીને વગાડો", "આરતી: આપમેળે વાગે", "%1$d મિનિટ", "શરૂ", "બંધ"],
'es': ["Campana de Puja", "Toca la campana para hacerla sonar", "Campanilla de mano (ghanti)", "Campana de templo (ghanta)", "Agita el teléfono para tocar", "Aarti: que suene sola", "%1$d min", "Iniciar", "Parar"],
'pt': ["Sino de Puja", "Toque no sino para tocá-lo", "Sineta de mão (ghanti)", "Sino de templo (ghanta)", "Agite o celular para tocar", "Aarti: tocar sozinho", "%1$d min", "Iniciar", "Parar"],
'de': ["Puja-Glocke", "Tippe auf die Glocke, um sie zu läuten", "Handglocke (Ghanti)", "Tempelglocke (Ghanta)", "Handy schütteln zum Läuten", "Aarti: von selbst läuten", "%1$d Min.", "Start", "Stopp"],
'ru': ["Колокольчик для пуджи", "Коснитесь колокольчика, чтобы позвонить", "Ручной колокольчик (гханти)", "Храмовый колокол (гханта)", "Звонить встряхиванием телефона", "Арати: звонить самому", "%1$d мин", "Старт", "Стоп"],
'iw': ["פעמון פוג'ה", "נוגעים בפעמון כדי לצלצל", "פעמון יד (גהנטי)", "פעמון מקדש (גהנטה)", "מנערים את הטלפון כדי לצלצל", "אראטי: מצלצל לבד", "%1$d דק'", "התחלה", "עצירה"],
'it': ["Campana Puja", "Tocca la campana per suonarla", "Campanella a mano (ghanti)", "Campana del tempio (ghanta)", "Scuoti il telefono per suonare", "Aarti: suona da sola", "%1$d min", "Avvia", "Ferma"],
'tr': ["Puja Zili", "Çalmak için zile dokunun", "El zili (ghanti)", "Tapınak çanı (ghanta)", "Çalmak için telefonu sallayın", "Aarti: kendi kendine çalsın", "%1$d dk", "Başlat", "Durdur"],
'in': ["Lonceng Puja", "Ketuk lonceng untuk membunyikannya", "Lonceng tangan (ghanti)", "Lonceng kuil (ghanta)", "Goyangkan ponsel untuk membunyikan", "Aarti: berbunyi sendiri", "%1$d mnt", "Mulai", "Berhenti"],
'ar': ["جرس البوجا", "المس الجرس ليرنّ", "جرس يدوي (غانتي)", "جرس المعبد (غانتا)", "هزّ الهاتف ليرنّ", "آرتي: يرنّ تلقائيًا", "%1$d د", "بدء", "إيقاف"],
'ja': ["プージャの鐘", "鐘をタップして鳴らします", "手持ちの鈴（ガンティ）", "寺院の鐘（ガンタ）", "スマホを振って鳴らす", "アールティ：自動で鳴らす", "%1$d分", "開始", "停止"],
'ko': ["푸자 종", "종을 눌러 울리세요", "손 종(간티)", "사원 종(간타)", "휴대폰을 흔들어 울리기", "아르티: 자동으로 울리기", "%1$d분", "시작", "정지"],
'pl': ["Dzwonek do pudży", "Dotknij dzwonka, aby zadzwonić", "Dzwonek ręczny (ghanti)", "Dzwon świątynny (ghanta)", "Potrząśnij telefonem, aby zadzwonić", "Aarti: dzwoni sam", "%1$d min", "Start", "Stop"],
'nl': ["Pooja-bel", "Tik op de bel om te luiden", "Handbel (ghanti)", "Tempelbel (ghanta)", "Schud de telefoon om te luiden", "Aarti: vanzelf luiden", "%1$d min", "Start", "Stop"],
'ro': ["Clopoțel Puja", "Atinge clopoțelul ca să sune", "Clopoțel de mână (ghanti)", "Clopot de templu (ghanta)", "Scutură telefonul ca să sune", "Aarti: sună singur", "%1$d min", "Start", "Stop"],
'th': ["ระฆังบูชา", "แตะระฆังเพื่อสั่น", "กระดิ่งมือ (กันตี)", "ระฆังวัด (กันตา)", "เขย่าโทรศัพท์เพื่อสั่นระฆัง", "อารตี: สั่นเองอัตโนมัติ", "%1$d นาที", "เริ่ม", "หยุด"],
'uk': ["Дзвіночок для пуджі", "Торкніться дзвіночка, щоб подзвонити", "Ручний дзвіночок (гханті)", "Храмовий дзвін (гханта)", "Дзвонити струшуванням телефона", "Араті: дзвонить сам", "%1$d хв", "Старт", "Стоп"],
'vi': ["Chuông Puja", "Chạm vào chuông để rung", "Chuông tay (ghanti)", "Chuông đền (ghanta)", "Lắc điện thoại để rung chuông", "Aarti: tự rung", "%1$d phút", "Bắt đầu", "Dừng"],
}
EXTRA = widevine_ui.EXTRA.split('    <string name="row_system_id"')[0]
if __name__ == '__main__':
    probs = write_all('poojabell', KEYS, EN, TR, EXTRA)
    P = {'hi': 'गोपनीयता सेटिंग', 'mr': 'गोपनीयता सेटिंग्ज', 'gu': 'ગોપનીયતા સેટિંગ્સ'}
    for lang, txt in P.items():
        p = f'{R}/poojabell/src/main/res/values-{lang}/strings.xml'
        s = open(p, encoding='utf-8').read().replace('</resources>', f'    <string name="privacy_settings">{txt}</string>\n</resources>')
        open(p, 'w', encoding='utf-8').write(s)
    set_languages('poojabell', LANGS + ['hi', 'mr', 'gu'])
    print('problems:', probs)
