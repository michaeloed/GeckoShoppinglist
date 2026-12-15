package de.geckosoft.geckoshoppinglistserver.service;

import de.geckosoft.geckoshoppinglistserver.entity.ShoppingList;
import de.geckosoft.geckoshoppinglistserver.exception.ShoppingListAlreadyExistsException;
import de.geckosoft.geckoshoppinglistserver.repository.ShoppingListRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.context.annotation.Import;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.AssertionsForClassTypes.assertThatThrownBy;

@DataJpaTest(properties = {
        "spring.datasource.url=jdbc:sqlite::memory:",
        "spring.datasource.driver-class-name=org.sqlite.JDBC",
        "spring.datasource.hikari.maximum-pool-size=1",
        "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
        "spring.jpa.hibernate.ddl-auto=create-drop"
        })
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(ShoppingListService.class)
public class ShoppingListServiceIntegrationTest {
    @Autowired
    private ShoppingListService service;
    @Autowired
    private ShoppingListRepository repository;
    @Autowired
    private TestEntityManager entityManager;

    @Test
    void savesListWithClientId() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");

        ShoppingList created = service.create(id, "Wocheneinkauf");

        entityManager.flush();
        entityManager.clear();

        ShoppingList saved = repository.findById(id).orElseThrow();

        assertThat(created.getId()).isEqualTo(id);
        assertThat(saved.getId()).isEqualTo(id);
        assertThat(saved.getName()).isEqualTo("Wocheneinkauf");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void savesListWithGeneratedId() {
        ShoppingList created = service.create("Wocheneinkauf");
        UUID generatedId = created.getId();

        entityManager.flush();
        entityManager.clear();

        assertThat(generatedId).isNotNull();
        ShoppingList saved = repository.findById(generatedId).orElseThrow();
        assertThat(saved.getName()).isEqualTo("Wocheneinkauf");
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void repeatedCreateReturnsExistingList() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        long countBefore = repository.count();

        service.create(id, "Wocheneinkauf");

        entityManager.flush();
        entityManager.clear();

        ShoppingList original = repository.findById(id).orElseThrow();
        var originalCreatedAt = original.getCreatedAt();

        entityManager.clear();

        ShoppingList repeated = service.create(id, "Wocheneinkauf");

        entityManager.flush();
        entityManager.clear();

        ShoppingList saved = repository.findById(id).orElseThrow();

        assertThat(repository.count()).isEqualTo(countBefore + 1);
        assertThat(repeated.getId()).isEqualTo(id);
        assertThat(saved.getName()).isEqualTo("Wocheneinkauf");
        assertThat(saved.getCreatedAt()).isEqualTo(originalCreatedAt);
        assertThat(repeated.getName()).isEqualTo("Wocheneinkauf");
        assertThat(repeated.getCreatedAt()).isEqualTo(originalCreatedAt);
    }

    @Test
    void sameIdWithDifferentNameDoesNotRenameList() {
        UUID id = UUID.fromString("00000000-0000-0000-0000-000000000001");
        service.create(id, "Wocheneinkauf");

        entityManager.flush();
        entityManager.clear();

        assertThatThrownBy(() -> service.create(id, "Andere Liste"))
                .isInstanceOf(ShoppingListAlreadyExistsException.class);

        entityManager.clear();
        ShoppingList saved = repository.findById(id).orElseThrow();

        assertThat(saved.getName()).isEqualTo("Wocheneinkauf");
    }
}
