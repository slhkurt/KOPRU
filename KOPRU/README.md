# KÖPRÜ — Android uygulaması

Paket: `com.kopru.app` • Ana sanatçı: NOKTASIZ

## Mevcut modüller
- Kotlin, Jetpack Compose ve Material 3 ile koyu adaçayı/altın temalı Android arayüzü
- Room veritabanı: yayınlar, parçalar, platform durumları, sanatçı hesapları, dinlenme metrikleri ve nakit akışı
- DataStore tercih altyapısı
- Repository → ViewModel → StateFlow → Compose Dashboard veri akışı
- 1–6 parçalı yayın taslağı oluşturma ve ilişkili parçaları tek Room transaction içinde kaydetme/silme
- Dashboard: yayın sayısı, toplam dinlenme, net bakiye, bekleyen gelir
- Girdi doğrulaması ve birim testleri

## Derleme ve test

AGP 9 built-in Kotlin ile KSP'nin ürettiği kaynak dizinlerini kaydetme uyumluluğu için `gradle.properties` içinde geçici `android.disallowKotlinSourceSets=false` ayarı bulunur. Bu ayar, KSP'nin Android Variant/SourceSet API geçişi tamamlanana kadar kullanılan uyumluluk çözümüdür.
Android Studio'da bu klasörü açın. JDK 17 ve Android SDK Platform 37 kurulu olmalıdır. Compose BOM `2026.09.00` sürümüne sabitlenmiştir.
Gradle wrapper yapılandırması `gradle/wrapper/gradle-wrapper.properties` içindedir. Yerel derleme için:
```bash
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
```

Room KSP işlemcisi `app/schemas` dizinine veritabanı şeması üretir.

## Android bağımlılıkları

Tüm doğrudan uygulama bağımlılıkları ücretsiz ve açık kaynak lisanslı kütüphanelerdir; sürümler `gradle/libs.versions.toml` içinde merkezi olarak yönetilir.

| Alan | Kütüphane | Amaç |
|---|---|---|
| Arayüz | Jetpack Compose, Material 3, Navigation Compose | Ekranlar ve gezinme |
| Yaşam döngüsü | Lifecycle Runtime Compose, ViewModel | Compose/Flow yaşam döngüsü ve ekran durumu |
| Yerel veri | Room, DataStore, KSP | Çevrimdışı yayın/parça kayıtları ve tercihler |
| Ses | AndroidX Media3 | Ses oynatma ve medya bileşenleri |
| Görsel | Coil 3 + OkHttp network adapter | Kapak görsellerini yükleme |
| Ağ | OkHttp | HTTP bağlantıları |
| Dosya erişimi | AndroidX DocumentFile + Storage Access Framework | Kullanıcının seçtiği ses/kapak dosyalarına erişim |
| Arka plan işleri | WorkManager | Güvenilir arka plan paketleme/doğrulama işleri için altyapı |
| Biyometrik güvenlik | AndroidX Biometric | İsteğe bağlı biyometrik uygulama kilidi için altyapı |
| Birim testleri | JUnit, Room Testing, Coroutines Test, Turbine | Repository, Room ve Flow testleri |
| UI/cihaz testleri | Compose UI Test, AndroidX Test, Espresso, Work Testing | Ekran ve arka plan işi test altyapısı |

Not: WorkManager ve Biometric kütüphaneleri projeye eklendi; bunların arka plan dışa aktarım işlerine ve uygulama kilidi ekranına bağlanması ayrı özellik entegrasyonudur. Kütüphane eklenmesi tek başına bu özelliklerin kullanıcı arayüzünde etkin olduğu anlamına gelmez. Firebase, reklam SDK'sı, ücretli analitik veya ikinci bir HTTP istemcisi eklenmedi.

## GitHub senkronizasyonu
```bash
gh auth login
chmod +x scripts/sync_github.sh
./scripts/sync_github.sh "KÖPRÜ geliştirme"
```

## Veri kuralları
- TRY para tutarları kuruş olarak saklanır: 125,50 TL = 12550.
- Her yayın 1–6 parça içerir.
- Dağıtım servislerine gerçek gönderim, ilgili sağlayıcının sözleşmeli API erişimi ve kimlik bilgileri bağlanmadan yapılmış sayılmaz.
- Dashboard'daki dinlenme ve finans rakamları yalnızca Room'a kaydedilmiş gerçek kullanıcı kayıtlarından hesaplanır; demo veri üretilmez.

