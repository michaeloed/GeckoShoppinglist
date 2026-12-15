package de.geckosoft.geckoshoppinglist;

import com.google.gson.JsonParser;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;

import de.geckosoft.geckoshoppinglist.dto.LoginRequest;
import de.geckosoft.geckoshoppinglist.dto.LoginResponse;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class LoginClient {
    private final String baseUrl;
    private final OkHttpClient httpClient;

    private static final String AUTH_PATH = "api/auth/login";

    public LoginClient(String baseUrl) {
        this.baseUrl = baseUrl;
        this.httpClient = new OkHttpClient();
    }

    public String login(String email, String password) throws IOException {
        LoginRequest loginRequest = new LoginRequest(email, password);
        Gson gson = new Gson();
        String json = gson.toJson(loginRequest);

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
                    throw new IOException("Login fehlgeschlagen: Antwort ist kein JSON-Objekt");
                }

                var tokenElement = element.getAsJsonObject().get("accessToken");
                if (tokenElement == null
                        || !tokenElement.isJsonPrimitive()
                        || !tokenElement.getAsJsonPrimitive().isString()) {
                    throw new IOException("Login fehlgeschlagen: Token fehlt oder ist ungültig");
                }
                LoginResponse loginResponse = gson.fromJson(element, LoginResponse.class);
                String token = loginResponse.getAccessToken();

                if (token == null || token.trim().isEmpty()) {
                    throw new IOException("Login fehlgeschlagen: Token ist leer");
                }
                return token;
            } catch (JsonSyntaxException e) {
                throw new IOException("Login fehlgeschlagen: Fehler beim Parsen der JSON-Antwort", e);
            }
        }
    }
}
