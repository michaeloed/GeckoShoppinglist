package de.geckosoft.geckoshoppinglist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import org.junit.Test;

import java.lang.reflect.Type;
import java.util.List;

import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;

public class ShoppingListResponseTest {

    private final Gson gson = new Gson();

    private final Type listType =
            new TypeToken<List<ShoppingListResponse>>() {}.getType();

    @Test
    public void parsesMultipleShoppingLists() {
        String json = "["
                + "{\"id\":\"00000000-0000-0000-0000-000000000001\","
                + "\"name\":\"Supermarkt\","
                + "\"createdAt\":\"2026-01-01T10:00:00Z\"},"
                + "{\"id\":\"00000000-0000-0000-0000-000000000002\","
                + "\"name\":\"Drogerie\","
                + "\"createdAt\":\"2026-01-02T10:00:00Z\"}"
                + "]";

        List<ShoppingListResponse> lists = gson.fromJson(json, listType);

        assertEquals(2, lists.size());
        assertEquals("00000000-0000-0000-0000-000000000001",
                lists.get(0).getId());
        assertEquals("Supermarkt", lists.get(0).getName());
        assertEquals("2026-01-01T10:00:00Z", lists.get(0).getCreatedAt());

        assertEquals("00000000-0000-0000-0000-000000000002",
                lists.get(1).getId());
        assertEquals("Drogerie", lists.get(1).getName());
        assertEquals("2026-01-02T10:00:00Z", lists.get(1).getCreatedAt());
    }

    @Test
    public void parsesEmptyArrayAsEmptyList() {
        List<ShoppingListResponse> lists = gson.fromJson("[]", listType);

        assertTrue(lists.isEmpty());
    }
}
