package com.meteo.atlas;

import android.content.Context;
import android.graphics.Typeface;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Local, deterministic forecast summary. No additional network calls. */
public final class AtlasIntelligence {
    private static final String TAG = "atlas_intelligence_card";
    private static final long HOUR = 3600000L;
    private AtlasIntelligence() {}

    private static String tr(String fr, String en) {
        return "fr".equals(Langue.locale().getLanguage()) ? fr : en;
    }
    private static double number(JSONArray a, int i) {
        return a == null || a.isNull(i) ? Double.NaN : a.optDouble(i, Double.NaN);
    }
    private static boolean finite(double v) {
        return !Double.isNaN(v) && !Double.isInfinite(v);
    }
    private static double celsius(double value, String unit) {
        if ("°C".equals(unit)) return value;
        if ("°F".equals(unit)) return (value - 32) * 5 / 9;
        return Double.NaN;
    }
    private static double kmh(double value, String unit) {
        if ("km/h".equals(unit)) return value;
        if ("m/s".equals(unit)) return value * 3.6;
        if ("mph".equals(unit)) return value * 1.609344;
        if ("kn".equals(unit) || "knots".equals(unit)) return value * 1.852;
        return Double.NaN;
    }
    private static SimpleDateFormat clock(String pattern) {
        SimpleDateFormat f = new SimpleDateFormat(pattern, Locale.US);
        f.setTimeZone(TimeZone.getTimeZone("UTC"));
        f.setLenient(false);
        return f;
    }
    private static long time(SimpleDateFormat f, JSONArray times, int i) throws Exception {
        return f.parse(times.getString(i)).getTime();
    }

    /** Called after weather data is rendered; replaces the previous card. */
    public static void render(Context c, View anchor, String payload) {
        if (!(anchor.getParent() instanceof LinearLayout)) return;
        LinearLayout parent = (LinearLayout) anchor.getParent();
        View previous = parent.findViewWithTag(TAG);
        if (previous != null && previous.getParent() == parent) parent.removeView(previous);
        float dp = c.getResources().getDisplayMetrics().density;
        LinearLayout card = new LinearLayout(c);
        card.setTag(TAG);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = Math.round(18 * dp);
        card.setPadding(pad, pad, pad, pad);
        Theme.carte(card, dp, 24);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        p.setMargins(0, Math.round(12 * dp), 0, Math.round(12 * dp));
        add(card, "✦ Atlas Intelligence", 20, true, Theme.texte);
        add(card, tr("Analyse locale • prochaines 24 h", "Local analysis • next 24 h"), 12, false, Theme.texte2);
        try {
            JSONObject packet = new JSONObject(payload);
            long stamp = packet.optLong("maj", 0);
            long age = System.currentTimeMillis() - stamp;
            if (stamp <= 0 || age < -300000L || age > 3 * HOUR) {
                add(card, tr("Données anciennes ou indisponibles. Actualisez pour obtenir une nouvelle analyse.",
                        "Old or unavailable data. Refresh for a new analysis."), 15, false, Theme.texte);
            } else {
                analyze(card, packet, Math.max(0, age));
            }
        } catch (Exception ignored) {
            add(card, tr("Analyse indisponible pour ces données.", "Analysis unavailable for these data."),
                    15, false, Theme.texte);
        }
        add(card, tr("Estimations indicatives, pas des alertes officielles.",
                "Indicative estimates, not official warnings."), 12, false, Theme.texte2);
        parent.addView(card, parent.indexOfChild(anchor) + 1, p);
    }

