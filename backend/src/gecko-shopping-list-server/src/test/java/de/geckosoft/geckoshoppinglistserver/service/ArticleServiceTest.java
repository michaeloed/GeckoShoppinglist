package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.Article;
import de.geckosoft.geckoshoppinglistserver.exception.ArticleAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.repository.ArticleRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ArticleServiceTest {

    @Mock
    private ArticleRepository articleRepository;

    @InjectMocks
    private ArticleService articleService;

    @Test
    void findsExistingArticleIgnoringCaseIncludingUmlauts() {
        Article article = new Article();
        article.setId(UUID.randomUUID());
        article.setName("Äpfel");

        when(articleRepository.findAll()).thenReturn(List.of(article));

        assertThat(articleService.findByNameIgnoreCase("äPFEL"))
                .containsSame(article);
    }

    @Test
    void returnsEmptyWhenNameIsUnknown() {
        when(articleRepository.findAll()).thenReturn(List.of());

        assertThat(articleService.findByNameIgnoreCase("Milch")).isEmpty();
    }

    @Test
    void createsArticleWithClientIdWhenNameIsUnknown() {
        UUID clientId = UUID.randomUUID();

        when(articleRepository.findAll()).thenReturn(List.of());
        when(articleRepository.save(any(Article.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Article result = articleService.create(clientId, "Milch");

        assertThat(result.getId()).isEqualTo(clientId);
        assertThat(result.getName()).isEqualTo("Milch");
        verify(articleRepository).save(result);
    }

    @Test
    void returnsExistingArticleWhenNameIsAlreadyKnown() {
        Article existing = new Article();
        existing.setId(UUID.randomUUID());
        existing.setName("Milch");

        UUID clientId = UUID.randomUUID();
        when(articleRepository.findAll()).thenReturn(List.of(existing));

        Article result = articleService.create(clientId, "milch");

        assertThat(result).isSameAs(existing);
        assertThat(result.getId()).isNotEqualTo(clientId);
        verify(articleRepository, never()).save(any(Article.class));
        verify(articleRepository, times(1)).findAll();
    }

    @Test
    void rejectsExistingIdWithDifferentName() {
        UUID id = UUID.randomUUID();

        Article existing = new Article();
        existing.setId(id);
        existing.setName("Milch");

        when(articleRepository.findById(id)).thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> articleService.create(id, "Brot"))
                .isInstanceOf(ArticleAlreadyExistsException.class);

        verify(articleRepository, never()).save(any(Article.class));
        assertThat(existing.getName()).isEqualTo("Milch");
    }

    @Test
    void returnsExistingArticleForRepeatedCreate() {
        UUID id = UUID.randomUUID();

        Article existing = new Article();
        existing.setId(id);
        existing.setName("Milch");

        when(articleRepository.findById(id)).thenReturn(Optional.of(existing));

        Article result = articleService.create(id, "milch");

        assertThat(result).isSameAs(existing);
        verify(articleRepository, never()).save(any(Article.class));
    }

    @Test
    void rejectsMissingId() {
        assertThatThrownBy(() -> articleService.create(null, "Milch"))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(articleRepository);
    }

    @Test
    void rejectsBlankName() {
        assertThatThrownBy(() -> articleService.create(UUID.randomUUID(), "  "))
                .isInstanceOf(IllegalArgumentException.class);

        verifyNoInteractions(articleRepository);
    }
}