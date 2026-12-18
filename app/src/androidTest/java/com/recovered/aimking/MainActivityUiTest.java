package com.recovered.aimking;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static androidx.test.espresso.matcher.ViewMatchers.withContentDescription;
import static org.hamcrest.Matchers.not;

import static org.hamcrest.Matchers.containsString;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.view.WindowManager;
import android.app.NotificationManager;
import android.service.notification.StatusBarNotification;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class MainActivityUiTest {
    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void homeScreenLaunchesAndShowsRecoveredNavigation() {
        onView(withText("Workspace")).check(matches(isDisplayed()));
        onView(withText("Speed Mode")).check(matches(isDisplayed()));
        onView(withText("Device Manager")).check(matches(isDisplayed()));
        onView(withText("Data Manager")).check(matches(isDisplayed()));
        onView(withText("Premium / Reseller")).check(matches(isDisplayed()));
        onView(withText("FAQ / Help")).check(matches(isDisplayed()));
    }

    @Test
    public void aimLinesDisplayAndPrivacyTabsOpen() {
        onView(withText("Lines")).perform(click());
        onView(withText("Enable Aim Lines")).check(matches(isDisplayed()));
        onView(withText(containsString("manually adjustable line with two draggable handles")))
                .check(matches(isDisplayed()));
        onView(withText("Privacy")).perform(click());
        onView(withText("Hide Stream")).check(matches(isDisplayed()));
        onView(withText("Show HideRecord")).check(matches(isDisplayed()));
    }

    @Test
    public void autoPlayGeneralAndBreakShotTabsOpen() {
        onView(withText("AutoPlay")).perform(click());
        onView(withText("Enable AutoPlay")).check(matches(isDisplayed()));
        onView(withText("Break Shot")).perform(click());
        onView(withText("Enable First Snooker Shot")).check(matches(isDisplayed()));
        onView(withText(containsString("Shot Style"))).check(matches(isDisplayed()));
    }

    @Test
    public void autoQueueCoinLimitTableChoiceAndRewardsTabsOpen() {
        onView(withText("AutoQueue")).perform(click());
        onView(withText("Enable AutoQueue")).check(matches(isDisplayed()));
        onView(withText(containsString("Game Type"))).check(matches(isDisplayed()));
        onView(withText("Stop at Coin Target")).check(matches(isDisplayed()));
        onView(withText("Queue Limit")).check(matches(isDisplayed()));
        onView(withText(containsString("Coin Unit"))).check(matches(isDisplayed()));

        onView(withText("Table Choice")).perform(click());
        onView(withText("Random Tables")).perform(click());
        onView(withText("Selected Tables")).check(matches(isDisplayed()));
        onView(withText("All")).check(matches(isDisplayed()));
        onView(withText("Clear")).check(matches(isDisplayed()));

        onView(withText("Rewards")).perform(click());
        onView(withText("Auto Open Victory Box")).check(matches(isDisplayed()));
        onView(withText("Costs cash. This preference does not open boxes or spend currency until a supported game integration exists."))
                .check(matches(isDisplayed()));
    }

    @Test
    public void secondaryScreensAreReachableFromHome() {
        onView(withText("Device Manager")).perform(click());
        onView(withText("Copy Installation ID")).check(matches(isDisplayed()));

        onView(withText("Home")).perform(click());
        onView(withText("Data Manager")).perform(click());
        onView(withText("Save Settings Backup")).check(matches(isDisplayed()));
        onView(withText("Restore Settings Backup")).check(matches(isDisplayed()));

        onView(withText("Home")).perform(click());
        onView(withText("Premium / Reseller")).perform(click());
        onView(withText("Premium / Reseller")).check(matches(isDisplayed()));

        onView(withText("Home")).perform(click());
        onView(withText("FAQ / Help")).perform(click());
        onView(withText("Google login failed?")).check(matches(isDisplayed()));
        onView(withText("Do Aim Lines, AutoPlay, AutoQueue or Speed Mode run?")).check(matches(isDisplayed()));
    }

    @Test
    public void manualShotLabCalculatesAnOfflineDirectShot() {
        onView(withText("Lines")).perform(click());
        onView(withText("Open Manual Shot Lab")).perform(click());
        onView(withText("Manual Shot Lab")).check(matches(isDisplayed()));
        onView(withText("Cue Ball X: 180")).check(matches(isDisplayed()));
        onView(withText("Find Best Direct Shot")).check(matches(isDisplayed()));
        onView(withText(containsString("Best shot: object"))).perform(scrollTo()).check(matches(isDisplayed()));
    }

    @Test
    public void manualAimLineOverlayStartsAndStopsWithTheSwitch() throws InterruptedException {
        onView(withText("Lines")).perform(click());
        onView(withText("Enable Aim Lines")).perform(click());
        Thread.sleep(500L);
        activityRule.getScenario().onActivity(activity -> {
            assertTrue(android.provider.Settings.canDrawOverlays(activity));
            assertTrue(activity.getSharedPreferences("aimking_settings", android.content.Context.MODE_PRIVATE)
                    .getBoolean("aim_line_overlay_running", false));
            NotificationManager manager = (NotificationManager)
                    activity.getSystemService(android.content.Context.NOTIFICATION_SERVICE);
            StatusBarNotification found = null;
            for (StatusBarNotification notification : manager.getActiveNotifications()) {
                if (notification.getId() == 3681) found = notification;
            }
            assertNotNull("Manual aim guide foreground notification should be visible", found);
            android.app.Notification.Action[] actions = found.getNotification().actions;
            assertNotNull("Notification should contain a Stop action", actions);
            assertTrue("Notification should expose Stop",
                    actions.length > 0 && "Stop".contentEquals(actions[0].title));
            try {
                actions[0].actionIntent.send();
            } catch (android.app.PendingIntent.CanceledException error) {
                throw new AssertionError("Stop action was not sendable", error);
            }
        });

        Thread.sleep(500L);
        activityRule.getScenario().onActivity(activity -> {
            android.content.SharedPreferences settings = activity.getSharedPreferences(
                    "aimking_settings", android.content.Context.MODE_PRIVATE);
            assertFalse(settings.getBoolean("aim_line_overlay_running", true));
            assertFalse(settings.getBoolean("lines_enabled", true));
        });
    }

    @Test
    public void hideStreamBlocksCaptureOfThisAppsWindow() {
        onView(withText("Lines")).perform(click());
        onView(withText("Privacy")).perform(click());
        onView(withText("Hide Stream")).perform(click());
        activityRule.getScenario().onActivity(activity ->
                assertTrue((activity.getWindow().getAttributes().flags
                        & WindowManager.LayoutParams.FLAG_SECURE) != 0));

        onView(withText("Hide Stream")).perform(click());
        activityRule.getScenario().onActivity(activity ->
                assertFalse((activity.getWindow().getAttributes().flags
                        & WindowManager.LayoutParams.FLAG_SECURE) != 0));
    }

    @Test
    public void allSecondarySectionsHaveDirectNavigation() {
        onView(withText("Speed")).perform(click());
        onView(withText("Enable Speed Mode")).check(matches(isDisplayed()));
        onView(withText("Devices")).perform(click());
        onView(withText("Copy Installation ID")).check(matches(isDisplayed()));
        onView(withText("Data")).perform(click());
        onView(withText("Save Settings Backup")).check(matches(isDisplayed()));
        onView(withText("Premium")).perform(click());
        onView(withText(containsString("Recovered original pricing labels"))).check(matches(isDisplayed()));
        onView(withText("FAQ")).perform(click());
        onView(withText("Google login failed?")).check(matches(isDisplayed()));
    }

    @Test
    public void manualShotLabCanAddAndRemoveObjectBalls() {
        onView(withText("Lines")).perform(click());
        onView(withText("Open Manual Shot Lab")).perform(click());
        onView(withText("Additional Object Balls  •  0 / 8")).check(matches(isDisplayed()));
        onView(withText("Add Ball")).perform(scrollTo(), click());
        onView(withText("Additional Object Balls  •  1 / 8")).check(matches(isDisplayed()));
        onView(withText("Remove Last")).perform(scrollTo(), click());
        onView(withText("Additional Object Balls  •  0 / 8")).check(matches(isDisplayed()));
    }

    @Test
    public void offlineQueuePreviewFiltersByBalanceAndUnlockStatus() {
        onView(withText("AutoQueue")).perform(click());
        onView(withText("Table Choice")).perform(click());
        onView(withText("Highest Table")).perform(scrollTo(), click());
        onView(withContentDescription("Queue preview balance"))
                .perform(scrollTo(), replaceText("1000"), closeSoftKeyboard());
        onView(withContentDescription("Queue preview table data"))
                .perform(scrollTo(), replaceText("London,800,true\nMoscow,1200,true\nTokyo,500,false"), closeSoftKeyboard());
        onView(withText("Preview Table Selection")).perform(scrollTo(), click());
        onView(withContentDescription("Queue preview result"))
                .perform(scrollTo()).check(matches(withText(containsString("London"))));
        onView(withContentDescription("Queue preview result"))
                .check(matches(withText(not(containsString("Moscow")))));
        onView(withContentDescription("Queue preview result"))
                .check(matches(withText(not(containsString("Tokyo")))));
    }

    @Test
    public void offlineQueuePreviewHonorsIndividualRandomTableSelection() {
        onView(withText("AutoQueue")).perform(click());
        onView(withText("Table Choice")).perform(click());
        onView(withText("Random Tables")).perform(scrollTo(), click());
        onView(withContentDescription("Queue preview balance"))
                .perform(scrollTo(), replaceText("1000"), closeSoftKeyboard());
        onView(withContentDescription("Queue preview table data"))
                .perform(scrollTo(), replaceText("London,800,true\\nMoscow,700,true\\nTokyo,500,false"), closeSoftKeyboard());
        onView(withContentDescription("Queue preview selected table names"))
                .perform(scrollTo(), replaceText("Moscow"), closeSoftKeyboard());
        onView(withText("Preview Table Selection")).perform(scrollTo(), click());
        onView(withContentDescription("Queue preview result"))
                .perform(scrollTo()).check(matches(withText(containsString("Moscow"))));
        onView(withContentDescription("Queue preview result"))
                .check(matches(withText(not(containsString("London")))));
        onView(withContentDescription("Queue preview result"))
                .check(matches(withText(not(containsString("Tokyo")))));
    }

    @Test
    public void speedModeIsClearlyMarkedAsNotGameConnected() {
        onView(withText("Speed Mode")).perform(click());
        onView(withText("Enable Speed Mode")).check(matches(isDisplayed()));
        onView(withText(
                "The original Speed Mode communicates with the protected AimLine client engine. " +
                "This switch currently stores a local preference only and does not change game speed."
        )).check(matches(isDisplayed()));
    }
}
