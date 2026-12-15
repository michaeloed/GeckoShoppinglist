package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertNotNull;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.test.core.app.ActivityScenario;
import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.UUID;

import de.geckosoft.geckoshoppinglist.data.AppDatabase;
import de.geckosoft.geckoshoppinglist.data.ShoppingListEntity;

@RunWith(AndroidJUnit4.class)
public class OfflineSessionTest {
    private AppDatabase database;
    private SharedPreferences preferences;
    private String previousEmail;
    private String listId;
    private String listName;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = AppDatabase.getInstance(context);
        preferences = context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE);
        previousEmail = preferences.getString("last_email", null);
        preferences.edit().putString("last_email", "test@example.invalid").commit();
        listId = UUID.randomUUID().toString();
        listName = "Offline " + UUID.randomUUID();
        database.shoppingListDao().save(
                new ShoppingListEntity(listId, listName, "2026-01-01T10:00:00Z"));
    }

    @After
    public void tearDown() {
        database.getOpenHelper().getWritableDatabase().execSQL(
                "DELETE FROM shopping_lists WHERE id = ?", new Object[]{listId});
        SharedPreferences.Editor editor = preferences.edit();
        if (previousEmail == null) {
            editor.remove("last_email");
        } else {
            editor.putString("last_email", previousEmail);
        }
        editor.commit();
    }

    @Test
    public void canOpenLocalListWithoutServerLogin() {
        UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        try (ActivityScenario<MainActivity> ignored = ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.offlineButton)).perform(click());
            UiObject2 row = device.wait(Until.findObject(By.text(listName)), 5000);
            assertNotNull(row);
            row.click();
            assertNotNull(device.wait(Until.findObject(
                    By.res("de.geckosoft.geckoshoppinglist", "articleInput")), 5000));
        }
    }
}
