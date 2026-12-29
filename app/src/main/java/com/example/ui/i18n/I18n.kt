package com.example.ui.i18n

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Lightweight runtime translation: English UI strings are looked up in [TABLE]. */
object I18n {
  var lang by mutableStateOf("en")

  private val langIndex = mapOf("es" to 0, "fr" to 1, "de" to 2, "ja" to 3, "ko" to 4, "hi" to 5, "ar" to 6)

  private val map: Map<String, List<String>> by lazy {
    TABLE.lineSequence()
      .map { it.trim() }
      .filter { it.isNotEmpty() }
      .mapNotNull { line ->
        val parts = line.split("|")
        if (parts.size == 8) parts[0] to parts.drop(1) else null
      }
      .toMap()
  }

  fun tr(s: String): String {
    val i = langIndex[lang] ?: return s
    return map[s]?.getOrNull(i)?.takeIf { it.isNotBlank() } ?: s
  }

  // English|es|fr|de|ja|ko|hi|ar
  private const val TABLE = """
Local|Local|Local|Lokal|ローカル|로컬|लोकल|المحلي
Music|Música|Musique|Musik|ミュージック|음악|संगीत|الموسيقى
Streams|Streams|Flux|Streams|ストリーム|스트림|स्ट्रीम|البث
Transfer|Transferir|Transfert|Übertragung|転送|전송|ट्रांसफर|النقل
Me|Yo|Moi|Ich|マイページ|나|मैं|أنا
Settings|Ajustes|Réglages|Einstellungen|設定|설정|सेटिंग्स|الإعدادات
Search|Buscar|Rechercher|Suchen|検索|검색|खोजें|بحث
Search videos, music, photos...|Buscar videos, música, fotos...|Rechercher vidéos, musique, photos...|Videos, Musik, Fotos suchen...|動画・音楽・写真を検索...|동영상, 음악, 사진 검색...|वीडियो, संगीत, फ़ोटो खोजें...|ابحث عن فيديو أو موسيقى أو صور...
Videos|Vídeos|Vidéos|Videos|動画|동영상|वीडियो|الفيديوهات
Video|Vídeo|Vidéo|Video|動画|동영상|वीडियो|فيديو
Photos|Fotos|Photos|Fotos|写真|사진|फ़ोटो|الصور
Images|Imágenes|Images|Bilder|画像|이미지|चित्र|الصور
Audio|Audio|Audio|Audio|オーディオ|오디오|ऑडियो|الصوت
Files|Archivos|Fichiers|Dateien|ファイル|파일|फ़ाइलें|الملفات
File|Archivo|Fichier|Datei|ファイル|파일|फ़ाइल|ملف
Folders|Carpetas|Dossiers|Ordner|フォルダ|폴더|फ़ोल्डर|المجلدات
All|Todo|Tout|Alle|すべて|전체|सभी|الكل
Other|Otros|Autres|Andere|その他|기타|अन्य|أخرى
Favorites|Favoritos|Favoris|Favoriten|お気に入り|즐겨찾기|पसंदीदा|المفضلة
Playlists|Listas|Playlists|Wiedergabelisten|プレイリスト|재생목록|प्लेलिस्ट|قوائم التشغيل
Private Folder|Carpeta privada|Dossier privé|Privater Ordner|プライベートフォルダ|비공개 폴더|निजी फ़ोल्डर|المجلد الخاص
Status Saver|Guardar estados|Enregistreur de statuts|Status-Speicher|ステータス保存|상태 저장|स्टेटस सेवर|حافظ الحالات
Recycle Bin|Papelera|Corbeille|Papierkorb|ゴミ箱|휴지통|रीसायकल बिन|سلة المحذوفات
File Transfer|Transferencia de archivos|Transfert de fichiers|Dateiübertragung|ファイル転送|파일 전송|फ़ाइल ट्रांसफर|نقل الملفات
Add Media|Añadir medios|Ajouter des médias|Medien hinzufügen|メディアを追加|미디어 추가|मीडिया जोड़ें|إضافة وسائط
Link Folder|Vincular carpeta|Lier un dossier|Ordner verknüpfen|フォルダをリンク|폴더 연결|फ़ोल्डर लिंक करें|ربط مجلد
Library|Biblioteca|Bibliothèque|Bibliothek|ライブラリ|라이브러리|लाइब्रेरी|المكتبة
Share & connect|Compartir y conectar|Partager et connecter|Teilen & verbinden|共有と接続|공유 및 연결|शेयर और कनेक्ट|المشاركة والاتصال
Tools|Herramientas|Outils|Werkzeuge|ツール|도구|टूल्स|الأدوات
App|App|Application|App|アプリ|앱|ऐप|التطبيق
General|General|Général|Allgemein|一般|일반|सामान्य|عام
Version info & app updates|Versión y actualizaciones|Version et mises à jour|Version & App-Updates|バージョン情報とアップデート|버전 정보 및 업데이트|वर्शन जानकारी और अपडेट|معلومات الإصدار والتحديثات
App Language|Idioma de la app|Langue de l'application|App-Sprache|アプリの言語|앱 언어|ऐप भाषा|لغة التطبيق
Interface language selection|Selección de idioma|Choix de la langue|Sprachauswahl|表示言語の選択|인터페이스 언어 선택|इंटरफ़ेस भाषा चुनें|اختيار لغة الواجهة
App Theme|Tema de la app|Thème de l'application|App-Design|アプリのテーマ|앱 테마|ऐप थीम|سمة التطبيق
Player|Reproductor|Lecteur|Player|プレーヤー|플레이어|प्लेयर|المشغل
Player Style|Estilo del reproductor|Style du lecteur|Player-Stil|プレーヤーのスタイル|플레이어 스타일|प्लेयर स्टाइल|نمط المشغل
Decoder|Decodificador|Décodeur|Decoder|デコーダー|디코더|डिकोडर|فك الترميز
Decoder Mode|Modo de decodificador|Mode de décodage|Decoder-Modus|デコーダーモード|디코더 모드|डिकोडर मोड|وضع فك الترميز
Subtitles|Subtítulos|Sous-titres|Untertitel|字幕|자막|उपशीर्षक|الترجمة
Subtitles & Captions|Subtítulos|Sous-titres|Untertitel|字幕とキャプション|자막|उपशीर्षक और कैप्शन|الترجمة والتسميات
Gestures, resume, speed & aspect ratio|Gestos, reanudar, velocidad y relación de aspecto|Gestes, reprise, vitesse et format|Gesten, Fortsetzen, Tempo & Seitenverhältnis|ジェスチャー・再開・速度・縦横比|제스처, 이어보기, 속도, 화면비|जेस्चर, रिज़्यूम, स्पीड और आस्पेक्ट रेशियो|الإيماءات والاستئناف والسرعة ونسبة العرض
Playback Speed|Velocidad de reproducción|Vitesse de lecture|Wiedergabetempo|再生速度|재생 속도|प्लेबैक स्पीड|سرعة التشغيل
Default Playback Speed|Velocidad predeterminada|Vitesse par défaut|Standardtempo|既定の再生速度|기본 재생 속도|डिफ़ॉल्ट प्लेबैक स्पीड|السرعة الافتراضية
Resume From Last Position|Reanudar desde la última posición|Reprendre à la dernière position|An letzter Position fortsetzen|前回の位置から再開|마지막 위치에서 재개|आखिरी पोज़िशन से जारी रखें|المتابعة من آخر موضع
Background Audio Playback|Audio en segundo plano|Lecture audio en arrière-plan|Hintergrundwiedergabe|バックグラウンド再生|백그라운드 오디오|बैकग्राउंड ऑडियो|التشغيل في الخلفية
Keep playing audio when screen turns off|Seguir reproduciendo con la pantalla apagada|Continuer l'audio écran éteint|Audio bei Bildschirm aus weiterspielen|画面オフでも再生を続ける|화면이 꺼져도 오디오 계속 재생|स्क्रीन बंद होने पर भी ऑडियो चलाएँ|متابعة الصوت عند إطفاء الشاشة
Horizontal Swipe Seek|Deslizar para avanzar|Balayage pour avancer|Wischen zum Spulen|横スワイプでシーク|좌우 스와이프로 탐색|क्षैतिज स्वाइप सीक|السحب الأفقي للتقديم
Double-Tap Seek Step|Salto al tocar dos veces|Saut au double appui|Doppeltipp-Sprung|ダブルタップのシーク幅|두 번 탭 이동 간격|डबल-टैप सीक स्टेप|خطوة النقر المزدوج
Left-Side Brightness Swipe|Brillo al deslizar a la izquierda|Luminosité côté gauche|Helligkeit links wischen|左スワイプで明るさ|왼쪽 밝기 조절|बाएँ तरफ़ ब्राइटनेस|السطوع من اليسار
Right-Side Volume Swipe|Volumen al deslizar a la derecha|Volume côté droit|Lautstärke rechts wischen|右スワイプで音量|오른쪽 볼륨 조절|दाएँ तरफ़ वॉल्यूम|الصوت من اليمين
Default Aspect Ratio|Relación de aspecto|Format par défaut|Standard-Seitenverhältnis|既定の縦横比|기본 화면비|डिफ़ॉल्ट आस्पेक्ट रेशियो|نسبة العرض الافتراضية
Sleep Timer|Temporizador|Minuterie de veille|Schlaftimer|スリープタイマー|수면 타이머|स्लीप टाइमर|مؤقت النوم
Show Hidden Folders (.dot)|Mostrar carpetas ocultas (.dot)|Afficher les dossiers cachés (.dot)|Versteckte Ordner anzeigen (.dot)|隠しフォルダを表示 (.dot)|숨김 폴더 표시 (.dot)|छिपे फ़ोल्डर दिखाएँ (.dot)|إظهار المجلدات المخفية (.dot)
Show hidden folders (.nomedia / dot-prefixed)|Mostrar carpetas ocultas (.nomedia / con punto)|Afficher dossiers cachés (.nomedia / point)|Versteckte Ordner zeigen (.nomedia / Punkt)|隠しフォルダを表示 (.nomedia / ドット)|숨김 폴더 표시 (.nomedia / 점)|छिपे फ़ोल्डर दिखाएँ (.nomedia / डॉट)|إظهار المجلدات المخفية (.nomedia / نقطة)
Recognize .nomedia|Reconocer .nomedia|Reconnaître .nomedia|.nomedia beachten|.nomedia を認識|.nomedia 인식|.nomedia पहचानें|التعرف على .nomedia
Show Video Duration|Mostrar duración del video|Afficher la durée|Videodauer anzeigen|動画の長さを表示|동영상 길이 표시|वीडियो अवधि दिखाएँ|إظهار مدة الفيديو
Show File Size|Mostrar tamaño|Afficher la taille|Dateigröße anzeigen|ファイルサイズを表示|파일 크기 표시|फ़ाइल साइज़ दिखाएँ|إظهار الحجم
Show Added Date|Mostrar fecha de adición|Afficher la date d'ajout|Hinzufügedatum anzeigen|追加日を表示|추가 날짜 표시|जोड़ने की तारीख़ दिखाएँ|إظهار تاريخ الإضافة
Show Resolution Tag|Mostrar resolución|Afficher la résolution|Auflösung anzeigen|解像度を表示|해상도 표시|रेज़ोल्यूशन दिखाएँ|إظهار الدقة
Show Format Badge|Mostrar formato|Afficher le format|Formatabzeichen anzeigen|形式バッジを表示|형식 배지 표시|फ़ॉर्मेट बैज दिखाएँ|إظهار شارة الصيغة
Generate & Display Thumbnails|Generar miniaturas|Générer les miniatures|Miniaturen erzeugen|サムネイルを生成して表示|썸네일 생성 및 표시|थंबनेल बनाएँ और दिखाएँ|إنشاء المصغرات وعرضها
View Options|Opciones de vista|Options d'affichage|Ansichtsoptionen|表示オプション|보기 옵션|व्यू विकल्प|خيارات العرض
View Mode|Modo de vista|Mode d'affichage|Ansichtsmodus|表示モード|보기 모드|व्यू मोड|وضع العرض
VIEW MODE|MODO DE VISTA|MODE D'AFFICHAGE|ANSICHTSMODUS|表示モード|보기 모드|व्यू मोड|وضع العرض
Layout|Diseño|Disposition|Layout|レイアウト|레이아웃|लेआउट|التخطيط
LAYOUT|DISEÑO|DISPOSITION|LAYOUT|レイアウト|레이아웃|लेआउट|التخطيط
SORT BY|ORDENAR POR|TRIER PAR|SORTIEREN NACH|並べ替え|정렬 기준|क्रमबद्ध करें|ترتيب حسب
List|Lista|Liste|Liste|リスト|목록|सूची|قائمة
Grid|Cuadrícula|Grille|Raster|グリッド|그리드|ग्रिड|شبكة
Title|Título|Titre|Titel|タイトル|제목|शीर्षक|العنوان
Date|Fecha|Date|Datum|日付|날짜|तारीख़|التاريخ
Size|Tamaño|Taille|Größe|サイズ|크기|साइज़|الحجم
Length|Duración|Durée|Länge|長さ|길이|अवधि|المدة
Resolution|Resolución|Résolution|Auflösung|解像度|해상도|रेज़ोल्यूशन|الدقة
Frame rate|Fotogramas|Fréquence d'images|Bildrate|フレームレート|프레임 속도|फ़्रेम रेट|معدل الإطارات
Type|Tipo|Type|Typ|種類|유형|प्रकार|النوع
Path|Ruta|Chemin|Pfad|パス|경로|पाथ|المسار
Status|Estado|Statut|Status|状態|상태|स्थिति|الحالة
Played time|Tiempo reproducido|Durée lue|Wiedergabezeit|再生時間|재생 시간|चलाया गया समय|وقت التشغيل
Newest|Más recientes|Plus récents|Neueste|新しい順|최신순|नवीनतम|الأحدث
Oldest|Más antiguos|Plus anciens|Älteste|古い順|오래된순|सबसे पुराना|الأقدم
Fields|Campos|Champs|Felder|表示項目|필드|फ़ील्ड|الحقول
Advanced|Avanzado|Avancé|Erweitert|詳細設定|고급|उन्नत|متقدم
Thumbnails|Miniaturas|Miniatures|Miniaturen|サムネイル|썸네일|थंबनेल|المصغرات
Format badge|Etiqueta de formato|Badge de format|Formatabzeichen|形式バッジ|형식 배지|फ़ॉर्मेट बैज|شارة الصيغة
NEW tag|Etiqueta NUEVO|Étiquette NOUVEAU|NEU-Markierung|NEWタグ|NEW 태그|NEW टैग|وسم جديد
Cancel|Cancelar|Annuler|Abbrechen|キャンセル|취소|रद्द करें|إلغاء
Close|Cerrar|Fermer|Schließen|閉じる|닫기|बंद करें|إغلاق
Save|Guardar|Enregistrer|Speichern|保存|저장|सहेजें|حفظ
Delete|Eliminar|Supprimer|Löschen|削除|삭제|हटाएँ|حذف
Rename|Renombrar|Renommer|Umbenennen|名前を変更|이름 바꾸기|नाम बदलें|إعادة تسمية
Share|Compartir|Partager|Teilen|共有|공유|शेयर करें|مشاركة
Open|Abrir|Ouvrir|Öffnen|開く|열기|खोलें|فتح
Play|Reproducir|Lire|Abspielen|再生|재생|चलाएँ|تشغيل
Pause|Pausa|Pause|Pause|一時停止|일시정지|रोकें|إيقاف مؤقت
Resume|Reanudar|Reprendre|Fortsetzen|再開|재개|जारी रखें|استئناف
Retry|Reintentar|Réessayer|Erneut versuchen|再試行|다시 시도|फिर कोशिश करें|إعادة المحاولة
Refresh|Actualizar|Actualiser|Aktualisieren|更新|새로고침|रीफ़्रेश|تحديث
Rescan|Volver a escanear|Réanalyser|Neu scannen|再スキャン|다시 검색|फिर स्कैन करें|إعادة الفحص
Select all|Seleccionar todo|Tout sélectionner|Alle auswählen|すべて選択|모두 선택|सभी चुनें|تحديد الكل
Deselect all|Deseleccionar todo|Tout désélectionner|Alle abwählen|選択解除|모두 선택 해제|सभी अचयनित करें|إلغاء تحديد الكل
Details|Detalles|Détails|Details|詳細|세부정보|विवरण|التفاصيل
Properties|Propiedades|Propriétés|Eigenschaften|プロパティ|속성|प्रॉपर्टीज़|الخصائص
Remove|Quitar|Retirer|Entfernen|削除|제거|हटाएँ|إزالة
Restore all|Restaurar todo|Tout restaurer|Alle wiederherstellen|すべて復元|모두 복원|सभी पुनर्स्थापित करें|استعادة الكل
Empty bin|Vaciar papelera|Vider la corbeille|Papierkorb leeren|ゴミ箱を空にする|휴지통 비우기|बिन खाली करें|إفراغ السلة
Take out|Sacar|Sortir|Herausnehmen|取り出す|꺼내기|बाहर निकालें|إخراج
Add to Favorites|Añadir a favoritos|Ajouter aux favoris|Zu Favoriten|お気に入りに追加|즐겨찾기에 추가|पसंदीदा में जोड़ें|إضافة إلى المفضلة
Remove from Favorites|Quitar de favoritos|Retirer des favoris|Aus Favoriten entfernen|お気に入りから削除|즐겨찾기에서 제거|पसंदीदा से हटाएँ|إزالة من المفضلة
Add to Playlist|Añadir a lista|Ajouter à une playlist|Zur Wiedergabeliste|プレイリストに追加|재생목록에 추가|प्लेलिस्ट में जोड़ें|إضافة إلى قائمة تشغيل
Move to Private Folder|Mover a carpeta privada|Déplacer vers le dossier privé|In privaten Ordner|プライベートフォルダへ移動|비공개 폴더로 이동|निजी फ़ोल्डर में ले जाएँ|نقل إلى المجلد الخاص
Move to Recycle Bin|Mover a la papelera|Mettre à la corbeille|In den Papierkorb|ゴミ箱へ移動|휴지통으로 이동|रीसायकल बिन में भेजें|نقل إلى السلة
Playlist Name|Nombre de la lista|Nom de la playlist|Name der Wiedergabeliste|プレイリスト名|재생목록 이름|प्लेलिस्ट का नाम|اسم القائمة
Create Playlist|Crear lista|Créer une playlist|Wiedergabeliste erstellen|プレイリストを作成|재생목록 만들기|प्लेलिस्ट बनाएँ|إنشاء قائمة تشغيل
New Playlist|Nueva lista|Nouvelle playlist|Neue Wiedergabeliste|新しいプレイリスト|새 재생목록|नई प्लेलिस्ट|قائمة تشغيل جديدة
Create|Crear|Créer|Erstellen|作成|만들기|बनाएँ|إنشاء
Send|Enviar|Envoyer|Senden|送信|보내기|भेजें|إرسال
Receive|Recibir|Recevoir|Empfangen|受信|받기|प्राप्त करें|استلام
Sent|Enviado|Envoyé|Gesendet|送信済み|보냄|भेजा गया|تم الإرسال
Received|Recibido|Reçu|Empfangen|受信済み|받음|प्राप्त हुआ|تم الاستلام
History|Historial|Historique|Verlauf|履歴|기록|इतिहास|السجل
Completed|Completado|Terminé|Abgeschlossen|完了|완료|पूरा हुआ|مكتمل
Failed|Fallido|Échec|Fehlgeschlagen|失敗|실패|विफल|فشل
Transfer failed|Transferencia fallida|Échec du transfert|Übertragung fehlgeschlagen|転送に失敗|전송 실패|ट्रांसफर विफल|فشل النقل
Receive files|Recibir archivos|Recevoir des fichiers|Dateien empfangen|ファイルを受信|파일 받기|फ़ाइलें प्राप्त करें|استلام الملفات
Start Receiving|Empezar a recibir|Commencer la réception|Empfang starten|受信を開始|받기 시작|प्राप्त करना शुरू करें|بدء الاستلام
Stop Receiving|Dejar de recibir|Arrêter la réception|Empfang beenden|受信を停止|받기 중지|प्राप्त करना बंद करें|إيقاف الاستلام
Ready to receive|Listo para recibir|Prêt à recevoir|Empfangsbereit|受信準備完了|받을 준비 완료|प्राप्त करने के लिए तैयार|جاهز للاستلام
Select Files|Seleccionar archivos|Sélectionner des fichiers|Dateien auswählen|ファイルを選択|파일 선택|फ़ाइलें चुनें|اختيار الملفات
Browse phone storage|Explorar almacenamiento|Parcourir le stockage|Telefonspeicher durchsuchen|端末ストレージを参照|저장공간 찾아보기|फ़ोन स्टोरेज ब्राउज़ करें|استعراض التخزين
No devices found|No se encontraron dispositivos|Aucun appareil trouvé|Keine Geräte gefunden|デバイスが見つかりません|기기를 찾을 수 없음|कोई डिवाइस नहीं मिला|لم يتم العثور على أجهزة
This device|Este dispositivo|Cet appareil|Dieses Gerät|このデバイス|이 기기|यह डिवाइस|هذا الجهاز
Today|Hoy|Aujourd'hui|Heute|今日|오늘|आज|اليوم
Yesterday|Ayer|Hier|Gestern|昨日|어제|कल|أمس
Recent|Recientes|Récents|Zuletzt|最近|최근|हाल के|الأخيرة
Recently Played|Reproducido recientemente|Lus récemment|Zuletzt gespielt|最近再生|최근 재생|हाल में चलाए गए|شُغّل مؤخرًا
Songs|Canciones|Titres|Titel|曲|노래|गाने|الأغاني
Albums|Álbumes|Albums|Alben|アルバム|앨범|एल्बम|الألبومات
Artists|Artistas|Artistes|Künstler|アーティスト|아티스트|कलाकार|الفنانون
Shuffle|Aleatorio|Aléatoire|Zufall|シャッフル|셔플|शफ़ल|عشوائي
Shuffle All|Aleatorio todo|Tout mélanger|Alle mischen|すべてシャッフル|모두 셔플|सभी शफ़ल करें|تشغيل عشوائي للكل
Equalizer|Ecualizador|Égaliseur|Equalizer|イコライザー|이퀄라이저|इक्वलाइज़र|المعادل
Lyrics|Letra|Paroles|Songtext|歌詞|가사|बोल|الكلمات
Queue|Cola|File d'attente|Warteschlange|キュー|대기열|कतार|قائمة الانتظار
Open Network Stream|Abrir transmisión de red|Ouvrir un flux réseau|Netzwerkstream öffnen|ネットワークストリームを開く|네트워크 스트림 열기|नेटवर्क स्ट्रीम खोलें|فتح بث شبكي
Paste Stream URL|Pegar URL del stream|Coller l'URL du flux|Stream-URL einfügen|ストリームURLを貼り付け|스트림 URL 붙여넣기|स्ट्रीम URL पेस्ट करें|الصق رابط البث
Stream Now|Reproducir ahora|Lire maintenant|Jetzt streamen|今すぐ再生|지금 스트리밍|अभी स्ट्रीम करें|بث الآن
Dark Theme|Tema oscuro|Thème sombre|Dunkles Design|ダークテーマ|다크 테마|डार्क थीम|السمة الداكنة
Light Theme|Tema claro|Thème clair|Helles Design|ライトテーマ|라이트 테마|लाइट थीम|السمة الفاتحة
Font Size|Tamaño de fuente|Taille de police|Schriftgröße|文字サイズ|글꼴 크기|फ़ॉन्ट साइज़|حجم الخط
Font Style|Estilo de fuente|Style de police|Schriftart|フォントスタイル|글꼴 스타일|फ़ॉन्ट स्टाइल|نمط الخط
Text Size|Tamaño del texto|Taille du texte|Textgröße|テキストサイズ|텍스트 크기|टेक्स्ट साइज़|حجم النص
Interface Size (lists & buttons)|Tamaño de la interfaz|Taille de l'interface|Oberflächengröße|インターフェースサイズ|인터페이스 크기|इंटरफ़ेस साइज़|حجم الواجهة
Tiny|Diminuto|Minuscule|Winzig|極小|아주 작게|बहुत छोटा|صغير جدًا
Small|Pequeño|Petit|Klein|小|작게|छोटा|صغير
Medium|Mediano|Moyen|Mittel|中|보통|मध्यम|متوسط
Large|Grande|Grand|Groß|大|크게|बड़ा|كبير
Extra large|Muy grande|Très grand|Sehr groß|特大|매우 크게|बहुत बड़ा|كبير جدًا
Help & Feedback|Ayuda y comentarios|Aide et commentaires|Hilfe & Feedback|ヘルプとフィードバック|도움말 및 의견|सहायता और फ़ीडबैक|المساعدة والملاحظات
Legal & Licenses|Legal y licencias|Mentions légales et licences|Rechtliches & Lizenzen|法的情報とライセンス|법적 고지 및 라이선스|कानूनी और लाइसेंस|القانونية والتراخيص
Update available|Actualización disponible|Mise à jour disponible|Update verfügbar|アップデートあり|업데이트 가능|अपडेट उपलब्ध है|تحديث متاح
You're up to date|Estás al día|Vous êtes à jour|Alles aktuell|最新の状態です|최신 버전입니다|आप अप-टू-डेट हैं|أنت على أحدث إصدار
Checking...|Comprobando...|Vérification...|Prüfe...|確認中...|확인 중...|जाँच हो रही है...|جارٍ التحقق...
Check again|Comprobar de nuevo|Vérifier à nouveau|Erneut prüfen|もう一度確認|다시 확인|फिर से जाँचें|تحقق مرة أخرى
Can't reach the update server|No se puede conectar al servidor|Serveur de mise à jour inaccessible|Update-Server nicht erreichbar|更新サーバーに接続できません|업데이트 서버에 연결할 수 없음|अपडेट सर्वर तक नहीं पहुँच सके|تعذر الوصول إلى خادم التحديث
This is the newest version.|Esta es la versión más reciente.|C'est la version la plus récente.|Das ist die neueste Version.|これが最新バージョンです。|최신 버전입니다.|यह नवीनतम वर्शन है।|هذا هو أحدث إصدار.
What's new in this version|Novedades de esta versión|Nouveautés de cette version|Neu in dieser Version|このバージョンの新機能|이 버전의 새로운 기능|इस वर्शन में नया क्या है|ما الجديد في هذا الإصدار
What's new|Novedades|Nouveautés|Neuigkeiten|新機能|새로운 기능|नया क्या है|ما الجديد
Playback Error|Error de reproducción|Erreur de lecture|Wiedergabefehler|再生エラー|재생 오류|प्लेबैक त्रुटि|خطأ في التشغيل
Repair & play|Reparar y reproducir|Réparer et lire|Reparieren & abspielen|修復して再生|복구 후 재생|ठीक करके चलाएँ|إصلاح وتشغيل
Fix sound|Arreglar sonido|Réparer le son|Ton reparieren|音声を修復|소리 수정|साउंड ठीक करें|إصلاح الصوت
Nothing here yet|Aún no hay nada|Rien pour l'instant|Noch nichts vorhanden|まだ何もありません|아직 아무것도 없음|अभी यहाँ कुछ नहीं|لا شيء هنا بعد
No music found|No se encontró música|Aucune musique trouvée|Keine Musik gefunden|音楽が見つかりません|음악을 찾을 수 없음|कोई संगीत नहीं मिला|لم يتم العثور على موسيقى
No matching media|Sin resultados|Aucun média correspondant|Keine passenden Medien|一致するメディアなし|일치하는 미디어 없음|कोई मिलता-जुलता मीडिया नहीं|لا توجد وسائط مطابقة
Unknown artist|Artista desconocido|Artiste inconnu|Unbekannter Künstler|不明なアーティスト|알 수 없는 아티스트|अज्ञात कलाकार|فنان غير معروف
Unknown album|Álbum desconocido|Album inconnu|Unbekanntes Album|不明なアルバム|알 수 없는 앨범|अज्ञात एल्बम|ألبوم غير معروف
Unknown|Desconocido|Inconnu|Unbekannt|不明|알 수 없음|अज्ञात|غير معروف
Browse Library|Explorar biblioteca|Parcourir la bibliothèque|Bibliothek durchsuchen|ライブラリを参照|라이브러리 탐색|लाइब्रेरी ब्राउज़ करें|تصفح المكتبة
Linked folders|Carpetas vinculadas|Dossiers liés|Verknüpfte Ordner|リンク済みフォルダ|연결된 폴더|लिंक किए गए फ़ोल्डर|المجلدات المرتبطة
Unlink|Desvincular|Dissocier|Trennen|リンク解除|연결 해제|अनलिंक करें|إلغاء الربط
Scan Now|Escanear ahora|Analyser maintenant|Jetzt scannen|今すぐスキャン|지금 검색|अभी स्कैन करें|افحص الآن
Change PIN|Cambiar PIN|Changer le code PIN|PIN ändern|PINを変更|PIN 변경|पिन बदलें|تغيير الرمز
Set PIN|Establecer PIN|Définir le code PIN|PIN festlegen|PINを設定|PIN 설정|पिन सेट करें|تعيين الرمز
Enter your PIN|Introduce tu PIN|Saisissez votre code PIN|PIN eingeben|PINを入力|PIN 입력|अपना पिन दर्ज करें|أدخل الرمز
Wrong PIN|PIN incorrecto|Code PIN incorrect|Falsche PIN|PINが違います|PIN이 틀렸습니다|गलत पिन|رمز خاطئ
Saved|Guardado|Enregistré|Gespeichert|保存済み|저장됨|सहेजा गया|تم الحفظ
Recent statuses|Estados recientes|Statuts récents|Neueste Status|最近のステータス|최근 상태|हाल के स्टेटस|الحالات الأخيرة
Save statuses|Guardar estados|Enregistrer les statuts|Status speichern|ステータスを保存|상태 저장|स्टेटस सहेजें|حفظ الحالات
Statuses|Estados|Statuts|Status|ステータス|상태|स्टेटस|الحالات
No statuses found|No se encontraron estados|Aucun statut trouvé|Keine Status gefunden|ステータスが見つかりません|상태를 찾을 수 없음|कोई स्टेटस नहीं मिला|لم يتم العثور على حالات
Nothing saved yet|Nada guardado aún|Rien d'enregistré|Noch nichts gespeichert|まだ保存されていません|저장된 항목 없음|अभी कुछ सहेजा नहीं गया|لا شيء محفوظ بعد
Picture in picture|Imagen en imagen|Image dans l'image|Bild-in-Bild|ピクチャーインピクチャー|화면 속 화면|पिक्चर इन पिक्चर|صورة داخل صورة
Rotate|Girar|Pivoter|Drehen|回転|회전|घुमाएँ|تدوير
Loop|Bucle|Boucle|Schleife|ループ|반복|लूप|تكرار
Repeat|Repetir|Répéter|Wiederholen|リピート|반복|दोहराएँ|إعادة
Next|Siguiente|Suivant|Weiter|次へ|다음|अगला|التالي
Previous|Anterior|Précédent|Zurück|前へ|이전|पिछला|السابق
Back|Atrás|Retour|Zurück|戻る|뒤로|वापस|رجوع
Later|Más tarde|Plus tard|Später|後で|나중에|बाद में|لاحقًا
Dismiss|Descartar|Ignorer|Verwerfen|閉じる|닫기|खारिज करें|تجاهل
Tracks|Pistas|Pistes|Spuren|トラック|트랙|ट्रैक|المسارات
Audio Tracks|Pistas de audio|Pistes audio|Audiospuren|音声トラック|오디오 트랙|ऑडियो ट्रैक|المسارات الصوتية
Stream & Codec Info|Info de stream y códec|Infos flux et codec|Stream- & Codec-Info|ストリームとコーデック情報|스트림 및 코덱 정보|स्ट्रीम और कोडेक जानकारी|معلومات البث والترميز
Media Details|Detalles del medio|Détails du média|Mediendetails|メディアの詳細|미디어 세부정보|मीडिया विवरण|تفاصيل الوسائط
Media options|Opciones del medio|Options du média|Medienoptionen|メディアオプション|미디어 옵션|मीडिया विकल्प|خيارات الوسائط
More actions|Más acciones|Plus d'actions|Weitere Aktionen|その他の操作|더보기|और कार्रवाइयाँ|المزيد من الإجراءات
File actions|Acciones de archivo|Actions sur le fichier|Dateiaktionen|ファイル操作|파일 작업|फ़ाइल कार्रवाइयाँ|إجراءات الملف
Cast to TV|Enviar a la TV|Diffuser sur TV|Auf TV übertragen|テレビにキャスト|TV로 전송|टीवी पर कास्ट करें|بث إلى التلفاز
Configure Encodal Player behavior|Configura el comportamiento de Encodal Player|Configurer Encodal Player|Encodal Player konfigurieren|Encodal Playerの動作を設定|Encodal Player 동작 설정|Encodal Player का व्यवहार सेट करें|ضبط سلوك Encodal Player
Folders, thumbnails, badges & hidden files|Carpetas, miniaturas, insignias y ocultos|Dossiers, miniatures, badges et cachés|Ordner, Miniaturen, Badges & Versteckte|フォルダ・サムネイル・バッジ・隠しファイル|폴더, 썸네일, 배지, 숨김 파일|फ़ोल्डर, थंबनेल, बैज और छिपी फ़ाइलें|المجلدات والمصغرات والشارات والملفات المخفية
Modes, Classic Swatches & Gradient Art Themes|Modos, paletas y temas degradados|Modes, palettes et thèmes dégradés|Modi, Farbfelder & Verlaufsthemen|モード・配色・グラデーションテーマ|모드, 색상표, 그라데이션 테마|मोड, स्वैच और ग्रेडिएंट थीम|الأوضاع والألوان والسمات المتدرجة
Network and local-network playback|Reproducción en red y red local|Lecture réseau et local|Netzwerk- & LAN-Wiedergabe|ネットワーク・LAN再生|네트워크 및 로컬 네트워크 재생|नेटवर्क और लोकल नेटवर्क प्लेबैक|التشغيل عبر الشبكة والشبكة المحلية
Storage and duplicate cleanup|Almacenamiento y duplicados|Stockage et doublons|Speicher & Duplikate|ストレージと重複の整理|저장공간 및 중복 정리|स्टोरेज और डुप्लिकेट सफ़ाई|التخزين وتنظيف المكررات
Move, rename, clean up|Mover, renombrar, limpiar|Déplacer, renommer, nettoyer|Verschieben, umbenennen, aufräumen|移動・名前変更・整理|이동, 이름 변경, 정리|मूव, रीनेम, क्लीन अप|نقل وإعادة تسمية وتنظيف
Lock videos away|Oculta tus videos|Verrouiller vos vidéos|Videos wegsperren|動画をロック|동영상 잠금|वीडियो लॉक करें|إخفاء الفيديوهات
PIN-protected hidden files|Archivos ocultos con PIN|Fichiers cachés protégés par PIN|PIN-geschützte versteckte Dateien|PINで保護された隠しファイル|PIN으로 보호된 숨김 파일|पिन से सुरक्षित छिपी फ़ाइलें|ملفات مخفية محمية برمز
Save WhatsApp statuses|Guarda estados de WhatsApp|Enregistrer les statuts WhatsApp|WhatsApp-Status speichern|WhatsAppステータスを保存|WhatsApp 상태 저장|WhatsApp स्टेटस सहेजें|حفظ حالات واتساب
Restore deleted files|Restaurar archivos eliminados|Restaurer les fichiers supprimés|Gelöschte Dateien wiederherstellen|削除したファイルを復元|삭제된 파일 복원|हटाई गई फ़ाइलें पुनर्स्थापित करें|استعادة الملفات المحذوفة
Send & receive over Wi-Fi|Enviar y recibir por Wi-Fi|Envoyer et recevoir en Wi-Fi|Per WLAN senden & empfangen|Wi-Fiで送受信|Wi-Fi로 보내고 받기|Wi-Fi पर भेजें और पाएँ|الإرسال والاستلام عبر Wi-Fi
Your saved lists|Tus listas guardadas|Vos listes enregistrées|Deine gespeicherten Listen|保存したリスト|저장한 목록|आपकी सहेजी सूचियाँ|قوائمك المحفوظة
Stream from the cloud|Transmitir desde la nube|Diffuser depuis le cloud|Aus der Cloud streamen|クラウドから再生|클라우드에서 스트리밍|क्लाउड से स्ट्रीम करें|البث من السحابة
Songs & albums|Canciones y álbumes|Titres et albums|Songs & Alben|曲とアルバム|노래 및 앨범|गाने और एल्बम|الأغاني والألبومات
All files access|Acceso a todos los archivos|Accès à tous les fichiers|Zugriff auf alle Dateien|すべてのファイルへのアクセス|모든 파일 액세스|सभी फ़ाइलों की एक्सेस|الوصول إلى جميع الملفات
Folders|Carpetas|Dossiers|Ordner|フォルダ|폴더|फ़ोल्डर|المجلدات
"""
}
