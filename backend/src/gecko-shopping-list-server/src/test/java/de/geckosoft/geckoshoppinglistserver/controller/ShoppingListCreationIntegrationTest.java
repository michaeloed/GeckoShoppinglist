package de.geckosoft.geckoshoppinglistserver.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import de.geckosoft.geckoshoppinglistserver.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class ShoppingListCreationIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private ShoppingListRepository repository;

    @MockitoBean
    private JwtService jwtService;

    @Test
    @WithMockUser
    void repeatedRequestReturnsSameListAndDifferentNameReturnsConflict()
            throws Exception {
        String request = """
                {
                    "id": "00000000-0000-0000-0000-000000000001",
                    "name": "Wocheneinkauf"
                }
                """;

        long countBefore = repository.count();

        MvcResult first = mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult repeated = mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode firstBody = objectMapper.readTree(
                first.getResponse().getContentAsString());
        JsonNode repeatedBody = objectMapper.readTree(
                repeated.getResponse().getContentAsString());

        assertThat(firstBody.path("id").asText())
                .isEqualTo("00000000-0000-0000-0000-000000000001");
        assertThat(firstBody.path("name").asText()).isEqualTo("Wocheneinkauf");
        assertThat(firstBody.path("createdAt").isTextual()).isTrue();
        assertThat(repeatedBody).isEqualTo(firstBody);

        mockMvc.perform(post("/api/shopping-lists")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "id": "00000000-0000-0000-0000-000000000001",
                                    "name": "Andere Liste"
                                }
                                """))
                .andExpect(status().isConflict());

        assertThat(repository.count()).isEqualTo(countBefore + 1);
    }

    @Test
    void concurrentRequestsWithSameIdDoNotCreateOrRenameTwice() throws Exception {
        UUID id = UUID.randomUUID();
        when(jwtService.verifyToken("integration-test")).thenReturn(UUID.randomUUID());

        long countBefore = repository.count();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        var executor = Executors.newFixedThreadPool(2);

        try {
            var firstRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start request");
                }
                return mockMvc.perform(post("/api/shopping-lists")
                                .header("Authorization", "Bearer integration-test")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {"id": "%s", "name": "Wocheneinkauf"}
                                    """.formatted(id)))
                        .andReturn();
            });

            var secondRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start request");
                }
                return mockMvc.perform(post("/api/shopping-lists")
                                .header("Authorization", "Bearer integration-test")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {"id": "%s", "name": "Markteinkauf"}
                                    """.formatted(id)))
                        .andReturn();
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            var first = firstRequest.get(10, TimeUnit.SECONDS);
            var second = secondRequest.get(10, TimeUnit.SECONDS);

            assertThat(java.util.List.of(
                    first.getResponse().getStatus(),
                    second.getResponse().getStatus()))
                    .containsExactlyInAnyOrder(201, 409);

            assertThat(repository.count()).isEqualTo(countBefore + 1);
            assertThat(repository.findById(id)).isPresent();
            assertThat(repository.findById(id).orElseThrow().getName())
                    .isIn("Wocheneinkauf", "Markteinkauf");
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void concurrentRequestsWithSameIdAndNameBothReturnSameList() throws Exception {
        UUID id = UUID.randomUUID();
        when(jwtService.verifyToken("integration-test"))
                .thenReturn(UUID.randomUUID());

        long countBefore = repository.count();
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        var executor = Executors.newFixedThreadPool(2);

        try {
            var firstRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start request");
                }
                return mockMvc.perform(post("/api/shopping-lists")
                                .header("Authorization", "Bearer integration-test")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {"id": "%s", "name": "Wocheneinkauf"}
                                    """.formatted(id)))
                        .andReturn();
            });

            var secondRequest = executor.submit(() -> {
                ready.countDown();
                if (!start.await(5, TimeUnit.SECONDS)) {
                    throw new IllegalStateException("Timed out waiting to start request");
                }
                return mockMvc.perform(post("/api/shopping-lists")
                                .header("Authorization", "Bearer integration-test")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("""
                                    {"id": "%s", "name": "Wocheneinkauf"}
                                    """.formatted(id)))
                        .andReturn();
            });

            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            var first = firstRequest.get(10, TimeUnit.SECONDS);
            var second = secondRequest.get(10, TimeUnit.SECONDS);

            assertThat(first.getResponse().getStatus()).isEqualTo(201);
            assertThat(second.getResponse().getStatus()).isEqualTo(201);

            JsonNode firstBody = objectMapper.readTree(
                    first.getResponse().getContentAsString());
            JsonNode secondBody = objectMapper.readTree(
                    second.getResponse().getContentAsString());

            assertThat(secondBody).isEqualTo(firstBody);
            assertThat(firstBody.path("id").asText()).isEqualTo(id.toString());
            assertThat(repository.count()).isEqualTo(countBefore + 1);
        } finally {
            executor.shutdownNow();
        }
    }
}