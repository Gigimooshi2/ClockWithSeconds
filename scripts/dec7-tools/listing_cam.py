import sys; sys.path.insert(0, '/home/claude/tr4'); sys.path.insert(0, '/home/claude'); from common import *
from tr3_listing import FOOT
C = "Camera2 API Level Checker"
def F(intro, why, bullets, note):
    return intro + "\n\n" + why + "\n\n" + "\n".join("• " + b for b in bullets) + "\n\n" + note
CAM = {
'es': (C, "Mira si tu cámara es Legacy, Limited, Full o Level 3, con RAW y modo manual.", F(
 "Camera2 API Level Checker revisa todas las cámaras de tu teléfono y muestra su nivel de compatibilidad con Camera2: Legacy, Limited, Full o Level 3.",
 "Las apps de cámara manual y los mods de cámara necesitan Full o Level 3 para desbloquear los controles manuales y el RAW.",
 ["El nivel de la cámara principal, en grande, con su significado", "Todas las cámaras: trasera, frontal y lentes adicionales", "Fotos RAW, obturación e ISO manuales, posprocesado manual, ráfaga", "Enfoque automático, estabilización óptica y flash", "Resolución del sensor, distancia focal, apertura, rango ISO y velocidades de obturación", "Copia o comparte el informe", "Sin permiso de cámara: la app nunca abre tu cámara", "Funciona sin conexión"],
 "La app muestra lo que cada cámara informa sobre sí misma. No puede subir el nivel: lo fija el fabricante.")),
'pt': (C, "Veja se sua câmera é Legacy, Limited, Full ou Level 3, com RAW e modo manual.", F(
 "O Camera2 API Level Checker verifica todas as câmeras do seu celular e mostra o nível de suporte à Camera2: Legacy, Limited, Full ou Level 3.",
 "Apps de câmera manual e mods de câmera precisam de Full ou Level 3 para liberar os controles manuais e o RAW.",
 ["O nível da câmera principal em destaque, com o que ele significa", "Todas as câmeras: traseira, frontal e lentes extras", "Fotos RAW, obturador e ISO manuais, pós-processamento manual, disparo contínuo", "Foco automático, estabilização óptica e flash", "Resolução do sensor, distância focal, abertura, faixa de ISO e velocidades do obturador", "Copie ou compartilhe o relatório", "Sem permissão de câmera: o app nunca abre sua câmera", "Funciona offline"],
 "O app mostra o que cada câmera informa sobre si mesma. Ele não pode aumentar o nível: isso é definido pelo fabricante.")),
'de': (C, "Ist deine Kamera Legacy, Limited, Full oder Level 3? Mit RAW und manuell.", F(
 "Camera2 API Level Checker prüft jede Kamera deines Handys und zeigt ihre Camera2-Unterstützung: Legacy, Limited, Full oder Level 3.",
 "Manuelle Kamera-Apps und Kamera-Mods brauchen Full oder Level 3, um manuelle Funktionen und RAW freizuschalten.",
 ["Das Level der Hauptkamera groß angezeigt, mit Erklärung", "Alle Kameras: Rückseite, Front und Zusatzobjektive", "RAW-Fotos, Verschlusszeit und ISO manuell, manuelle Nachbearbeitung, Serienaufnahme", "Autofokus, optische Bildstabilisierung und Blitz", "Sensorauflösung, Brennweite, Blende, ISO-Bereich und Verschlusszeiten", "Bericht kopieren oder teilen", "Keine Kameraberechtigung: Die App öffnet deine Kamera nie", "Funktioniert offline"],
 "Die App zeigt, was jede Kamera über sich selbst meldet. Sie kann das Level nicht erhöhen: Das legt der Hersteller fest.")),
'ru': (C, "Узнайте уровень камеры: Legacy, Limited, Full или Level 3, RAW и ручной режим.", F(
 "Camera2 API Level Checker проверяет все камеры телефона и показывает уровень поддержки Camera2: Legacy, Limited, Full или Level 3.",
 "Приложениям ручной съёмки и модам камеры нужен Full или Level 3, чтобы открыть ручные настройки и RAW.",
 ["Уровень основной камеры крупно, с объяснением", "Все камеры: задняя, фронтальная и дополнительные объективы", "Фото в RAW, ручные выдержка и ISO, ручная постобработка, серийная съёмка", "Автофокус, оптическая стабилизация и вспышка", "Разрешение сенсора, фокусное расстояние, диафрагма, диапазон ISO и выдержек", "Копируйте отчёт или делитесь им", "Без разрешения на камеру: приложение никогда её не включает", "Работает офлайн"],
 "Приложение показывает то, что каждая камера сообщает о себе. Повысить уровень оно не может: его задаёт производитель.")),
'iw': (C, "המצלמה שלך Legacy, ‏Limited, ‏Full או Level 3? כולל RAW ושליטה ידנית.", F(
 "Camera2 API Level Checker בודק כל מצלמה בטלפון ומציג את רמת התמיכה שלה ב-Camera2: ‏Legacy, ‏Limited, ‏Full או Level 3.",
 "אפליקציות צילום ידני ומודים למצלמה צריכים Full או Level 3 כדי לפתוח שליטה ידנית ו-RAW.",
 ["הרמה של המצלמה הראשית בגדול, עם הסבר", "כל המצלמות: אחורית, קדמית ועדשות נוספות", "תמונות RAW, תריס ו-ISO ידניים, עיבוד ידני, צילום רצף", "פוקוס אוטומטי, ייצוב אופטי ופלאש", "רזולוציית החיישן, אורך מוקד, צמצם, טווח ISO ומהירויות תריס", "העתקה או שיתוף של הדוח", "בלי הרשאת מצלמה: האפליקציה אף פעם לא פותחת את המצלמה", "עובד בלי אינטרנט"],
 "האפליקציה מציגה מה שכל מצלמה מדווחת על עצמה. היא לא יכולה להעלות את הרמה: היצרן קובע אותה.")),
'it': (C, "Scopri se la fotocamera è Legacy, Limited, Full o Level 3, con RAW e manuale.", F(
 "Camera2 API Level Checker controlla ogni fotocamera del telefono e mostra il livello di supporto Camera2: Legacy, Limited, Full o Level 3.",
 "Le app di fotocamera manuale e le mod della fotocamera richiedono Full o Level 3 per sbloccare i controlli manuali e il RAW.",
 ["Il livello della fotocamera principale in grande, con il suo significato", "Tutte le fotocamere: posteriore, anteriore e obiettivi aggiuntivi", "Foto RAW, tempo di scatto e ISO manuali, post-elaborazione manuale, raffica", "Autofocus, stabilizzazione ottica e flash", "Risoluzione del sensore, lunghezza focale, apertura, gamma ISO e tempi di scatto", "Copia o condividi il report", "Nessuna autorizzazione per la fotocamera: l'app non la apre mai", "Funziona offline"],
 "L'app mostra ciò che ogni fotocamera dichiara di sé. Non può aumentare il livello: lo stabilisce il produttore.")),
'tr': (C, "Kameranız Legacy, Limited, Full mu, Level 3 mü? RAW ve manuel desteğiyle görün.", F(
 "Camera2 API Level Checker, telefonunuzdaki her kamerayı inceler ve Camera2 destek seviyesini gösterir: Legacy, Limited, Full veya Level 3.",
 "Manuel kamera uygulamaları ve kamera modları, manuel kontrolleri ve RAW'ı açmak için Full veya Level 3 ister.",
 ["Ana kameranın seviyesi büyük yazıyla, anlamıyla birlikte", "Tüm kameralar: arka, ön ve ek lensler", "RAW fotoğraf, manuel enstantane ve ISO, manuel son işleme, seri çekim", "Otomatik odak, optik sabitleme ve flaş", "Sensör çözünürlüğü, odak uzaklığı, diyafram, ISO aralığı ve enstantane hızları", "Raporu kopyalayın veya paylaşın", "Kamera izni yok: uygulama kameranızı hiç açmaz", "Çevrimdışı çalışır"],
 "Uygulama, her kameranın kendisi hakkında bildirdiklerini gösterir. Seviyeyi yükseltemez: bunu üretici belirler.")),
'in': (C, "Cek kamera Anda: Legacy, Limited, Full, atau Level 3, plus RAW dan manual.", F(
 "Camera2 API Level Checker memeriksa setiap kamera di ponsel Anda dan menampilkan tingkat dukungan Camera2: Legacy, Limited, Full, atau Level 3.",
 "Aplikasi kamera manual dan mod kamera membutuhkan Full atau Level 3 untuk membuka kontrol manual dan RAW.",
 ["Tingkat kamera utama dengan huruf besar, beserta artinya", "Semua kamera: belakang, depan, dan lensa tambahan", "Foto RAW, rana dan ISO manual, pascaproses manual, pengambilan beruntun", "Fokus otomatis, stabilisasi optik, dan flash", "Resolusi sensor, panjang fokus, bukaan, rentang ISO, dan kecepatan rana", "Salin atau bagikan laporan", "Tanpa izin kamera: aplikasi tidak pernah membuka kamera Anda", "Bisa offline"],
 "Aplikasi menampilkan apa yang dilaporkan setiap kamera tentang dirinya. Aplikasi tidak bisa menaikkan tingkat: itu ditentukan pembuat ponsel.")),
'ar': (C, "اعرف هل كاميرتك Legacy أو Limited أو Full أو Level 3، مع RAW والتحكم اليدوي.", F(
 "يفحص Camera2 API Level Checker كل كاميرا في هاتفك ويعرض مستوى دعمها لـ Camera2: ‏Legacy أو Limited أو Full أو Level 3.",
 "تحتاج تطبيقات التصوير اليدوي وتعديلات الكاميرا إلى Full أو Level 3 لفتح التحكم اليدوي وRAW.",
 ["مستوى الكاميرا الرئيسية بخط كبير مع شرح معناه", "كل الكاميرات: الخلفية والأمامية والعدسات الإضافية", "صور RAW، غالق وISO يدويان، معالجة لاحقة يدوية، تصوير متتابع", "تركيز تلقائي وتثبيت بصري وفلاش", "دقة المستشعر والبعد البؤري وفتحة العدسة ونطاق ISO وسرعات الغالق", "انسخ التقرير أو شاركه", "بلا إذن كاميرا: التطبيق لا يفتح كاميرتك أبدًا", "يعمل بدون إنترنت"],
 "يعرض التطبيق ما تعلنه كل كاميرا عن نفسها. لا يستطيع رفع المستوى: الشركة المصنّعة هي التي تحدده.")),
'ja': (C, "カメラがLegacy・Limited・Full・Level 3のどれか、RAWや手動設定の対応もわかります。", F(
 "Camera2 API Level Checkerは、スマホのすべてのカメラを調べ、Camera2の対応レベル（Legacy・Limited・Full・Level 3）を表示します。",
 "マニュアルカメラアプリやカメラMODで手動設定やRAWを使うには、FullまたはLevel 3が必要です。",
 ["メインカメラのレベルを大きく表示し、意味も説明", "背面・前面・追加レンズなど、すべてのカメラを一覧表示", "RAW撮影、シャッターとISOの手動設定、手動の後処理、連写", "オートフォーカス、光学式手ぶれ補正、フラッシュ", "センサー解像度、焦点距離、絞り、ISO範囲、シャッター速度", "レポートをコピー・共有", "カメラ権限は不要：アプリがカメラを起動することはありません", "オフラインで動作"],
 "アプリは各カメラが自己申告する情報を表示します。レベルはメーカーが決めるもので、このアプリで上げることはできません。")),
'ko': (C, "카메라가 Legacy, Limited, Full, Level 3 중 무엇인지, RAW와 수동 지원까지 확인하세요.", F(
 "Camera2 API Level Checker는 휴대폰의 모든 카메라를 살펴 Camera2 지원 등급(Legacy, Limited, Full, Level 3)을 보여 줍니다.",
 "수동 카메라 앱과 카메라 모드에서 수동 제어와 RAW를 쓰려면 Full 또는 Level 3가 필요합니다.",
 ["기본 카메라의 등급을 크게 표시하고 의미를 설명", "후면, 전면, 추가 렌즈까지 모든 카메라 표시", "RAW 사진, 수동 셔터 및 ISO, 수동 후처리, 연속 촬영", "자동 초점, 광학식 손떨림 보정, 플래시", "센서 해상도, 초점 거리, 조리개, ISO 범위, 셔터 속도", "보고서 복사 및 공유", "카메라 권한 불필요: 앱이 카메라를 열지 않습니다", "오프라인 동작"],
 "앱은 각 카메라가 스스로 알려 주는 정보를 보여 줍니다. 등급은 제조사가 정하며 이 앱으로 올릴 수 없습니다.")),
'pl': (C, "Sprawdź, czy aparat ma Legacy, Limited, Full czy Level 3, RAW i tryb ręczny.", F(
 "Camera2 API Level Checker sprawdza każdy aparat w telefonie i pokazuje poziom obsługi Camera2: Legacy, Limited, Full lub Level 3.",
 "Aplikacje do ręcznego fotografowania i mody aparatu wymagają Full lub Level 3, aby odblokować ręczne ustawienia i RAW.",
 ["Poziom głównego aparatu dużą czcionką, z wyjaśnieniem", "Wszystkie aparaty: tylny, przedni i dodatkowe obiektywy", "Zdjęcia RAW, ręczna migawka i ISO, ręczna obróbka, zdjęcia seryjne", "Autofokus, stabilizacja optyczna i lampa błyskowa", "Rozdzielczość matrycy, ogniskowa, przysłona, zakres ISO i czasy naświetlania", "Kopiuj lub udostępnij raport", "Bez uprawnienia do aparatu: aplikacja nigdy go nie włącza", "Działa offline"],
 "Aplikacja pokazuje to, co każdy aparat sam o sobie zgłasza. Nie może podnieść poziomu: ustala go producent.")),
'nl': (C, "Is je camera Legacy, Limited, Full of Level 3? Inclusief RAW en handmatig.", F(
 "Camera2 API Level Checker bekijkt elke camera op je telefoon en toont het Camera2-ondersteuningsniveau: Legacy, Limited, Full of Level 3.",
 "Handmatige camera-apps en cameramods hebben Full of Level 3 nodig voor handmatige bediening en RAW.",
 ["Het niveau van de hoofdcamera groot in beeld, met uitleg", "Alle camera's: achter, voor en extra lenzen", "RAW-foto's, handmatige sluitertijd en ISO, handmatige nabewerking, burst", "Autofocus, optische stabilisatie en flits", "Sensorresolutie, brandpuntsafstand, diafragma, ISO-bereik en sluitertijden", "Kopieer of deel het rapport", "Geen cameratoestemming: de app opent je camera nooit", "Werkt offline"],
 "De app toont wat elke camera over zichzelf meldt. Het niveau verhogen kan niet: dat bepaalt de fabrikant.")),
'ro': (C, "Vezi dacă camera e Legacy, Limited, Full sau Level 3, cu RAW și control manual.", F(
 "Camera2 API Level Checker verifică fiecare cameră a telefonului și arată nivelul de suport Camera2: Legacy, Limited, Full sau Level 3.",
 "Aplicațiile de cameră manuală și modurile de cameră au nevoie de Full sau Level 3 pentru controale manuale și RAW.",
 ["Nivelul camerei principale afișat mare, cu explicație", "Toate camerele: spate, față și obiective suplimentare", "Fotografii RAW, expunere și ISO manuale, post-procesare manuală, rafală", "Focalizare automată, stabilizare optică și bliț", "Rezoluția senzorului, distanță focală, diafragmă, interval ISO și timpi de expunere", "Copiază sau distribuie raportul", "Fără permisiune pentru cameră: aplicația nu o deschide niciodată", "Funcționează offline"],
 "Aplicația arată ce raportează fiecare cameră despre ea însăși. Nu poate ridica nivelul: acesta este stabilit de producător.")),
'th': (C, "เช็กว่ากล้องเป็น Legacy, Limited, Full หรือ Level 3 พร้อม RAW และโหมดแมนนวล", F(
 "Camera2 API Level Checker ตรวจกล้องทุกตัวในมือถือและแสดงระดับการรองรับ Camera2: Legacy, Limited, Full หรือ Level 3",
 "แอปกล้องแมนนวลและม็อดกล้องต้องการ Full หรือ Level 3 จึงจะปลดล็อกการควบคุมแมนนวลและ RAW ได้",
 ["ระดับของกล้องหลักตัวใหญ่ชัดเจน พร้อมคำอธิบาย", "กล้องทุกตัว: หลัง หน้า และเลนส์เสริม", "ภาพ RAW ชัตเตอร์และ ISO แบบแมนนวล ปรับแต่งภาพแบบแมนนวล ถ่ายต่อเนื่อง", "ออโต้โฟกัส กันสั่นแบบออปติคัล และแฟลช", "ความละเอียดเซนเซอร์ ทางยาวโฟกัส รูรับแสง ช่วง ISO และความเร็วชัตเตอร์", "คัดลอกหรือแชร์รายงาน", "ไม่ขอสิทธิ์กล้อง: แอปไม่เคยเปิดกล้องของคุณ", "ใช้งานออฟไลน์ได้"],
 "แอปแสดงข้อมูลที่กล้องแต่ละตัวรายงานเกี่ยวกับตัวเอง แอปเพิ่มระดับให้ไม่ได้ เพราะผู้ผลิตเป็นผู้กำหนด")),
'uk': (C, "Дізнайтеся рівень камери: Legacy, Limited, Full чи Level 3, RAW і ручний режим.", F(
 "Camera2 API Level Checker перевіряє всі камери телефона й показує рівень підтримки Camera2: Legacy, Limited, Full або Level 3.",
 "Застосункам ручної зйомки та модам камери потрібен Full або Level 3, щоб відкрити ручні налаштування й RAW.",
 ["Рівень основної камери великим шрифтом, із поясненням", "Усі камери: задня, фронтальна та додаткові об'єктиви", "Фото в RAW, ручні витримка та ISO, ручна постобробка, серійна зйомка", "Автофокус, оптична стабілізація та спалах", "Роздільна здатність сенсора, фокусна відстань, діафрагма, діапазон ISO та витримок", "Копіюйте звіт або діліться ним", "Без дозволу на камеру: застосунок ніколи її не вмикає", "Працює офлайн"],
 "Застосунок показує те, що кожна камера повідомляє про себе. Підвищити рівень він не може: його визначає виробник.")),
'vi': (C, "Xem camera của bạn là Legacy, Limited, Full hay Level 3, kèm RAW và chỉnh tay.", F(
 "Camera2 API Level Checker kiểm tra mọi camera trên điện thoại và cho biết mức hỗ trợ Camera2: Legacy, Limited, Full hoặc Level 3.",
 "Ứng dụng chụp thủ công và bản mod camera cần Full hoặc Level 3 để mở điều khiển thủ công và RAW.",
 ["Mức của camera chính hiển thị lớn, kèm giải thích", "Mọi camera: sau, trước và ống kính phụ", "Ảnh RAW, màn trập và ISO thủ công, hậu kỳ thủ công, chụp liên tiếp", "Lấy nét tự động, chống rung quang học và đèn flash", "Độ phân giải cảm biến, tiêu cự, khẩu độ, dải ISO và tốc độ màn trập", "Sao chép hoặc chia sẻ báo cáo", "Không cần quyền camera: ứng dụng không bao giờ mở camera của bạn", "Dùng được khi không có mạng"],
 "Ứng dụng hiển thị những gì mỗi camera tự báo cáo. Ứng dụng không thể nâng mức: mức này do hãng quyết định.")),
}
if __name__ == '__main__':
    print('camera2 listing problems:', write_listing('/home/claude/up/camera2/translations.txt', CAM, FOOT))
