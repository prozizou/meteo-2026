package com.meteo.atlas;

import android.animation.Animator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.os.SystemClock;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.LinearLayout;

/**
 * Météo Atlas — finitions : vibration au toucher, rotation du bouton ↻ pendant le chargement,
 * blocs « squelette » animés pendant le premier chargement.
 */
public final class Finitions {

    private Finitions() {
    }

    /** Petite vibration de confirmation. */
    public static void vibrer(View v) {
        if (v != null) v.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
    }

    /** Le bouton ↻ tourne tant que les données se chargent. */
    public static void tourner(View v) {
        if (v == null) return;
        Object t = v.getTag();
        if (t instanceof Animator && ((Animator) t).isRunning()) return;
        ObjectAnimator a = ObjectAnimator.ofFloat(v, "rotation", v.getRotation(), v.getRotation() + 360f);
        a.setDuration(900);
        a.setRepeatCount(ValueAnimator.INFINITE);
        a.setInterpolator(new LinearInterpolator());
        a.start();
        v.setTag(a);
    }

    public static void arreter(View v) {
        if (v == null) return;
        Object t = v.getTag();
        if (t instanceof Animator) ((Animator) t).cancel();
        v.setTag(null);
        v.animate().rotation(0).setDuration(200).start();
    }

    /** Bloc gris arrondi avec un reflet qui glisse (chargement). */
    public static class Squelette extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final float rayon;

        public Squelette(Context c, float rayonPx) {
            super(c);
            rayon = rayonPx;
        }

        @Override
        protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w = getWidth(), h = getHeight();
            int base = Theme.nuit ? 0xFF242D42 : 0xFFE3E8F0;
            int reflet = Theme.nuit ? 0xFF323C55 : 0xFFF5F7FB;
            float t = (SystemClock.uptimeMillis() % 1400) / 1400f;
            float x = -w + t * 3 * w;
            p.setShader(new LinearGradient(x, 0, x + w, 0, new int[]{base, reflet, base}, null, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(0, 0, w, h), rayon, rayon, p);
            if (isShown()) postInvalidateOnAnimation();
        }
    }

    private static Squelette bloc(Context c, float dp, int largeurDp, int hauteurDp, float poids, float rayonDp) {
        Squelette s = new Squelette(c, rayonDp * dp);
        LinearLayout.LayoutParams lp = poids > 0
                ? new LinearLayout.LayoutParams(0, (int) (hauteurDp * dp), poids)
                : new LinearLayout.LayoutParams(largeurDp < 0 ? ViewGroup.LayoutParams.MATCH_PARENT : (int) (largeurDp * dp), (int) (hauteurDp * dp));
        lp.setMargins((int) (3 * dp), (int) (3 * dp), (int) (3 * dp), (int) (7 * dp));
        s.setLayoutParams(lp);
        return s;
    }

    /** Remplit un conteneur de blocs squelette : "heures", "jours" ou "bloc". */
    public static void squelette(LinearLayout conteneur, String type) {
        if (conteneur == null) return;
        Context c = conteneur.getContext();
        float dp = c.getResources().getDisplayMetrics().density;
        conteneur.removeAllViews();
        if ("heures".equals(type)) {
            for (int i = 0; i < 6; i++) conteneur.addView(bloc(c, dp, 66, 128, 0, 22));
        } else if ("jours".equals(type)) {
            for (int i = 0; i < 7; i++) conteneur.addView(bloc(c, dp, -1, 54, 0, 20));
        } else {
            conteneur.addView(bloc(c, dp, -1, 34, 0, 14));
            conteneur.addView(bloc(c, dp, -1, 150, 0, 16));
        }
    }
}
