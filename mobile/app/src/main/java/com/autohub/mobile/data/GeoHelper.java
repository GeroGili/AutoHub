package com.autohub.mobile.data;

import android.content.Context;
import android.location.Address;
import android.location.Geocoder;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Executors;

/**
 * Resolves postal addresses or coverage zones to coordinates using Mapbox with Android Geocoder fallback.
 */
public class GeoHelper {
    private static final String MAPBOX_TOKEN =
            "pk.eyJ1IjoiZ2Vyb2dpbGliZXJ0aSIsImEiOiJjbXgweHJlbDQwMGpwMnpvcXA1YTZpZXp2In0.Zmi6nwaJTPdv5fSceXGPPw";

    public interface GeocodeCallback {
        void onResult(@Nullable Double lat, @Nullable Double lng);
    }

    public static void geocodeAddress(Context context, String query, GeocodeCallback cb) {
        Context appCtx = context != null ? context.getApplicationContext() : null;
        Executors.newSingleThreadExecutor().execute(() -> {
            Double lat = null;
            Double lng = null;
            try {
                String encoded = URLEncoder.encode(query, StandardCharsets.UTF_8.name());
                String urlStr = "https://api.mapbox.com/geocoding/v5/mapbox.places/" + encoded
                        + ".json?country=ar&limit=1&access_token=" + MAPBOX_TOKEN;
                HttpURLConnection conn = (HttpURLConnection) new URL(urlStr).openConnection();
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);
                if (conn.getResponseCode() == 200) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();
                    JSONObject obj = new JSONObject(sb.toString());
                    JSONArray features = obj.optJSONArray("features");
                    if (features != null && features.length() > 0) {
                        JSONArray center = features.getJSONObject(0).optJSONArray("center");
                        if (center != null && center.length() >= 2) {
                            lng = center.getDouble(0);
                            lat = center.getDouble(1);
                        }
                    }
                }
                conn.disconnect();
            } catch (Exception ignored) {}

            if ((lat == null || lng == null) && appCtx != null) {
                try {
                    Geocoder geocoder = new Geocoder(appCtx, new Locale("es", "AR"));
                    List<Address> list = geocoder.getFromLocationName(query + ", Argentina", 1);
                    if (list != null && !list.isEmpty()) {
                        lat = list.get(0).getLatitude();
                        lng = list.get(0).getLongitude();
                    }
                } catch (Exception ignored) {}
            }

            Double fLat = lat;
            Double fLng = lng;
            new Handler(Looper.getMainLooper()).post(() -> cb.onResult(fLat, fLng));
        });
    }
}
