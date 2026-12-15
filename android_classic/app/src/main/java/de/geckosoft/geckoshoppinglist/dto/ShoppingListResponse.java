package de.geckosoft.geckoshoppinglist.dto;

import java.time.Instant;
import java.util.UUID;

import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ShoppingListResponse {
    private String id;
    private String name;
    private String createdAt;
}
