package com.tripmate.app.utils;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Tatil türüne göre hazır akıllı valiz şablonları ve 81 il için şehir içi ulaşım kartı / acil rehber bilgileri.
 */
public final class CityTravelGuideHelper {

    public static final String TEMPLATE_SEA = "Deniz";
    public static final String TEMPLATE_NATURE = "Doğa";
    public static final String TEMPLATE_CULTURE = "Kültür";
    public static final String TEMPLATE_WINTER = "Kış";

    private static final Locale TR_LOCALE = new Locale("tr", "TR");
    private static final Map<String, TransitGuide> TRANSIT_GUIDES = new HashMap<>();

    static {
        put("istanbul", "İstanbulkart", "Metro, Marmaray, Metrobüs, Tramvay ve Vapurlarda tek kart geçerlidir.");
        put("ankara", "Ankarakart", "EGO otobüs, Metro, Ankaray ve Başkentray'da geçerlidir; temassız banka kartı da kullanılabilir.");
        put("izmir", "İzmirim Kart", "İZBAN, Metro, Tramvay, ESHOT ve Vapurlarda 90 dk aktarma avantajı sunar.");
        put("antalya", "Antalyakart", "AntRay tramvay ve belediye otobüslerinde geçerlidir; temassız kredi kartı destekler.");
        put("bursa", "BursaKart", "Bursaray metro, tramvay ve BURULAŞ otobüslerinde kullanılır.");
        put("adana", "Kentkart (Adana)", "Metro ve belediye otobüslerinde geçerlidir.");
        put("eskişehir", "EsKart", "ESTRAM tramvay ve belediye otobüslerinde kullanılır.");
        put("konya", "Elkart / Temassız Kart", "Tramvay ve belediye otobüslerinde temassız banka kartı ile doğrudan biniş yapılabilir.");
        put("gaziantep", "Gaziantep Kart", "GAZİRAY, tramvay ve otobüslerde geçerlidir.");
        put("kayseri", "Kart38", "Kayseray tramvay ve otobüs hatlarında kullanılır.");
        put("samsun", "Samkart", "Hafif raylı sistem (tramvay) ve SAMULAŞ otobüslerinde geçerlidir.");
        put("trabzon", "Trabzon Kart", "Belediye otobüsleri ve ilçe dolmuş hatlarında kullanılır.");
        put("mersin", "Mersin33 Kart", "Büyükşehir otobüs hatlarında geçerlidir.");
        put("kocaeli", "Kocaelikart", "Akçaray tramvay, otobüs ve vapur hatlarında kullanılır.");
        put("sakarya", "Kart54", "Belediye ve özel halk otobüslerinde geçerlidir.");
        put("denizli", "Denizli Kart", "Şehir içi otobüslerde geçerlidir; Pamukkale minibüsleri otogardan kalkar.");
        put("muğla", "Muğla Kart", "MUTTAŞ otobüslerinde (Bodrum, Fethiye, Marmaris, Datça) temassız kartla kullanılabilir.");
        put("şanlıurfa", "UrfaKart", "BELSAN otobüs ve trambüs hatlarında geçerlidir.");
        put("diyarbakır", "DiyarKart", "Belediye otobüslerinde geçerlidir.");
        put("malatya", "MOTAŞ Kart", "Trambüs ve belediye otobüslerinde kullanılır.");
        put("erzurum", "Kardelen Kart", "Belediye otobüslerinde ve Palandöken hatlarında kullanılır.");
        put("van", "Belvan Kart", "Şehir içi belediye otobüslerinde geçerlidir.");
        put("balıkesir", "Balkart", "Merkez ve kıyı ilçeleri (Ayvalık, Edremit) toplu taşımada kullanılır.");
        put("manisa", "Manisa Kart", "Şehir içi otobüs ve ilçe hatlarında geçerlidir.");
        put("hatay", "Hatay Kart", "Büyükşehir toplu taşıma araçlarında kullanılır.");
        put("tekirdağ", "TekKart", "TEKULAŞ otobüslerinde geçerlidir.");
        put("aydın", "AyKart", "Kuşadası, Didim ve merkez belediye hatlarında kullanılır.");
        put("kahramanmaraş", "Kahramankart", "Şehir içi belediye otobüslerinde geçerlidir.");
        put("ordu", "OrdumKart", "Belediye otobüsleri ve Boztepe teleferik ulaşımında kullanılır.");
        put("sivas", "Kentkart Sivas", "Şehir içi halk otobüslerinde geçerlidir.");
        put("çanakkale", "Çanakkale Kentkart", "Şehir içi otobüslerde kullanılır; Bozcaada/Gökçeada feribotları GESTAŞ ile yapılır.");
        put("nevşehir", "Özel Halk Otobüsü / Dolmuş", "Göreme, Ürgüp, Uçhisar ve Avanos arasında sık dolmuş seferleri vardır.");
        put("mardin", "Mardin Kart", "Yenişehir ile Eski Mardin arasında minibüs ve belediye otobüsü sık çalışır.");
        put("kars", "Şehir İçi Dolmuş / Taksi", "Ani Harabeleri ve Çıldır Gölü için merkezden günlük tur veya araç kiralama pratiktir.");
        put("rize", "Şehir İçi Dolmuş / Yayla Transfer", "Ayder ve yaylalar için Pazar/Çamlıhemşin minibüsleri kullanılır.");
        put("bolu", "Bolu Kart", "Abant ve Gölcük için şehir merkezinden dönemsel otobüs ve taksi bulunur.");
    }

