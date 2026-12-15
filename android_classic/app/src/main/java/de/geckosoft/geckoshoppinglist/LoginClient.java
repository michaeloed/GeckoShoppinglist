package de.geckosoft.geckoshoppinglist;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class LoginClient {
    private final String baseUrl;
    private final OkHttpClient httpClient;

    private static final String AUTH_PATH = "api/auth/login";

    public LoginClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = new OkHttpClient();
    }

    public String login(String email, String password) throws IOException {
        JsonObject loginData = new JsonObject();
        loginData.addProperty("email", email);
        loginData.addProperty("password", password);
        String json = loginData.toString();

        RequestBody requestBody = RequestBody.create(json, MediaType.get("application/json; charset=utf-8"));
        Request request = new Request.Builder()
                .url(baseUrl + AUTH_PATH)
                .post(requestBody)
                .build();

        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new IOException("Login fehlgeschlagen: HTTP " + response.code());
            }
            String responseString = response.body().string();
            try {
                var element = JsonParser.parseString(responseString);
                if (!element.isJsonObject()) {
                    throw new IOException("Login fehlgeschlagen: Ungültige JSON-Antwort");
                }
                JsonObject result = element.getAsJsonObject();
                var token = result.get("accessToken");
                if (token == null || !token.isJsonPrimitive() || !token.getAsJsonPrimitive().isString() || token.getAsString().trim().isEmpty()){
                    throw new IOException("Login fehlgeschlagen: Ungültiger oder leerer Token in der JSON-Antwort");
                }
                return token.getAsString();
            } catch (JsonParseException e) {
                throw new IOException("Login fehlgeschlagen: Fehler beim Parsen der JSON-Antwort", e);
            }
        }
    }
}
