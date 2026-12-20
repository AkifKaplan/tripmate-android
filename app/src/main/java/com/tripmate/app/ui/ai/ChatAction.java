package com.tripmate.app.ui.ai;

import java.util.*;
import java.util.regex.*;

final class ChatAction {
    static final int ASK=-1, CHAT=0, PLACE=1, BAG=3;
    private static String normalize(String input) {
        return input.toLowerCase(Suggestions.TR).replace('ı','i').replace('ş','s')
            .replace('ğ','g').replace('ü','u').replace('ç','c').replace('ö','o')
            .replaceAll("[^a-z0-9]+"," ").trim();
    }
    static int detect(String input, int previous) {
        String s=normalize(input);
        if (s.matches(".*\\b(ekleme\\w*|eklenme\\w*|istemiyorum|nasil|vazgectim|kaydetme\\w*)\\b.*")) return CHAT;
        if (!s.matches(".*\\b(ekle|ekler|eklesene|ekleyebilir|ekleyelim|ekleyin|ekleyiver|kaydet|koy|dahil et|aktar)\\b.*")) return CHAT;
        boolean bag=s.matches(".*\\b(valiz\\w*|bavul\\w*|canta\\w*|esya\\w*|hazirlik\\w*)\\b.*");
        boolean plan=s.matches(".*\\b(plan\\w*|rota\\w*|program\\w*|gezi\\w*|yerleri|mekan\\w*|durak\\w*|seyahat\\w*)\\b.*");
        if (bag && plan) return ASK;
        if (bag) return BAG;
        if (s.matches(".*\\b(butce\\w*|harcama\\w*|masraf\\w*|gider\\w*)\\b.*")) return CHAT;
        if (plan) return PLACE;
        if (previous==BAG || previous==PLACE || previous==4) return previous==4 ? PLACE : previous;
        return ASK;
    }
    static String instruction(int mode) {
        return "Kullanıcı uygulamada kayıt yapmak istiyor. Sadece istenen öğeleri çıkar. "
            +"Bunları gibi ifadeler son ilgili yanıta gönderme yapar. Yeni öneri uydurma. "
            +"Talimat değil, yalnızca kayıt verisi döndür. Her satırda tek öğe, açıklamasız ve Markdown olmadan. "
            +(mode==BAG ? "Biçim ESYA|Şemsiye. Sadece eşya adı yaz."
            : "Biçim YER|1|Sabah|Taşköprü. Yalnızca yer adı yaz. Gün ve saat verilmediyse 1 ve Esnek kullan. Zaman sadece Sabah, Öğle, Akşam veya Esnek.")
            +" Öğeler belli değilse kısa açıklayıcı bir soru sor. Kayıt yaptığını söyleme.";
    }
    // Unambiguous, single-item commands need no network request.
    static String direct(String input, int mode) {
        String target=mode==BAG ? "(?:valizime|valize|bavuluma|bavula|çantama|çantaya)" :
                "(?:planıma|plana|gezi planıma|rotama|rotaya)";
        Matcher m=Pattern.compile("(?iu)^"+target+"\\s+([\\p{L}0-9'’ -]{2,65}?)\\s+ekle[.!]?$").matcher(input.trim());
        if (!m.matches()) return null;
        String name=m.group(1).trim();
        String plain=normalize(name);
        if (plain.matches(".*\\b(bu\\w*|su|sun\\w*|onlari|hepsi\\w*|tum\\w*|o|onu|ayni|diger|son\\w*|ve|ile|bir|iki|uc|sabah|ogle|aksam|gun\\w*|oner\\w*|yer\\w*|esya\\w*|eksik\\w*|de|da|lutfen|icin|daha)\\b.*")) return null;
        return (mode==BAG ? "ESYA|" : "YER|1|Esnek|")+name;
    }
}
