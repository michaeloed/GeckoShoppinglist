package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingItem;
import de.geckosoft.geckoshoppinglistserver.repository.ArticleRepository;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingItemRepository;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ShoppingItemServiceTest {

    @Mock
    private ShoppingItemRepository itemRepository;

    @Mock
    private ShoppingListRepository listRepository;

    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private ShoppingItemService service;

    @Test
    void returnsExistingItemForSameListArticleAndStatus() {
        UUID listId = UUID.randomUUID();
        UUID articleId = UUID.randomUUID();
        UUID clientItemId = UUID.randomUUID();

        ShoppingItem existing = new ShoppingItem();
        existing.setId(UUID.randomUUID());
        existing.setChecked(false);

        when(itemRepository.findByShoppingList_IdAndArticle_Id(listId, articleId))
                .thenReturn(Optional.of(existing));

        ShoppingItem result = service.create(clientItemId, listId, articleId, false);

        assertThat(result).isSameAs(existing);
        assertThat(result.getId()).isNotEqualTo(clientItemId);
        verify(itemRepository, never()).save(any(ShoppingItem.class));
    }
}