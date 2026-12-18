package com.recovered.aimking;

import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/** Minimal public-key Supabase RPC client. Never embed a service-role key here. */
final class SupabaseLicenseClient {
    private SupabaseLicenseClient() {}
    static JSONObject activate(String licenseKey, String deviceId) throws Exception {
        JSONObject body = new JSONObject(); body.put("p_license_key", licenseKey); body.put("p_device_id", deviceId);
        return call("aimking_activate_license", body);
    }
    static JSONObject check(String deviceId) throws Exception {
        JSONObject body = new JSONObject(); body.put("p_device_id", deviceId);
        return call("aimking_check_license", body);
    }
    private static JSONObject call(String function, JSONObject body) throws Exception {
        String base = BuildConfig.SUPABASE_URL == null ? "" : BuildConfig.SUPABASE_URL.trim();
        String key = BuildConfig.SUPABASE_ANON_KEY == null ? "" : BuildConfig.SUPABASE_ANON_KEY.trim();
        if (base.isEmpty() || key.isEmpty()) throw new IllegalStateException("Supabase configuration missing");
        while (base.endsWith("/")) base = base.substring(0, base.length() - 1);
        HttpURLConnection connection = (HttpURLConnection) new URL(base + "/rest/v1/rpc/" + function).openConnection();
        connection.setRequestMethod("POST"); connection.setConnectTimeout(12000); connection.setReadTimeout(12000); connection.setDoOutput(true);
        connection.setRequestProperty("Content-Type", "application/json"); connection.setRequestProperty("Accept", "application/json");
        connection.setRequestProperty("apikey", key); connection.setRequestProperty("Authorization", "Bearer " + key);
        byte[] payload = body.toString().getBytes(StandardCharsets.UTF_8); connection.setFixedLengthStreamingMode(payload.length);
        try {
            try (OutputStream output = connection.getOutputStream()) { output.write(payload); }
            int status = connection.getResponseCode();
            InputStream stream = status >= 200 && status < 300 ? connection.getInputStream() : connection.getErrorStream();
            if (stream == null) throw new IllegalStateException("Licensing server HTTP " + status);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (InputStream input = stream) { byte[] buffer = new byte[2048]; int count; while ((count = input.read(buffer)) != -1) bytes.write(buffer, 0, count); }
            if (status < 200 || status >= 300) throw new IllegalStateException("Licensing server HTTP " + status);
            return new JSONObject(new String(bytes.toByteArray(), StandardCharsets.UTF_8));
        } finally { connection.disconnect(); }
    }
}