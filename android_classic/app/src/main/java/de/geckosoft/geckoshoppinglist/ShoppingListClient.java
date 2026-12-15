package de.geckosoft.geckoshoppinglist;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.List;

import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class ShoppingListClient {

    public static class HttpException extends IOException {
        public HttpException(int statusCode) {
            super("Request failed with status code: " + statusCode);
        }
    }

    private final String baseURL;
    private final OkHttpClient httpClient;
    private static final String SHOPPING_LIST_PATH = "api/shopping-lists";

    public ShoppingListClient(String baseURL) {
        this.baseURL = baseURL;
        this.httpClient = new OkHttpClient();
    }

    public List<ShoppingListResponse> getListNames(String token) throws IOException {
        Request request = new Request.Builder()
                .url(baseURL + SHOPPING_LIST_PATH)
                .addHeader("Authorization", "Bearer " + token)
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful()) {
                throw new HttpException(response.code());
            }
            String responseString = response.body().string();
            try {
                var element = JsonParser.parseString(responseString);
                if (!element.isJsonArray()) {
                    throw new IOException("Shoppinglist response failed: Liste ist nicht vorhanden");
                }
                for (JsonElement entry : element.getAsJsonArray()) {
                    if (!entry.isJsonObject()) {
                        throw new IOException("Shoppinglist-Eintrag ist kein JSON-Objekt");
                    }

                    JsonObject list = entry.getAsJsonObject();

                    if (!hasNonEmptyString(list, "id")
                            || !hasNonEmptyString(list, "name")
                            || !hasNonEmptyString(list, "createdAt")) {
                        throw new IOException("Shoppinglist-Eintrag enthält ungültige Felder");
                    }
                }
                Type listType = new TypeToken<List<ShoppingListResponse>>() {}.getType();
               return new Gson().fromJson(element, listType);
            } catch (JsonSyntaxException e) {
                throw new IOException("Failed to parse JSON response: " + e.getMessage(), e);
            }
        }
    }

    private boolean hasNonEmptyString(JsonObject object, String fieldName) {
        JsonElement value = object.get(fieldName);

        return value != null
                && value.isJsonPrimitive()
                && value.getAsJsonPrimitive().isString()
                && !value.getAsString().trim().isEmpty();
    }
}
