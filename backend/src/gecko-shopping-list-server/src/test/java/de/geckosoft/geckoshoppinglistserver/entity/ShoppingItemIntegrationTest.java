package de.geckosoft.geckoshoppinglistserver.entity;

import de.geckosoft.geckoshoppinglistserver.repository.ShoppingItemRepository;
import jakarta.persistence.PersistenceException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;

import java.sql.SQLException;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ShoppingItemIntegrationTest {

    @Autowired
    private TestEntityManager entityManager;

    @Autowired
    private ShoppingItemRepository shoppingItemRepository;

    @Test
    void savesItemWithListAndArticle() {
        ShoppingList list = new ShoppingList();
        list.setId(UUID.randomUUID());
        list.setName("Wocheneinkauf");
        entityManager.persist(list);

        Article article = new Article();
        article.setId(UUID.randomUUID());
        article.setName("Milch");
        entityManager.persist(article);

        UUID itemId = UUID.randomUUID();
        ShoppingItem item = new ShoppingItem();
        item.setId(itemId);
        item.setShoppingList(list);
        item.setArticle(article);
        item.setChecked(false);
        entityManager.persistAndFlush(item);

        entityManager.clear();

        ShoppingItem saved = entityManager.find(ShoppingItem.class, itemId);

        assertThat(saved).isNotNull();
        assertThat(saved.getShoppingList().getId()).isEqualTo(list.getId());
        assertThat(saved.getArticle().getId()).isEqualTo(article.getId());
        assertThat(saved.isChecked()).isFalse();
        assertThat(shoppingItemRepository.findByShoppingList_IdAndArticle_Id(
                list.getId(), article.getId()))
                .get()
                .extracting(ShoppingItem::getId)
                .isEqualTo(itemId);

        assertThat(shoppingItemRepository.findByShoppingList_IdAndArticle_Id(
                UUID.randomUUID(), article.getId()))
                .isEmpty();
    }

    @Test
    void rejectsSameArticleTwiceOnSameList() {
        ShoppingList list = new ShoppingList();
        list.setId(UUID.randomUUID());
        list.setName("Wocheneinkauf");
        entityManager.persist(list);

        Article article = new Article();
        article.setId(UUID.randomUUID());
        article.setName("Milch");
        entityManager.persist(article);

        ShoppingItem first = new ShoppingItem();
        first.setId(UUID.randomUUID());
        first.setShoppingList(list);
        first.setArticle(article);
        entityManager.persistAndFlush(first);

        ShoppingItem duplicate = new ShoppingItem();
        duplicate.setId(UUID.randomUUID());
        duplicate.setShoppingList(list);
        duplicate.setArticle(article);

        assertThatThrownBy(() -> entityManager.persistAndFlush(duplicate))
                .isInstanceOf(PersistenceException.class)
                .hasRootCauseInstanceOf(SQLException.class);
    }
}