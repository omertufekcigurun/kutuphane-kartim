# Kütüphane Kartım (Android)

Kütüphane Giriş Takip üye uygulamasının Android sürümü. Kütüphane sunucusundaki üye sayfasını (`/uye`) açar,
son hâlini telefonda saklar (bağlantı yokken de QR gösterilir), Kartım ekranında parlaklığı artırır.

- Derleme: `main` dalına her gönderimde GitHub Actions APK üretir; **Releases** sayfasından indirilir.
- İmza anahtarı: `app/kgt-uye.jks` (şifresi `app/build.gradle` içinde). Güncellemelerin telefona kurulabilmesi için
  hep bu anahtarla imzalanmalı. **Bu depo GİZLİ (private) kalmalı.**
- Sürüm yükseltirken `app/build.gradle` içinde `versionCode` (+1) ve `versionName` değiştirilir.
