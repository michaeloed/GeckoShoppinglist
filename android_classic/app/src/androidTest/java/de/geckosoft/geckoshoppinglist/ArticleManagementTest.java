package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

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

@RunWith(AndroidJUnit4.class)
public class ArticleManagementTest {
    private AppDatabase database;
    private String original;
    private String renamed;
    private UiDevice device;

    @Before
    public void setUp() {
        Context context = ApplicationProvider.getApplicationContext();
        database = AppDatabase.getInstance(context);
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        original = "Testartikel " + suffix;
        renamed = "Umbennant " + suffix;
        device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
    }

    @After
    public void tearDown() {
        database.getOpenHelper().getWritableDatabase().execSQL(
                "DELETE FROM articles WHERE name = ? OR name = ?",
                new Object[]{original, renamed});
    }

    @Test
    public void createsRenamesAndConfirmsDeletion() {
        try (ActivityScenario<ArticleManagementActivity> ignored =
                     ActivityScenario.launch(ArticleManagementActivity.class)) {
            onView(withId(R.id.newArticleButton)).perform(click());
            setDialogText(original);
            clickText("Speichern");
            assertTrue(device.wait(Until.gone(By.clazz("android.widget.EditText")), 5000));
            clickText(original);
            clickText("Artikel bearbeiten");
            setDialogText(renamed);
            clickText("Speichern");
            assertTrue(device.wait(Until.gone(By.clazz("android.widget.EditText")), 5000));
            clickText(renamed);
            clickText("Artikel löschen");
            clickText("Abbrechen");
            clickText(renamed);
            clickText("Artikel löschen");
            clickText("Löschen");
            assertTrue(device.wait(Until.gone(By.text(renamed)), 5000));
        }
    }

    private void clickText(String text) {
        UiObject2 object = device.wait(Until.findObject(By.text(text)), 5000);
        assertNotNull("Nicht gefunden: " + text, object);
        object.click();
    }

    private void setDialogText(String text) {
        UiObject2 input = device.wait(Until.findObject(By.clazz("android.widget.EditText")), 5000);
        assertNotNull(input);
        input.setText(text);
    }
}
