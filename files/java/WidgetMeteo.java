package com.meteo.atlas;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Météo Atlas — widget de l'écran d'accueil (4×2).
 * Ressources : layout/widget_meteo.xml, xml/widget_meteo_info.xml, drawable/widget_fond.xml.
 * Mis à jour par l'app à chaque chargement et en arrière-plan toutes les 30 min (AlerteReceiver).
 */
public class WidgetMeteo extends AppWidgetProvider {

    private static final int HEURES = 5;

    @Override
    public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        dessiner(c);
        Alertes.planifier(c.getApplicationContext());
    }

    @Override
    public void onEnabled(Context c) {
        Alertes.planifier(c.getApplicationContext());
    }

    @Override
    public void onDisabled(Context c) {
        if (!Alertes.auMoinsUne(c)) Alertes.annuler(c.getApplicationContext());
    }

    public static boolean present(Context c) {
        try {
            int[] ids = AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, WidgetMeteo.class));
            return ids != null && ids.length > 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static int id(Context c, String nom, String type) {
        return c.getResources().getIdentifier(nom, type, c.getPackageName());
    }

    public static void dessiner(Context c) {
        try {
            Langue.init(c);
            AppWidgetManager m = AppWidgetManager.getInstance(c);
            int[] ids = m.getAppWidgetIds(new ComponentName(c, WidgetMeteo.class));
            if (ids == null || ids.length == 0) return;
            int layout = id(c, "widget_meteo", "layout");
            if (layout == 0) return;
            RemoteViews v = new RemoteViews(c.getPackageName(), layout);
            float dp = c.getResources().getDisplayMetrics().density;

            // Toucher le widget ouvre l'app
            Intent ouvrir = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
            if (ouvrir != null) {
                int flags = PendingIntent.FLAG_UPDATE_CURRENT;
                if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
                v.setOnClickPendingIntent(id(c, "w_racine", "id"), PendingIntent.getActivity(c, 7, ouvrir, flags | PendingIntent.FLAG_IMMUTABLE));
            }

            SharedPreferences pr = c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE);
            String json = pr.getString("widget_meteo", pr.getString("derniere_meteo", ""));
            if (json.isEmpty()) {
                v.setTextViewText(id(c, "w_ville", "id"), "Météo Atlas");
                v.setTextViewText(id(c, "w_temp", "id"), "--°");
                v.setTextViewText(id(c, "w_desc", "id"), Langue.t("widget_ouvrir"));
                v.setViewVisibility(id(c, "w_heures", "id"), View.GONE);
                m.updateAppWidget(ids, v);
                return;
            }
            JSONObject paquet = new JSONObject(json);
            JSONObject meteo = paquet.getJSONObject("meteo");
            JSONObject actuel = meteo.getJSONObject("current");
            JSONObject jours = meteo.getJSONObject("daily");
            JSONObject h = meteo.getJSONObject("hourly");
            int code = actuel.optInt("weather_code", 0);
            boolean jour = actuel.optInt("is_day", 1) == 1;

            v.setTextViewText(id(c, "w_ville", "id"), "📍 " + paquet.optString("ville", ""));
            v.setTextViewText(id(c, "w_temp", "id"), Langue.chiffres(Math.round(actuel.optDouble("temperature_2m", 0)) + "°"));
            v.setTextViewText(id(c, "w_desc", "id"), Langue.meteo(code) + "\n" + Langue.f("max_min",
                    Math.round(jours.getJSONArray("temperature_2m_max").optDouble(0, 0)),
                    Math.round(jours.getJSONArray("temperature_2m_min").optDouble(0, 0))));
            v.setImageViewBitmap(id(c, "w_icone", "id"), IconeMeteo.image(c, code, jour, (int) (64 * dp)));

            // Prochaines heures
            JSONArray temps = h.getJSONArray("time");
            String heureActuelle = actuel.optString("time", "");
            if (heureActuelle.length() > 13) heureActuelle = heureActuelle.substring(0, 13);
            int depart = 0;
            for (int i = 0; i < temps.length(); i++) {
                if (temps.getString(i).startsWith(heureActuelle)) {
                    depart = i;
                    break;
                }
            }
            JSONArray hTemp = h.getJSONArray("temperature_2m");
            JSONArray hCode = h.getJSONArray("weather_code");
            JSONArray hJour = h.getJSONArray("is_day");
            v.setViewVisibility(id(c, "w_heures", "id"), View.VISIBLE);
            for (int k = 0; k < HEURES; k++) {
                int i = depart + 1 + k;
                if (i >= temps.length()) break;
                String t = temps.getString(i);
                v.setTextViewText(id(c, "w_h" + k, "id"), Langue.chiffres(t.length() >= 16 ? t.substring(11, 16) : t));
                v.setImageViewBitmap(id(c, "w_i" + k, "id"), IconeMeteo.image(c, hCode.optInt(i, 0), hJour.optInt(i, 1) == 1, (int) (28 * dp)));
                v.setTextViewText(id(c, "w_t" + k, "id"), Langue.chiffres(Math.round(hTemp.optDouble(i, 0)) + "°"));
            }
            m.updateAppWidget(ids, v);
        } catch (Exception e) {
            // données illisibles : le widget garde son dernier affichage
        }
    }
}
