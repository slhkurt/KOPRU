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
Android Studio'da bu klasörü açın. JDK 17 ve Android SDK Platform 37 kurulu olmalıdır. Compose BOM `2026.09.00` sürümüne sabitlenmiştir; `2026.11.01` BOM'unun getirdiği Compose 1.13.0 bağımlılıkları API 37.1 gerektirdiği için API 37.0 ile AAR metadata kontrolünde başarısız oluyordu.
Depoda Gradle wrapper bootstrap dosyaları bulunmadığından CI, Gradle 9.6.0 ile wrapper'ı üretir ve ardından birim testleri ile debug APK derlemesini çalıştırır. Room KSP işlemcisi `KOPRU/app/schemas` dizinine veritabanı şeması üretir. Şema dizini Gradle `CommandLineArgumentProvider` üzerinden görev girdisi olarak tanımlıdır; CI iç içe klasörlerdeki JSON şemalarını `kopru-room-schema` artifact'i olarak 90 gün saklar. Şema JSON'ları henüz Git deposuna commit edilmiş değildir.

Yerel ilk kurulum (sistem Gradle 9.6.0 kurulu olmalıdır):
```bash
gradle wrapper --gradle-version 9.6.0 --distribution-type bin
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
```

GitHub Actions iş akışı: `.github/workflows/android.yml`
- Pull request ve `main` push işlemlerinde birim testleri çalıştırır.
- Başarılı testten sonra debug APK üretir.
- APK'yı 14 gün saklanan `kopru-debug-apk` artifact'i olarak yayımlar.
- Room şema JSON çıktısını 90 gün saklanan `kopru-room-schema` artifact'i olarak yayımlar.

CI, `testDebugUnitTest` ve `assembleDebug` adımlarını çalıştırır. Başarılı bir CI sonucu alınmadan derleme veya APK üretimi başarılı kabul edilmez.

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
- WAV, FLAC, MP3, AAC, OGG ve M4A MIME türleri için izin listesi
- Ses süresi ve dosya boyutu kontrolü (500 MB üst sınırı)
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
Bu rapor yerel metadata ön kontrolüdür. Barkodun GS1 sisteminde kayıtlı veya kullanıcıya ait olduğunu doğrulamaz. Dağıtım sağlayıcısına göre değişen alanları, görsel şartnamesini, ses codec/bit derinliği/sample rate kalite kontrolünü, hak sahipliğini, DDEX ERN XML şema doğrulamasını veya sağlayıcıya gerçek teslimatı onaylamaz. "Engelleyici eksik yok" ifadesi dağıtıma kabul garantisi değildir.


## Aşama 5 — Yayın künyesi, kapak ve hazırlık arşivi
- Yayın adı, ana sanatçı, UPC/EAN, label, ℗/©, tür, dil, explicit ve AI beyanı düzenleme ekranı
- Kapak seçimi: JPEG/PNG, kare, en az 1400×1400 px, en fazla 20 MB
- Room veritabanı sürüm 1 → 2 için artwork alanlarını koruyan migration
- Yayın hazırlık kontrolüne kapak eksikliği ve kare görsel kontrolü eklendi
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
- Kapak için 20 MB, ses dosyası başına 500 MB üst sınırı dışa aktarım sırasında tekrar uygulanır; sıfır bayt dosyalar reddedilir.
- Geçici staging dosyaları başarı veya hata durumunda temizlenir.
- SHA-256 envanteri dosyanın arşiv içindeki bayt bütünlüğünü kontrol etmeye yardımcı olur; DDEX imzası, codec/örnekleme kalite doğrulaması, sağlayıcı kabulü veya gerçek DSP teslimatı değildir.


## Aşama 19 — ZIP arşivini hedefe aktarmadan önce yeniden doğrulama
- ZIP tamamlandıktan sonra arşiv yeniden açılır; kapak ve ses girdileri arşiv içinden okunarak gerçek bayt uzunluğu ve SHA-256 özeti tekrar hesaplanır.
- Eksik, yinelenmiş veya klasör olarak eklenmiş medya girdileri reddedilir.
- Arşivdeki gerçek içerik kaynak dosyadan staging sırasında alınan özetle uyuşmuyorsa kullanıcı hedefi açılmadan aktarım durdurulur.
- JVM testleri başarılı arşiv, bozulmuş içerik, hatalı boyut, eksik girdi ve yinelenmiş ZIP girdisi senaryolarını kapsar.
- Bu kontrol ZIP içindeki medya baytlarının bütünlüğünü doğrular; DDEX XSD/AVS, codec kalite şartları veya DSP kabulü yerine geçmez.

## Aşama 20 — kişisel dağıtım paketi

- Android MediaExtractor ile örnekleme hızı, kanal sayısı ve bitrate okunabildiğinde Room'a kaydedilir; dağıtım sağlayıcısı kontrol listesi bilinen uyumsuzlukları ve okunamayan değerleri ayrı gösterir.

- Yayın ZIP arşivine `dağıtım sağlayıcısı/metadata.csv` eklendi: yayın künyesi, UPC, ℗/©, tür, dil, tarih, explicit bilgisi, parça sırası, sanatçı, ISRC ve ZIP içindeki ses dosyası yolları.
- `dağıtım sağlayıcısı/UPLOAD_CHECKLIST.txt` genel teslimat kontrol adımlarını ve kayıtlı ses/kapak teknik metadata kontrollerini içerir.
- Dashboard dışa aktarım aksiyonu `dağıtım sağlayıcısı paketi oluştur` olarak adlandırıldı; üst çubuktan dağıtım sağlayıcısı resmi giriş sayfası açılabilir.
- Başarılı dışa aktarım mesajı paketin oluşturulduğunu, ancak dağıtım sağlayıcısı'a gönderilmediğini açıkça belirtir.
- Kayıtlı örnekleme/kanal/bitrate metadata'sı eksikse rapor kullanıcıyı dağıtım sağlayıcısı tarafında dosya özelliklerini doğrulamaya yönlendirir; bilinmeyen değerler uygunmuş gibi işaretlenmez.

### Aşama 20 sınırı

KÖPRÜ, dağıtım sağlayıcısı'a doğrudan yükleme veya moderasyona gönderim yapmaz. Kullanıcı ZIP'i dışa aktardıktan sonra içindeki ses ve kapak dosyalarını dağıtım sağlayıcısı Android uygulamasında/hesabında tek tek yüklemeli, mağaza/bölge seçimini ve sözleşme onayını kendisi tamamlamalıdır. dağıtım sağlayıcısı'un resmi Android uygulaması 20 Kasım 2026 itibarıyla uygulama içinden yayın oluşturma ve dosya yüklemeyi destekler. Harici uygulamaların kullanabileceği, herkese açık ve belgelenmiş bir yükleme API'si bu geliştirmede doğrulanmadı.

dağıtım sağlayıcısı teknik yönergeleri:
- https://support.dağıtım sağlayıcısı.com/kb-article/how-do-i-create-a-release-on-dağıtım sağlayıcısı/
- https://support.dağıtım sağlayıcısı.com/kb-article/what-are-the-audio-file-requirements/
- https://support.dağıtım sağlayıcısı.com/kb-article/what-are-the-album-artwork-requirements/
- https://dağıtım sağlayıcısı.com/blog/create-releases-directly-in-dağıtım sağlayıcısı-app/
- MediaExtractor her kapsayıcı/codec için bitrate alanını sunmayabilir; böyle bir durumda kontrol listesi değeri bilinmiyor olarak bırakır ve dağıtım sağlayıcısı tarafında doğrulama ister.