    private static void analyze(LinearLayout card, JSONObject packet, long age) throws Exception {
        JSONObject weather = packet.getJSONObject("meteo");
        JSONObject h = weather.getJSONObject("hourly");
        JSONObject units = weather.getJSONObject("hourly_units");
        JSONArray times = h.getJSONArray("time");
        JSONArray temps = h.optJSONArray("temperature_2m");
        JSONArray rains = h.optJSONArray("precipitation_probability");
        JSONArray winds = h.optJSONArray("wind_speed_10m");
        JSONArray gusts = h.optJSONArray("wind_gusts_10m");
        JSONArray codes = h.optJSONArray("weather_code");
        JSONArray daylight = h.optJSONArray("is_day");
        SimpleDateFormat parser = clock("yyyy-MM-dd'T'HH:mm");
        SimpleDateFormat display = clock("dd/MM HH:mm");
        long reference = parser.parse(weather.getJSONObject("current").getString("time")).getTime() + age;
        long end = reference + 24 * HOUR;
        double min = Double.POSITIVE_INFINITY, max = Double.NEGATIVE_INFINITY;
        double rain = Double.NEGATIVE_INFINITY, gust = Double.NEGATIVE_INFINITY;
        boolean thunder = false;
        int count = 0, run = 0, best = 0;
        long start = 0, bestStart = 0, previous = Long.MIN_VALUE;
        for (int i = 0; i < times.length(); i++) {
            long t = time(parser, times, i);
            if (t < reference || t >= end) continue;
            count++;
            double temp = number(temps, i);
            double tc = celsius(temp, units.optString("temperature_2m"));
            double rp = number(rains, i);
            double w = kmh(number(winds, i), units.optString("wind_speed_10m"));
            double g = kmh(number(gusts, i), units.optString("wind_gusts_10m"));
            double code = number(codes, i);
            if (finite(tc)) { min = Math.min(min, temp); max = Math.max(max, temp); }
            if (finite(rp) && rp >= 0 && rp <= 100) rain = Math.max(rain, rp);
            if (finite(g) && g >= 0) gust = Math.max(gust, g);
            thunder |= code >= 95 && code <= 99;
            boolean ok = number(daylight, i) == 1 && tc >= 15 && tc <= 32
                    && rp >= 0 && rp <= 20 && w >= 0 && w <= 30 && g >= 0 && g <= 45
                    && code >= 0 && code <= 3;
            if (t != previous + HOUR) run = 0;
            if (ok) {
                if (run == 0) start = t;
                run++;
                if (run > best) { best = run; bestStart = start; }
            } else run = 0;
            previous = t;
        }
        if (count == 0) {
            add(card, tr("Aucune prévision horaire disponible.", "No hourly forecast available."), 15, false, Theme.texte);
            return;
        }
        if (count < 24) add(card, tr("Prévisions partielles : ", "Partial forecast: ") + count + " h", 13, false, Theme.texte2);
        if (finite(min) && finite(max)) {
            String u = units.optString("temperature_2m");
            add(card, tr("Températures prévues : ", "Forecast temperatures: ")
                    + Math.round(min) + " – " + Math.round(max) + " " + u, 16, true, Theme.texte);
        }
        if (finite(rain)) add(card, tr("Probabilité horaire maximale de précipitations : ",
                "Highest hourly precipitation probability: ") + Math.round(rain) + " %", 14, false, Theme.texte);
        if (finite(gust)) add(card, tr("Rafales maximales prévues : ", "Maximum forecast gusts: ")
                + Math.round(gust) + " km/h", 14, false, Theme.texte);
        if (thunder) add(card, tr("Vigilance : orages prévus par le modèle.",
                "Caution: thunderstorms forecast by the model."), 15, true, Theme.texte);
        if (best >= 2) {
            add(card, tr("Créneau météo potentiellement favorable", "Potentially favorable weather window"), 15, true, Theme.texte);
            add(card, display.format(new Date(bestStart)) + " – " + display.format(new Date(bestStart + (best - 1) * HOUR)),
                    16, true, Theme.texte);
            add(card, tr("Heures locales prévues : temps doux, peu de pluie et vent modéré. Vérifiez aussi les UV, la qualité de l’air et les alertes.",
                    "Forecast local hours: mild temperatures, low rain probability and moderate wind. Also check UV, air quality and warnings."),
                    13, false, Theme.texte2);
        } else {
            add(card, tr("Aucun créneau favorable d’au moins deux heures consécutives identifié.",
                    "No favorable window of at least two consecutive hours identified."), 14, false, Theme.texte);
        }
    }

    private static void add(LinearLayout card, String text, float sp, boolean bold, int color) {
        TextView v = new TextView(card.getContext());
        v.setText(text);
        v.setTextSize(sp);
        v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setPadding(0, 0, 0, Math.round(9 * card.getResources().getDisplayMetrics().density));
        card.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }
}
