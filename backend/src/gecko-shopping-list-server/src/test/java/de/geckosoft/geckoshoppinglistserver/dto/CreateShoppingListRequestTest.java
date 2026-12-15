package de.geckosoft.geckoshoppinglistserver.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CreateShoppingListRequestTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void readsClientGeneratedId() throws Exception {
        String json = """
                {
                    "id": "00000000-0000-0000-0000-000000000001",
                    "name": "Wocheneinkauf"
                }
                """;

        CreateShoppingListRequest request =
                objectMapper.readValue(json, CreateShoppingListRequest.class);

        assertThat(request.id())
                .isEqualTo(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        assertThat(request.name()).isEqualTo("Wocheneinkauf");
    }

    @Test
    void readsExistingRequestWithoutId() throws Exception {
        String json = """
                {
                    "name": "Wocheneinkauf"
                }
                """;

        CreateShoppingListRequest request =
                objectMapper.readValue(json, CreateShoppingListRequest.class);

        assertThat(request.id()).isNull();
        assertThat(request.name()).isEqualTo("Wocheneinkauf");
    }
}