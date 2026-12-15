package de.geckosoft.geckoshoppinglist;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;

public class LoginClientTest {

    private MockWebServer server;
    private LoginClient client;

    @Before
    public void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
        client = new LoginClient(server.url("/").toString());
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    @Test
    public void loginSendsCredentialsAndReturnsToken() throws Exception {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("{\"accessToken\":\"test-token\"}"));

        String token = client.login("mike@example.com", "pass\"word");

        assertEquals("test-token", token);

        RecordedRequest request = server.takeRequest(1, TimeUnit.SECONDS);
        assertNotNull(request);
        assertEquals("POST", request.getMethod());
        assertEquals("/api/auth/login", request.getPath());
        assertNotNull(request.getHeader("Content-Type"));
        assertTrue(request.getHeader("Content-Type").startsWith("application/json"));

        JsonObject body = JsonParser.parseString(request.getBody().readUtf8())
                .getAsJsonObject();
        assertEquals("mike@example.com", body.get("email").getAsString());
        assertEquals("pass\"word", body.get("password").getAsString());
    }

    @Test
    public void loginRejectsInvalidTokenResponses() {
        String[] invalidResponses = {
                "",
                "null",
                "[]",
                "{\"accessToken\":null}",
                "{\"accessToken\":\"\"}",
                "{\"accessToken\":\"   \"}",
                "{\"accessToken\":123}",
                "{\"accessToken\":true}"
        };

        for (String response : invalidResponses) {
            server.enqueue(new MockResponse()
                    .setResponseCode(200)
                    .setBody(response));

            assertThrows("Antwort muss abgelehnt werden: " + response,
                    IOException.class,
                    () -> client.login("mike@example.com", "password"));
        }
    }

    @Test
    public void loginRejectsInvalidCredentials() {
        server.enqueue(new MockResponse().setResponseCode(401));

        IOException error = assertThrows(IOException.class,
                () -> client.login("mike@example.com", "wrong"));

        assertTrue(error.getMessage().contains("401"));
    }

    @Test
    public void loginRejectsMissingToken() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("{}"));

        assertThrows(IOException.class,
                () -> client.login("mike@example.com", "password"));
    }

    @Test
    public void loginRejectsMalformedJson() {
        server.enqueue(new MockResponse()
                .setResponseCode(200)
                .setBody("not-json"));

        assertThrows(IOException.class,
                () -> client.login("mike@example.com", "password"));
    }
}
