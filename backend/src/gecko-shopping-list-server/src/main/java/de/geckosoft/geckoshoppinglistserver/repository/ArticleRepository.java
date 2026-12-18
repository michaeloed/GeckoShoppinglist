package de.geckosoft.geckoshoppinglistserver.repository;

import de.geckosoft.geckoshoppinglistserver.entity.Article;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ArticleRepository extends JpaRepository<Article, UUID> {
}
