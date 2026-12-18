package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.Article;
import de.geckosoft.geckoshoppinglistserver.exception.ArticleAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.repository.ArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ArticleService {
    private final ArticleRepository articleRepository;

    public List<Article> findAll() {
        return articleRepository.findAll();
    }

    public Optional<Article> findByNameIgnoreCase(String name){
        Objects.requireNonNull(name, "name");
        return articleRepository.findAll().stream()
                .filter(article -> article.getName().equalsIgnoreCase(name))
                .findFirst();
    }

    public synchronized Article create(UUID clientId, String name) {
        if (clientId == null) {
            throw new IllegalArgumentException("clientId must not be null");
        }
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }

        Optional<Article> existingArticle = articleRepository.findById(clientId);

        if (existingArticle.isPresent()) {
            if (!existingArticle.get().getName().equalsIgnoreCase(name)) {
                throw new ArticleAlreadyExistsException("Article with id " + clientId + " already exists");
            } else {
                return existingArticle.get();
            }
        }

        existingArticle = findByNameIgnoreCase(name);
        if (existingArticle.isPresent()) {
            return existingArticle.get();
        }
        Article article = new Article();
        article.setId(clientId);
        article.setName(name);
        return articleRepository.save(article);
    }
}
