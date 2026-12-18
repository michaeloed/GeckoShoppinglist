package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.exception.ShoppingListAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.security.SecurityConfig;
import de.geckosoft.geckoshoppinglistserver.service.ShoppingListService;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShoppingListController.class)
@Import({SecurityConfig.class})
class ShoppingListControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShoppingListService shoppingListService;

    @MockitoBean
    private JwtService jwtService;

    private static final Instant FIXED_INSTANT = Instant.parse("2024-01-01T00:00:00Z");

    @Test
    @WithMockUser
    void testGetAllShoppingLists() throws Exception {
        List<ShoppingList> testList = List.of(
                new ShoppingList(UUID.fromString("00000000-0000-0000-0000-000000000000"), "Groceries", FIXED_INSTANT),
                new ShoppingList(UUID.fromString("00000000-0000-0000-0000-000000000001"), "Electronics", FIXED_INSTANT)
        );
        when(shoppingListService.findAll())
                .thenReturn(testList);

        mockMvc.perform(get("/api/shopping-lists"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value("00000000-0000-0000-0000-000000000000"))
                .andExpect(jsonPath("$[0].name").value("Groceries"))
                .andExpect(jsonPath("$[0].createdAt").value(FIXED_INSTANT.toString()))
                .andExpect(jsonPath("$[1].id").value("00000000-0000-0000-0000-000000000001"))
                .andExpect(jsonPath("$[1].name").value("Electronics"))
                .andExpect(jsonPath("$[1].createdAt").value(FIXED_INSTANT.toString()));
    }

    @Test
    void testGetAllShoppingListsForbidden() throws Exception {
        mockMvc.perform(get("/api/shopping-lists"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser
    void testCreateShoppingList() throws Exception {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000002");
        ShoppingList createdList = new ShoppingList(id, "New List", FIXED_INSTANT);

        when(shoppingListService.create(id, "New List")).thenReturn(createdList);

        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "id": "00000000-0000-0000-0000-000000000002",
                                "name": "New List"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("New List"))
                .andExpect(jsonPath("$.createdAt").value(FIXED_INSTANT.toString()));

        verify(shoppingListService).create(id, "New List");
    }

    @Test
    @WithMockUser
    void testCreateShoppingListEmptyNameReturns400() throws Exception {
        String requestBody = """
                {
                    "name": ""
                }
                """;

        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(requestBody)
                        .with(csrf()))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shoppingListService);
    }

    @Test
    void validBearerTokenAllowsAccess() throws Exception {
        UUID userId = UUID.randomUUID();
        when(jwtService.verifyToken("valid-token")).thenReturn(userId);
        when(shoppingListService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/shopping-lists")
                        .header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk());

        verify(jwtService).verifyToken("valid-token");
        verify(shoppingListService).findAll();
    }

    @Test
    void invalidBearerTokenIsRejected() throws Exception {
        when(jwtService.verifyToken("invalid-token"))
                .thenThrow(new JwtException("Invalid token"));

        mockMvc.perform(get("/api/shopping-lists")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(shoppingListService);
    }

    @Test
    @WithMockUser
    void existingListIdWithDifferentNameReturnsConflict() throws Exception {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");

        when(shoppingListService.create(id, "Andere Liste"))
                .thenThrow(new ShoppingListAlreadyExistsException("Testkonflikt"));

        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "id": "00000000-0000-0000-0000-000000000001",
                                "name": "Andere Liste"
                            }
                            """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Shopping list ID already exists with a different name."));

        verify(shoppingListService).create(id, "Andere Liste");
    }

    @Test
    @WithMockUser
    void createShoppingListPassesClientIdToService() throws Exception {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        ShoppingList created = new ShoppingList(id, "Wocheneinkauf", FIXED_INSTANT);

        when(shoppingListService.create(id, "Wocheneinkauf"))
                .thenReturn(created);

        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "id": "00000000-0000-0000-0000-000000000001",
                                "name": "Wocheneinkauf"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.name").value("Wocheneinkauf"));

        verify(shoppingListService).create(id, "Wocheneinkauf");
    }

    @Test
    @WithMockUser
    void createWithoutIdReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"name": "Wocheneinkauf"}
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(shoppingListService);
    }
}