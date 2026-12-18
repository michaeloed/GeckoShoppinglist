package de.geckosoft.geckoshoppinglist.data;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import androidx.room.Room;
import android.content.Context;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.Collections;
import java.util.UUID;

import de.geckosoft.geckoshoppinglist.ShoppingListClient;
import de.geckosoft.geckoshoppinglist.dto.ShoppingListResponse;

@RunWith(AndroidJUnit4.class)
public class ShoppingListRepositoryTest {
    private AppDatabase database;
    private ShoppingListDao dao;

    @Before
    public void setUp() {
        database = Room.inMemoryDatabaseBuilder(
                ApplicationProvider.getApplicationContext(), AppDatabase.class).build();
        dao = database.shoppingListDao();
    }

    @After
    public void tearDown() {
        database.close();
    }

    @Test
    public void savesServerListsAndReturnsThem() throws Exception {
        ShoppingListResponse response = new ShoppingListResponse();
        response.setId("id-1");
        response.setName("Supermarkt");
        response.setCreatedAt("2026-01-01T10:00:00Z");
        ShoppingListRepository repository = new ShoppingListRepository(dao, token -> {
            assertEquals("test-token", token);
            return Collections.singletonList(response);
        });

        ShoppingListRepository.Result result = repository.load("test-token");

        assertFalse(result.cached);
        assertEquals(1, result.lists.size());
        assertEquals("Supermarkt", result.lists.get(0).name);
        assertEquals("id-1", dao.getAll().get(0).id);
        assertEquals("2026-01-01T10:00:00Z", dao.getAll().get(0).createdAt);
    }

    @Test
    public void returnsStoredListsWhenRequestFails() throws Exception {
        dao.save(new ShoppingListEntity("id-1", "Supermarkt", "2026-01-01T10:00:00Z"));
        ShoppingListRepository repository = new ShoppingListRepository(dao, token -> {
            throw new IOException("Verbindung fehlgeschlagen");
        });

        ShoppingListRepository.Result result = repository.load("test-token");

        assertTrue(result.cached);
        assertEquals("Supermarkt", result.lists.get(0).name);
    }

    @Test
    public void propagatesNetworkFailureWhenNothingIsCached() {
        ShoppingListRepository repository = new ShoppingListRepository(dao, token -> {
            throw new IOException("Verbindung fehlgeschlagen");
        });

        assertThrows(IOException.class, () -> repository.load("test-token"));
    }

    @Test
    public void doesNotUseCacheForRejectedAccess() {
        dao.save(new ShoppingListEntity("id-1", "Supermarkt", "2026-01-01T10:00:00Z"));
        for (int status : new int[]{401, 403}) {
            ShoppingListRepository repository = new ShoppingListRepository(dao, token -> {
                throw new ShoppingListClient.HttpException(status);
            });
            assertThrows(ShoppingListClient.HttpException.class,
                    () -> repository.load("test-token"));
        }
    }

    @Test
    public void emptyServerResponseDoesNotDeleteCachedLists() throws Exception {
        dao.save(new ShoppingListEntity("id-1", "Supermarkt", "2026-01-01T10:00:00Z"));
        ShoppingListRepository repository =
                new ShoppingListRepository(dao, token -> Collections.emptyList());

        ShoppingListRepository.Result result = repository.load("test-token");

        assertFalse(result.cached);
        assertEquals(1, result.lists.size());
        assertEquals(1, dao.getAll().size());
    }

    @Test
    public void savedListsRemainAfterDatabaseIsReopened() throws Exception {
        Context context = ApplicationProvider.getApplicationContext();
        String databaseName = "shopping-list-test-" + UUID.randomUUID() + ".db";
        AppDatabase first = Room.databaseBuilder(context, AppDatabase.class, databaseName).build();
        try {
            ShoppingListResponse response = new ShoppingListResponse();
            response.setId("id-1");
            response.setName("Supermarkt");
            response.setCreatedAt("2026-01-01T10:00:00Z");
            new ShoppingListRepository(first.shoppingListDao(),
                    token -> Collections.singletonList(response)).load("test-token");
        } finally {
            first.close();
        }

        AppDatabase reopened = Room.databaseBuilder(context, AppDatabase.class, databaseName).build();
        try {
            assertEquals("Supermarkt", reopened.shoppingListDao().getAll().get(0).name);
        } finally {
            reopened.close();
            context.deleteDatabase(databaseName);
        }
    }

        @Test
        public void sendsPendingListsAndOnlyConfirmsMatchingServerResponse() throws Exception {
            dao.save(new ShoppingListEntity("id-1", "Einkauf", "local-time", true));
            ShoppingListRepository repository = new ShoppingListRepository(dao, token -> Collections.emptyList());
            ShoppingListRepository.Result result = repository.syncNewLists("token", (token, id, name) -> {
                assertEquals("token", token);
                assertEquals("id-1", id);
                assertEquals("Einkauf", name);
                ShoppingListResponse response = new ShoppingListResponse();
                response.setId(id);
                response.setName(name);
                response.setCreatedAt("server-time");
                return response;
            });
            assertFalse(result.lists.get(0).pendingSync);
            assertEquals("server-time", result.lists.get(0).createdAt);
        }

        @Test
        public void failedOrInvalidCreateKeepsPendingListForRetry() throws Exception {
            dao.save(new ShoppingListEntity("id-1", "Einkauf", "local-time", true));
            ShoppingListRepository repository = new ShoppingListRepository(dao, token -> Collections.emptyList());
            assertThrows(IOException.class, () -> repository.syncNewLists("token", (token, id, name) -> {
                throw new IOException("lost response");
            }));
            assertTrue(dao.getAll().get(0).pendingSync);
            assertThrows(IOException.class, () -> repository.syncNewLists("token", (token, id, name) -> {
                ShoppingListResponse response = new ShoppingListResponse();
                response.setId("wrong-id");
                response.setName(name);
                response.setCreatedAt("server-time");
                return response;
            }));
            assertTrue(dao.getAll().get(0).pendingSync);
            repository.syncNewLists("token", (token, id, name) -> {
                ShoppingListResponse response = new ShoppingListResponse();
                response.setId(id);
                response.setName(name);
                response.setCreatedAt("server-time");
                return response;
            });
            assertFalse(dao.getAll().get(0).pendingSync);
        }

        @Test
        public void failureAfterOneConfirmationKeepsOnlyRemainingListsPending() {
            dao.save(new ShoppingListEntity("id-1", "A", "local", true));
            dao.save(new ShoppingListEntity("id-2", "B", "local", true));
            ShoppingListRepository repository = new ShoppingListRepository(dao, token -> Collections.emptyList());
            assertThrows(ShoppingListClient.HttpException.class,
                    () -> repository.syncNewLists("token", (token, id, name) -> {
                        if (id.equals("id-2")) throw new ShoppingListClient.HttpException(409);
                        ShoppingListResponse response = new ShoppingListResponse();
                        response.setId(id);
                        response.setName(name);
                        response.setCreatedAt("server");
                        return response;
                    }));
            assertFalse(dao.getAll().get(0).pendingSync);
            assertTrue(dao.getAll().get(1).pendingSync);
    }
}