    private CityTravelGuideHelper() {
    }

    private static void put(String key, String cardName, String tip) {
        TRANSIT_GUIDES.put(key, new TransitGuide(cardName, tip));
    }

    public static class TransitGuide {
        public final String cardName;
        public final String transitTip;
        public final String emergencyInfo;

        public TransitGuide(String cardName, String transitTip) {
            this.cardName = cardName;
            this.transitTip = transitTip;
            this.emergencyInfo = "Acil Çağrı: 112 • Turizm Danışma: 176 • Zabıta/Belediye: 153";
        }
    }

    public static TransitGuide getGuideForCity(String cityName) {
        if (cityName != null) {
            String key = cityName.trim().toLowerCase(TR_LOCALE);
            TransitGuide found = TRANSIT_GUIDES.get(key);
            if (found != null) {
                return found;
            }
            // Çok duraklı tur adında ilk şehri yakala (örn. "Eskişehir → Antalya Turu")
            if (key.contains("→")) {
                String firstCity = key.split("→")[0].trim();
                TransitGuide firstFound = TRANSIT_GUIDES.get(firstCity);
                if (firstFound != null) {
                    return firstFound;
                }
            }
        }
        return new TransitGuide(
                "Yerel Ulaşım Kartı / Temassız Banka Kartı",
                "Şehir içi belediye otobüsleri ve minibüsler yaygındır; Moovit ile güncel hatları kontrol edebilirsin."
        );
    }

    public static List<String> getPackingTemplateItems(String templateType) {
        if (TEMPLATE_SEA.equals(templateType)) {
            return Arrays.asList(
                    "Mayo / Deniz Şortu",
                    "Plaj Havlusu",
                    "Deniz Terliği",
                    "Güneş Gözlüğü",
                    "Su Geçirmez Telefon Kılıfı"
            );
        } else if (TEMPLATE_NATURE.equals(templateType)) {
            return Arrays.asList(
                    "Termos / Su Matarası",
                    "El Feneri / Kafa Lambası",
                    "Yara Bandı ve İlk Yardım Seti",
                    "Sinek Kovucu Sprey",
                    "Yedek Kalın Çorap"
            );
        } else if (TEMPLATE_WINTER.equals(templateType)) {
            return Arrays.asList(
                    "Termal İçlik",
                    "Su Geçirmez Eldiven",
                    "Bere ve Boyunluk",
                    "Dudak & El Nemlendirici",
                    "Kaymaz Tabanlı Kışlık Bot"
            );
        }
        // Kültür / Şehir varsayılan şablonu
        return Arrays.asList(
                "MüzeKart / Öğrenci Kimliği",
                "Kulaklık",
                "Küçük Günlük Sırt Çantası",
                "Yedek Şarj Kablosu",
                "Islak Mendil ve Dezenfektan"
        );
    }
}
