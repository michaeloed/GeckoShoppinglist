package de.geckosoft.geckoshoppinglist.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertThrows;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.UUID;

@RunWith(AndroidJUnit4.class)
public class ShoppingItemDaoTest {
    private AppDatabase database;
    private ShoppingItemDao items;
    private ShoppingListDao lists;

    @Before
    public void setUp() {
        database = Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(), AppDatabase.class).build();
        items = database.shoppingItemDao();
        lists = database.shoppingListDao();
        lists.save(new ShoppingListEntity("list", "Einkauf", "2026-01-01T10:00:00Z"));
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void reusesArticlesAndRejectsDuplicateOnSameList() {
        assertTrue(items.addItem("list", " Milch "));
        assertFalse(items.addItem("list", "milch"));
        lists.save(new ShoppingListEntity("other", "Zweite", "2026-01-01T10:00:00Z"));
        assertTrue(items.addItem("other", "MILCH"));
        assertEquals(1, items.getArticles().size());
        assertEquals("Milch", items.getItems("other").get(0).name);
        assertTrue(items.getArticles().get(0).pendingSync);
        assertTrue(items.getItems("list").get(0).pendingSync);
    }

    @Test
    public void checkedItemsMoveDownAndCanBeReset() {
        items.addItem("list", "Apfel");
        items.addItem("list", "Brot");
        String firstId = items.getItems("list").get(0).id;
        items.setChecked(firstId, true);

        List<ShoppingItemRow> checked = items.getItems("list");
        assertEquals("Brot", checked.get(0).name);
        assertEquals("Apfel", checked.get(1).name);
        assertTrue(checked.get(1).checked);
        assertTrue(checked.get(1).pendingSync);
        items.resetChecked("list");
        assertEquals("Apfel", items.getItems("list").get(0).name);
        assertFalse(items.getItems("list").get(0).checked);
    }

    @Test
    public void serverRefreshDoesNotDeleteListItemsOrOverwritePendingList() {
        items.addItem("list", "Milch");
        lists.save(new ShoppingListEntity("list", "Neuer Name", "2026-01-01T10:00:00Z"));
        assertEquals(1, items.getItems("list").size());
        lists.save(new ShoppingListEntity("local", "Lokal", "2026-01-01T10:00:00Z", true));
        lists.save(new ShoppingListEntity("local", "Server", "2026-01-01T10:00:00Z"));
        assertEquals("Lokal", lists.getAll().get(0).name);
    }

    @Test
    public void managesArticlesAndRejectsDuplicateNames() {
        assertTrue(items.createArticle("  Milch  "));
        assertFalse(items.createArticle("milch"));
        assertThrows(IllegalArgumentException.class, () -> items.createArticle("  "));
        assertTrue(items.createArticle("Brot"));
        String milkId = items.getArticles().stream()
                .filter(article -> article.name.equals("Milch")).findFirst().get().id;
        assertEquals(ShoppingItemDao.RenameResult.DUPLICATE, items.renameArticle(milkId, "BROT"));
        assertEquals(ShoppingItemDao.RenameResult.SAVED, items.renameArticle(milkId, "Hafermilch"));
        assertTrue(items.getArticles().stream()
                .anyMatch(article -> article.name.equals("Hafermilch") && article.pendingSync));
    }

    @Test
    public void renameAndDeleteAffectAllListsAndKeepDeletionMarkers() {
        lists.save(new ShoppingListEntity("other", "Zweite", "2026-01-01T10:00:00Z"));
        items.addItem("list", "Milch");
        items.addItem("other", "Milch");
        String articleId = items.getArticles().get(0).id;
        assertEquals(ShoppingItemDao.RenameResult.SAVED, items.renameArticle(articleId, "Hafermilch"));
        assertEquals("Hafermilch", items.getItems("list").get(0).name);
        assertEquals("Hafermilch", items.getItems("other").get(0).name);

        assertTrue(items.deleteArticle(articleId));
        assertEquals(ShoppingItemDao.RenameResult.NOT_FOUND, items.renameArticle(articleId, "Brot"));
        assertFalse(items.deleteArticle(articleId));
        assertTrue(items.getItems("list").isEmpty());
        assertTrue(items.getItems("other").isEmpty());
        assertTrue(items.getArticles().isEmpty());
        try (android.database.Cursor cursor = database.getOpenHelper().getReadableDatabase()
                .query("SELECT deleted, pendingSync FROM articles WHERE id = '" + articleId + "'")) {
            assertTrue(cursor.moveToFirst());
            assertEquals(1, cursor.getInt(0));
            assertEquals(1, cursor.getInt(1));
        }
        try (android.database.Cursor cursor = database.getOpenHelper().getReadableDatabase()
                .query("SELECT COUNT(*) FROM shopping_items WHERE deleted = 1 AND pendingSync = 1")) {
            assertTrue(cursor.moveToFirst());
            assertEquals(2, cursor.getInt(0));
        }
        assertTrue(items.createArticle("Hafermilch"));
        assertTrue(items.addItem("list", "Hafermilch"));
        assertEquals(1, items.getItems("list").size());
    }

