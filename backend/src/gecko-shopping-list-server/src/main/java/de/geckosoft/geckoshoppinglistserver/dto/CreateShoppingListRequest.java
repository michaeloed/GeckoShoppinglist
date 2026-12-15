package de.geckosoft.geckoshoppinglistserver.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record CreateShoppingListRequest(
    UUID id,

    @NotBlank
    @Size(max = 100)
    String name
){}
