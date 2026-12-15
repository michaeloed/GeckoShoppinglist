package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.dto.CreateShoppingListRequest;
import de.geckosoft.geckoshoppinglistserver.dto.ShoppingListResponse;
import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.service.ShoppingListService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/shopping-lists")
@RequiredArgsConstructor
public class ShoppingListController {
    private final ShoppingListService shoppingListService;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ShoppingListResponse createShoppingList(@Valid @RequestBody CreateShoppingListRequest request) {
        return toResponse(shoppingListService.create(request.id(), request.name()));
    }

    @GetMapping
    public List<ShoppingListResponse> getAllShoppingLists() {
        return shoppingListService.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private ShoppingListResponse toResponse(ShoppingList list) {
        return new ShoppingListResponse(list.getId(), list.getName(), list.getCreatedAt());
    }
}
