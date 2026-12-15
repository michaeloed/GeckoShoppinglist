package de.geckosoft.geckoshoppinglist.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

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
                .addMigrations(AppDatabase.MIGRATION_1_2).build();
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
