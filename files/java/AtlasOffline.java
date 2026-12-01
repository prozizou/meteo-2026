package com.meteo.atlas;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;

/** Bounded local snapshots; never contacts a network or changes alert/widget state. */
public final class AtlasOffline {
    private static final String PREFIX = "atlas_offline_v1_";
    private static final long MAX_AGE = 48L * 60 * 60 * 1000;
    private static final int MAX_PLACES = 20;
    private static final int MAX_TOTAL_CHARS = 2000000;
    private AtlasOffline() {}

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE);
    }
    public static String tr(String fr, String en) {
        return "fr".equals(Langue.locale().getLanguage()) ? fr : en;
    }
    private static String key(String name, double lat, double lon) {
        if (name == null || name.isEmpty()) return PREFIX + "self";
        return PREFIX + String.format(Locale.US, "%.4f_%.4f", lat, lon);
    }
    public static boolean disconnected(Context c) {
        try {
            ConnectivityManager cm = (ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (cm == null) return false;
            Network n = cm.getActiveNetwork();
            if (n == null) return true;
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            return caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
        } catch (RuntimeException e) {
            return false; // unknown: allow normal request and fallback
        }
    }
    private static long timestamp(String raw) {
        try { return new JSONObject(raw).optLong("maj", 0); }
        catch (Exception e) { return 0; }
    }
    private static boolean valid(String raw) {
        long stamp = timestamp(raw);
        long age = System.currentTimeMillis() - stamp;
        if (stamp <= 0 || age < -300000 || age > MAX_AGE) return false;
        try {
            JSONObject m = new JSONObject(raw).getJSONObject("meteo");
            return m.getJSONObject("current").has("time")
                && m.getJSONObject("daily").getJSONArray("time").length() > 0
                && m.getJSONObject("hourly").getJSONArray("time").length() > 0;
        } catch (Exception e) { return false; }
    }
    private static boolean compatible(Context c, String raw) {
        if (!valid(raw)) return false;
        try {
            JSONObject u = new JSONObject(raw).getJSONObject("meteo").getJSONObject("hourly_units");
            String t = u.optString("temperature_2m");
            String w = u.optString("wind_speed_10m");
            String expectedT = "f".equals(Reglages.temp(c)) ? "°F" : "°C";
            String v = Reglages.vent(c);
            String expectedW = "ms".equals(v) ? "m/s" : "mph".equals(v) ? "mph" : "kn".equals(v) ? "kn" : "km/h";
            return expectedT.equals(t) && (expectedW.equals(w) || ("kn".equals(expectedW) && "knots".equals(w)));
        } catch (Exception e) { return false; }
    }
    /** Migrate only the previous matching snapshot, not another city's weather. */
    public static String read(Context c, String name, double lat, double lon) {
        SharedPreferences p = prefs(c);
        String k = key(name, lat, lon);
        String raw = p.getString(k, "");
        if (compatible(c, raw)) return raw;
        String legacy = p.getString("derniere_meteo", "");
        if (!compatible(c, legacy)) return "";
        try {
            JSONObject j = new JSONObject(legacy);
            String source = j.optString("source");
            boolean self = "GPS".equals(source) || "IP".equals(source);
            boolean match = (name == null || name.isEmpty()) ? self : "PERSO".equals(source)
                && k.equals(key(name, j.getDouble("latitude"), j.getDouble("longitude")));
            if (match) {
                save(c, name, lat, lon, legacy);
                return legacy;
            }
        } catch (Exception ignored) {}
        return "";
    }
    public static void save(Context c, String name, double lat, double lon, String raw) {
        if (!valid(raw) || raw.length() > 512000) return;
        SharedPreferences p = prefs(c);
        String target = key(name, lat, lon);
        SharedPreferences.Editor edit = p.edit();
        ArrayList<String> keys = new ArrayList<>();
        Map<String, Long> stamps = new HashMap<>();
        int total = raw.length();
        Map<String, ?> entries = p.getAll();
        for (Map.Entry<String, ?> entry : entries.entrySet()) {
            String k = entry.getKey();
            if (!k.startsWith(PREFIX) || k.equals(target)) continue;
            Object value = entry.getValue();
            if (!(value instanceof String) || !valid((String)value)) edit.remove(k);
            else {
                String snapshot = (String)value;
                keys.add(k);
                stamps.put(k, timestamp(snapshot));
                total += snapshot.length();
            }
        }
        Collections.sort(keys, (a,b) -> Long.compare(stamps.get(a), stamps.get(b)));
        while (keys.size() >= MAX_PLACES || total > MAX_TOTAL_CHARS) {
            String oldest = keys.remove(0);
            total -= ((String)entries.get(oldest)).length();
            edit.remove(oldest);
        }
        edit.putString(target, raw).apply();
    }
    public static void remove(Context c, String name, double lat, double lon) {
        SharedPreferences p = prefs(c);
        String k = key(name, lat, lon);
        SharedPreferences.Editor edit = p.edit().remove(k);
        try {
            JSONObject old = new JSONObject(p.getString("derniere_meteo", ""));
            if ("PERSO".equals(old.optString("source")) &&
                    k.equals(key(name, old.getDouble("latitude"), old.getDouble("longitude"))))
                edit.remove("derniere_meteo");
        } catch (Exception ignored) {}
        edit.apply();
    }
    public static String status(String raw, boolean self) {
        long stamp = timestamp(raw);
        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Langue.locale()).format(new Date(stamp));
        String prefix = tr("Données enregistrées", "Saved snapshot");
        if (self) prefix += tr(" · dernière position connue", " · last known location");
        return prefix + " · " + date + tr(" (heure du téléphone) · radar et alertes en direct indisponibles",
                " (device time) · live radar and warnings unavailable");
    }
    public static String unavailable() {
        return tr("Aucune météo enregistrée compatible pour ce lieu. Connectez-vous pour la télécharger.",
                "No compatible saved weather for this location. Connect to download it.");
    }
}
