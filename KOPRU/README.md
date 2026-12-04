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
