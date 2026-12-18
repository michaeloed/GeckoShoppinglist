package de.geckosoft.geckoshoppinglistserver.controller;

import de.geckosoft.geckoshoppinglistserver.dto.ArticleResponse;
import de.geckosoft.geckoshoppinglistserver.dto.CreateArticleRequest;
import de.geckosoft.geckoshoppinglistserver.entity.Article;
import de.geckosoft.geckoshoppinglistserver.service.ArticleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/articles")
@RequiredArgsConstructor
public class ArticleController {
    private final ArticleService articleService;

    @PostMapping
    public ArticleResponse create(@Valid @RequestBody CreateArticleRequest request) {
        Article article = articleService.create(request.id(), request.name());
        return new ArticleResponse(article.getId(), article.getName());
    }

    @GetMapping
    public List<ArticleResponse> findAll() {
        return articleService.findAll().stream()
                .map(article -> new ArticleResponse(article.getId(), article.getName()))
                .toList();
    }
}
