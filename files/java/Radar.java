package com.meteo.atlas;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.Locale;

/**
 * Météo Atlas — carte de pluie animée (assets/radar.html, Leaflet).
 * Mode « Prévision » : pluie des 12 prochaines heures (Open-Meteo, partout dans le monde).
 * Mode « Radar » : 2 dernières heures (RainViewer, là où il existe des radars).
 */
public final class Radar {

    private static String modele;

    private Radar() {
    }

    private static String lireAsset(Context c) {
        if (modele != null) return modele;
        try {
            InputStream in = c.getAssets().open("radar.html");
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] tampon = new byte[8192];
            int n;
            while ((n = in.read(tampon)) > 0) out.write(tampon, 0, n);
            in.close();
            modele = out.toString("UTF-8");
        } catch (Exception e) {
            modele = "<html><body>radar.html ?</body></html>";
        }
        return modele;
    }

    /** Page HTML avec la configuration (position, thème, textes traduits). */
    public static String page(Context c, double lat, double lon, boolean nuit, boolean compact) {
        try {
            JSONObject t = new JSONObject();
            t.put("prevision", Langue.t("mode_prevision"));
            t.put("radar", Langue.t("mode_radar"));
            t.put("info", Langue.t("radar_info"));
            t.put("erreur", Langue.t("radar_erreur"));
            t.put("maintenant", Langue.t("maintenant"));
            t.put("chargement", Langue.t("chargement"));
            JSONObject conf = new JSONObject();
            conf.put("lat", lat);
            conf.put("lon", lon);
            conf.put("nuit", nuit);
            conf.put("rtl", Langue.rtl());
            conf.put("compact", compact);
            conf.put("t", t);
            String z = Langue.chiffres("0123456789");
            if (!"0123456789".equals(z)) conf.put("chiffres", z);
            return lireAsset(c).replace("/*CONFIG*/", "window.CONFIG = " + conf.toString() + ";");
        } catch (Exception e) {
            return lireAsset(c);
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    public static WebView creer(Context c, double lat, double lon, boolean nuit, boolean compact) {
        WebView w = new WebView(c);
        WebSettings s = w.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        w.setWebViewClient(new WebViewClient());
        w.setBackgroundColor(Theme.fond);
        w.setVerticalScrollBarEnabled(false);
        w.setHorizontalScrollBarEnabled(false);
        // La carte garde les gestes (déplacement, zoom) au lieu de faire défiler la page
        w.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View v, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN || a == MotionEvent.ACTION_MOVE) {
                    v.getParent().requestDisallowInterceptTouchEvent(true);
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    v.getParent().requestDisallowInterceptTouchEvent(false);
                }
                return false;
            }
        });
        w.loadDataWithBaseURL("https://meteoatlas.app/", page(c, lat, lon, nuit, compact), "text/html", "UTF-8", null);
        return w;
    }

    /** Déplace une carte déjà affichée (nouveau lieu ou nouveau thème). */
    public static void deplacer(WebView w, double lat, double lon, boolean nuit) {
        w.evaluateJavascript(String.format(Locale.US, "typeof deplacer==='function'&&deplacer(%.4f,%.4f,%b)", lat, lon, nuit), null);
    }

    /** Carte en plein écran. */
    public static void pleinEcran(Activity a, double lat, double lon, boolean nuit) {
        final Dialog d = new Dialog(a, android.R.style.Theme_DeviceDefault_NoActionBar);
        float dp = a.getResources().getDisplayMetrics().density;
        FrameLayout cadre = new FrameLayout(a);
        WebView w = creer(a, lat, lon, nuit, false);
        cadre.addView(w, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        TextView fermer = new TextView(a);
        fermer.setText("✕");
        fermer.setTextSize(18);
        fermer.setGravity(Gravity.CENTER);
        fermer.setTextColor(Theme.texte);
        fermer.setBackground(Theme.rond(Theme.carte));
        fermer.setElevation(6 * dp);
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams((int) (44 * dp), (int) (44 * dp), Gravity.TOP | Gravity.END);
        lp.setMargins(0, (int) (36 * dp), (int) (12 * dp), 0);
        cadre.addView(fermer, lp);
        fermer.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                d.dismiss();
            }
        });
        d.setContentView(cadre);
        d.setOnDismissListener(dialog -> {
            w.stopLoading();
            cadre.removeView(w);
            w.destroy();
        });
        d.show();
    }
}
