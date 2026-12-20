package com.tripmate.app.ui.ai;

import java.util.*;
import java.util.concurrent.TimeUnit;
import okhttp3.OkHttpClient;
import retrofit2.Call;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;
import retrofit2.http.*;

final class Evren {
    // Only held for this app process. Never write credentials to disk or the chat.
    static String token = "";
    static String model = "deepseek-v4.1-flash";

    interface Api {
        @Streaming
        @POST("chat/completions")
        Call<okhttp3.ResponseBody> ask(@Header("Authorization") String auth, @Body Request request);
    }
    static final Api API = new Retrofit.Builder()
        .baseUrl("https://evren-llmapi.ssyz.org.tr/v1/")
        .client(new OkHttpClient.Builder().readTimeout(120, TimeUnit.SECONDS).callTimeout(180, TimeUnit.SECONDS)
                .followRedirects(false).retryOnConnectionFailure(false).build())
        .addConverterFactory(GsonConverterFactory.create()).build().create(Api.class);

    static class Message {
        String role, content;
        Message(String role, String content) { this.role = role; this.content = content; }
    }
    static class Request {
        String model = Evren.model;
        int max_tokens = 800;
        boolean stream = true;
        Boolean thinking = "deepseek-v4.1-flash".equals(model) ? Boolean.FALSE : null;
        List<Message> messages = new ArrayList<>();
    }
    static class Choice { Message message; }
    static class Result {
        List<Choice> choices;
        String answer() {
            if (choices == null || choices.isEmpty() || choices.get(0) == null || choices.get(0).message == null) return "";
            String s = choices.get(0).message.content;
            return s == null ? "" : s.replaceAll("(?s)<think>.*?</think>", "").trim();
        }
    }
}
