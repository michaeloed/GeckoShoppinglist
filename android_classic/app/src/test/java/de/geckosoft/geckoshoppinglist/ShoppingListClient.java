package de.geckosoft.geckoshoppinglist;

import java.util.List;

import okhttp3.OkHttpClient;

public class ShoppingListClient {

    private final String baseURL;
    private final OkHttpClient httpClient;
    private static final String SHOPPING_LIST_PATH = "shopping-lists";

    public ShoppingListClient(String baseURL) {
        this.baseURL = baseURL;
        this.httpClient = new OkHttpClient();
    }

    public List<String> getListNames(String token) throws Exception {
        // Implementation goes here
        return null;
    }
}
