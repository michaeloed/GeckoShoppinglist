package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LoginScreenTest {
    @Test
    public void loginControlsVisible() {
        try (ActivityScenario<MainActivity> scenario =
                ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.emailInput)).check(matches(isDisplayed()));
            onView(withId(R.id.passwordInput)).check(matches(isDisplayed()));
            onView(withId(R.id.loginButton)).check(matches(isDisplayed()));
        }
    }

    @Test
    public void credentialsCanBeEntered() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            onView(withId(R.id.emailInput)).perform(typeText("test@example.com"));
            onView(withId(R.id.passwordInput)).perform(typeText("password"));
            closeSoftKeyboard();
            onView(withId(R.id.emailInput)).check(matches(withText("test@example.com")));
            onView(withId(R.id.passwordInput)).check(matches(withText("password")));

        }
    }
}
