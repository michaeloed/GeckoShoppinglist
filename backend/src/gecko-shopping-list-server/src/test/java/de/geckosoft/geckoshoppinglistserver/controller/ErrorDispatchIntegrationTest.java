package de.geckosoft.geckoshoppinglistserver.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "spring.datasource.url=jdbc:sqlite:file:error-dispatch-test?mode=memory&cache=shared",
                "spring.jpa.hibernate.ddl-auto=create-drop"
        }
)
class ErrorDispatchIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private UserService userService;

    @Test
    void invalidJsonReturnsBadRequestWithoutInternalDetails() throws Exception {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);

        HttpEntity<String> request = new HttpEntity<>(
                "{ email: \"test@example.com\" }",
                headers
        );

        ResponseEntity<String> response = restTemplate.postForEntity(
                "/api/auth/login",
                request,
                String.class
        );

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);

        JsonNode body = objectMapper.readTree(response.getBody());
        assertThat(body.path("status").asInt()).isEqualTo(400);
        assertThat(body.has("trace")).isFalse();
        assertThat(body.has("exception")).isFalse();
        assertThat(body.has("message")).isFalse();
        assertThat(body.has("errors")).isFalse();

        verifyNoInteractions(userService);
    }

    @Test
    void directRequestToErrorRemainsProtected() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/error",
                String.class
        );

        assertThat(response.getStatusCode().value()).isIn(401, 403);
    }

    @Test
    void shoppingListsRemainProtectedWithoutToken() {
        ResponseEntity<String> response = restTemplate.getForEntity(
                "/api/shopping-lists",
                String.class
        );

        assertThat(response.getStatusCode().value()).isIn(401, 403);
    }
}