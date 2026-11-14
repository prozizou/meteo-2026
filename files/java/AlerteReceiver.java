package com.meteo.atlas;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/**
 * Météo Atlas — reçoit l'alarme (toutes les 30 min) et le redémarrage du téléphone.
 * Déclaré dans le Manifest (AndroidManifest Manager > App Components).
 */
public class AlerteReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context contexte, Intent intent) {
        String action = intent == null ? null : intent.getAction();
        final Context app = contexte.getApplicationContext();
        if (Intent.ACTION_BOOT_COMPLETED.equals(action) || Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)) {
            if (Alertes.auMoinsUne(app)) Alertes.planifier(app);
            return;
        }
        final PendingResult resultat = goAsync();
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Alertes.verifierEtNotifier(app);
                } catch (Exception e) {
                    // réseau indisponible : nouvel essai à la prochaine alarme
                } finally {
                    resultat.finish();
                }
            }
        }).start();
    }
}
