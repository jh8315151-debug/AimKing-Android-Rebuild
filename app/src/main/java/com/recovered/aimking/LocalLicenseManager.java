package com.recovered.aimking;

import android.content.SharedPreferences;

import org.json.JSONArray;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Local-only replacement licensing for this reconstruction.
 *
 * Keys are issued and redeemed on the same installation. This is not a
 * tamper-resistant or remotely administered licensing service.
 */
final class LocalLicenseManager {
    private static final String SALT = "owner_pin_salt";
    private static final String PIN_HASH = "owner_pin_hash";
    private static final String ISSUED = "issued_key_hashes";
    private static final String ACTIVE = "active_key_hash";
    private static final String ACTIVE_FLAG = "license_active";
    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int PIN_ROUNDS = 12000;

    private final SharedPreferences preferences;

    LocalLicenseManager(SharedPreferences preferences) {
        this.preferences = preferences;
    }

    boolean hasOwnerPin() {
        return preferences.contains(PIN_HASH) && preferences.contains(SALT);
    }

    boolean setOwnerPin(String pin) {
        if (!isValidOwnerPin(pin) || hasOwnerPin()) return false;
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        String saltHex = toHex(salt);
        String hash = derivePinHash(pin, salt);
        preferences.edit().putString(SALT, saltHex).putString(PIN_HASH, hash).apply();
        return true;
    }

    boolean verifyOwnerPin(String pin) {
        if (!hasOwnerPin() || pin == null) return false;
        byte[] salt = fromHex(preferences.getString(SALT, ""));
        if (salt == null) return false;
        String expected = preferences.getString(PIN_HASH, "");
        return constantTimeEquals(expected, derivePinHash(pin, salt));
    }

    String issueLicense(String ownerPin) {
        if (!verifyOwnerPin(ownerPin)) return null;
        byte[] random = new byte[10];
        RANDOM.nextBytes(random);
        StringBuilder compact = new StringBuilder(15);
        for (int i = 0; i < 15; i++) {
            int value = random[i % random.length] & 0xff;
            compact.append(ALPHABET.charAt(value % ALPHABET.length()));
        }
        String key = compact.substring(0, 5) + "-" + compact.substring(5, 10)
                + "-" + compact.substring(10, 15);
        JSONArray issued = readIssued();
        issued.put(hashKey(key));
        preferences.edit().putString(ISSUED, issued.toString()).apply();
        return key;
    }

    boolean activateLicense(String suppliedKey) {
        String normalized = normalizeKey(suppliedKey);
        if (!isValidKeyFormat(normalized)) return false;
        String candidateHash = hashKey(normalized);
        JSONArray issued = readIssued();
        boolean found = false;
        for (int i = 0; i < issued.length(); i++) {
            if (constantTimeEquals(candidateHash, issued.optString(i))) {
                found = true;
                break;
            }
        }
        if (!found) return false;
        preferences.edit().putBoolean(ACTIVE_FLAG, true)
                .putString(ACTIVE, candidateHash).apply();
        return true;
    }

    boolean isActivated() {
        if (!preferences.getBoolean(ACTIVE_FLAG, false)) return false;
        String activeHash = preferences.getString(ACTIVE, "");
        JSONArray issued = readIssued();
        for (int i = 0; i < issued.length(); i++) {
            if (constantTimeEquals(activeHash, issued.optString(i))) return true;
        }
        return false;
    }

    int issuedCount() {
        return readIssued().length();
    }

    static String normalizeKey(String value) {
        if (value == null) return "";
        return value.replace("-", "").replace(" ", "")
                .trim().toUpperCase(Locale.US);
    }

    static boolean isValidKeyFormat(String normalized) {
        if (normalized == null || normalized.length() != 15) return false;
        for (int i = 0; i < normalized.length(); i++) {
            if (ALPHABET.indexOf(normalized.charAt(i)) < 0) return false;
        }
        return true;
    }

    static boolean isValidOwnerPin(String pin) {
        if (pin == null || pin.length() < 6 || pin.length() > 12) return false;
        for (int i = 0; i < pin.length(); i++) {
            if (!Character.isDigit(pin.charAt(i))) return false;
        }
        return true;
    }

    private JSONArray readIssued() {
        try {
            return new JSONArray(preferences.getString(ISSUED, "[]"));
        } catch (Exception ignored) {
            return new JSONArray();
        }
    }

    private static String derivePinHash(String pin, byte[] salt) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] result = pin.getBytes(StandardCharsets.UTF_8);
            for (int round = 0; round < PIN_ROUNDS; round++) {
                digest.update(salt);
                result = digest.digest(result);
            }
            return toHex(result);
        } catch (Exception error) {
            throw new IllegalStateException("Secure PIN hashing is unavailable", error);
        }
    }

    private static String hashKey(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(normalizeKey(key).getBytes(StandardCharsets.UTF_8));
            return toHex(digest);
        } catch (Exception error) {
            throw new IllegalStateException("Secure key hashing is unavailable", error);
        }
    }

    private static String toHex(byte[] bytes) {
        StringBuilder result = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) result.append(String.format(Locale.US, "%02x", value & 0xff));
        return result.toString();
    }

    private static byte[] fromHex(String value) {
        if (value == null || value.length() == 0 || value.length() % 2 != 0) return null;
        byte[] result = new byte[value.length() / 2];
        try {
            for (int i = 0; i < result.length; i++) {
                result[i] = (byte) Integer.parseInt(value.substring(i * 2, i * 2 + 2), 16);
            }
            return result;
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private static boolean constantTimeEquals(String left, String right) {
        if (left == null || right == null) return false;
        return MessageDigest.isEqual(left.getBytes(StandardCharsets.UTF_8),
                right.getBytes(StandardCharsets.UTF_8));
    }
}