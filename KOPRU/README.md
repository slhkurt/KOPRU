# KÖPRÜ — Aşama 1

Android uygulama kaynakları. Paket: `com.kopru.app`. Sanatçı: NOKTASIZ.

## Modüller
- Kotlin + Jetpack Compose + Material 3
- Room: yayın, parça, platform, sanatçı, dinlenme ve nakit akışı tabloları
- DataStore: sanatçı ve aktarım tercihleri
- KSP: Room derleyicisi
- Media3, Coil ve OkHttp: sonraki aşama modülleri için bağımlılıklar

## Derleme
Android Studio ile bu klasörü açın. JDK 17 ve uyumlu Android SDK/Gradle araç zincirini kurduktan sonra:
```bash
./gradlew testDebugUnitTest assembleDebug
```

## GitHub senkronizasyonu
```bash
gh auth login
chmod +x scripts/sync_github.sh
./scripts/sync_github.sh "Aşama 1: temel altyapı"
```

Finans tutarları `amountMinor` alanında kuruş cinsinden saklanır. Örnek: 125,50 TL = 12550.

Platformlara gerçek aktarım için yetkili dağıtım sağlayıcısının uç noktası ve kimlik bilgileri gerekir. Genel mağaza API'si varmış gibi davranılmaz; dışa aktarım akışı ayrıca desteklenecektir.
