package com.meteo.atlas;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * Météo Atlas — réglages de l'utilisateur : unités, thème.
 * (La langue est gérée par Langue.)
 */
public final class Reglages {

    private Reglages() {
    }

    private static SharedPreferences p(Context c) {
        return c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE);
    }

    /** "c" (Celsius) ou "f" (Fahrenheit). */
    public static String temp(Context c) {
        return p(c).getString("unite_temp", "c");
    }

    /** "kmh", "ms", "mph" ou "kn". */
    public static String vent(Context c) {
        return p(c).getString("unite_vent", "kmh");
    }

    /** "auto" (jour/nuit), "clair" ou "sombre". */
    public static String theme(Context c) {
        return p(c).getString("theme", "auto");
    }

    public static void enregistrer(Context c, String temp, String vent, String theme, String langue) {
        p(c).edit().putString("unite_temp", temp).putString("unite_vent", vent).putString("theme", theme).putString("langue", langue).apply();
    }

    /** Paramètres d'unités ajoutés à l'URL Open-Meteo (l'API renvoie directement les valeurs converties). */
    public static String parametresUrl(Context c) {
        String s = "";
        if ("f".equals(temp(c))) s += "&temperature_unit=fahrenheit";
        String v = vent(c);
        if (!"kmh".equals(v)) s += "&wind_speed_unit=" + v;
        return s;
    }

    public static String uniteVent(Context c) {
        String v = vent(c);
        if ("ms".equals(v)) return "m/s";
        if ("mph".equals(v)) return "mph";
        if ("kn".equals(v)) return "kn";
        return Langue.t("unite_vent");
    }

    /** Remplace « km/h » (traduit) par l'unité choisie dans un texte déjà formaté. */
    public static String adapterVent(Context c, String texte) {
        if ("kmh".equals(vent(c)) || texte == null) return texte;
        return texte.replace(Langue.chiffres(Langue.t("unite_vent")), uniteVent(c)).replace(Langue.t("unite_vent"), uniteVent(c));
    }

    public static double enKmh(Context c, double v) {
        String u = vent(c);
        if ("ms".equals(u)) return v * 3.6;
        if ("mph".equals(u)) return v * 1.609344;
        if ("kn".equals(u)) return v * 1.852;
        return v;
    }

    public static double enCelsius(Context c, double v) {
        return "f".equals(temp(c)) ? (v - 32) * 5 / 9 : v;
    }

    /** Faut-il le thème sombre ? */
    public static boolean nuit(Context c, boolean estJour) {
        String t = theme(c);
        if ("clair".equals(t)) return false;
        if ("sombre".equals(t)) return true;
        return !estJour;
    }
}
