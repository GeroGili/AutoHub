package com.autohub.mobile.data;

import android.content.Context;
import android.content.SharedPreferences;
import com.autohub.mobile.model.User;
import org.json.JSONObject;

public class SessionManager {
    private static final String PREFS_NAME = "autohub_prefs";
    private static final String KEY_USER = "user_json";
    private static final String KEY_TOKEN = "auth_token";
    private static final String KEY_BASE_URL = "api_base_url";

    public static final String DEFAULT_EMULATOR_URL = "http://10.0.2.2:5000/api";
    public static final String DEFAULT_LOCALHOST_URL = "http://127.0.0.1:5000/api";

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

    public String getBaseUrl() {
        String url = prefs.getString(KEY_BASE_URL, DEFAULT_EMULATOR_URL);
        if (url == null || url.trim().isEmpty()) return DEFAULT_EMULATOR_URL;
        url = url.trim();
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    public void setBaseUrl(String url) {
        if (url == null) return;
        String clean = url.trim();
        while (clean.endsWith("/")) {
            clean = clean.substring(0, clean.length() - 1);
        }
        prefs.edit().putString(KEY_BASE_URL, clean).apply();
    }
}
