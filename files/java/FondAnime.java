package com.meteo.atlas;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.PixelFormat;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.Shader;
import android.graphics.drawable.Drawable;
import android.os.SystemClock;

/**
 * Météo Atlas — fond d'écran animé selon le temps (derrière le contenu, fixe pendant le défilement).
 * Soleil qui rayonne, étoiles la nuit, nuages qui passent, pluie, neige, éclairs, brume de poussière.
 */
public class FondAnime extends Drawable {

    private static final int CLAIR = 0, NUIT = 1, NUAGES = 2, PLUIE = 3, NEIGE = 4, ORAGE = 5, POUSSIERE = 6, BROUILLARD = 7;

    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final float[][] particules = new float[70][4];
    private final long debut = SystemClock.uptimeMillis();
    private int type = CLAIR;
    private boolean themeNuit = false;
    private final Runnable suivant = new Runnable() {
        @Override
        public void run() {
            invalidateSelf();
        }
    };

    public FondAnime() {
        java.util.Random r = new java.util.Random(7);
        for (float[] q : particules) {
            q[0] = r.nextFloat();
            q[1] = r.nextFloat();
            q[2] = 0.5f + r.nextFloat();
            q[3] = r.nextFloat() * 6.28f;
        }
    }

    /** code WMO, jour/nuit, thème sombre, poussière forte (harmattan). */
    public void definir(int code, boolean jour, boolean nuitTheme, boolean poussiere) {
        themeNuit = nuitTheme;
        if (poussiere) type = POUSSIERE;
        else if (code >= 95) type = ORAGE;
        else if ((code >= 71 && code <= 77) || code == 85 || code == 86) type = NEIGE;
        else if (code >= 51) type = PLUIE;
        else if (code == 45 || code == 48) type = BROUILLARD;
        else if (code >= 2) type = NUAGES;
        else type = jour ? CLAIR : NUIT;
        invalidateSelf();
    }

    private int teinte() {
        switch (type) {
            case NUIT: return 0xFF22306B;
            case NUAGES: return themeNuit ? 0xFF2A3550 : 0xFFC9D6EC;
            case PLUIE: return themeNuit ? 0xFF23304A : 0xFFB4C3DB;
            case NEIGE: return themeNuit ? 0xFF2B3654 : 0xFFDCE6F5;
            case ORAGE: return themeNuit ? 0xFF2A2647 : 0xFFA9AFCF;
            case POUSSIERE: return themeNuit ? 0xFF3A2F22 : 0xFFF1D9A6;
            case BROUILLARD: return themeNuit ? 0xFF2C3446 : 0xFFD9DFE8;
            default: return themeNuit ? 0xFF1C2A55 : 0xFFBFD5FF;
        }
    }

