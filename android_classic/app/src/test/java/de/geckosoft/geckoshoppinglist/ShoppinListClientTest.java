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
    public void sendsBearerTokenAndReturnsListNames() throws Exception {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("["
                        + "{\"id\":\"1\",\"name\":\"Supermarkt\","
                        + "\"createdAt\":\"2026-01-01T10:00:00Z\"},"
                        + "{\"id\":\"2\",\"name\":\"Drogerie\","
                        + "\"createdAt\":\"2026-01-02T10:00:00Z\"}"
                        + "]"));

        List<String> names = client.getListNames("test-token");

        assertEquals(Arrays.asList("Supermarkt", "Drogerie"), names);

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
}