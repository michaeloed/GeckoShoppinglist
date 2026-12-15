package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShoppingListServiceTest {

    @Mock
    private ShoppingListRepository shoppingListRepository;

    @Captor
    private ArgumentCaptor<ShoppingList> listArgumentCaptor;

    private ShoppingListService shoppingListService;

    @BeforeEach
    void setUp() {
        shoppingListService = new ShoppingListService(shoppingListRepository);
        when(shoppingListRepository.save(any(ShoppingList.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createUsesClientId() {
        UUID clientId = UUID.fromString("00000000-0000-0000-0000-000000000001");
        ShoppingList result = shoppingListService.create(clientId, "Wocheneinkauf");
        verify(shoppingListRepository).save(listArgumentCaptor.capture());
        assertThat(listArgumentCaptor.getValue().getId()).isEqualTo(clientId);
        assertThat(result.getId()).isEqualTo(clientId);
        assertThat(result.getName()).isEqualTo("Wocheneinkauf");
    }

    @Test
    void createWithoutIdGeneratesOne() {
        ShoppingList result = shoppingListService.create("Wocheneinkauf");
        verify(shoppingListRepository).save(listArgumentCaptor.capture());
        assertThat(listArgumentCaptor.getValue().getId()).isNotNull();
        assertThat(result.getId()).isEqualTo(listArgumentCaptor.getValue().getId());
    }
}