    @Override
    public void draw(Canvas c) {
        Rect b = getBounds();
        float w = b.width(), h = b.height();
        if (w <= 0 || h <= 0) return;
        float t = (SystemClock.uptimeMillis() - debut) / 1000f;
        c.save();
        c.translate(b.left, b.top);
        // Fond de base + halo coloré en haut de l'écran
        c.drawColor(Theme.fond);
        p.setStyle(Paint.Style.FILL);
        p.setShader(new LinearGradient(0, 0, 0, h * 0.5f, teinte(), Theme.fond & 0x00FFFFFF | 0x00000000, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h * 0.5f, p);
        p.setShader(null);

        switch (type) {
            case CLAIR: {
                float r = w * (0.55f + 0.04f * (float) Math.sin(t * 0.8f));
                p.setShader(new RadialGradient(w * 0.88f, h * 0.02f, r, 0x66FFD54F, 0x00FFD54F, Shader.TileMode.CLAMP));
                c.drawCircle(w * 0.88f, h * 0.02f, r, p);
                p.setShader(null);
                // Rayons lents
                p.setColor(0x14FFC107);
                c.save();
                c.rotate(t * 3f, w * 0.88f, h * 0.02f);
                for (int i = 0; i < 10; i++) {
                    c.drawRect(w * 0.88f - w * 0.012f, h * 0.02f, w * 0.88f + w * 0.012f, h * 0.02f + w * 0.9f, p);
                    c.rotate(36, w * 0.88f, h * 0.02f);
                }
                c.restore();
                break;
            }
            case NUIT: {
                for (int i = 0; i < 45; i++) {
                    float[] q = particules[i];
                    float a = 0.25f + 0.75f * Math.abs((float) Math.sin(t * 1.2f * q[2] + q[3]));
                    p.setColor(themeNuit ? 0xFFFFFFFF : 0xFF5C6FAF);
                    p.setAlpha((int) (200 * a));
                    c.drawCircle(q[0] * w, q[1] * h * 0.45f, (1f + q[2]) * w / 400f, p);
                }
                p.setAlpha(255);
                break;
            }
            case NUAGES:
            case BROUILLARD: {
                int col = themeNuit ? 0x22FFFFFF : 0x66FFFFFF;
                for (int i = 0; i < 5; i++) {
                    float[] q = particules[i];
                    float x = ((q[0] + t * 0.012f * q[2]) % 1.4f - 0.2f) * w;
                    float y = (0.04f + q[1] * 0.3f) * h;
                    float r = w * (0.18f + 0.1f * q[2]);
                    p.setShader(new RadialGradient(x, y, r, col, col & 0x00FFFFFF, Shader.TileMode.CLAMP));
                    c.drawCircle(x, y, r, p);
                }
                p.setShader(null);
                break;
            }
            case PLUIE:
            case ORAGE: {
                p.setStrokeWidth(w / 360f * 2f);
                p.setStrokeCap(Paint.Cap.ROUND);
                p.setColor(themeNuit ? 0x557FB2FF : 0x664F7FC0);
                for (int i = 0; i < particules.length; i++) {
                    float[] q = particules[i];
                    float y = ((q[1] + t * 0.55f * q[2]) % 1f) * h;
                    float x = q[0] * w - y * 0.08f;
                    c.drawLine(x, y, x - w * 0.012f, y + h * 0.03f, p);
                }
                if (type == ORAGE) {
                    float cycle = t % 5.5f;
                    if (cycle < 0.1f || (cycle > 0.22f && cycle < 0.3f)) c.drawColor(0x40FFFFFF);
                }
                break;
            }
            case NEIGE: {
                p.setColor(themeNuit ? 0xCCFFFFFF : 0xFFFFFFFF);
                for (int i = 0; i < 50; i++) {
                    float[] q = particules[i];
                    float y = ((q[1] + t * 0.05f * q[2]) % 1f) * h;
                    float x = q[0] * w + (float) Math.sin(t + q[3]) * w * 0.02f;
                    c.drawCircle(x, y, w / 360f * (1.5f + q[2]), p);
                }
                break;
            }
            case POUSSIERE: {
                // Brume sableuse + grains qui dérivent (harmattan)
                p.setShader(new LinearGradient(0, 0, 0, h, themeNuit ? 0x33C8A060 : 0x55E8C27A, 0x00E8C27A, Shader.TileMode.CLAMP));
                c.drawRect(0, 0, w, h, p);
                p.setShader(null);
                p.setColor(themeNuit ? 0x66D9B26F : 0x88C9973F);
                for (int i = 0; i < particules.length; i++) {
                    float[] q = particules[i];
                    float x = ((q[0] + t * 0.03f * q[2]) % 1f) * w;
                    float y = q[1] * h + (float) Math.sin(t * 0.7f + q[3]) * h * 0.01f;
                    c.drawCircle(x, y, w / 360f * (0.8f + q[2]), p);
                }
                break;
            }
        }
        c.restore();
        // Image suivante (≈ 30 images/s) tant que le fond est affiché
        if (getCallback() != null) scheduleSelf(suivant, SystemClock.uptimeMillis() + 33);
    }

    @Override
    public void setAlpha(int alpha) {
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
    }

    @Override
    @SuppressWarnings("deprecation")
    public int getOpacity() {
        return PixelFormat.OPAQUE;
    }
}
