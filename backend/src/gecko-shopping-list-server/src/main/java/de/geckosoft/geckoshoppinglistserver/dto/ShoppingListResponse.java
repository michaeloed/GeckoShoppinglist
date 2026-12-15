package de.geckosoft.geckoshoppinglistserver.dto;

import java.time.Instant;
import java.util.UUID;

public record ShoppingListResponse(
        UUID id,
        String name,
        Instant createdAt
) {}
