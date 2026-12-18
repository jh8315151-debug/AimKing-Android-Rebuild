package com.recovered.aimking;

import static androidx.test.espresso.Espresso.onView;
import static androidx.test.espresso.action.ViewActions.click;
import static androidx.test.espresso.action.ViewActions.replaceText;
import static androidx.test.espresso.action.ViewActions.scrollTo;
import static androidx.test.espresso.action.ViewActions.closeSoftKeyboard;
import static androidx.test.espresso.assertion.ViewAssertions.matches;
import static androidx.test.espresso.matcher.ViewMatchers.isDisplayed;
import static androidx.test.espresso.matcher.ViewMatchers.withHint;
import static androidx.test.espresso.matcher.ViewMatchers.withText;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;

import androidx.test.ext.junit.rules.ActivityScenarioRule;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class LocalLicenseFlowUiTest {
    @Rule
    public ActivityScenarioRule<MainActivity> activityRule =
            new ActivityScenarioRule<>(MainActivity.class);

    @Test
    public void ownerCanIssueAndActivateAKeyOnThisInstallation() {
        activityRule.getScenario().onActivity(activity -> {
            activity.getSharedPreferences("aimking_local_licenses", Context.MODE_PRIVATE)
                    .edit().clear().commit();
        });

        onView(withText("Account")).perform(click());
        onView(withHint("Create owner PIN (6–12 digits)"))
                .perform(scrollTo(), replaceText("482916"), closeSoftKeyboard());
        onView(withText("SET OWNER PIN")).perform(scrollTo(), click());

        onView(withHint("Owner PIN (6–12 digits)"))
                .perform(scrollTo(), replaceText("482916"), closeSoftKeyboard());
        onView(withText("GENERATE NEW LICENSE KEY")).perform(scrollTo(), click());

        final String[] issuedKey = new String[1];
        activityRule.getScenario().onActivity(activity -> {
            ClipboardManager clipboard = (ClipboardManager)
                    activity.getSystemService(Context.CLIPBOARD_SERVICE);
            assertNotNull("Generated key should be copied to clipboard", clipboard);
            ClipData clip = clipboard.getPrimaryClip();
            assertNotNull("Clipboard should contain the generated key", clip);
            issuedKey[0] = clip.getItemAt(0).coerceToText(activity).toString();
            assertTrue("Generated key should use the expected grouped format",
                    LocalLicenseManager.isValidKeyFormat(
                            LocalLicenseManager.normalizeKey(issuedKey[0])));
        });

        onView(withHint("License key (XXXXX-XXXXX-XXXXX)"))
                .perform(scrollTo(), replaceText(issuedKey[0]), closeSoftKeyboard());
        onView(withText("ACTIVATE LICENSE")).perform(scrollTo(), click());
        onView(withText("License status: ACTIVE on this installation"))
                .check(matches(isDisplayed()));
    }
}
