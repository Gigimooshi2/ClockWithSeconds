from base6 import *
KEYS = ['app_name','allow_camera','allow_button','copy_hex','freeze','resume','copied','no_camera']
EN = ["Color Picker from Camera","Allow the camera to read colors. The picture stays on your phone and nothing is saved.","Allow camera","Copy HEX","Freeze","Resume","Copied","No camera was found on this device"]
TR = {
'es': ["Selector de color con cámara","Permite la cámara para leer colores. La imagen no sale de tu teléfono y no se guarda nada.","Permitir cámara","Copiar HEX","Congelar","Reanudar","Copiado","No se encontró ninguna cámara en este dispositivo"],
'pt': ["Seletor de cores pela câmera","Permita a câmera para ler cores. A imagem fica no seu celular e nada é salvo.","Permitir câmera","Copiar HEX","Congelar","Retomar","Copiado","Nenhuma câmera foi encontrada neste aparelho"],
'de': ["Farbwähler mit Kamera","Erlaube die Kamera, um Farben zu lesen. Das Bild bleibt auf deinem Handy, nichts wird gespeichert.","Kamera erlauben","HEX kopieren","Einfrieren","Fortsetzen","Kopiert","Auf diesem Gerät wurde keine Kamera gefunden"],
'ru': ["Пипетка цвета с камеры","Разрешите камеру, чтобы определять цвета. Изображение остаётся на телефоне и не сохраняется.","Разрешить камеру","Копировать HEX","Заморозить","Продолжить","Скопировано","На этом устройстве камера не найдена"],
'iw': ["בוחר צבעים מהמצלמה","מאשרים את המצלמה כדי לזהות צבעים. התמונה נשארת בטלפון ושום דבר לא נשמר.","אישור מצלמה","העתקת HEX","הקפאה","המשך","הועתק","לא נמצאה מצלמה במכשיר הזה"],
'it': ["Selettore colori da fotocamera","Consenti la fotocamera per leggere i colori. L'immagine resta sul telefono e non viene salvato nulla.","Consenti fotocamera","Copia HEX","Blocca","Riprendi","Copiato","Nessuna fotocamera trovata su questo dispositivo"],
'tr': ["Kameradan Renk Seçici","Renkleri okumak için kameraya izin verin. Görüntü telefonunuzda kalır, hiçbir şey kaydedilmez.","Kameraya izin ver","HEX kopyala","Dondur","Devam et","Kopyalandı","Bu cihazda kamera bulunamadı"],
'in': ["Pemilih Warna dari Kamera","Izinkan kamera untuk membaca warna. Gambar tetap di ponsel Anda dan tidak ada yang disimpan.","Izinkan kamera","Salin HEX","Bekukan","Lanjutkan","Disalin","Tidak ada kamera di perangkat ini"],
'ar': ["منتقي الألوان من الكاميرا","اسمح بالكاميرا لقراءة الألوان. تبقى الصورة على هاتفك ولا يُحفظ أي شيء.","السماح بالكاميرا","نسخ HEX","تثبيت","متابعة","تم النسخ","لم يتم العثور على كاميرا في هذا الجهاز"],
'ja': ["カメラでカラーピッカー","色を読み取るにはカメラを許可してください。映像は端末の外に出ず、保存もされません。","カメラを許可","HEXをコピー","固定","再開","コピーしました","この端末にカメラが見つかりません"],
'ko': ["카메라 색상 추출기","색을 읽으려면 카메라를 허용하세요. 영상은 휴대폰에만 있고 아무것도 저장되지 않습니다.","카메라 허용","HEX 복사","고정","다시 시작","복사됨","이 기기에서 카메라를 찾을 수 없습니다"],
'pl': ["Próbnik kolorów z aparatu","Zezwól na aparat, aby odczytywać kolory. Obraz zostaje w telefonie i nic nie jest zapisywane.","Zezwól na aparat","Kopiuj HEX","Zatrzymaj","Wznów","Skopiowano","Na tym urządzeniu nie znaleziono aparatu"],
'nl': ["Kleurkiezer met camera","Sta de camera toe om kleuren te lezen. Het beeld blijft op je telefoon en er wordt niets opgeslagen.","Camera toestaan","HEX kopiëren","Bevriezen","Hervatten","Gekopieerd","Geen camera gevonden op dit apparaat"],
'ro': ["Selector de culori cu camera","Permite camera pentru a citi culorile. Imaginea rămâne pe telefon și nu se salvează nimic.","Permite camera","Copiază HEX","Îngheață","Continuă","Copiat","Nu s-a găsit nicio cameră pe acest dispozitiv"],
'th': ["ตัวเลือกสีจากกล้อง","อนุญาตกล้องเพื่ออ่านค่าสี ภาพจะอยู่ในโทรศัพท์ของคุณและไม่มีการบันทึกใด ๆ","อนุญาตกล้อง","คัดลอก HEX","หยุดภาพ","ทำต่อ","คัดลอกแล้ว","ไม่พบกล้องในอุปกรณ์นี้"],
'uk': ["Піпетка кольору з камери","Дозвольте камеру, щоб визначати кольори. Зображення залишається на телефоні й не зберігається.","Дозволити камеру","Копіювати HEX","Заморозити","Продовжити","Скопійовано","На цьому пристрої камеру не знайдено"],
'vi': ["Chọn màu từ camera","Cho phép camera để đọc màu. Hình ảnh chỉ nằm trên điện thoại và không có gì được lưu.","Cho phép camera","Sao chép HEX","Giữ màu","Tiếp tục","Đã sao chép","Không tìm thấy camera trên thiết bị này"],
}
if __name__ == '__main__': run('colorpicker', KEYS, EN, TR)
