package com.meteo.atlas;

import android.app.AlarmManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Build;
import android.os.SystemClock;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Locale;

/**
 * Météo Atlas — alertes météo (pluie imminente, orage, chaleur, vent, poussière)
 * calculées dans l'app (bandeau) et en arrière-plan toutes les 30 min (notifications).
 */
public final class Alertes {

    public static final String PREFS = "meteo_atlas";
    public static final String[] TYPES = {"pluie", "orage", "chaleur", "vent", "poussiere"};
    public static final String CANAL = "alertes_meteo";
    public static final String ACTION = "com.meteo.atlas.VERIFIER_ALERTES";

    /** Seuils (modifiables ici). */
    public static int SEUIL_CHALEUR = 40;       // °C (max du jour)
    public static int SEUIL_CHALEUR_FORTE = 43; // °C -> alerte rouge
    public static int SEUIL_RAFALES = 60;       // km/h
    public static int SEUIL_POUSSIERE = 150;    // µg/m³
    public static int SEUIL_AQI = 151;          // indice US

    public static class Alerte {
        public String type, titre, texte, cle;
        public int niveau; // 1 = vigilance (orange), 2 = danger (rouge)
    }

    private Alertes() {
    }

    // ------------------------------------------------------------------ URLs partagées app / arrière-plan
    public static String urlMeteo(Context c, double lat, double lon) {
        return String.format(Locale.US, "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f"
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,precipitation,weather_code,cloud_cover,pressure_msl,wind_speed_10m,wind_direction_10m,wind_gusts_10m"
                + "&minutely_15=precipitation&forecast_minutely_15=12"
                + "&hourly=temperature_2m,precipitation_probability,weather_code,is_day,wind_speed_10m,wind_gusts_10m"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,sunrise,sunset,uv_index_max,precipitation_probability_max,"
                + "precipitation_sum,wind_speed_10m_max,wind_gusts_10m_max,wind_direction_10m_dominant"
                + "&timezone=auto&forecast_days=16", lat, lon) + Reglages.parametresUrl(c);
    }

    public static String urlAir(double lat, double lon) {
        return String.format(Locale.US, "https://air-quality-api.open-meteo.com/v1/air-quality?latitude=%.4f&longitude=%.4f"
                + "&current=us_aqi,pm10,pm2_5,dust&hourly=dust&timezone=auto&forecast_days=2", lat, lon);
    }

