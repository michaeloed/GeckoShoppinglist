package de.geckosoft.geckoshoppinglist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class ShoppingListClientTest {

    private MockWebServer server;
    private ShoppingListClient client;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        client = new ShoppingListClient(server.url("/").toString());
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void sendsBearerTokenAndReturnsShoppingLists() throws Exception {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("["
                        + "{\"id\":\"00000000-0000-0000-0000-000000000001\","
                        + "\"name\":\"Supermarkt\","
                        + "\"createdAt\":\"2026-01-01T10:00:00Z\"},"
                        + "{\"id\":\"00000000-0000-0000-0000-000000000002\","
                        + "\"name\":\"Drogerie\","
                        + "\"createdAt\":\"2026-01-02T10:00:00Z\"}"
                        + "]"));

        List<ShoppingListResponse> lists = client.getListNames("test-token");

        assertEquals(2, lists.size());
        assertEquals("00000000-0000-0000-0000-000000000001", lists.get(0).getId());
        assertEquals("Supermarkt", lists.get(0).getName());
        assertEquals("2026-01-01T10:00:00Z", lists.get(0).getCreatedAt());

        assertEquals("00000000-0000-0000-0000-000000000002", lists.get(1).getId());
        assertEquals("Drogerie", lists.get(1).getName());
        assertEquals("2026-01-02T10:00:00Z", lists.get(1).getCreatedAt());

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("GET", request.getMethod());
        assertEquals("/api/shopping-lists", request.getPath());
        assertEquals("Bearer test-token", request.getHeader("Authorization"));
    }

    @Test
    public void returnsEmptyListWhenNoListsExist() throws Exception {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("[]"));

        assertTrue(client.getListNames("test-token").isEmpty());
    }

    @Test
    public void reportsUnauthorizedResponse() {
        server.enqueue(new MockResponse().setResponseCode(401));

        IOException error = assertThrows(IOException.class,
                () -> client.getListNames("expired-token"));

        assertTrue(error.getMessage().contains("401"));
    }

    @Test
    public void rejectsResponseThatIsNotAnArray() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{\"name\":\"Supermarkt\"}"));

        assertThrows(IOException.class,
                () -> client.getListNames("test-token"));
    }

    @Test
    public void rejectsListWithoutName() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("[{\"id\":\"1\"}]"));

        assertThrows(IOException.class,
                () -> client.getListNames("test-token"));
    }

    @Test
    public void rejectsInvalidListEntries() {
        String[] invalidResponses = {
                "[null]",
                "[123]",
                "[{}]",
                "[{\"id\":123,\"name\":\"Liste\","
                        + "\"createdAt\":\"2026-01-01T10:00:00Z\"}]",
                "[{\"id\":\"1\",\"name\":\" \","
                        + "\"createdAt\":\"2026-01-01T10:00:00Z\"}]",
                "[{\"id\":\"1\",\"name\":\"Liste\",\"createdAt\":null}]"
        };

        for (String response : invalidResponses) {
            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody(response));

            assertThrows("Antwort muss abgelehnt werden: " + response,
                    IOException.class,
                    () -> client.getListNames("test-token"));
        }
    }

    @Test
    public void createsListWithClientIdAndBearerToken() throws Exception {
        server.enqueue(new MockResponse().setResponseCode(201).setBody(
                "{\"id\":\"id-1\",\"name\":\"Einkauf\",\"createdAt\":\"2026-01-01T10:00:00Z\"}"));
        ShoppingListResponse result = client.createList("token", "id-1", "Einkauf");
        assertEquals("id-1", result.getId());
        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("POST", request.getMethod());
        assertEquals("/api/shopping-lists", request.getPath());
        assertEquals("Bearer token", request.getHeader("Authorization"));
        assertTrue(request.getHeader("Content-Type").startsWith("application/json"));
        JsonObject body = JsonParser.parseString(request.getBody().readUtf8()).getAsJsonObject();
        assertEquals("id-1", body.get("id").getAsString());
        assertEquals("Einkauf", body.get("name").getAsString());
    }

    @Test
    public void rejectsWrongOrInvalidCreateResponse() {
        for (String body : new String[]{
                "{\"id\":\"other\",\"name\":\"Einkauf\",\"createdAt\":\"2026-01-01\"}",
                "{\"id\":\"id-1\",\"name\":\"Andere\",\"createdAt\":\"2026-01-01\"}",
                "{\"id\":\"id-1\",\"name\":\"Einkauf\"}", "not-json"}) {
            server.enqueue(new MockResponse().setResponseCode(201).setBody(body));
            assertThrows(IOException.class, () -> client.createList("token", "id-1", "Einkauf"));
        }
    }

    @Test
    public void propagatesCreateConflict() {
        server.enqueue(new MockResponse().setResponseCode(409));
        ShoppingListClient.HttpException error = assertThrows(ShoppingListClient.HttpException.class,
                () -> client.createList("token", "id-1", "Einkauf"));
        assertEquals(409, error.statusCode);
    }
}