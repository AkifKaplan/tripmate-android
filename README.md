# TripMate – Akıllı Seyahat Asistanı

**TripMate**, Türkiye'nin **81 ilini** kapsayan, **Offline-First** yaklaşımla geliştirilmiş, Android Native (**Java / MVVM**) akıllı seyahat planlama asistanıdır.

## Özellikler

- **81 İl Keşif & Offline-First Senkronizasyon:** 7 coğrafi bölge ve **Favoriler** filtresi (`ChipGroup`), anlık arama, Room veritabanında favori saklama ve yerel `assets/cities.json` üzerinden senkronizasyon.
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

## Şehir fotoğrafları

Bu sürümde uzak JSON adresi boş bırakılmıştır. Şehir verileri `app/src/main/assets/cities.json` dosyasından okunur. Glide, şehir listesinde ve detay ekranında aynı ilin `assets/city_photos/{id}.jpg` kopyasını ağ isteği sırasında ve hata durumunda kullanır. Fotoğraf kaynakları için [FOTOGRAFLAR.md](FOTOGRAFLAR.md) dosyasına bakın.

Mevcut kurulumlar ilk açılışta fotoğraf adreslerini günceller. Gelecekte fotoğraf değiştirirken yerel JPG ile JSON bağlantısını birlikte yenileyin ve TripRepository içindeki PHOTO_VERSION değerini artırın.

## Gezilecek yerler

Şehir detayında mekân satırına, seyahat planında küçük fotoğrafa dokunarak görseli büyütebilirsiniz. Glide, 183 mekânın dosyalarını internet gerekmeden assets/places dizininden okur. Dosya adında il kodu ve şehirdeki sıra numarası kullanılır. Önceki seyahatlerde kayıtlı yerler ad ve koordinatlarıyla eşleştirilir. Özel eklenen yerlerde fotoğraf yoksa konum simgesi gösterilir.
