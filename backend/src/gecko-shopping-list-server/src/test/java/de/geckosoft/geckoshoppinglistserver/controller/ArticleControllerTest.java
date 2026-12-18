package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.entity.Article;
import de.geckosoft.geckoshoppinglistserver.exception.ArticleAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import de.geckosoft.geckoshoppinglistserver.security.SecurityConfig;
import de.geckosoft.geckoshoppinglistserver.service.ArticleService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(ArticleController.class)
@Import(SecurityConfig.class)
class ArticleControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ArticleService articleService;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser
    void returnsExistingArticleWithItsServerId() throws Exception {
        UUID clientId = UUID.randomUUID();
        UUID serverId = UUID.randomUUID();

        Article existing = new Article();
        existing.setId(serverId);
        existing.setName("Milch");

        when(articleService.create(clientId, "milch")).thenReturn(existing);

        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"id": "%s", "name": "milch"}
                                """.formatted(clientId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(serverId.toString()))
                .andExpect(jsonPath("$.name").value("Milch"));

        verify(articleService).create(clientId, "milch");
    }

    @Test
    @WithMockUser
    void rejectsRequestWithoutId() throws Exception {
        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Milch"}
                                """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(articleService);
    }

    @Test
    @WithMockUser
    void existingIdWithDifferentNameReturnsConflict() throws Exception {
        UUID id = UUID.randomUUID();

        when(articleService.create(id, "Brot"))
                .thenThrow(new ArticleAlreadyExistsException("Interne Meldung"));

        mockMvc.perform(post("/api/articles")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {"id": "%s", "name": "Brot"}
                            """.formatted(id)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail")
                        .value("Article ID already exists with a different name."));

        verify(articleService).create(id, "Brot");
    }

    @Test
    @WithMockUser
    void returnsArticles() throws Exception {
        UUID id = UUID.randomUUID();

        Article article = new Article();
        article.setId(id);
        article.setName("Milch");

        when(articleService.findAll()).thenReturn(List.of(article));

        mockMvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(id.toString()))
                .andExpect(jsonPath("$[0].name").value("Milch"));

        verify(articleService).findAll();
    }

    @Test
    @WithMockUser
    void returnsEmptyArrayWhenThereAreNoArticles() throws Exception {
        when(articleService.findAll()).thenReturn(List.of());

        mockMvc.perform(get("/api/articles"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}