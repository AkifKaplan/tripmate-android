package com.tripmate.app.ui.ai;

import com.google.gson.*;
import java.io.*;
import java.util.function.Consumer;
import okhttp3.ResponseBody;

final class ReplyStream {
    static String read(ResponseBody body, Consumer<String> display) throws IOException {
        if (body == null) throw new EOFException();
        StringBuilder text = new StringBuilder();
        boolean ended=false, limited=false;
        long last=0;
        try (BufferedReader r = new BufferedReader(body.charStream())) {
            String line;
            while ((line=r.readLine())!=null) {
                line=line.trim();
                if (line.isEmpty() || line.startsWith(":") || line.startsWith("event:") || line.startsWith("id:")) continue;
                if (line.startsWith("{")) {
                    StringBuilder raw=new StringBuilder(line);
                    while ((line=r.readLine())!=null) raw.append(line);
                    Evren.Result result=new Gson().fromJson(raw.toString(),Evren.Result.class);
                    return result==null ? "" : result.answer();
                }
                if (!line.startsWith("data:")) throw new JsonParseException("format");
                String json=line.substring(5).trim();
                if (json.isEmpty()) continue;
                if (json.equals("[DONE]")) { ended=true; break; }
                JsonObject part=JsonParser.parseString(json).getAsJsonObject();
                if (part.has("error")) throw new java.net.ProtocolException();
                JsonArray choices=part.getAsJsonArray("choices");
                if (choices==null || choices.size()==0) continue;
                JsonObject choice=choices.get(0).getAsJsonObject();
                if (choice.has("finish_reason") && !choice.get("finish_reason").isJsonNull()) {
                    ended=true;
                    limited="length".equals(choice.get("finish_reason").getAsString());
                }
                JsonObject delta=choice.getAsJsonObject("delta");
                if (delta==null || !delta.has("content") || delta.get("content").isJsonNull()) continue;
                text.append(delta.get("content").getAsString());
                long now=System.currentTimeMillis();
                if (now-last>=80 && text.indexOf("<think>")==-1 && text.indexOf("<")==-1) {
                    display.accept(text.toString()); last=now;
                }
            }
        }
        if (!ended) throw new EOFException();
        String result=text.toString().replaceAll("(?s)<think>.*?(</think>|$)","").trim();
        return limited && !result.isEmpty() ? result+"\n\nYanıt sınırına ulaşıldı. Devamını sorabilirsin." : result;
    }
    static String describe(Throwable t) {
        if (t instanceof java.net.UnknownHostException) return "EVREN sunucu adresi çözülemedi (DNS).";
        if (t instanceof javax.net.ssl.SSLException) return "EVREN ile güvenli bağlantı kurulamadı (TLS).";
        if (t instanceof InterruptedIOException) return "EVREN isteği zaman aşımına uğradı. Daha kısa bir soru veya farklı bir model dene.";
        if (t instanceof java.net.ProtocolException) return "EVREN akış sırasında hata bildirdi.";
        if (t instanceof EOFException || t instanceof java.net.SocketException) return "EVREN bağlantısı yanıt tamamlanmadan kesildi.";
        if (t instanceof JsonParseException || t instanceof RuntimeException) return "EVREN yanıt biçimi okunamadı.";
        return "EVREN yanıtı alınamadı.";
    }
}
