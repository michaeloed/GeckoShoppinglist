package de.geckosoft.geckoshoppinglist;

import static androidx.test.espresso.Espresso.closeSoftKeyboard;
import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.typeText;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.withId;
import static androidx.test.espresso.matcher.ViewMatchers.withText;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assume.assumeTrue;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.ParcelFileDescriptor;

import androidx.core.content.ContextCompat;
import androidx.test.core.app.ActivityScenario;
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

import java.io.IOException;
import java.io.InputStream;

@RunWith(AndroidJUnit4.class)
public class LocalNetworkPermissionTest {

    private static final String PACKAGE = "de.geckosoft.geckoshoppinglist";
    private static final String PERMISSION =
            "android.permission.ACCESS_LOCAL_NETWORK";

    private Context context;
    private UiDevice device;
    private boolean wasGranted;

    @Before
    public void setUp() throws IOException {
        // Dieser Test prüft den Berechtigungsdialog von Android 17.
        assumeTrue(Build.VERSION.SDK_INT >= 37);

        context = InstrumentationRegistry.getInstrumentation()
                .getTargetContext();
        device = UiDevice.getInstance(
                InstrumentationRegistry.getInstrumentation());

        wasGranted = hasPermission();

//        shell("pm revoke " + PACKAGE + " " + PERMISSION);
//        shell("pm clear-permission-flags " + PACKAGE + " " + PERMISSION
//                + " user-set user-fixed");

        assertEquals(false, hasPermission());
    }

    @After
    public void tearDown() throws IOException {
        if (context == null) {
            return;
        }

//        shell("pm clear-permission-flags " + PACKAGE + " " + PERMISSION
//                + " user-set user-fixed");

        if (wasGranted) {
            shell("pm grant " + PACKAGE + " " + PERMISSION);
        } else {
            shell("pm revoke " + PACKAGE + " " + PERMISSION);
        }

        assertEquals(wasGranted, hasPermission());
    }

    @Test
    public void grantingPermissionShowsConfirmation() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            enterCredentialsAndClickLogin();

            clickSystemButton("permission_allow_button");

            onView(withId(R.id.loginStatus))
                    .check(matches(withText(R.string.local_network_granted)));
            assertEquals(true, hasPermission());
        }
    }

    @Test
    public void denyingPermissionShowsExplanation() {
        try (ActivityScenario<MainActivity> scenario =
                     ActivityScenario.launch(MainActivity.class)) {
            enterCredentialsAndClickLogin();

            clickSystemButton("permission_deny_button");

            onView(withId(R.id.loginStatus))
                    .check(matches(withText(R.string.local_network_denied)));
            assertEquals(false, hasPermission());
        }
    }

    private void enterCredentialsAndClickLogin() {
        onView(withId(R.id.emailInput)).perform(typeText("test@example.com"));
        onView(withId(R.id.passwordInput)).perform(typeText("password"));
        closeSoftKeyboard();
        onView(withId(R.id.loginButton)).perform(click());
    }

    private void clickSystemButton(String buttonId) {
        UiObject2 button = device.wait(
                Until.findObject(By.res(
                        "com.android.permissioncontroller", buttonId)),
                5_000
        );

        assertNotNull("Berechtigungsdialog nicht gefunden: " + buttonId, button);
        button.click();
    }

    private boolean hasPermission() {
        return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_LOCAL_NETWORK
        ) == PackageManager.PERMISSION_GRANTED;
    }

    private void shell(String command) throws IOException {
        ParcelFileDescriptor descriptor =
                InstrumentationRegistry.getInstrumentation()
                        .getUiAutomation()
                        .executeShellCommand(command);

        try (InputStream input =
                     new ParcelFileDescriptor.AutoCloseInputStream(descriptor)) {
            byte[] buffer = new byte[1024];
            while (input.read(buffer) != -1) {
                // Auf das Ende des Shell-Befehls warten.
            }
        }
    }
}
