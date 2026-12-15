package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.onData;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import static org.hamcrest.Matchers.is;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Arrays;
import java.util.Collections;

import de.geckosoft.geckoshoppinglist.data.ShoppingListEntity;

@RunWith(AndroidJUnit4.class)
public class ShoppingListsDisplayTest {

    @Test
    public void displaysShoppingListNames() {
        ShoppingListEntity first = new ShoppingListEntity(
                "1", "Supermarkt", "2026-01-01T10:00:00Z");
        ShoppingListEntity second = new ShoppingListEntity(
                "2", "Drogerie", "2026-01-02T10:00:00Z");

        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity ->
                    activity.showLocalShoppingLists(Arrays.asList(first, second), false));

            onView(withId(R.id.shoppingListsStatus))
                    .check(matches(withText(R.string.shopping_lists_loaded)));

            onData(is("Supermarkt"))
                    .inAdapterView(withId(R.id.shoppingListsView))
                    .check(matches(isDisplayed()));

            onData(is("Drogerie"))
                    .inAdapterView(withId(R.id.shoppingListsView))
                    .check(matches(isDisplayed()));
        }
    }

    @Test
    public void displaysMessageForEmptyList() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity ->
                    activity.showLocalShoppingLists(Collections.emptyList(), false));

            onView(withId(R.id.shoppingListsStatus))
                    .check(matches(withText(R.string.shopping_lists_empty)));
        }
    }

    @Test
    public void displaysCachedListsWithWarning() {
        ShoppingListEntity cached = new ShoppingListEntity(
                "1", "Supermarkt", "2026-01-01T10:00:00Z");
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            scenario.onActivity(activity ->
                    activity.showLocalShoppingLists(Collections.singletonList(cached), true));

            onView(withId(R.id.shoppingListsStatus))
                    .check(matches(withText(R.string.shopping_lists_cached)));
            onData(is("Supermarkt"))
                    .inAdapterView(withId(R.id.shoppingListsView))
                    .check(matches(isDisplayed()));
        }
    }
}
