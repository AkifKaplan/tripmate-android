package com.tripmate.app.ui.ai;

import org.junit.Test;
import static org.junit.Assert.*;
import okhttp3.*;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

public class EvrenTest {
    @Test public void roundTripWithoutNetwork() throws Exception {
        OkHttpClient http = new OkHttpClient.Builder().addInterceptor(chain -> {
            Request request = chain.request();
            assertEquals("/v1/chat/completions", request.url().encodedPath());
            assertEquals("Bearer demo", request.header("Authorization"));
            okio.Buffer bytes=new okio.Buffer();
            request.body().writeTo(bytes);
            String body=bytes.readUtf8();
            assertTrue(body.contains("deepseek-v4.1-flash"));
            assertTrue(body.contains("Burdur"));
            assertFalse(body.contains("Bearer"));
            return new Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                .code(200).message("OK").body(ResponseBody.create(MediaType.parse("application/json"),
                    "{\"choices\":[{\"message\":{\"role\":\"assistant\",\"content\":\"<think>test</think>ESYA|Havlu\"}}]}")).build();
        }).build();
        Evren.Api api = new Retrofit.Builder().baseUrl("https://example.invalid/v1/").client(http)
                .addConverterFactory(GsonConverterFactory.create()).build().create(Evren.Api.class);
        Evren.Request req = new Evren.Request();
        req.messages.add(new Evren.Message("user","Burdur"));
        assertEquals("ESYA|Havlu",ReplyStream.read(api.ask("Bearer demo",req).execute().body(), s -> {}));
    }
    @Test public void emptyResponse() { assertEquals("",new Evren.Result().answer()); }
}
