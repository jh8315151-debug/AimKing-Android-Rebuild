package com.recovered.aimking;

import static org.junit.Assert.assertEquals;

import android.view.WindowManager;

import org.junit.Test;

public class AimLineOverlayRulesTest {
    @Test
    public void hideStreamSecuresManualOverlayWindows() {
        assertEquals(WindowManager.LayoutParams.FLAG_SECURE,
                AimLineOverlayService.secureOverlayFlags(true));
        assertEquals(0, AimLineOverlayService.secureOverlayFlags(false));
    }
}
