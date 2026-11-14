package com.meteo.atlas;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.util.AttributeSet;
import android.view.View;

/**
 * Météo Atlas — icône météo vectorielle animée (aucune image, aucune bibliothèque).
 * Usage : IconeMeteo i = new IconeMeteo(context); i.definir(codeWmo, estJour, surFondClair);
 */
public class IconeMeteo extends View {

    private static final int SOLEIL = 0, LUNE = 1, PARTIEL = 2, NUAGE = 3, BROUILLARD = 4,
            BRUINE = 5, PLUIE = 6, NEIGE = 7, ORAGE = 8;

    private int code = 0;
    private boolean jour = true;
    private boolean fondClair = false;
    private boolean anime = true;
    private final long debut = SystemClock.uptimeMillis() - (long) (Math.random() * 4000);
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path chemin = new Path();
    private final Rect visible = new Rect();

    public IconeMeteo(Context c) {
        super(c);
    }

    public IconeMeteo(Context c, AttributeSet a) {
        super(c, a);
    }

    /** code : code météo WMO ; jour : true le jour ; surFondClair : true si l'icône est posée sur un fond blanc. */
    public void definir(int code, boolean jour, boolean surFondClair) {
        this.code = code;
        this.jour = jour;
        this.fondClair = surFondClair;
        invalidate();
    }

    /** Image fixe de l'icône (pour le widget de l'écran d'accueil). */
    public static android.graphics.Bitmap image(Context c, int code, boolean jour, int taillePx) {
        IconeMeteo v = new IconeMeteo(c);
        v.anime = false;
        v.definir(code, jour, false);
        int spec = MeasureSpec.makeMeasureSpec(taillePx, MeasureSpec.EXACTLY);
        v.measure(spec, spec);
        v.layout(0, 0, taillePx, taillePx);
        android.graphics.Bitmap b = android.graphics.Bitmap.createBitmap(taillePx, taillePx, android.graphics.Bitmap.Config.ARGB_8888);
        v.draw(new Canvas(b));
        return b;
    }

    public void setAnime(boolean a) {
        anime = a;
        invalidate();
    }

    private int type() {
        int c = code;
        if (c == 0 || c == 1) return jour ? SOLEIL : LUNE;
        if (c == 2) return PARTIEL;
        if (c == 3) return NUAGE;
        if (c == 45 || c == 48) return BROUILLARD;
        if (c >= 51 && c <= 57) return BRUINE;
        if ((c >= 61 && c <= 67) || (c >= 80 && c <= 82)) return PLUIE;
        if ((c >= 71 && c <= 77) || c == 85 || c == 86) return NEIGE;
        if (c >= 95) return ORAGE;
        return NUAGE;
    }

    private int couleurNuage() {
        return fondClair ? 0xFFC9D3E3 : 0xFFF4F7FC;
    }