    public static String get(String adresse) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(adresse).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setRequestProperty("User-Agent", "MeteoAtlas/1.0 (Android)");
        c.setRequestProperty("Accept", "application/json");
        try {
            int code = c.getResponseCode();
            InputStream flux = code >= 400 ? c.getErrorStream() : c.getInputStream();
            if (flux == null) throw new Exception("HTTP " + code);
            BufferedReader l = new BufferedReader(new InputStreamReader(flux, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String ligne;
            while ((ligne = l.readLine()) != null) sb.append(ligne);
            l.close();
            if (code >= 400) throw new Exception("HTTP " + code);
            return sb.toString();
        } finally {
            c.disconnect();
        }
    }

    // ------------------------------------------------------------------ Préférences
    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean actif(Context c, String type) {
        return prefs(c).getBoolean("alerte_" + type, true);
    }

    public static void activer(Context c, String type, boolean v) {
        prefs(c).edit().putBoolean("alerte_" + type, v).apply();
    }

    public static boolean auMoinsUne(Context c) {
        for (String t : TYPES) if (actif(c, t)) return true;
        return false;
    }

    /** Lieu surveillé en arrière-plan = dernier lieu affiché dans l'app. */
    public static void memoriserPosition(Context c, double lat, double lon, String ville) {
        prefs(c).edit().putString("alerte_lat", String.valueOf(lat)).putString("alerte_lon", String.valueOf(lon))
                .putString("alerte_ville", ville).apply();
    }

    // ------------------------------------------------------------------ Calcul des alertes
    public static ArrayList<Alerte> calculer(Context c, JSONObject paquet) {
        Langue.init(c);
        ArrayList<Alerte> liste = new ArrayList<>();
        try {
            JSONObject meteo = paquet.getJSONObject("meteo");
            JSONObject actuel = meteo.getJSONObject("current");
            String ville = paquet.optString("ville", "");
            String maintenant = actuel.optString("time", "");
            String date = maintenant.length() >= 10 ? maintenant.substring(0, 10) : "";
            JSONObject h = meteo.optJSONObject("hourly");
            int iHeure = 0;
            if (h != null) {
                JSONArray ht = h.getJSONArray("time");
                String hh = maintenant.length() >= 13 ? maintenant.substring(0, 13) : maintenant;
                for (int i = 0; i < ht.length(); i++) {
                    if (ht.getString(i).startsWith(hh)) {
                        iHeure = i;
                        break;
                    }
                }
            }

            // 1) Pluie imminente (prochaines 2 h, pas de 15 min)
            JSONObject m15 = meteo.optJSONObject("minutely_15");
            if (actif(c, "pluie") && m15 != null) {
                JSONArray tt = m15.getJSONArray("time");
                JSONArray pr = m15.getJSONArray("precipitation");
                int i0 = 0;
                for (int i = 0; i < tt.length(); i++) {
                    if (tt.getString(i).compareTo(maintenant) <= 0) i0 = i;
                }
                if (pr.optDouble(i0, 0) < 0.1) {
                    for (int j = i0 + 1; j < Math.min(i0 + 9, tt.length()); j++) {
                        if (pr.optDouble(j, 0) >= 0.2) {
                            String heure = heure(tt.getString(j));
                            liste.add(creer("pluie", 1, Langue.t("alerte_pluie_titre"),
                                    Langue.f("alerte_pluie_texte", heure, ville), "pluie_" + tt.getString(j).substring(0, 13)));
                            break;
                        }
                    }
                }
            }

            // 2) Orage dans les 3 prochaines heures
            if (actif(c, "orage") && h != null) {
                JSONArray codes = h.getJSONArray("weather_code");
                JSONArray ht = h.getJSONArray("time");
                for (int i = iHeure; i < Math.min(iHeure + 4, codes.length()); i++) {
                    if (codes.optInt(i, 0) >= 95) {
                        liste.add(creer("orage", 2, Langue.t("alerte_orage_titre"),
                                Langue.f("alerte_orage_texte", heure(ht.getString(i)), ville), "orage_" + ht.getString(i).substring(0, 13)));
                        break;
                    }
                }
            }

            // 3) Forte chaleur aujourd'hui
            JSONObject jours = meteo.optJSONObject("daily");
            if (actif(c, "chaleur") && jours != null) {
                double brut = jours.getJSONArray("temperature_2m_max").optDouble(0, 0);
                long max = Math.round(brut);
                double maxC = Reglages.enCelsius(c, brut);
                if (maxC >= SEUIL_CHALEUR) {
                    liste.add(creer("chaleur", maxC >= SEUIL_CHALEUR_FORTE ? 2 : 1, Langue.t("alerte_chaleur_titre"),
                            Langue.f("alerte_chaleur_texte", max, ville), "chaleur_" + date));
                }
            }

            // 4) Rafales fortes dans les 6 prochaines heures
            if (actif(c, "vent") && h != null && h.has("wind_gusts_10m")) {
                JSONArray raf = h.getJSONArray("wind_gusts_10m");
                JSONArray ht = h.getJSONArray("time");
                int iMax = -1;
                double max = 0;
                for (int i = iHeure; i < Math.min(iHeure + 7, raf.length()); i++) {
                    if (raf.optDouble(i, 0) > max) {
                        max = raf.optDouble(i, 0);
                        iMax = i;
                    }
                }
                double maxKmh = Reglages.enKmh(c, max);
                if (iMax >= 0 && maxKmh >= SEUIL_RAFALES) {
                    liste.add(creer("vent", maxKmh >= 90 ? 2 : 1, Langue.t("alerte_vent_titre"),
                            Reglages.adapterVent(c, Langue.f("alerte_vent_texte", Math.round(max), heure(ht.getString(iMax)), ville)), "vent_" + date));
                }
            }

            // 5) Poussière (harmattan) / air de mauvaise qualité
            JSONObject air = paquet.optJSONObject("air");
            if (actif(c, "poussiere") && air != null && air.optJSONObject("current") != null) {
                JSONObject a = air.getJSONObject("current");
                double poussiere = a.optDouble("dust", 0);
                int aqi = a.optInt("us_aqi", 0);
                if (poussiere >= SEUIL_POUSSIERE || aqi >= SEUIL_AQI) {
                    liste.add(creer("poussiere", (poussiere >= 400 || aqi >= 201) ? 2 : 1, Langue.t("alerte_poussiere_titre"),
                            Langue.f("alerte_poussiere_texte", ville), "poussiere_" + date));
                }
            }
        } catch (Exception e) {
            // données incomplètes : pas d'alerte
        }
        return liste;
    }

    private static Alerte creer(String type, int niveau, String titre, String texte, String cle) {
        Alerte a = new Alerte();
        a.type = type;
        a.niveau = niveau;
        a.titre = titre;
        a.texte = texte;
        a.cle = cle;
        return a;
    }

    private static String heure(String iso) {
        return Langue.chiffres(iso.length() >= 16 ? iso.substring(11, 16) : iso);
    }

    public static String icone(String type) {
        switch (type) {
            case "pluie": return "🌧️";
            case "orage": return "⛈️";
            case "chaleur": return "🌡️";
            case "vent": return "💨";
            default: return "🌫️";
        }
    }

    // ------------------------------------------------------------------ Planification (toutes les 30 min)
    private static PendingIntent intention(Context c) {
        Intent i = new Intent(c, AlerteReceiver.class).setAction(ACTION);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(c, 4201, i, flags | PendingIntent.FLAG_IMMUTABLE);
    }

    public static void planifier(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am == null) return;
        am.setInexactRepeating(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + AlarmManager.INTERVAL_FIFTEEN_MINUTES,
                AlarmManager.INTERVAL_HALF_HOUR, intention(c));
    }

