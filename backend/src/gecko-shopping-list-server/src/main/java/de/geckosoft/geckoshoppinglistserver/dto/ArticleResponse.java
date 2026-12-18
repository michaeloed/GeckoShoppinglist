package de.geckosoft.geckoshoppinglistserver.dto;

import java.util.UUID;

public record ArticleResponse(
        UUID id,
        String name
) {
}
