# Cast Oynatıcı

Telefondan Chromecast'e video, müzik veya resim bağlantısı gönderen basit bir Android uygulaması.
Google'ın hazır "Default Media Receiver" uygulamasını kullanır, Cast geliştirici kaydı gerekmez.

## APK'yı elde etmenin 2 yolu

### A) Bilgisayar olmadan: GitHub ile (önerilen)
1. github.com'da ücretsiz hesap aç, yeni bir depo (repository) oluştur.
2. "Add file → Upload files" ile bu klasörün **içindeki her şeyi** yükle (gizli `.github` klasörü dahil).
   Telefondan yüklemek zorsa zip'i bilgisayarda açıp yükle.
3. Deponun **Actions** sekmesine gir. "APK derle" işi kendiliğinden başlar (yaklaşık 3–5 dk).
4. İş yeşil tik olunca üzerine dokun, en altta **CastOynatici-apk** dosyasını indir, zip'ten `app-debug.apk`'yı çıkar.

### B) Android Studio ile
1. Android Studio'da **File → Open** ile bu klasörü aç.
2. Gradle senkronizasyonu bitince **Build → Build APK(s)**.
3. APK: `app/build/outputs/apk/debug/app-debug.apk`

## Kullanım
1. APK'yı telefona yükle ("bilinmeyen kaynaklara izin ver"i onayla).
2. Telefon ve Chromecast **aynı Wi‑Fi**'da olsun.
3. Uygulamada sağ üstteki yayın simgesine dokun, Chromecast'ini seç.
4. Bağlantıyı yapıştır (örnek bir video hazır gelir) → **TV'de oynat**.

Desteklenen bağlantılar: mp4, webm, m3u8 (HLS), mpd (DASH), mp3, m4a/aac, jpg, png.

## Notlar
- Telefonda Google Play Hizmetleri olmalı (Play Store'suz Huawei'lerde çalışmaz).
- Bu uygulama Chromecast'in **ilk kurulumunu** yapmaz. İlk kurulum Google Home uygulamasıyla ya da kumandayla yapılır.
