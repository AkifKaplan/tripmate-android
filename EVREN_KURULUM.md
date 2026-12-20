# TripMate AI kullanımı

## Android Studio

1. ZIP'i yeni bir klasöre çıkarın. File → Open ile settings.gradle dosyasını içeren TripMate-Evren klasörünü seçin.
2. Gradle Sync tamamlanınca app modülünü ve Android 7.0 (API 24) veya üzeri bir cihazı seçip Run'a basın. Derleme için SDK 36 gerekir.
3. Bir seyahat oluşturun veya kayıtlı bir seyahati açın. Sağ üstte TripMate AI → Bağlantı'yı seçin.
4. EVREN’de LLM Çıkarım sınıfında oluşturduğunuz özel anahtarı girin. Başına Bearer eklemeyin. Varsayılan model deepseek-v4.1-flash. Gerektiğinde aynı ekrandan başka bir sohbet modelinin tam kimliğini girebilirsiniz.
5. Uygula'ya dokunun. Bu adım ayarı belleğe alır. İlk ağ isteği Gönder'e veya bir işlem düğmesine dokunduğunuzda yapılır.

## Deneme

- “Bu seyahatte yağmur yağarsa ne yapabilirim?” yazıp Gönder'e dokunun. Sohbetin devamında en fazla üç önceki soru ve yanıt kullanılır.
- “Müzeleri tercih ediyorum” yazıp Gezi planı'na dokunun. Önerileri kontrol edin, Plan için yer seç ile istediğiniz satırları uygulayın. Mevcut yerlerin gün ve saatleri değişebilir. Ziyaret edilmiş yerler korunur. Yeni mekânlar için şehir merkezi yaklaşık konumdur. Yol tarifi almadan önce gerçek konumu doğrulayın.
- Bütçe için önce harcama ekleyin. Asistan kategori toplamlarını değerlendirir, harcama kayıtlarını değiştirmez.
- Valiz için hava verisinin yüklenmesini bekleyin. Tahmin yoksa öneriler genel olabilir. Valize eşya seç ile listeye ekleyin.
- Şehir rehberi için üstteki düğmeleri sola kaydırın. Tarih, yemek ve ulaşım önerilerini kontrol edin.
- Model beklenen satır biçiminde yanıt vermezse öneriler yalnızca metin olarak görüntülenir. Tekrar deneyebilirsiniz. Gezi planı tek yanıtta en fazla 14 gün hedefler.

## Veriler ve güvenlik

Bu öğrenci demosu EVREN'e doğrudan HTTPS ile bağlanır. Her kullanıcı kendi anahtarını girer. Anahtar proje, APK ve sohbet geçmişine yazılmaz. Uygulama işlemi sona erdiğinde tekrar girin. Menüden Anahtarı unut ile bellekten kaldırabilirsiniz. Paylaşılan veya ekranda gösterilen anahtarları iptal edin. Ortak bir servis anahtarıyla yayımlamak için anahtarı sunucuda tutun.

Seçilen işleme göre şehir, tarihler, duraklar, ulaşım, kişi sayısı, mekânlar, hava, valiz veya bütçe özetleri EVREN'e iletilir. Kişisel bilgileri sorulara yazmayın. Son 20 soru ve yanıt seyahat başına cihazın uygulamaya özel yedekleme dışı alanında saklanır. Menüden Sohbeti temizle ile silinebilir. İstekler kredi tüketebilir. Günlük token kotası ayrı bir sınırdır.

## Sorun giderme

- Erişim hatasında LLM anahtarını ve kullanım koşullarını EVREN panelinde kontrol edin. Koşullar uygulamada otomatik kabul edilmez.
- Kredi veya kota uyarısında paneldeki bakiyeyi ve hız sınırlarını kontrol edin.
- Model hatasında https://evren.ssyz.org.tr/llm-inference sayfasındaki güncel sohbet modelini deneyin.
- Windows'ta yerel test ve derleme için proje dizininde PowerShell ile `.\gradlew.bat testDebugUnitTest assembleDebug` çalıştırın. Testler gerçek anahtar veya kredi gerektirmez.

## Sürüm 2
Yanıtlar akış halinde alınır. Normal sorular için sınır 800, gezi planı için 1600 çıktı tokenıdır. Varsayılan DeepSeek modeline thinking=false gönderilir. Okuma için 120 saniye, toplam çağrı için 180 saniye sınırı uygulanır. Durdur işlemi isteği iptal eder. Kesilen yanıtlar geçmişe alınmaz. Hata durumunda anahtarı paylaşmadan yalnızca hata mesajını iletin.

## Sürüm 3
Sohbet kutusuna “Valizime şemsiye ekle” veya “Planıma Taşköprü ekle” yazıp Gönder'e dokunun. Bu iki tür basit komut cihazda işlenir. Gün belirtilmeyen yeni yerler için varsayılan 1. gün ve Esnek'tir. “Bu yerleri planıma ekle” gibi önceki önerilere atıf yapan istekleri EVREN son konuşmadan çıkarır. Hedef belli değilse plan veya valiz seçin. Seçimleri kontrol edip Uygula'ya dokunun. Vazgeçerseniz liste değişmez. Bütçe işlemleri yalnızca danışmanlık içindir.
