package com.recovered.aimking;

import org.junit.Test;

import static org.junit.Assert.*;

public class LocalLicenseManagerTest {
    @Test public void normalizesKeyInput() {
        assertEquals("ABCDE2345FGHJKL",
                LocalLicenseManager.normalizeKey("abcde-2345-fghjkl"));
    }

    @Test public void acceptsOnlyExpectedKeyAlphabetAndLength() {
        assertTrue(LocalLicenseManager.isValidKeyFormat("ABCDE2345FGHJKL"));
        assertFalse(LocalLicenseManager.isValidKeyFormat("ABCDE-2345-FGHJKL"));
        assertFalse(LocalLicenseManager.isValidKeyFormat("ABCDE2345FGHJK0"));
        assertFalse(LocalLicenseManager.isValidKeyFormat("SHORT"));
    }

    @Test public void ownerPinMustBeSixToTwelveDigits() {
        assertTrue(LocalLicenseManager.isValidOwnerPin("123456"));
        assertTrue(LocalLicenseManager.isValidOwnerPin("123456789012"));
        assertFalse(LocalLicenseManager.isValidOwnerPin("12345"));
        assertFalse(LocalLicenseManager.isValidOwnerPin("1234567890123"));
        assertFalse(LocalLicenseManager.isValidOwnerPin("12ab56"));
    }
}