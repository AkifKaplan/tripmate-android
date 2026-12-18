# TripMate – Akıllı Seyahat Asistanı

**TripMate**, Türkiye'nin **81 ilini** kapsayan, **Offline-First** yaklaşımla geliştirilmiş, Android Native (**Java / MVVM**) akıllı seyahat planlama asistanıdır.

## Özellikler

- **81 İl Keşif & Offline-First Senkronizasyon:** 7 coğrafi bölge ve **Favoriler** filtresi (`ChipGroup`), anlık arama, Room veritabanında favori saklama ve uzak JSON / yerel `assets/cities.json` yedek senkronizasyonu.
- **Akıllı Seyahat Planlama & Otomatik Bütçe:** Tarih aralığı ve ulaşım türü (`Spinner`) seçimine göre şehir ortalamalarıyla otomatik bütçe hesabı (`günSayısı × (otel + yemek) + ulaşım`).
- **Open-Meteo Varış Hava Durumu & Akıllı Valiz Önerisi:**
  - Seyahat tarihine göre Open-Meteo API üzerinden varış hava durumu tahmini.
  - Seyahat **16 günden uzaksa** bilgilendirme mesajı ile şehrin anlık hava durumu gösterimi.
  - Yağış, soğuk (`< 12°C`) ve sıcak (`> 25°C`) koşullarına göre otomatik valiz eşyası önerileri.
- **Seyahat Detay Modülleri:**
  - **Seyahat Planı:** Popüler ve özel mekanlar, ziyaret ilerleme çubuğu (`ProgressBar`), mekan notları, **Moovit** şehir içi toplu taşıma yönlendirmesi (yüklü değilse Play Store fallback) ve metin olarak **Planı Paylaş**.
  - **Bütçe & Harcama:** Tahmini vs. harcanan bütçe takibi, kategori bazlı kırılım (`Ulaşım`, `Konaklama`, `Yemek`, `Diğer`) ve harcama yönetimi.
  - **Valiz & Hazırlık:** Standart + hava durumu kaynaklı eşyalar ve doluluk oranı takibi.
- **Geri Sayım ve Hatırlatıcı Bildirimleri:** Ana ekranda en yakın aktif seyahat geri sayım kartı ve seyahatten **24 saat önce** valiz doluluk oranını bildiren `WorkManager` görevi.
- **Karanlık / Aydınlık Tema:** `SharedPreferences` + `AppCompatDelegate` destekli Material Design 3 tema geçişi.

## Teknoloji Yığını

- **Dil & Arayüz:** Android Native Java, XML Layouts, ViewBinding, Material Design 3
- **Mimari:** MVVM + Repository Pattern + Offline-First
- **Yerel Veritabanı:** Room Persistence Library (`annotationProcessor`)
- **Ağ & JSON:** Retrofit 2 + Gson Converter
- **Görsel Yükleme:** Glide (`.placeholder()` ve `.error()` fallback)
- **Arka Plan Görevleri:** WorkManager

## Kurulum ve Çalıştırma

1. Depoyu klonlayın:
   ```bash
   git clone https://github.com/AkifKaplan/tripmate-android.git
   ```
2. Projeyi **Android Studio** ile açın (`File → Open...`).
3. Gradle senkronizasyonu tamamlandıktan sonra bir emülatör veya fiziksel Android cihazda **Run (`Shift + F10`)** ile çalıştırın.

### Komut Satırından Derleme ve Test

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

> **Not:** Uzak GitHub Raw 81 il JSON adresini kullanmak için `ApiClient.REMOTE_CITIES_JSON_URL` sabitini güncelleyebilirsiniz; boş bırakıldığında uygulama yerel `app/src/main/assets/cities.json` veri setini otomatik kullanır.