## Aşama 3 — Parça varlıkları ve metadata
- Yayın detay penceresinde parça adı ve ISRC düzenleme
- ISRC normalize etme ve 12 karakterli biçim kontrolü
- Android belge seçici ile ses dosyası seçme; kalıcı okuma izni alınamazsa URI'nin kaydedilmesini durdurma ve kullanıcıya anlaşılır hata gösterme
- RouteNote dağıtımı için MP3/FLAC MIME izin listesi
- Ses süresi ve dosya boyutu kontrolü (500 MB üst sınırı); RouteNote uyumluluğu için MP3/FLAC, 44,1 kHz ve stereo kontrolü; MP3 için en az 320 kbps denetimi
- Ses URI'si, MIME türü ve süre bilgisini Room parça kaydına bağlama
- ISRC ve ses MIME doğrulama birim testleri

### Ses dosyası notu
Bu aşama ses dosyasını cihazdaki belge sağlayıcısından seçer ve uygulama veritabanına URI/metadata kaydeder; dosyayı dağıtım servisine yüklemez, WAV/FLAC codec parametrelerini mastering standardına göre doğrulamaz ve DDEX paketi oluşturmaz. Dağıtım öncesinde sağlayıcının teslim teknik şartnamesine göre ayrıca kalite kontrol yapılmalıdır.

## Aşama 4 — Yayın ön kontrolü
- Dashboard yayın kartından "Yayın kontrolü" penceresi
- Yayın metadata alanları için eksik bilgi denetimi
- 1–6 parça sınırı ve kesintisiz parça numarası kontrolü
- Parça adı, sanatçı, ISRC, ses URI'si ve ses süresi kontrolleri
- GTIN-8, UPC-A/GTIN-12, EAN-13 ve GTIN-14 için GS1 kontrol hanesi doğrulaması
- Engelleyici eksikler ile tamamlayıcı uyarıların ayrı raporlanması
- UPC/EAN kaydı zorunlu tutulmaz; girilmişse biçim ve kontrol hanesi geçerli olmalıdır

### Ön kontrol sınırları
Bu rapor yerel metadata ön kontrolüdür. Barkodun GS1 sisteminde kayıtlı veya kullanıcıya ait olduğunu doğrulamaz. Dağıtım sağlayıcısına göre değişen alanları, görsel şartnamesini, ses codec/bit derinlik/sample rate kalite kontrolünü, hak sahipliğini, DDEX ERN XML şema doğrulamasını veya sağlayıcıya gerçek teslimatı onaylamaz. "Engelleyici eksik yok" ifadesi dağıtıma kabul garantisi değildir.

## Aşama 5 — Yayın künyesi, kapak ve hazırlık arşivi
- Yayın adı, ana sanatçı, UPC/EAN, label, ℗/©, tür, dil, explicit ve AI beyanı düzenleme ekranı
- Kapak seçimi: yalnızca JPG/JPEG, tam 3000×3000 px, 25 MB'tan küçük
- Room veritabanı sürüm 1 → 2 için artwork alanlarını koruyan migration
- Yayın hazırlık kontrolüne RouteNote kapak formatı/ölçüsü/boyutu ve ses formatı/44,1 kHz/stereo/320 kbps kontrolleri eklendi
- ZIP dışa aktarımı: JSON yayın manifesti, kapak dosyası ve 1–6 parça ses dosyası
- Paket içindeki README, arşivin yerel hazırlık çıktısı olduğunu açıkça belirtir
- Track metadata/audio güncellemelerinde eski UI nesnesinden gelen stale overwrite riski azaltıldı; repository güncel track kaydını yeniden okur

### DDEX sınırı ve sonraki entegrasyon
Bu ZIP, DDEX ERN XML paketi değildir. İçindeki `manifest/release.json` KÖPRÜ'ye özgü bir staging manifestidir. Henüz ERN XML üretimi, XSD/AVS doğrulaması, release profile seçimi, DDEX Implementation Licence, DSP partner kimlik bilgileri veya platforma gerçek teslimat yoktur.

DDEX'in resmi dokümantasyonunda güncel ERN sürümü 4.3.2 olarak listelenir; canlı entegrasyondan önce ilgili lisans ve DSP ile kararlaştırılmış release profile / zorunlu alanlar ele alınmalıdır:
- https://kb.ddex.net/reference-material/standards-specifications/
- https://kb.ddex.net/implementing-each-standard/electronic-release-notification-message-suite-%28ern%29/