    @Test
    public void multipleDeletedArticlesCanBeRecreatedIndependently() {
        assertTrue(items.createArticle("Milch"));
        assertTrue(items.createArticle("Brot"));
        List<ArticleEntity> articles = items.getArticles();
        assertTrue(items.deleteArticle(articles.get(0).id));
        assertTrue(items.deleteArticle(articles.get(1).id));
        assertTrue(items.createArticle("Milch"));
        assertTrue(items.createArticle("Brot"));
        assertEquals(2, items.getArticles().size());
    }

    @Test
    public void migratesVersionTwoArticlesAndItemsWithoutLosingData() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "migration-v2-" + UUID.randomUUID() + ".db";
        SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null);
        try {
            old.execSQL("CREATE TABLE shopping_lists (id TEXT NOT NULL, name TEXT NOT NULL, createdAt TEXT NOT NULL, pendingSync INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(id))");
            old.execSQL("CREATE TABLE articles (id TEXT NOT NULL, name TEXT NOT NULL, normalizedName TEXT NOT NULL, pendingSync INTEGER NOT NULL, PRIMARY KEY(id))");
            old.execSQL("CREATE UNIQUE INDEX index_articles_normalizedName ON articles(normalizedName)");
            old.execSQL("CREATE TABLE shopping_items (id TEXT NOT NULL, listId TEXT NOT NULL, articleId TEXT NOT NULL, checked INTEGER NOT NULL, pendingSync INTEGER NOT NULL, PRIMARY KEY(id), FOREIGN KEY(listId) REFERENCES shopping_lists(id) ON UPDATE NO ACTION ON DELETE CASCADE, FOREIGN KEY(articleId) REFERENCES articles(id) ON UPDATE NO ACTION ON DELETE RESTRICT)");
            old.execSQL("CREATE INDEX index_shopping_items_listId ON shopping_items(listId)");
            old.execSQL("CREATE INDEX index_shopping_items_articleId ON shopping_items(articleId)");
            old.execSQL("CREATE UNIQUE INDEX index_shopping_items_listId_articleId ON shopping_items(listId, articleId)");
            old.execSQL("INSERT INTO shopping_lists VALUES ('list', 'Einkauf', '2026-01-01T10:00:00Z', 0)");
            old.execSQL("INSERT INTO articles VALUES ('article', 'Milch', 'milch', 1)");
            old.execSQL("INSERT INTO shopping_items VALUES ('item', 'list', 'article', 1, 1)");
            old.setVersion(2);
        } finally {
            old.close();
        }
        AppDatabase migrated = Room.databaseBuilder(context, AppDatabase.class, name)
                .addMigrations(AppDatabase.MIGRATION_2_3).build();
        try {
            ArticleEntity article = migrated.shoppingItemDao().getArticles().get(0);
            assertEquals("article", article.id);
            assertEquals("Milch", article.name);
            assertTrue(article.pendingSync);
            assertFalse(article.deleted);
            ShoppingItemRow item = migrated.shoppingItemDao().getItems("list").get(0);
            assertEquals("item", item.id);
            assertTrue(item.checked);
            assertTrue(item.pendingSync);
            try (android.database.Cursor cursor = migrated.getOpenHelper().getReadableDatabase()
                    .query("SELECT deleted FROM shopping_items WHERE id = 'item'")) {
                assertTrue(cursor.moveToFirst());
                assertEquals(0, cursor.getInt(0));
            }
            assertTrue(migrated.shoppingItemDao().deleteArticle("article"));
            assertTrue(migrated.shoppingItemDao().getItems("list").isEmpty());
        } finally {
            migrated.close();
            context.deleteDatabase(name);
        }
    }

    @Test
    public void migratesExistingListsWithoutLosingData() {
        Context context = ApplicationProvider.getApplicationContext();
        String name = "migration-" + UUID.randomUUID() + ".db";
        SQLiteDatabase old = context.openOrCreateDatabase(name, Context.MODE_PRIVATE, null);
        try {
            old.execSQL("CREATE TABLE shopping_lists (id TEXT NOT NULL, name TEXT NOT NULL, createdAt TEXT NOT NULL, PRIMARY KEY(id))");
            old.execSQL("INSERT INTO shopping_lists VALUES ('old', 'Alt', '2026-01-01T10:00:00Z')");
            old.setVersion(1);
        } finally {
            old.close();
        }
        AppDatabase migrated = Room.databaseBuilder(context, AppDatabase.class, name)
                .addMigrations(AppDatabase.MIGRATION_1_2, AppDatabase.MIGRATION_2_3).build();
        try {
            assertEquals("Alt", migrated.shoppingListDao().getAll().get(0).name);
            assertFalse(migrated.shoppingListDao().getAll().get(0).pendingSync);
            assertTrue(migrated.shoppingItemDao().addItem("old", "Milch"));
        } finally {
            migrated.close();
            context.deleteDatabase(name);
        }
    }
}
