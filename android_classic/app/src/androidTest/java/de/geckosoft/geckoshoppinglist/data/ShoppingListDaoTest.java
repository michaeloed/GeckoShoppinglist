package de.geckosoft.geckoshoppinglist.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;

@RunWith(AndroidJUnit4.class)
public class ShoppingListDaoTest {

    private AppDatabase database;
    private ShoppingListDao dao;

    @Before
    public void setUp() {
        database = Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(),
                AppDatabase.class
        ).build();

        dao = database.shoppingListDao();
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void emptyDatabaseReturnsNoLists() {
        assertTrue(dao.getAll().isEmpty());
    }

    @Test
    public void savesAndReadsShoppingLists() {
        dao.save(new ShoppingListEntity(
                "id-1", "Supermarkt", "2026-01-01T10:00:00Z"));
        dao.save(new ShoppingListEntity(
                "id-2", "Drogerie", "2026-01-02T10:00:00Z"));

        List<ShoppingListEntity> lists = dao.getAll();

        assertEquals(2, lists.size());
        assertEquals("id-2", lists.get(0).id);
        assertEquals("Drogerie", lists.get(0).name);
        assertEquals("2026-01-02T10:00:00Z", lists.get(0).createdAt);
        assertEquals("id-1", lists.get(1).id);
        assertEquals("Supermarkt", lists.get(1).name);
    }

    @Test
    public void savingSameIdReplacesExistingList() {
        dao.save(new ShoppingListEntity(
                "id-1", "Alter Name", "2026-01-01T10:00:00Z"));
        dao.save(new ShoppingListEntity(
                "id-1", "Neuer Name", "2026-01-01T10:00:00Z"));

        List<ShoppingListEntity> lists = dao.getAll();

        assertEquals(1, lists.size());
        assertEquals("id-1", lists.get(0).id);
        assertEquals("Neuer Name", lists.get(0).name);
    }

    @Test
    public void savesMultipleListsWithoutRemovingOtherEntries() {
        dao.save(new ShoppingListEntity(
                "id-1", "Bestehende Liste", "2026-01-01T10:00:00Z"));

        List<ShoppingListEntity> incoming = java.util.Arrays.asList(
                new ShoppingListEntity(
                        "id-2", "Drogerie", "2026-01-02T10:00:00Z"),
                new ShoppingListEntity(
                        "id-3", "Supermarkt", "2026-01-03T10:00:00Z")
        );

        dao.saveAll(incoming);

        List<ShoppingListEntity> stored = dao.getAll();

        assertEquals(3, stored.size());
        assertEquals("id-1", stored.get(0).id);
        assertEquals("id-2", stored.get(1).id);
        assertEquals("id-3", stored.get(2).id);
    }
}