## Aşama 6 — DDEX ERN 4.3.2 kimlik ve ön kontrol altyapısı
- DataStore'a gönderen DPID, alıcı DSP DPID ve BCP 47 mesaj dili alanları eklendi
- Dashboard üst çubuğuna DDEX kimlik ayarları ekranı eklendi
- DPID için DDEX biçim denetimi (PADPIDA + alfasayısal kimlik); gönderen ve alıcı kimliklerinin farklı olması zorunlu
- Dil etiketi için ERN XSD dil/script biçimine dayalı denetim
- Yayın kartına DDEX ön kontrol aksiyonu eklendi
- Ön kontrol, önceki yayın metadata kontrollerini DPID, ses MIME/süre ve teknik metadata uyarılarıyla birleştirir
- ERN 4.3.2 namespace ve schema location sabitleri eklendi
- ERN 4.3.2 standardının yayınlandığı tarihteki AVS sürümü 6 olarak tanımlandı

### Aşama 6 kapsam sınırı
Bu aşama ERN mesajı üretmez ve XML'in XSD/AVS/Schematron doğrulamasını yapmaz. DPID alanları biçim kontrolünden geçse bile gerçek DPID sahipliğini veya DSP ile bağlantıyı doğrulamaz. DSP Release Profile / variant, DealTerms, territory, gerçek mesaj sender/recipient sözleşmesi ve DDEX Implementation Licence belirlenmeden üretim mesajı veya canlı teslimat yapılmamalıdır.

DDEX resmî kaynakları:
- ERN 4.3.2 ve lisans notları: https://kb.ddex.net/implementing-each-standard/electronic-release-notification-message-suite-%28ern%29/
- ERN 4.3.2 XSD: https://service.ddex.net/xml/ern/432/release-notification.xsd
- ERN Release Profiles: https://ern-rp.ddex.net/
- Standart ve AVS referansı: https://kb.ddex.net/reference-material/standards-specifications/

## Aşama 7 — ERN 4.3.2 MessageHeader XML önizlemesi
- Resmî DDEX ERN 4.3.2 XSD yapısı ve mesaj başlığı alanları incelendi
- Gönderen/alıcı DPID ve UTC RFC 3339 zaman damgası ile MessageHeader XML parçası oluşturucu eklendi
- Her önizleme için yeni MessageThreadId ve MessageId UUID üretilir; gerçek mesaj gönderimi yapılmaz
- DPID biçimi ve gönderen/alıcı ayrılığı oluşturucu içinde yeniden doğrulanır
- Yayın ön kontrol penceresine MessageHeader XML önizleme aksiyonu bağlandı
- Oluşturucu için birim testleri eklendi

### Aşama 7 sınırı
Üretilen çıktı yalnızca `MessageHeader` XML parçasıdır; tam `NewReleaseMessage` değildir. Tek başına ERN XSD doğrulamasından geçtiği iddia edilmez. PartyList, ResourceList, ReleaseList, DSP Release Profile ve DealList eşleştirmeleri, AVS/XSD/Schematron doğrulaması ve DSP teslimatı sonraki adımlardır. Önizleme sırasında üretilen kimlikler kalıcı olarak saklanmaz ve canlı mesaj kimliği olarak kullanılmamalıdır.

DDEX ERN 4.3.2 XSD: https://service.ddex.net/xml/ern/432/release-notification.xsd
DDEX ERN 4.3.2 standardı, MessageHeader alanları ve Implementation Licence gerekliliği: https://service.ddex.net/doc/Standards/ERN432/ERN-3305%20-%20ERN%20Part%201%20Definition%20of%20messages%20v4.3.2.pdf

## Aşama 8 — ERN 4.3.2 yayın / kaynak eşleme planı
- Resmî ERN 4.3.2 XSD'sindeki NewReleaseMessage ana bölüm sırası ve temel kardinaliteler incelendi
- Yayın kaydı için kararlı ReleaseReference ve sanatçı/label PartyReference eşlemeleri oluşturuldu
- Her parça için ResourceReference, TrackRelease reference, ISRC, süre ve ZIP içi ses yolu eşleştirildi
- Kapak için Image resource reference ve arşiv yolu eşlemesi eklendi
- 1–6 parça ve kesintisiz track number kontrolü mapping builder içinde yeniden uygulanır
- URI gibi cihaza özel content:// adresleri dışa çıkan eşleme JSON'una yazılmaz
- Dashboard DDEX ön kontrol penceresine eşleme planı önizlemesi bağlandı
- ZIP staging arşivine `manifest/ern-mapping-plan.json` eklendi; mevcut JSON release manifesti, kapak ve ses dosyalarıyla aynı arşivde taşınır
- Builder için başarılı eşleme ve hatalı ses/parça sırası senaryolarını kapsayan birim testleri eklendi

