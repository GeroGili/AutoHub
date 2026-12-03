package com.autohub.mobile.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.autohub.mobile.model.User;
import org.json.JSONObject;

import java.util.Locale;

public class SessionManager {
    private static final String PREFS_NAME = "autohub_prefs";
    private static final String KEY_USER = "user_json";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_BASE_URL = "api_base_url";

    public static final String DEFAULT_CLOUD_URL = "https://autohub-4fpi.vercel.app/api";
    public static final String DEFAULT_EMULATOR_URL = "http://10.0.2.2:5000/api";
    public static final String DEFAULT_EMULATOR_8000_URL = "http://10.0.2.2:8000/api";
    public static final String DEFAULT_LOCALHOST_URL = "http://127.0.0.1:5000/api";
    public static final String DEFAULT_LOCALHOST_8000_URL = "http://127.0.0.1:8000/api";

    private final SharedPreferences prefs;

    public SessionManager(Context context) {
        this.prefs = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public void saveSession(User user, String token) {
        SharedPreferences.Editor ed = prefs.edit();
        if (user != null) {
            ed.putString(KEY_USER, user.toJson().toString());
        }
        if (token != null) {
            ed.putString(KEY_TOKEN, token);
        }
        ed.apply();
    }

    public void updateUser(User user) {
        if (user != null) {
            prefs.edit().putString(KEY_USER, user.toJson().toString()).apply();
        }
    }

    public User getUser() {
        String raw = prefs.getString(KEY_USER, null);
        if (raw == null || raw.isEmpty()) return null;
        try {
            return User.fromJson(new JSONObject(raw));
        } catch (Exception e) {
            return null;
        }
    }

    public String getToken() {
        return prefs.getString(KEY_TOKEN, null);
    }

    public void clearSession() {
        prefs.edit().remove(KEY_USER).remove(KEY_TOKEN).apply();
    }

    public static boolean isEmulator() {
        String fp = android.os.Build.FINGERPRINT != null ? android.os.Build.FINGERPRINT.toLowerCase(Locale.ROOT) : "";
        String model = android.os.Build.MODEL != null ? android.os.Build.MODEL.toLowerCase(Locale.ROOT) : "";
        String product = android.os.Build.PRODUCT != null ? android.os.Build.PRODUCT.toLowerCase(Locale.ROOT) : "";
        return fp.contains("generic")
                || fp.contains("emulator")
                || model.contains("emulator")
                || model.contains("android sdk built for")
                || product.contains("sdk")
                || product.contains("emulator");
    }

    public static String defaultLocalUrl() {
        return DEFAULT_CLOUD_URL;
    }

    public String getBaseUrl() {
        String url = prefs.getString(KEY_BASE_URL, DEFAULT_CLOUD_URL);
        String normalized = normalizeBaseUrl(url);
        if (!isEmulator() && normalized.contains("10.0.2.2")) {
            return DEFAULT_CLOUD_URL;
        }
        return normalized;
    }

    public void setBaseUrl(String url) {
        if (url == null || url.trim().isEmpty()) return;
        prefs.edit().putString(KEY_BASE_URL, normalizeBaseUrl(url)).apply();
    }

    public static String normalizeBaseUrl(String raw) {
        if (raw == null || raw.trim().isEmpty()) return DEFAULT_EMULATOR_URL;
        String clean = raw.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        if (clean.endsWith("/health")) {
            clean = clean.substring(0, clean.length() - "/health".length());
        }
        String lower = clean.toLowerCase(Locale.ROOT);
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            boolean isLocal = lower.startsWith("10.")
                    || lower.startsWith("127.")
                    || lower.startsWith("192.168.")
                    || lower.startsWith("172.")
                    || lower.startsWith("localhost");
            clean = (isLocal ? "http://" : "https://") + clean;
        }
        if (!clean.toLowerCase(Locale.ROOT).endsWith("/api")) {
            clean = clean + "/api";
        }
        return clean;
    }
}
