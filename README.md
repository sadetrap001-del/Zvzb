# Red Studio Launcher

Telefonu HDMI / DisplayPort ile monitöre veya TV'ye bağladığında harici ekranda **konsol tarzı oyun başlatıcı** açan Android uygulaması. REDMAGIC Studio'nun "console mode" fikrinden esinlenmiştir, resmi uygulamayla bağlantısı yoktur.

## Özellikler
- Harici ekranı otomatik algılar (HDMI, DP, kablosuz yansıtma)
- **En iyi görüntü modunu seçer:** 4K öncelikli ya da yenileme hızı öncelikli (ör. 1440p@144 Hz)
- Yüklü oyunları listeler (`CATEGORY_GAME`), tek tuşla tüm uygulamalara geçer
- Oyunları **doğrudan harici ekranda** başlatır (`ActivityOptions.setLaunchDisplayId`)
- Gamepad desteği: D-Pad gezinme, A başlat, B geri, Y filtre
- Kablo çıkınca konsol modunu kapatır, ekran bağlanınca otomatik açabilir

## APK'yı bilgisayarsız almak (GitHub Actions)
1. github.com'da yeni bir depo (repository) oluştur.
2. "Add file → Upload files" ile bu klasörün **içindeki her şeyi** yükle (`.github` klasörü dahil). Telefondan gizli klasörler görünmüyorsa `.github/workflows/build-apk.yml` dosyasını "Create new file" ile aynı yola elle oluştur.
3. **Actions** sekmesine gir → "APK Derle" çalışmasını bekle (~5 dk).
4. Bitince çalışmaya tıkla → en altta **Artifacts → RedStudioLauncher-apk** indir.
5. ZIP içindeki `app-debug.apk` dosyasını telefona kur ("Bilinmeyen kaynaklar" izni gerekir).

## Android Studio ile derleme
1. Android Studio (Koala veya daha yeni) ile `RedStudioLauncher` klasörünü aç.
2. Gradle senkronizasyonu bitince **Run** de ya da `Build > Build APK(s)`.
3. Gereken: Android 10+ (minSdk 29), JDK 17.

## Kullanım
1. Telefonu USB-C → HDMI adaptörüyle ekrana bağla (telefonun USB-C portu video çıkışını, yani DP Alt Mode'u desteklemeli).
2. Uygulamayı aç → "Konsol modunu harici ekranda başlat".
3. Gamepad / klavye / fareyi Bluetooth veya USB hub ile bağla.

## Sorun giderme
- **Oyun harici ekranda değil telefonda açılıyor:** Geliştirici Seçenekleri → "Masaüstü modunu zorla" ve "Etkinlikleri yeniden boyutlandırılabilir olmaya zorla" seçeneklerini aç, sonra telefonu yeniden başlat.
- **4K seçilmiyor:** Adaptör ve kablo HDMI 2.0 (4K@60) desteklemeli. Telefon ekranında "Desteklenen modlar" listesine bak; 4K listede yoksa sınır donanımdadır.
- **Oyun 4K render etmiyor:** Uygulama ekranı 4K moda alır, ama oyunun iç render çözünürlüğünü oyunun kendisi belirler.

## Dosyalar
| Dosya | Görev |
|---|---|
| `MainActivity.kt` | Telefon tarafı: ekran durumu, ayarlar, başlatma |
| `LauncherActivity.kt` | Harici ekrandaki konsol arayüzü, gamepad, oyun başlatma |
| `DisplayHelper.kt` | Harici ekran bulma, 4K / Hz mod seçimi |
| `GameRepository.kt` | Yüklü oyunları okuma |
| `GameAdapter.kt` | Oyun kartları ızgarası |