### Aşama 8 sınırı
Çıktı `KOPRU_ERN432_MAPPING_PLAN_V1` biçiminde KÖPRÜ'ye özgü bir JSON envanteridir; DDEX XML değildir. Bu aşamada PartyList, ResourceList, ReleaseList XML serializasyonu, DDEX Release Profile/variant, DealList, XSD/AVS/Schematron doğrulaması ve DSP teslimatı tamamlanmamıştır. ZIP içine eklenen eşleme JSON'u yalnızca KÖPRÜ içi ön hazırlık verisidir; DDEX XML veya DSP'nin kabul edeceği metadata dosyası değildir. Referanslar KÖPRÜ içi geçici eşleme anahtarlarıdır; resmî DDEX LocalAnchor ID'leri olarak DSP'ye gönderilmemelidir.

DDEX 4.3.2 resmî XSD'de NewReleaseMessage için MessageHeader, PartyList, ResourceList ve ReleaseList ana bölümleri sıralı olarak tanımlanır; DealList opsiyonel bölümdür. Release Profile ve DealTerms seçimi iş gereksinimine bağlıdır:
- XSD: https://service.ddex.net/xml/ern/432/release-notification.xsd
- NewReleaseMessage yapısı: https://ern.ddex.net/electronic-release-notification-message-suite-part-1-definitions-of-messages/6-message-definition/6.2-structure-of-the-newreleasemessage/

## Aşama 9 — ERN 4.3.2 temel NewReleaseMessage XML
- Yayın kaydına yayın bazlı `ddexReleaseType` alanı eklendi; Room veritabanı v2 → v3 migration tanımlandı
- ReleaseType, UPC/EAN, label, genre, her parçanın ISRC'si ve ses kaynağı/süresi doğrulanmadan XML üretilmez
- Tam bir `ern:NewReleaseMessage` XML taslağı üretilir: MessageHeader, PartyList, SoundRecording ResourceList ve ResourceGroupContentItem sıralaması üzerinden ReleaseList
- Yayın sanatçısı ve parça sanatçıları ayrı Party referanslarına bağlanır; label Party ve ReleaseLabelReference eşlemesi kurulur
- Parça ISRC'leri SoundRecordingEdition/ResourceId içine, ses süreleri ISO 8601 duration biçimine yazılır
- XML önizlemesi DDEX ön kontrol ekranına bağlandı
- ReleaseType tanımlıysa ZIP dışa aktarımına `metadata/ern-4.3.2.xml` eklenir
- XML taslağı için birim testleri eklendi

### Aşama 9 sınırları
Bu çıktı ERN 4.3.2 temel mesaj XML taslağıdır; resmi XSD/AVS/Schematron doğrulaması yapılmış değildir. Bu aşamada DDEX Implementation Licence edinildiği veya DDEX üyelik/DPID sahipliğinin doğrulandığı iddia edilmez; lisans ve sözleşme gereklilikleri tamamlanmadan üretim kullanımı yapılmamalıdır. DSP Release Profile/variant, DealList ve ticari/territory şartları yoktur. Kapak ZIP içinde yer alır fakat XML'de Image resource olarak henüz eşlenmez. Explicit ve AI beyanı alanları da bu serializer aşamasında XML'e yazılmaz. Ses dosyaları için tam DDEX TechnicalDetails/File metadata, hash ve DSP'ye transfer işlemi henüz yoktur. Bu nedenle dosya gerçek DSP teslimatı için hazır veya kabul edilmiş olarak değerlendirilmemelidir.

Room migration:
- v1 → v2: artwork alanları
- v2 → v3: `ddexReleaseType`

DDEX kaynakları:
- ERN 4.3.2 XSD: https://service.ddex.net/xml/ern/432/release-notification.xsd
- ERN 4.3.2 Release Profile standardı ve DisplayArtist rehberi: https://service.ddex.net/doc/Standards/ERN431/ERN-3306%20-%20ERN%20Part%202%20Release%20profiles%20v2.3.1.pdf

## Aşama 17 — Belge erişim güvenliği
- Kapak ve ses dosyası seçiminde kalıcı okuma izni artık sessizce yutulmaz.
- Sağlayıcı kalıcı izin vermediğinde dosya URI'si veritabanına yazılmaz; kullanıcıya dosyayı yerel klasöre taşıyıp yeniden seçmesi gerektiği bildirilir.
- Room schema dizini Gradle'ın izlediği bir `CommandLineArgumentProvider` girdisi olarak tanımlanır.
- CI Room schema artifact deseni iç içe paket dizinlerini kapsar.

