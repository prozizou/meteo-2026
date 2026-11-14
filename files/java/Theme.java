package com.meteo.atlas;

import android.app.Activity;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.View;

/**
 * Météo Atlas — thème clair (jour) et sombre (nuit).
 * Fond gris clair, cartes blanches avec ombre douce, accent bleu roi, touches de jaune.
 */
public final class Theme {

    public static boolean nuit;
    public static int fond, carte, tuile, texte, texte2, separateur;
    public static final int ACCENT = 0xFF2D59EB;
    public static final int ACCENT_FONCE = 0xFF1E40C8;
    public static final int JAUNE = 0xFFFFC93C;
    public static final int ORANGE = 0xFFFF9F1C;
    public static final int TURQUOISE = 0xFF14B8A6;
    public static final int BLANC = 0xFFFFFFFF;
    public static final int ENCRE = 0xFF1B2030;

    static {
        appliquer(false);
    }

    private Theme() {
    }

    public static void appliquer(boolean modeNuit) {
        nuit = modeNuit;
        if (!modeNuit) {
            fond = 0xFFEEF2F8;
            carte = 0xFFFFFFFF;
            tuile = 0xFFF4F6FB;
            texte = 0xFF1B2030;
            texte2 = 0xFF7A8499;
            separateur = 0xFFE3E8F0;
        } else {
            fond = 0xFF0E1320;
            carte = 0xFF1A2133;
            tuile = 0xFF222B40;
            texte = 0xFFF1F4FA;
            texte2 = 0xFF8F9AB3;
            separateur = 0xFF2A3247;
        }
    }

    public static GradientDrawable arrondi(int couleur, float rayonPx) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(couleur);
        g.setCornerRadius(rayonPx);
        return g;
    }

    public static GradientDrawable rond(int couleur) {
        GradientDrawable g = new GradientDrawable();
        g.setShape(GradientDrawable.OVAL);
        g.setColor(couleur);
        return g;
    }

    /** Carte blanche (ou sombre la nuit) arrondie avec ombre légère. */
    public static void carte(View v, float dp, float rayonDp) {
        v.setBackground(arrondi(carte, rayonDp * dp));
        v.setElevation(nuit ? 0 : 3 * dp);
    }

    /** Dégradé de la grande carte selon le temps. */
    public static int[] degrade(int code, boolean jour) {
        if (!jour) return new int[]{0xFF2A3A86, 0xFF151E48};
        if (code >= 95) return new int[]{0xFF4B4C86, 0xFF2E2F5E};
        if (code >= 51) return new int[]{0xFF4F6894, 0xFF34466E};
        if (code == 3 || code == 45 || code == 48) return new int[]{0xFF6B7FA8, 0xFF4B5D85};
        return new int[]{0xFF4174FF, ACCENT_FONCE};
    }

    /** Pastille ronde colorée contenant un emoji (icônes des détails). */
    public static Drawable pastille(Context c, String emoji, int couleur, float dp, int tailleDp) {
        int px = Math.max(1, (int) (tailleDp * dp));
        Bitmap b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(couleur);
        cv.drawCircle(px / 2f, px / 2f, px / 2f, p);
        p.setTextSize(px * 0.5f);
        p.setTextAlign(Paint.Align.CENTER);
        Paint.FontMetrics fm = p.getFontMetrics();
        cv.drawText(emoji, px / 2f, px / 2f - (fm.ascent + fm.descent) / 2f, p);
        BitmapDrawable d = new BitmapDrawable(c.getResources(), b);
        d.setBounds(0, 0, px, px);
        return d;
    }

    /** Barre d'état et barre de navigation assorties au fond (icônes sombres le jour). */
    @SuppressWarnings("deprecation")
    public static void barres(Activity a) {
        a.getWindow().setStatusBarColor(fond);
        a.getWindow().setNavigationBarColor(fond);
        View decor = a.getWindow().getDecorView();
        int f = decor.getSystemUiVisibility();
        if (Build.VERSION.SDK_INT >= 23) {
            f = nuit ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        if (Build.VERSION.SDK_INT >= 26) {
            f = nuit ? (f & ~View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR) : (f | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        }
        decor.setSystemUiVisibility(f);
    }
}