    private int couleurNuageArriere() {
        return fondClair ? 0xFFAEBBD0 : 0xFFD5DEEC;
    }

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        float s = Math.min(getWidth(), getHeight());
        if (s <= 0) return;
        c.save();
        c.translate((getWidth() - s) / 2f, (getHeight() - s) / 2f);
        float t = (SystemClock.uptimeMillis() - debut) / 1000f;
        if (!anime) t = 1.2f;
        switch (type()) {
            case SOLEIL:
                soleil(c, s * 0.5f, s * 0.5f, s * 0.22f, t);
                break;
            case LUNE:
                lune(c, s * 0.5f, s * 0.5f, s * 0.26f, t, s);
                break;
            case PARTIEL:
                if (jour) soleil(c, s * 0.36f, s * 0.36f, s * 0.16f, t);
                else lune(c, s * 0.38f, s * 0.36f, s * 0.18f, t, s);
                nuage(c, s * 0.58f + derive(t, s), s * 0.56f, s * 0.64f, couleurNuage());
                break;
            case NUAGE:
                nuage(c, s * 0.40f - derive(t, s), s * 0.42f, s * 0.56f, couleurNuageArriere());
                nuage(c, s * 0.54f + derive(t, s), s * 0.54f, s * 0.74f, couleurNuage());
                break;
            case BROUILLARD:
                nuage(c, s * 0.5f, s * 0.36f, s * 0.66f, couleurNuageArriere());
                brouillard(c, s, t);
                break;
            case BRUINE:
                gouttes(c, s, t, 3, 0.035f, 0.9f);
                nuage(c, s * 0.5f + derive(t, s), s * 0.36f, s * 0.78f, couleurNuage());
                break;
            case PLUIE:
                gouttes(c, s, t, 5, 0.10f, 1.6f);
                nuage(c, s * 0.5f + derive(t, s), s * 0.36f, s * 0.80f, couleurNuage());
                break;
            case NEIGE:
                flocons(c, s, t);
                nuage(c, s * 0.5f + derive(t, s), s * 0.36f, s * 0.80f, couleurNuage());
                break;
            case ORAGE:
                gouttes(c, s, t, 3, 0.09f, 1.7f);
                eclair(c, s, t);
                nuage(c, s * 0.5f + derive(t, s), s * 0.36f, s * 0.82f, fondClair ? 0xFF8C99B0 : 0xFFAFB9CC);
                break;
        }
        c.restore();
        planifier();
    }

    /** Redessin : fluide pour la grande icône, plus économe pour les petites, en pause hors de l'écran. */
    private void planifier() {
        if (!anime || !isShown()) return;
        if (!getGlobalVisibleRect(visible)) {
            postInvalidateDelayed(600);
        } else if (getWidth() > 100 * getResources().getDisplayMetrics().density) {
            postInvalidateOnAnimation();
        } else {
            postInvalidateDelayed(40);
        }
    }

    private float derive(float t, float s) {
        return (float) Math.sin(t * 0.7f) * s * 0.025f;
    }

    private void soleil(Canvas c, float cx, float cy, float r, float t) {
        // Halo
        float halo = r * (1.9f + 0.12f * (float) Math.sin(t * 2f));
        p.setStyle(Paint.Style.FILL);
        p.setShader(new RadialGradient(cx, cy, halo, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, halo, p);
        p.setShader(null);
        // Rayons qui tournent
        p.setColor(0xFFFFB300);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(r * 0.22f);
        c.save();
        c.rotate(t * 22f, cx, cy);
        for (int i = 0; i < 8; i++) {
            c.drawLine(cx, cy - r * 1.38f, cx, cy - r * 1.72f, p);
            c.rotate(45, cx, cy);
        }
        c.restore();
        // Disque
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, 0xFFFFE082, 0xFFFFA000, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);
        p.setShader(null);
    }

    private void lune(Canvas c, float cx, float cy, float r, float t, float s) {
        p.setStyle(Paint.Style.FILL);
        float halo = r * (1.7f + 0.1f * (float) Math.sin(t * 1.5f));
        p.setShader(new RadialGradient(cx, cy, halo, 0x40FFF3C4, 0x00FFF3C4, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, halo, p);
        p.setShader(null);
        chemin.reset();
        chemin.addCircle(cx, cy, r, Path.Direction.CW);
        Path coupe = new Path();
        coupe.addCircle(cx + r * 0.55f, cy - r * 0.38f, r * 0.9f, Path.Direction.CW);
        chemin.op(coupe, Path.Op.DIFFERENCE);
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r, 0xFFFFF3C4, 0xFFFFD166, Shader.TileMode.CLAMP));
        c.drawPath(chemin, p);
        p.setShader(null);
        // Étoiles scintillantes
        float[][] etoiles = {{0.80f, 0.22f, 0f}, {0.86f, 0.62f, 1.7f}, {0.18f, 0.20f, 3.1f}};
        for (float[] e : etoiles) {
            float a = 0.35f + 0.65f * Math.abs((float) Math.sin(t * 1.6f + e[2]));
            p.setColor(fondClair ? 0xFFFFB300 : 0xFFFFFFFF);
            p.setAlpha((int) (255 * a));
            etoile(c, e[0] * s, e[1] * s, s * 0.035f * (0.7f + 0.3f * a));
        }
        p.setAlpha(255);
    }

    private void etoile(Canvas c, float x, float y, float r) {
        chemin.reset();
        chemin.moveTo(x, y - r * 2);
        chemin.quadTo(x, y, x + r * 2, y);
        chemin.quadTo(x, y, x, y + r * 2);
        chemin.quadTo(x, y, x - r * 2, y);
        chemin.quadTo(x, y, x, y - r * 2);
        c.drawPath(chemin, p);
    }

    /** Nuage centré en (cx, cy), largeur w. */
    private void nuage(Canvas c, float cx, float cy, float w, int couleur) {
        float h = w * 0.42f;
        chemin.reset();
        chemin.addRoundRect(new RectF(cx - w / 2, cy, cx + w / 2, cy + h * 0.62f), h * 0.31f, h * 0.31f, Path.Direction.CW);
        chemin.addCircle(cx - w * 0.17f, cy + h * 0.06f, w * 0.21f, Path.Direction.CW);
        chemin.addCircle(cx + w * 0.11f, cy - h * 0.10f, w * 0.28f, Path.Direction.CW);
        p.setStyle(Paint.Style.FILL);
        int clair = melange(couleur, 0xFFFFFFFF, 0.35f);
        p.setShader(new LinearGradient(0, cy - w * 0.4f, 0, cy + h * 0.62f, clair, couleur, Shader.TileMode.CLAMP));
        c.drawPath(chemin, p);
        p.setShader(null);
    }

    private void gouttes(Canvas c, float s, float t, int nombre, float longueur, float vitesse) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.032f);
        p.setColor(0xFF4FA3FF);
        for (int i = 0; i < nombre; i++) {
            float x0 = s * (0.28f + 0.44f * i / Math.max(1, nombre - 1));
            float phase = (t * vitesse + i * 0.37f) % 1f;
            float y = s * (0.58f + 0.32f * phase);
            float x = x0 - s * 0.06f * phase;
            p.setAlpha((int) (255 * (1f - phase * 0.7f)));
            c.drawLine(x, y, x - s * longueur * 0.25f, y + s * longueur, p);
        }
        p.setAlpha(255);
    }

    private void flocons(Canvas c, float s, float t) {
        p.setStyle(Paint.Style.FILL);
        p.setColor(fondClair ? 0xFF90B4E6 : 0xFFFFFFFF);
        for (int i = 0; i < 5; i++) {
            float phase = (t * 0.45f + i * 0.29f) % 1f;
            float x = s * (0.26f + 0.12f * i) + (float) Math.sin(t * 2f + i) * s * 0.03f;
            float y = s * (0.58f + 0.34f * phase);
            p.setAlpha((int) (255 * (1f - phase * 0.6f)));
            c.drawCircle(x, y, s * 0.028f, p);
        }
        p.setAlpha(255);
    }

    private void eclair(Canvas c, float s, float t) {
        float cycle = t % 2.6f;
        boolean flash = cycle < 0.12f || (cycle > 0.24f && cycle < 0.32f);
        chemin.reset();
        chemin.moveTo(s * 0.54f, s * 0.52f);
        chemin.lineTo(s * 0.40f, s * 0.74f);
        chemin.lineTo(s * 0.50f, s * 0.74f);
        chemin.lineTo(s * 0.44f, s * 0.94f);
        chemin.lineTo(s * 0.64f, s * 0.67f);
        chemin.lineTo(s * 0.53f, s * 0.67f);
        chemin.lineTo(s * 0.60f, s * 0.52f);
        chemin.close();
        p.setStyle(Paint.Style.FILL);
        if (flash) {
            p.setShader(new RadialGradient(s * 0.52f, s * 0.72f, s * 0.35f, 0x88FFE082, 0x00FFE082, Shader.TileMode.CLAMP));
            c.drawCircle(s * 0.52f, s * 0.72f, s * 0.35f, p);
            p.setShader(null);
        }
        p.setColor(flash ? 0xFFFFF59D : 0xFFFFC107);
        c.drawPath(chemin, p);
    }

    private void brouillard(Canvas c, float s, float t) {
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeWidth(s * 0.055f);
        p.setColor(couleurNuage());
        float[] ys = {0.62f, 0.74f, 0.86f};
        for (int i = 0; i < 3; i++) {
            float d = (float) Math.sin(t * 0.9f + i * 1.3f) * s * 0.06f;
            float l = i == 1 ? 0.30f : 0.24f;
            c.drawLine(s * (0.5f - l) + d, s * ys[i], s * (0.5f + l) + d, s * ys[i], p);
        }
    }

    private static int melange(int a, int b, float f) {
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        return 0xFF000000 | ((int) (ar + (br - ar) * f) << 16) | ((int) (ag + (bg - ag) * f) << 8) | (int) (ab + (bb - ab) * f);
    }
}
