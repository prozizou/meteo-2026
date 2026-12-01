package com.meteo.atlas;

import android.content.Context;
import android.net.ConnectivityManager;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;

/** Opt-in foreground traffic reduction. Does not delay weather alerts. */
public final class AtlasDataSaver {
    public static final String OFF = "off", AUTO = "auto", ON = "on";
    private static final String KEY = "atlas_data_saver";
    private static final long FRESH_MS = 30L * 60L * 1000L;
    private AtlasDataSaver() {}

    public static String mode(Context c) {
        String v = c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE).getString(KEY, OFF);
        return ON.equals(v) || AUTO.equals(v) ? v : OFF;
    }
    public static void setMode(Context c, String v) {
        c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE).edit()
                .putString(KEY, ON.equals(v) || AUTO.equals(v) ? v : OFF).apply();
    }
    public static boolean active(Context c) {
        String v = mode(c);
        if (ON.equals(v)) return true;
        if (!AUTO.equals(v)) return false;
        try {
            ConnectivityManager cm = (ConnectivityManager)c.getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (RuntimeException e) { return false; }
    }
    public static String reusable(Context c, String name, double lat, double lon, boolean known) {
        if (!active(c) || AtlasOffline.disconnected(c)) return "";
        String raw = AtlasOffline.read(c, name, lat, lon);
        if (raw.isEmpty()) return "";
        try {
            JSONObject p = new JSONObject(raw);
            long age = System.currentTimeMillis() - p.optLong("maj", 0);
            if (age < 0 || age >= FRESH_MS) return "";
            // A known GPS fix must be near the saved position. Unknown self uses the
            // last known position, explicitly labelled as such in the screen status.
            if (known && (name == null || name.isEmpty())) {
                float[] distance = new float[1];
                android.location.Location.distanceBetween(lat, lon,
                        p.getDouble("latitude"), p.getDouble("longitude"), distance);
                if (distance[0] > 1000f) return "";
            }
            return raw;
        } catch (Exception e) { return ""; }
    }
    public static String tr(String fr, String en) { return AtlasOffline.tr(fr, en); }
    public static String status(String raw, boolean self) {
        long stamp;
        try { stamp = new JSONObject(raw).getLong("maj"); }
        catch (Exception e) { return AtlasOffline.unavailable(); }
        String date = new SimpleDateFormat("dd/MM/yyyy HH:mm", Langue.locale()).format(new Date(stamp));
        return tr("Économie de données · données enregistrées", "Data Saver · saved weather")
                + (self ? tr(" · dernière position connue", " · last known location") : "")
                + " · " + date + tr(" (heure du téléphone). Actualisez pour les dernières prévisions et alertes.",
                " (device time). Refresh for the latest forecasts and warnings.");
    }
}