## Aşama 18 — Bütünlüğü doğrulanabilir ve güvenli ZIP dışa aktarımı
- Kapak ve ses kaynakları önce geçici uygulama önbelleğine kopyalanır; her dosyanın gerçek bayt uzunluğu ve SHA-256 özeti aynı okuma sırasında hesaplanır.
- Dosyaların tamamı okunmadan ve ZIP başarıyla oluşturulmadan kullanıcı tarafından seçilen hedef dosya açılıp kesilmez. Kaynak okuma/metadata/ZIP oluşturma hataları hedefte yarım arşiv bırakmaz.
- ZIP içine `manifest/package-integrity.json` eklenir; her ses/kapak girdisi için arşiv yolu, gerçek boyut ve SHA-256 kaydı taşınır.
- Kapak için 25 MB altı, ses dosyası başına 500 MB üst sınırı dışa aktarım sırasında tekrar uygulanır; sıfır bayt dosyalar reddedilir.
- Geçici staging dosyaları başarı veya hata durumunda temizlenir.
- SHA-256 envanteri dosyanın arşiv içindeki bayt bütünlüğünü kontrol etmeye yardımcı olur; DDEX imzası, codec/örnekleme kalite doğrulaması, sağlayıcı kabulü veya gerçek DSP teslimatı değildir.

## Aşama 19 — ZIP arşivini hedefe aktarmadan önce yeniden doğrulama
- ZIP tamamlandıktan sonra arşiv yeniden açılır; kapak ve ses girdileri arşiv içinden okunarak gerçek bayt uzunluğu ve SHA-256 özeti tekrar hesaplanır.
- Eksik, yinelenmiş veya klasör olarak eklenmiş medya girdileri reddedilir.
- Arşivdeki gerçek içerik kaynak dosyadan staging sırasında alınan özetle uyuşmuyorsa kullanıcı hedefi açılmadan aktarım durdurulur.
- JVM testleri başarılı arşiv, bozulmuş içerik, hatalı boyut, eksik girdi ve yinelenmiş ZIP girdisi senaryolarını kapsar.
- Bu kontrol ZIP içindeki medya baytlarının bütünlüğünü doğrular; DDEX XSD/AVS, codec kalite şartları veya DSP kabulü yerine geçmez.

## Aşama 20 — RouteNote aktarım paketi
- Android MediaExtractor ile örnekleme hızı, kanal sayısı ve bitrate okunabildiğinde Room'a kaydedilir; RouteNote kontrol listesi bilinen uyumsuzlukları ve okunamayan değerleri ayrı gösterir.
- Yayın ZIP arşivine `routenote/metadata.csv` eklendi: yayın künyesi, UPC, ℗/©, tür, dil, tarih, explicit bilgisi, parça sırası, sanatçı, ISRC ve ZIP içindeki ses dosyası yolları.
- `routenote/UPLOAD_CHECKLIST.txt` RouteNote Android/web yükleme adımlarını ve kayıtlı ses/kapak teknik metadata kontrollerini içerir.
- Dashboard dışa aktarım aksiyonu `RouteNote paketi oluştur` olarak adlandırıldı; üst çubuktan RouteNote resmi giriş sayfası açılabilir.
- Başarılı dışa aktarım mesajı paketin oluşturulduğunu, ancak RouteNote'a gönderilmediğini açıkça belirtir.
- Kayıtlı örnekleme/kanal/bitrate metadata'sı eksikse rapor kullanıcıyı RouteNote tarafında dosya özelliklerini doğrulamaya yönlendirir; bilinmeyen değerler uygunmuş gibi işaretlenmez.

### Aşama 20 sınırı
KÖPRÜ, RouteNote'a doğrudan yükleme veya moderasyona gönderim yapmaz. Kullanıcı ZIP'i dışa aktardıktan sonra içindeki ses ve kapak dosyalarını RouteNote Android uygulamasında/hesabında tek tek yüklemeli, mağaza/bölge seçimini ve sözleşme onayını kendisi tamamlamalıdır. RouteNote'un resmi Android uygulaması 20 Kasım 2026 itibarıyla uygulama içinden yayın oluşturma ve dosya yüklemeyi destekler. Harici uygulamaların kullanabileceği, herkese açık ve belgelenmiş bir yükleme API'si bu geliştirmede doğrulanmadı.

RouteNote teknik yönergeleri:
- https://support.routenote.com/kb-article/how-do-i-create-a-release-on-routenote/
- https://support.routenote.com/kb-article/what-are-the-audio-file-requirements/
- https://support.routenote.com/kb-article/what-are-the-album-artwork-requirements/
- https://routenote.com/blog/create-releases-directly-in-routenote-app/
- MediaExtractor her kapsayıcı/codec için bitrate alanını sunmayabilir; böyle bir durumda kontrol listesi değeri bilinmiyor olarak bırakır ve RouteNote tarafında doğrulama ister.
