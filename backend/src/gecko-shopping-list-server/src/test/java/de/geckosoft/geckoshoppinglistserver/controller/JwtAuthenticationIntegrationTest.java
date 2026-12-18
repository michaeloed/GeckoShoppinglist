package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.security.SecurityConfig;
import de.geckosoft.geckoshoppinglistserver.service.ShoppingListService;
import io.jsonwebtoken.Jwts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShoppingListController.class)
@Import({SecurityConfig.class, JwtAuthenticationIntegrationTest.JwtTestConfig.class})
public class JwtAuthenticationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ShoppingListService shoppingListService;

    @TestConfiguration
    static class JwtTestConfig {
        @Bean
        public JwtService jwtService() {
            return new JwtService(Jwts.SIG.HS256.key().build());
        }
    }
    @Test
    void validSignedTokenAllowsAccess() throws Exception {
        String token = jwtService.createToken(UUID.randomUUID());
        when(shoppingListService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/shopping-lists")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        verify(shoppingListService).findAll();
    }

    @Test
    void tokenSignedWithAnotherKeyIsRejected() throws Exception {
        JwtService otherService = new JwtService(Jwts.SIG.HS256.key().build());
        String token = otherService.createToken(UUID.randomUUID());

        mockMvc.perform(get("/api/shopping-lists")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(shoppingListService);
    }

    @Test
    void validBearerTokenAllowsPostWithoutCsrfToken() throws Exception {
        UUID userId = UUID.randomUUID();
        UUID listId = UUID.randomUUID();
        String token = jwtService.createToken(userId);
        ShoppingList created = new ShoppingList(
                listId, "Wocheneinkauf", Instant.now());

        when(shoppingListService.create(listId, "Wocheneinkauf")).thenReturn(created);

        mockMvc.perform(post("/api/shopping-lists")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"id": "%s", "name": "Wocheneinkauf"}
                            """.formatted(listId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(listId.toString()))
                .andExpect(jsonPath("$.name").value("Wocheneinkauf"));

        verify(shoppingListService).create(listId, "Wocheneinkauf");
    }

}
