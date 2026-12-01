package com.meteo.atlas;

import android.app.Activity;
import android.graphics.Typeface;
import android.media.AudioAttributes;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.speech.tts.Voice;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Set;

/** User-initiated weather narration using an installed, non-network Android voice. */
public final class AtlasVoice {
    private static final String TAG = "atlas_voice_card";
    private final Activity activity;
    private final Handler main = new Handler(Looper.getMainLooper());
    private TextToSpeech engine;
    private int generation;
    private Button play;
    private TextView status;
    private View card;
    private boolean busy;

    public AtlasVoice(Activity activity) { this.activity = activity; }

    private static boolean french() { return "fr".equals(Langue.locale().getLanguage()); }
    private static String tr(String fr, String en) { return french() ? fr : en; }
    private static boolean finite(double n) { return !Double.isNaN(n) && !Double.isInfinite(n); }

    public void render(View anchor, final String raw, final boolean saved) {
        stop();
        if (card != null && card.getParent() instanceof ViewGroup)
            ((ViewGroup)card.getParent()).removeView(card);
        if (!(anchor.getParent() instanceof LinearLayout)) return;
        LinearLayout parent = (LinearLayout)anchor.getParent();
        View old = parent.findViewWithTag(TAG);
        if (old != null && old.getParent() == parent) parent.removeView(old);
        float dp = activity.getResources().getDisplayMetrics().density;
        LinearLayout panel = new LinearLayout(activity);
        panel.setTag(TAG);
        card = panel;
        panel.setOrientation(LinearLayout.VERTICAL);
        int p = Math.round(16 * dp);
        panel.setPadding(p, p, p, p);
        Theme.carte(panel, dp, 24);
        TextView title = new TextView(activity);
        title.setText("Atlas Voice");
        title.setTextSize(20);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Theme.texte);
        panel.addView(title);
        status = new TextView(activity);
        status.setText(tr("Bulletin vocal • voix française installée", "Voice bulletin • installed English voice"));
        status.setTextSize(13);
        status.setTextColor(Theme.texte2);
        panel.addView(status);
        play = new Button(activity);
        play.setAllCaps(false);
        play.setText(tr("Écouter le bulletin", "Listen to forecast"));
        play.setMinHeight(Math.round(48 * dp));
        play.setTextColor(Theme.BLANC);
        play.setBackground(Theme.arrondi(Theme.ACCENT, 16 * dp));
        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(-1, -2);
        buttonParams.topMargin = Math.round(12 * dp);
        panel.addView(play, buttonParams);
        play.setOnClickListener(v -> {
            if (busy) { stop(); message(tr("Lecture arrêtée.", "Playback stopped.")); }
            else start(raw, saved);
        });
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-1, -2);
        params.setMargins(0, Math.round(8 * dp), 0, Math.round(12 * dp));
        parent.addView(panel, parent.indexOfChild(anchor) + 1, params);
    }

    public void hide() {
        stop();
        if (card != null) card.setVisibility(View.GONE);
    }

    public void stop() {
        generation++;
        main.removeCallbacksAndMessages(null);
        busy = false;
        speaking = false;
        TextToSpeech previous = engine;
        engine = null;
        if (previous != null) {
            try { previous.stop(); } catch (RuntimeException ignored) {}
            try { previous.shutdown(); } catch (RuntimeException ignored) {}
        }
        if (play != null) play.setText(tr("Écouter le bulletin", "Listen to forecast"));
        if (status != null) message(tr("Prêt à écouter", "Ready to listen"));
    }

    private void message(String value) { if (status != null) status.setText(value); }
    private void failed(int token, String value) {
        if (token != generation) return;
        stop();
        message(value);
    }

    private void start(String raw, boolean saved) {
        final String text;
        try { text = bulletin(raw, saved); }
        catch (Exception e) {
            message(tr("Bulletin indisponible. Actualisez la météo.", "Bulletin unavailable. Refresh the weather."));
            return;
        }
        if (text.isEmpty()) { message(tr("Données expirées. Actualisez la météo.", "Expired data. Refresh the weather.")); return; }
        if (activity.isFinishing() || activity.isDestroyed()) return;
        final int token = ++generation;
        final Locale locale = french() ? Locale.FRANCE : Locale.US;
        busy = true;
        play.setText(tr("Arrêter", "Stop"));
        message(tr("Préparation de la voix…", "Preparing voice…"));
        try {
            engine = new TextToSpeech(activity.getApplicationContext(),
                    result -> main.post(() -> ready(token, result, locale, text)));
            main.postDelayed(() -> {
                if (token == generation && busy && !speaking)
                    failed(token, tr("Le moteur vocal ne répond pas.", "Speech engine did not respond."));
            }, 15000);
        } catch (RuntimeException e) {
            failed(token, tr("Moteur vocal indisponible.", "Speech engine unavailable."));
        }
    }

    private boolean speaking;
    private void ready(int token, int result, Locale locale, String text) {
        if (token != generation || engine == null || !busy) return;
        try {
            if (result != TextToSpeech.SUCCESS) throw new IllegalStateException();
            Set<Voice> voices = engine.getVoices();
            Voice selected = null;
            if (voices != null) for (Voice voice : voices) {
                if (voice == null || voice.getLocale() == null
                        || !locale.getLanguage().equals(voice.getLocale().getLanguage())
                        || voice.isNetworkConnectionRequired()
                        || (voice.getFeatures() != null && voice.getFeatures().contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED))) continue;
                if (selected == null
                        || (locale.equals(voice.getLocale()) && !locale.equals(selected.getLocale()))
                        || (locale.equals(voice.getLocale()) == locale.equals(selected.getLocale())
                        && voice.getQuality() > selected.getQuality())) selected = voice;
            }
            if (selected == null || engine.setVoice(selected) != TextToSpeech.SUCCESS
                    || engine.getVoice() == null || engine.getVoice().isNetworkConnectionRequired()
                    || !selected.equals(engine.getVoice())) {
                failed(token, tr("Installez une voix française hors ligne dans les réglages Android.",
                        "Install an offline English voice in Android settings."));
                return;
            }
            engine.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build());
            engine.setSpeechRate(0.95f);
            engine.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                @Override public void onStart(String id) {
                    main.post(() -> { if (token == generation) message(tr("Lecture en cours…", "Playing…")); });
                }
                @Override public void onDone(String id) {
                    main.post(() -> failed(token, tr("Bulletin terminé.", "Bulletin finished.")));
                }
                @Override public void onError(String id) {
                    main.post(() -> failed(token, tr("Impossible de lire le bulletin.", "Could not play bulletin.")));
                }
            });
            speaking = true;
            if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "atlas_" + token) != TextToSpeech.SUCCESS)
                throw new IllegalStateException();
            main.postDelayed(() -> {
                if (token == generation && busy) failed(token, tr("Lecture interrompue : délai dépassé.", "Playback stopped: timeout."));
            }, 120000L);
        } catch (RuntimeException e) {
            failed(token, tr("Synthèse vocale indisponible.", "Speech synthesis unavailable."));
        }
    }

    /** Describe the original snapshot, never imply that stale values are current. */
    static String bulletin(String raw, boolean saved) throws Exception {
        JSONObject packet = new JSONObject(raw);
        long stamp = packet.getLong("maj");
        long age = System.currentTimeMillis() - stamp;
        if (stamp <= 0 || age < -300000L || age > 48L * 3600000L) return "";
        JSONObject meteo = packet.getJSONObject("meteo");
        JSONObject current = meteo.getJSONObject("current");
        JSONObject units = meteo.getJSONObject("current_units");
        boolean fr = french();
        String city = packet.optString("ville", "").trim();
        if (city.length() > 100) city = city.substring(0, 100);
        StringBuilder s = new StringBuilder(tr("Bulletin Météo Atlas. ", "Meteo Atlas forecast. "));
        if (!city.isEmpty()) s.append(tr("Lieu : ", "Location: ")).append(city).append(". ");
        if (saved || age > 30L * 60000L) s.append(tr("Données enregistrées, non actualisées. ", "Saved data, not live. "));
        String iso = current.optString("time");
        if (iso.length() >= 16) {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US);
            in.setLenient(false);
            in.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            SimpleDateFormat out = new SimpleDateFormat(fr ? "d MMMM yyyy 'à' HH 'heures' mm" : "MMMM d yyyy 'at' HH mm", fr ? Locale.FRANCE : Locale.US);
            out.setTimeZone(java.util.TimeZone.getTimeZone("UTC"));
            Date d = in.parse(iso.substring(0,16));
            s.append(tr("Observation du modèle : ", "Model conditions for ")).append(out.format(d))
                .append(tr(", heure locale. ", ", local time. "));
        }
        int code = current.optInt("weather_code", -1);
        if (code >= 0 && code <= 99) s.append(description(code, fr)).append(". ");
        double temp = current.optDouble("temperature_2m", Double.NaN);
        String u = units.optString("temperature_2m");
        String degrees = "°C".equals(u) ? tr(" degrés Celsius", " degrees Celsius")
                : "°F".equals(u) ? tr(" degrés Fahrenheit", " degrees Fahrenheit") : "";
        if (finite(temp) && !degrees.isEmpty()) s.append(tr("Température : ", "Temperature: ")).append(Math.round(temp)).append(degrees).append(". ");
        double hum = current.optDouble("relative_humidity_2m", Double.NaN);
        if (finite(hum) && hum >= 0 && hum <= 100)
            s.append(tr("Humidité : ", "Humidity: ")).append(Math.round(hum)).append(tr(" pour cent. ", " percent. "));
        double wind = current.optDouble("wind_speed_10m", Double.NaN);
        String wu = units.optString("wind_speed_10m");
        String windUnit = "km/h".equals(wu) ? tr(" kilomètres par heure", " kilometers per hour")
                : "m/s".equals(wu) ? tr(" mètres par seconde", " meters per second")
                : "mph".equals(wu) ? tr(" miles par heure", " miles per hour")
                : ("kn".equals(wu) || "knots".equals(wu)) ? tr(" nœuds", " knots") : "";
        if (finite(wind) && wind >= 0 && !windUnit.isEmpty()) s.append(tr("Vent : ", "Wind: ")).append(Math.round(wind)).append(windUnit).append(". ");
        JSONObject daily = meteo.optJSONObject("daily");
        if (daily != null) {
            JSONArray rain = daily.optJSONArray("precipitation_probability_max");
            JSONArray days = daily.optJSONArray("time");
            if (rain != null && days != null && iso.length() >= 10 && days.length() > 0
                    && iso.substring(0,10).equals(days.optString(0))) {
                double r = rain.optDouble(0, Double.NaN);
                if (finite(r) && r >= 0 && r <= 100) s.append(tr("Pour cette date, probabilité horaire maximale de précipitations : ",
                        "For this date, highest hourly precipitation probability: ")).append(Math.round(r)).append(tr(" pour cent. ", " percent. "));
            }
        }
        s.append(tr("Prévisions indicatives. Consultez les alertes officielles en cas de risque.",
                "Forecasts are indicative. Consult official warnings when needed."));
        return s.toString();
    }

    private static String description(int code, boolean fr) {
        if (code == 0) return tr("Ciel dégagé", "Clear sky");
        if (code <= 2) return tr("Partiellement nuageux", "Partly cloudy");
        if (code == 3) return tr("Couvert", "Overcast");
        if (code == 45 || code == 48) return tr("Brouillard", "Fog");
        if (code >= 51 && code <= 57) return tr("Bruine", "Drizzle");
        if (code >= 61 && code <= 67 || code >= 80 && code <= 82) return tr("Pluie possible", "Possible rain");
        if (code >= 71 && code <= 77 || code == 85 || code == 86) return tr("Neige possible", "Possible snow");
        if (code >= 95 && code <= 99) return tr("Orages possibles", "Possible thunderstorms");
        return tr("Conditions non précisées", "Unspecified conditions");
    }
}