    public static void annuler(Context c) {
        AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        if (am != null) am.cancel(intention(c));
    }

    // ------------------------------------------------------------------ Vérification en arrière-plan
    public static void verifierEtNotifier(Context c) throws Exception {
        boolean widget = WidgetMeteo.present(c);
        if (!auMoinsUne(c) && !widget) return;
        SharedPreferences pr = prefs(c);
        String sLat = pr.getString("alerte_lat", "");
        String sLon = pr.getString("alerte_lon", "");
        if (sLat.isEmpty() || sLon.isEmpty()) return;
        double lat = Double.parseDouble(sLat);
        double lon = Double.parseDouble(sLon);
        String ville = pr.getString("alerte_ville", "");
        String requestedUnits = Reglages.parametresUrl(c);
        JSONObject paquet = new JSONObject();
        paquet.put("ville", ville);
        paquet.put("latitude", lat);
        paquet.put("longitude", lon);
        paquet.put("meteo", new JSONObject(get(urlMeteo(c, lat, lon))));
        try {
            paquet.put("air", new JSONObject(get(urlAir(lat, lon))));
        } catch (Exception e) {
        }
        // Discard work if location or units changed during the network request.
        if (!sLat.equals(pr.getString("alerte_lat", "")) || !sLon.equals(pr.getString("alerte_lon", ""))
                || !ville.equals(pr.getString("alerte_ville", "")) || !requestedUnits.equals(Reglages.parametresUrl(c))) return;
        paquet.put("maj", System.currentTimeMillis());
        // Widget de l'écran d'accueil
        pr.edit().putString("widget_meteo", paquet.toString()).apply();
        if (widget) WidgetMeteo.dessiner(c);
        if (!auMoinsUne(c)) return;
        int id = 100;
        for (Alerte a : calculer(c, paquet)) {
            if (!sLat.equals(pr.getString("alerte_lat", "")) || !sLon.equals(pr.getString("alerte_lon", ""))
                    || !requestedUnits.equals(Reglages.parametresUrl(c))) return;
            String deja = "notifiee_" + String.format(Locale.US, "%.4f_%.4f_", lat, lon) + a.cle;
            if (!pr.getBoolean(deja, false)) {
                notifier(c, a.titre, icone(a.type) + " " + a.texte, id + indexType(a.type));
                pr.edit().putBoolean(deja, true).apply();
            }
        }
    }

    private static int indexType(String t) {
        for (int i = 0; i < TYPES.length; i++) if (TYPES[i].equals(t)) return i;
        return 9;
    }

    // ------------------------------------------------------------------ Notifications
    @SuppressWarnings("deprecation")
    public static void notifier(Context c, String titre, String texte, int id) {
        Langue.init(c);
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (nm == null) return;
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel canal = new NotificationChannel(CANAL, Langue.t("canal_alertes"), NotificationManager.IMPORTANCE_HIGH);
            nm.createNotificationChannel(canal);
        }
        Intent ouvrir = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        int flags = PendingIntent.FLAG_UPDATE_CURRENT;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        PendingIntent pi = ouvrir == null ? null : PendingIntent.getActivity(c, 0, ouvrir, flags | PendingIntent.FLAG_IMMUTABLE);
        int petiteIcone = c.getResources().getIdentifier("ic_meteo_alerte", "drawable", c.getPackageName());
        if (petiteIcone == 0) petiteIcone = android.R.drawable.ic_dialog_info;
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(c, CANAL) : new Notification.Builder(c);
        b.setSmallIcon(petiteIcone)
                .setContentTitle(titre)
                .setContentText(texte)
                .setStyle(new Notification.BigTextStyle().bigText(texte))
                .setColor(Theme.ACCENT)
                .setAutoCancel(true);
        if (Build.VERSION.SDK_INT < 26) b.setPriority(Notification.PRIORITY_HIGH);
        if (pi != null) b.setContentIntent(pi);
        try {
            nm.notify(id, b.build());
        } catch (SecurityException e) {
            // notifications refusées par l'utilisateur
        }
    }
}
