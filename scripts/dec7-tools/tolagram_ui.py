import sys; sys.path.insert(0, '/home/claude/tr4'); from common import *
KEYS = ['app_name','unit_tola','unit_masha','unit_ratti','unit_gram','breakdown','rate_per_tola','rate_per_10g','price','rate_hint','tola_standard','tola_ten','note']
B = "%1$s {t}  %2$s {m}  %3$s {r}"
EN = ["Tola Gram Converter", "Tola", "Masha", "Ratti", "Gram", B.format(t='tola', m='masha', r='ratti'), "Rate per tola", "Rate per 10 g", "Price: %1$s",
 "Type today's rate to see the price. Tap the rate line again to switch between per tola and per 10 g.", "1 tola = 11.664 g", "1 tola = 10 g",
 "1 tola = 12 masha = 96 ratti. Jewellers in India often count a tola as 10 grams; pick the size your jeweller uses."]
def L(name, t, m, r, g, rt, r10, price, hint, note, s1="1 tola = 11.664 g", s2="1 tola = 10 g"):
    return [name, t, m, r, g, B.format(t=t.lower() if t.isascii() else t, m=m.lower() if m.isascii() else m, r=r.lower() if r.isascii() else r), rt, r10, price, hint, s1, s2, note]
TR = {
'hi': L("तोला ग्राम कन्वर्टर", "तोला", "माशा", "रत्ती", "ग्राम", "भाव प्रति तोला", "भाव प्रति 10 ग्राम", "कीमत: %1$s",
 "कीमत देखने के लिए आज का भाव लिखें। प्रति तोला और प्रति 10 ग्राम के बीच बदलने के लिए भाव वाली पंक्ति को दोबारा दबाएँ।",
 "1 तोला = 12 माशा = 96 रत्ती। भारत में कई ज्वेलर 1 तोला को 10 ग्राम मानते हैं; आपका ज्वेलर जो माप मानता है, वही चुनें।", "1 तोला = 11.664 ग्राम", "1 तोला = 10 ग्राम"),
'mr': L("तोळा ग्रॅम कन्व्हर्टर", "तोळा", "मासा", "गुंज", "ग्रॅम", "भाव प्रति तोळा", "भाव प्रति 10 ग्रॅम", "किंमत: %1$s",
 "किंमत पाहण्यासाठी आजचा भाव लिहा. प्रति तोळा आणि प्रति 10 ग्रॅम यांमध्ये बदलण्यासाठी भावाच्या ओळीवर पुन्हा टॅप करा.",
 "1 तोळा = 12 मासे = 96 गुंजा. भारतात अनेक सराफ 1 तोळा म्हणजे 10 ग्रॅम धरतात; तुमचा सराफ जे माप धरतो ते निवडा.", "1 तोळा = 11.664 ग्रॅम", "1 तोळा = 10 ग्रॅम"),
'gu': L("તોલા ગ્રામ કન્વર્ટર", "તોલા", "માશા", "રતી", "ગ્રામ", "ભાવ પ્રતિ તોલા", "ભાવ પ્રતિ 10 ગ્રામ", "કિંમત: %1$s",
 "કિંમત જોવા માટે આજનો ભાવ લખો. પ્રતિ તોલા અને પ્રતિ 10 ગ્રામ વચ્ચે બદલવા ભાવની લાઇન પર ફરી ટૅપ કરો.",
 "1 તોલા = 12 માશા = 96 રતી. ભારતમાં ઘણા ઝવેરી 1 તોલાને 10 ગ્રામ ગણે છે; તમારા ઝવેરી જે માપ ગણે છે તે પસંદ કરો.", "1 તોલા = 11.664 ગ્રામ", "1 તોલા = 10 ગ્રામ"),
'ur': L("تولہ گرام کنورٹر", "تولہ", "ماشہ", "رتی", "گرام", "ریٹ فی تولہ", "ریٹ فی 10 گرام", "قیمت: %1$s",
 "قیمت دیکھنے کے لیے آج کا ریٹ لکھیں۔ فی تولہ اور فی 10 گرام کے درمیان بدلنے کے لیے ریٹ والی لائن کو دوبارہ دبائیں۔",
 "1 تولہ = 12 ماشہ = 96 رتی۔ بھارت میں کئی جیولر 1 تولہ کو 10 گرام مانتے ہیں؛ جو پیمانہ آپ کا جیولر استعمال کرتا ہے وہی چنیں۔", "1 تولہ = 11.664 گرام", "1 تولہ = 10 گرام"),
'es': L("Conversor Tola Gramo", "Tola", "Masha", "Ratti", "Gramo", "Precio por tola", "Precio por 10 g", "Valor: %1$s",
 "Escribe el precio de hoy para ver el valor. Toca otra vez la línea del precio para cambiar entre por tola y por 10 g.",
 "1 tola = 12 masha = 96 ratti. Muchos joyeros de la India cuentan una tola como 10 gramos; elige el tamaño que usa tu joyero."),
'pt': L("Conversor Tola Grama", "Tola", "Masha", "Ratti", "Grama", "Preço por tola", "Preço por 10 g", "Valor: %1$s",
 "Digite o preço de hoje para ver o valor. Toque de novo na linha do preço para alternar entre por tola e por 10 g.",
 "1 tola = 12 masha = 96 ratti. Muitos joalheiros na Índia contam uma tola como 10 gramas; escolha o tamanho que o seu joalheiro usa."),
'de': L("Tola Gramm Umrechner", "Tola", "Masha", "Ratti", "Gramm", "Preis pro Tola", "Preis pro 10 g", "Wert: %1$s",
 "Gib den heutigen Preis ein, um den Wert zu sehen. Tippe erneut auf die Preiszeile, um zwischen pro Tola und pro 10 g zu wechseln.",
 "1 Tola = 12 Masha = 96 Ratti. Juweliere in Indien rechnen eine Tola oft als 10 Gramm; wähle die Größe, die dein Juwelier verwendet."),
'ru': L("Конвертер тола в граммы", "Тола", "Маша", "Ратти", "Грамм", "Цена за толу", "Цена за 10 г", "Стоимость: %1$s",
 "Введите сегодняшнюю цену, чтобы увидеть стоимость. Нажмите на строку цены ещё раз, чтобы переключить «за толу» и «за 10 г».",
 "1 тола = 12 маша = 96 ратти. Ювелиры в Индии часто считают толу равной 10 граммам; выберите тот размер, которым пользуется ваш ювелир.", "1 тола = 11,664 г", "1 тола = 10 г"),
'iw': L("ממיר טולה לגרם", "טולה", "מאשה", "רטי", "גרם", "מחיר לטולה", "מחיר ל-10 גרם", "שווי: %1$s",
 "מקלידים את המחיר של היום כדי לראות את השווי. נגיעה נוספת בשורת המחיר מחליפה בין מחיר לטולה למחיר ל-10 גרם.",
 "טולה אחת = 12 מאשה = 96 רטי. צורפים בהודו סופרים לעיתים קרובות טולה כ-10 גרם; בוחרים את הגודל שהצורף שלך משתמש בו.", "טולה אחת = 11.664 גרם", "טולה אחת = 10 גרם"),
'it': L("Convertitore Tola Grammi", "Tola", "Masha", "Ratti", "Grammo", "Prezzo per tola", "Prezzo per 10 g", "Valore: %1$s",
 "Scrivi il prezzo di oggi per vedere il valore. Tocca di nuovo la riga del prezzo per passare da per tola a per 10 g.",
 "1 tola = 12 masha = 96 ratti. In India molti gioiellieri contano una tola come 10 grammi; scegli la misura usata dal tuo gioielliere."),
'tr': L("Tola Gram Dönüştürücü", "Tola", "Maşa", "Ratti", "Gram", "Tola başına fiyat", "10 g başına fiyat", "Tutar: %1$s",
 "Tutarı görmek için bugünkü fiyatı yazın. Tola başına ve 10 g başına arasında geçiş yapmak için fiyat satırına tekrar dokunun.",
 "1 tola = 12 maşa = 96 ratti. Hindistan'daki kuyumcular bir tolayı çoğu zaman 10 gram sayar; kuyumcunuzun kullandığı ölçüyü seçin."),
'in': L("Konverter Tola Gram", "Tola", "Masha", "Ratti", "Gram", "Harga per tola", "Harga per 10 g", "Nilai: %1$s",
 "Ketik harga hari ini untuk melihat nilainya. Ketuk lagi baris harga untuk beralih antara per tola dan per 10 g.",
 "1 tola = 12 masha = 96 ratti. Toko emas di India sering menghitung satu tola sebagai 10 gram; pilih ukuran yang dipakai toko emas Anda."),
'ar': L("محول تولة غرام", "تولة", "ماشة", "رتي", "غرام", "السعر لكل تولة", "السعر لكل 10 غرام", "القيمة: %1$s",
 "اكتب سعر اليوم لمعرفة القيمة. اضغط على سطر السعر مرة أخرى للتبديل بين السعر لكل تولة ولكل 10 غرام.",
 "1 تولة = 12 ماشة = 96 رتي. كثير من الصاغة في الهند يحسبون التولة 10 غرامات؛ اختر المقاس الذي يستخدمه صائغك.", "1 تولة = 11.664 غرام", "1 تولة = 10 غرام"),
'ja': L("トラ・グラム換算", "トラ", "マーシャ", "ラッティ", "グラム", "1トラあたりの価格", "10gあたりの価格", "金額：%1$s",
 "今日の価格を入力すると金額が表示されます。価格の行をもう一度タップすると、1トラあたりと10gあたりを切り替えられます。",
 "1トラ＝12マーシャ＝96ラッティ。インドの宝石店では1トラを10グラムとして数えることがよくあります。お使いの店に合うほうを選んでください。", "1トラ＝11.664g", "1トラ＝10g"),
'ko': L("톨라 그램 변환기", "톨라", "마샤", "라티", "그램", "톨라당 시세", "10g당 시세", "금액: %1$s",
 "오늘 시세를 입력하면 금액이 표시됩니다. 시세 줄을 한 번 더 누르면 톨라당과 10g당을 바꿀 수 있습니다.",
 "1톨라 = 12마샤 = 96라티. 인도 보석상은 1톨라를 10그램으로 계산하는 경우가 많습니다. 이용하는 보석상이 쓰는 기준을 선택하세요.", "1톨라 = 11.664g", "1톨라 = 10g"),
'pl': L("Przelicznik tola na gramy", "Tola", "Masza", "Ratti", "Gram", "Cena za tolę", "Cena za 10 g", "Wartość: %1$s",
 "Wpisz dzisiejszą cenę, aby zobaczyć wartość. Dotknij wiersza ceny jeszcze raz, aby przełączyć między ceną za tolę a ceną za 10 g.",
 "1 tola = 12 masza = 96 ratti. Jubilerzy w Indiach często liczą tolę jako 10 gramów; wybierz wielkość, której używa Twój jubiler."),
'nl': L("Tola Gram Omrekenen", "Tola", "Masha", "Ratti", "Gram", "Prijs per tola", "Prijs per 10 g", "Waarde: %1$s",
 "Typ de prijs van vandaag om de waarde te zien. Tik nog eens op de prijsregel om te wisselen tussen per tola en per 10 g.",
 "1 tola = 12 masha = 96 ratti. Juweliers in India rekenen een tola vaak als 10 gram; kies de maat die jouw juwelier gebruikt."),
'ro': L("Convertor Tola Gram", "Tola", "Masha", "Ratti", "Gram", "Preț pe tola", "Preț pe 10 g", "Valoare: %1$s",
 "Scrie prețul de azi ca să vezi valoarea. Atinge din nou rândul prețului pentru a comuta între pe tola și pe 10 g.",
 "1 tola = 12 masha = 96 ratti. Bijutierii din India socotesc adesea o tola ca 10 grame; alege mărimea folosită de bijutierul tău."),
'th': L("แปลงโทลาเป็นกรัม", "โทลา", "มาชา", "รัตติ", "กรัม", "ราคาต่อโทลา", "ราคาต่อ 10 กรัม", "มูลค่า: %1$s",
 "พิมพ์ราคาวันนี้เพื่อดูมูลค่า แตะบรรทัดราคาอีกครั้งเพื่อสลับระหว่างราคาต่อโทลาและต่อ 10 กรัม",
 "1 โทลา = 12 มาชา = 96 รัตติ ร้านทองในอินเดียมักนับ 1 โทลาเป็น 10 กรัม เลือกขนาดที่ร้านของคุณใช้", "1 โทลา = 11.664 กรัม", "1 โทลา = 10 กรัม"),
'uk': L("Конвертер тола в грами", "Тола", "Маша", "Ратті", "Грам", "Ціна за толу", "Ціна за 10 г", "Вартість: %1$s",
 "Введіть сьогоднішню ціну, щоб побачити вартість. Торкніться рядка ціни ще раз, щоб перемкнути «за толу» та «за 10 г».",
 "1 тола = 12 маша = 96 ратті. Ювеліри в Індії часто рахують толу як 10 грамів; виберіть той розмір, яким користується ваш ювелір.", "1 тола = 11,664 г", "1 тола = 10 г"),
'vi': L("Đổi Tola sang Gram", "Tola", "Masha", "Ratti", "Gam", "Giá mỗi tola", "Giá mỗi 10 g", "Thành tiền: %1$s",
 "Nhập giá hôm nay để xem thành tiền. Chạm lại vào dòng giá để chuyển giữa giá mỗi tola và giá mỗi 10 g.",
 "1 tola = 12 masha = 96 ratti. Tiệm vàng ở Ấn Độ thường tính một tola là 10 gam; hãy chọn cỡ mà tiệm của bạn dùng."),
}
EXTRA = '''    <!-- AdMob IDs: Google's public test IDs until the real AdMob app exists. Replace before release. -->
    <string name="admob_app_id" translatable="false">ca-app-pub-3940256099942544~3347511713</string>
    <string name="banner_id" translatable="false">ca-app-pub-3940256099942544/6300978111</string>
'''
if __name__ == '__main__':
    probs = write_all('tolagram', KEYS, EN, TR, EXTRA)
    # the four South Asian languages are not in the usual 17, so they need their own privacy line
    P = {'hi': 'गोपनीयता सेटिंग', 'mr': 'गोपनीयता सेटिंग्ज', 'gu': 'ગોપનીયતા સેટિંગ્સ', 'ur': 'رازداری کی ترتیبات'}
    for lang, txt in P.items():
        p = f'{R}/tolagram/src/main/res/values-{lang}/strings.xml'
        s = open(p, encoding='utf-8').read().replace('</resources>', f'    <string name="privacy_settings">{txt}</string>\n</resources>')
        open(p, 'w', encoding='utf-8').write(s)
    set_languages('tolagram', LANGS + ['hi', 'mr', 'gu', 'ur'])
    print('problems:', probs, [ (l, len(v[0])) for l, v in TR.items() if len(v[0]) > 30])
