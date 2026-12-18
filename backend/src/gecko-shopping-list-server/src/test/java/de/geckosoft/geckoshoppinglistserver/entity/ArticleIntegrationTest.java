package de.geckosoft.geckoshoppinglistserver.entity;

import de.geckosoft.geckoshoppinglistserver.repository.ArticleRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ArticleIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ArticleRepository articleRepository;

    @Test
    void savesAndLoadsArticle() {
        Article article = new Article();
        article.setId(UUID.fromString("00000000-0000-0000-0000-000000000001"));
        article.setName("Milch");

        entityManager.persistAndFlush(article);
        UUID id = article.getId();

        entityManager.clear();

        Article saved = entityManager.find(Article.class, id);

        assertThat(id).isNotNull();
        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getName()).isEqualTo("Milch");
    }

    @Test
    void savesAndFindsArticleUsingRepository() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");

        Article article = new Article();
        article.setId(id);
        article.setName("Milch");

        articleRepository.save(article);
        entityManager.flush();
        entityManager.clear();

        Article saved = articleRepository.findById(id).orElseThrow();

        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getName()).isEqualTo("Milch");
    }
}