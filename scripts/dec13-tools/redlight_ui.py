from base6 import *
KEYS = ['app_name','brightness','intensity','hint_tap']
EN = ["Red Light Screen","Brightness: %1$d%%","Red level: %1$d%%","Tap the red area to hide these controls. Tap again to bring them back."]
TR = {
'es': ["Pantalla de luz roja","Brillo: %1$d%%","Nivel de rojo: %1$d%%","Toca la zona roja para ocultar estos controles. Toca otra vez para mostrarlos."],
'pt': ["Tela de luz vermelha","Brilho: %1$d%%","Nível de vermelho: %1$d%%","Toque na área vermelha para ocultar estes controles. Toque de novo para mostrá-los."],
'de': ["Rotlicht-Bildschirm","Helligkeit: %1$d%%","Rotstufe: %1$d%%","Tippe auf die rote Fläche, um diese Regler auszublenden. Tippe erneut, um sie wieder zu zeigen."],
'ru': ["Красный экран","Яркость: %1$d%%","Уровень красного: %1$d%%","Нажмите на красную область, чтобы скрыть настройки. Нажмите ещё раз, чтобы вернуть их."],
'iw': ["מסך אור אדום","בהירות: %1$d%%","עוצמת האדום: %1$d%%","נוגעים באזור האדום כדי להסתיר את הפקדים. נגיעה נוספת מחזירה אותם."],
'it': ["Schermo a luce rossa","Luminosità: %1$d%%","Livello di rosso: %1$d%%","Tocca l'area rossa per nascondere questi comandi. Tocca di nuovo per mostrarli."],
'tr': ["Kırmızı Işık Ekranı","Parlaklık: %%%1$d","Kırmızı düzeyi: %%%1$d","Bu ayarları gizlemek için kırmızı alana dokunun. Geri getirmek için tekrar dokunun."],
'in': ["Layar Lampu Merah","Kecerahan: %1$d%%","Tingkat merah: %1$d%%","Ketuk area merah untuk menyembunyikan kontrol ini. Ketuk lagi untuk menampilkannya."],
'ar': ["شاشة الضوء الأحمر","السطوع: %1$d%%","درجة الأحمر: %1$d%%","اضغط على المنطقة الحمراء لإخفاء عناصر التحكم. اضغط مرة أخرى لإظهارها."],
'ja': ["赤色ライト画面","明るさ: %1$d%%","赤の強さ: %1$d%%","赤い部分をタップすると操作パネルが隠れます。もう一度タップすると表示されます。"],
'ko': ["빨간 조명 화면","밝기: %1$d%%","빨강 세기: %1$d%%","빨간 영역을 탭하면 조절 메뉴가 숨겨집니다. 다시 탭하면 나타납니다."],
'pl': ["Czerwony ekran","Jasność: %1$d%%","Poziom czerwieni: %1$d%%","Dotknij czerwonego obszaru, aby ukryć te suwaki. Dotknij ponownie, aby je pokazać."],
'nl': ["Rood licht scherm","Helderheid: %1$d%%","Roodniveau: %1$d%%","Tik op het rode vlak om deze knoppen te verbergen. Tik opnieuw om ze terug te halen."],
'ro': ["Ecran cu lumină roșie","Luminozitate: %1$d%%","Nivel de roșu: %1$d%%","Atinge zona roșie pentru a ascunde aceste comenzi. Atinge din nou pentru a le afișa."],
'th': ["หน้าจอแสงสีแดง","ความสว่าง: %1$d%%","ระดับสีแดง: %1$d%%","แตะพื้นที่สีแดงเพื่อซ่อนตัวควบคุม แตะอีกครั้งเพื่อแสดง"],
'uk': ["Червоний екран","Яскравість: %1$d%%","Рівень червоного: %1$d%%","Торкніться червоної області, щоб сховати налаштування. Торкніться ще раз, щоб повернути їх."],
'vi': ["Màn hình ánh sáng đỏ","Độ sáng: %1$d%%","Mức đỏ: %1$d%%","Chạm vào vùng màu đỏ để ẩn các nút điều chỉnh. Chạm lần nữa để hiện lại."],
}
if __name__ == '__main__': run('redlight', KEYS, EN, TR)
