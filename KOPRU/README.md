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
Android Studio'da bu klasörü açın. JDK 17 ve uyumlu Android SDK kurulu olmalıdır.
Wrapper dosyaları depoda henüz bulunmadığından, sistem Gradle yüklüyse ilk kez şu komutla wrapper üretin:
```bash
gradle wrapper --gradle-version 9.8.2
./gradlew testDebugUnitTest assembleDebug
```
Gradle/AGP/Kotlin sürümlerinin gerçek yayın durumu ve SDK kurulumu yerel ortamda doğrulanmalıdır. CI veya yerel Android SDK olmadan başarılı derleme iddiası verilmez.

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
- Android belge seçici ile ses dosyası seçme; URI okuma iznini kalıcılaştırma denemesi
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
