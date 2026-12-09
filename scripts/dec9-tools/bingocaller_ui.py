from base import *
KEYS = ['app_name','call_next','auto_call','new_game','new_game_q','balls','voice','every','called','all_called','start_hint']
EN = ["Bingo Caller","Call next","Auto call","New game","Start a new game? The called numbers will be cleared.","%1$d balls","Voice","Every %1$d s","Called: %1$d of %2$d","All numbers have been called","Tap Call next to start"]
TR = {
'es': ["Cantador de Bingo","Siguiente","Automático","Nueva partida","¿Empezar una partida nueva? Se borrarán los números cantados.","%1$d bolas","Voz","Cada %1$d s","Cantados: %1$d de %2$d","Ya se cantaron todos los números","Toca Siguiente para empezar"],
'pt': ["Cantador de Bingo","Próximo","Automático","Novo jogo","Começar um novo jogo? Os números cantados serão apagados.","%1$d bolas","Voz","A cada %1$d s","Cantados: %1$d de %2$d","Todos os números já foram cantados","Toque em Próximo para começar"],
'de': ["Bingo-Ausrufer","Nächste Zahl","Automatisch","Neues Spiel","Neues Spiel starten? Die gezogenen Zahlen werden gelöscht.","%1$d Kugeln","Stimme","Alle %1$d s","Gezogen: %1$d von %2$d","Alle Zahlen wurden gezogen","Zum Start auf „Nächste Zahl“ tippen"],
'ru': ["Бинго: ведущий","Следующий","Автовызов","Новая игра","Начать новую игру? Названные номера будут сброшены.","%1$d шаров","Голос","Каждые %1$d с","Названо: %1$d из %2$d","Все номера названы","Нажмите «Следующий», чтобы начать"],
'iw': ["כרוז בינגו","המספר הבא","הכרזה אוטומטית","משחק חדש","להתחיל משחק חדש? המספרים שהוכרזו יימחקו.","%1$d כדורים","קול","כל %1$d שנ'","הוכרזו: %1$d מתוך %2$d","כל המספרים הוכרזו","נוגעים ב\"המספר הבא\" כדי להתחיל"],
'it': ["Chiamata Bingo","Prossimo","Automatico","Nuova partita","Iniziare una nuova partita? I numeri chiamati verranno cancellati.","%1$d palline","Voce","Ogni %1$d s","Chiamati: %1$d di %2$d","Tutti i numeri sono stati chiamati","Tocca Prossimo per iniziare"],
'tr': ["Tombala Çekici","Sıradaki","Otomatik","Yeni oyun","Yeni oyun başlatılsın mı? Çekilen sayılar silinecek.","%1$d top","Ses","%1$d sn'de bir","Çekilen: %1$d / %2$d","Tüm sayılar çekildi","Başlamak için Sıradaki'ne dokunun"],
'in': ["Pemanggil Bingo","Berikutnya","Otomatis","Game baru","Mulai game baru? Angka yang sudah dipanggil akan dihapus.","%1$d bola","Suara","Tiap %1$d dtk","Dipanggil: %1$d dari %2$d","Semua angka sudah dipanggil","Ketuk Berikutnya untuk mulai"],
'ar': ["منادي البنغو","الرقم التالي","نداء تلقائي","لعبة جديدة","هل تريد بدء لعبة جديدة؟ ستُمسح الأرقام التي نودي بها.","%1$d كرة","الصوت","كل %1$d ث","تم النداء: %1$d من %2$d","تم النداء على كل الأرقام","اضغط «الرقم التالي» للبدء"],
'ja': ["ビンゴ 読み上げ","次の番号","自動","新しいゲーム","新しいゲームを始めますか？出た番号は消去されます。","%1$d球","音声","%1$d秒ごと","%2$d個中 %1$d個","すべての番号が出ました","「次の番号」をタップして開始"],
'ko': ["빙고 번호 추첨기","다음 번호","자동 추첨","새 게임","새 게임을 시작할까요? 나온 번호가 지워집니다.","공 %1$d개","음성","%1$d초마다","%2$d개 중 %1$d개","모든 번호가 나왔습니다","‘다음 번호’를 탭하여 시작"],
'pl': ["Bingo: losowanie liczb","Następna","Automatycznie","Nowa gra","Rozpocząć nową grę? Wylosowane liczby zostaną usunięte.","%1$d kul","Głos","Co %1$d s","Wylosowano: %1$d z %2$d","Wylosowano wszystkie liczby","Dotknij Następna, aby zacząć"],
'nl': ["Bingo-omroeper","Volgende","Automatisch","Nieuw spel","Nieuw spel starten? De getrokken nummers worden gewist.","%1$d ballen","Stem","Elke %1$d s","Getrokken: %1$d van %2$d","Alle nummers zijn getrokken","Tik op Volgende om te beginnen"],
'ro': ["Crainic de Bingo","Următorul","Automat","Joc nou","Începi un joc nou? Numerele strigate vor fi șterse.","%1$d bile","Voce","La %1$d s","Strigate: %1$d din %2$d","Toate numerele au fost strigate","Atinge Următorul pentru a începe"],
'th': ["เครื่องขานเลขบิงโก","เลขถัดไป","ขานอัตโนมัติ","เกมใหม่","เริ่มเกมใหม่ไหม เลขที่ขานแล้วจะถูกล้าง","%1$d ลูก","เสียง","ทุก %1$d วิ","ขานแล้ว: %1$d จาก %2$d","ขานครบทุกเลขแล้ว","แตะ เลขถัดไป เพื่อเริ่ม"],
'uk': ["Бінго: ведучий","Наступний","Автовиклик","Нова гра","Почати нову гру? Названі номери буде скинуто.","%1$d куль","Голос","Кожні %1$d с","Названо: %1$d з %2$d","Усі номери названо","Натисніть «Наступний», щоб почати"],
'vi': ["Gọi số Bingo","Số tiếp theo","Tự động gọi","Ván mới","Bắt đầu ván mới? Các số đã gọi sẽ bị xóa.","%1$d bóng","Giọng đọc","Mỗi %1$d giây","Đã gọi: %1$d trên %2$d","Đã gọi hết các số","Chạm Số tiếp theo để bắt đầu"],
}
if __name__ == '__main__': run('bingocaller', KEYS, EN, TR)
