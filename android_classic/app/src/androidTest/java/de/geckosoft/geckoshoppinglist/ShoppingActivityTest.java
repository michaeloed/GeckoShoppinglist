package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.content.Intent;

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
public class ShoppingActivityTest {
    private AppDatabase database;
    private String listId;
    private String apple;
    private String bread;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = AppDatabase.getInstance(context);
        listId = UUID.randomUUID().toString();
        String suffix = UUID.randomUUID().toString();
        apple = "Apfel " + suffix;
        bread = "Brot " + suffix;
        database.shoppingListDao().save(
                new ShoppingListEntity(listId, "Testliste", "2026-01-01T10:00:00Z", true));
    }

    @After
    public void tearDown() {
        database.getOpenHelper().getWritableDatabase().execSQL(
                "DELETE FROM shopping_lists WHERE id = ?", new Object[]{listId});
        database.getOpenHelper().getWritableDatabase().execSQL(
                "DELETE FROM articles WHERE name = ? OR name = ?", new Object[]{apple, bread});
    }

    @Test
    public void addsChecksAndResetsItems() {
        Context context = ApplicationProvider.getApplicationContext();
        Intent intent = new Intent(context, ShoppingActivity.class);
        intent.putExtra(ShoppingActivity.EXTRA_LIST_ID, listId);
        intent.putExtra(ShoppingActivity.EXTRA_LIST_NAME, "Testliste");
        UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        try (ActivityScenario<ShoppingActivity> ignored = ActivityScenario.launch(intent)) {
            addArticle(apple);
            assertNotNull(device.wait(Until.findObject(By.text(apple)), 5000));
            addArticle(bread);
            UiObject2 breadRow = device.wait(Until.findObject(By.text(bread)), 5000);
            assertNotNull(breadRow);
            UiObject2 appleRow = device.findObject(By.text(apple));
            assertNotNull(appleRow);
            appleRow.click();
            assertTrue(device.wait(Until.hasObject(By.text(apple).checked(true)), 5000));
            appleRow = device.findObject(By.text(apple));
            breadRow = device.findObject(By.text(bread));
            assertTrue(appleRow.getVisibleBounds().top > breadRow.getVisibleBounds().top);
            onView(withId(R.id.resetCheckedButton)).perform(click());
            assertTrue(device.wait(Until.hasObject(By.text(apple).checked(false)), 5000));
        }
    }

    private void addArticle(String name) {
        onView(withId(R.id.articleInput)).perform(replaceText(name));
        closeSoftKeyboard();
        onView(withId(R.id.addArticleButton)).perform(click());
    }
}
