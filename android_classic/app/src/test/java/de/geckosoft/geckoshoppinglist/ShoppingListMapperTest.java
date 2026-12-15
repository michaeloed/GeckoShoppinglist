package de.geckosoft.geckoshoppinglist.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotSame;

import org.junit.Test;

import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;

public class ShoppingListMapperTest {

    @Test
    public void convertsResponseToEntity() {
        ShoppingListResponse response = new ShoppingListResponse();
        response.setId("00000000-0000-0000-0000-000000000001");
        response.setName("Supermarkt");
        response.setCreatedAt("2026-01-01T10:00:00Z");

        ShoppingListEntity entity = ShoppingListMapper.toEntity(response);

        assertEquals("00000000-0000-0000-0000-000000000001", entity.id);
        assertEquals("Supermarkt", entity.name);
        assertEquals("2026-01-01T10:00:00Z", entity.createdAt);
        assertNotSame(response, entity);
    }
}
