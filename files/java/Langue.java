package com.meteo.atlas;

import android.content.Context;
import android.content.res.Configuration;

import java.text.DecimalFormatSymbols;
import java.util.Locale;

/**
 * Météo Atlas — accès aux traductions.
 * Les textes sont dans les ressources Android : Resource Manager > values / values-xx > strings.xml
 * (clés préfixées par "meteo_"). Android choisit automatiquement la langue du téléphone ;
 * si elle n'est pas traduite, l'anglais (dossier values) est utilisé.
 */
public final class Langue {

    private static Context contexte;
    private static Locale choisie; // null = langue du téléphone

    /** Langues proposées dans les réglages : code du dossier values-xx + nom dans la langue. */
    public static final String[] CODES = {"en", "fr", "ar", "es", "pt", "de", "it", "nl", "ru", "uk", "pl", "tr", "fa", "ur", "hi", "bn",
            "in", "ms", "vi", "th", "zh-rCN", "zh-rTW", "ja", "ko", "sw", "ha", "yo", "wo", "ff", "am", "el", "ro", "cs", "sv", "iw", "hu",
            "da", "fi", "nb", "tl"};
    public static final String[] NOMS = {"English", "Français", "العربية", "Español", "Português", "Deutsch", "Italiano", "Nederlands",
            "Русский", "Українська", "Polski", "Türkçe", "فارسی", "اردو", "हिन्दी", "বাংলা", "Bahasa Indonesia", "Bahasa Melayu",
            "Tiếng Việt", "ไทย", "简体中文", "繁體中文", "日本語", "한국어", "Kiswahili", "Hausa", "Yorùbá", "Wolof", "Pulaar", "አማርኛ",
            "Ελληνικά", "Română", "Čeština", "Svenska", "עברית", "Magyar", "Dansk", "Suomi", "Norsk bokmål", "Filipino"};

    private Langue() {
    }

    /** À appeler une fois au démarrage (onCreate). */
    public static void init(Context c) {
        Context app = c.getApplicationContext();
        String code = app.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE).getString("langue", "");
        if (code.isEmpty()) {
            choisie = null;
            contexte = app;
        } else {
            choisie = construire(code);
            Configuration conf = new Configuration(app.getResources().getConfiguration());
            conf.setLocale(choisie);
            contexte = app.createConfigurationContext(conf);
        }
    }

    private static Locale construire(String code) {
        int r = code.indexOf("-r");
        return r > 0 ? new Locale(code.substring(0, r), code.substring(r + 2)) : new Locale(code);
    }

    /** Code de la langue choisie dans les réglages ("" = langue du téléphone). */
    public static String choix(Context c) {
        return c.getSharedPreferences("meteo_atlas", Context.MODE_PRIVATE).getString("langue", "");
    }

    /** Texte traduit : t("titre_jours") lit la ressource R.string.meteo_titre_jours. */
    public static String t(String cle) {
        if (contexte == null) return cle;
        int id = contexte.getResources().getIdentifier("meteo_" + cle, "string", contexte.getPackageName());
        return id == 0 ? cle : contexte.getString(id);
    }

    /** Texte traduit avec valeurs (%1$s, %2$d…), chiffres adaptés à la langue. */
    public static String f(String cle, Object... valeurs) {
        return chiffres(String.format(Locale.US, t(cle), valeurs));
    }

    /** Code ISO de la langue du téléphone (pour les services en ligne). */
    public static String code() {
        String l = locale().getLanguage();
        if (l.equals("iw")) return "he";
        if (l.equals("in")) return "id";
        if (l.equals("ji")) return "yi";
        return l.isEmpty() ? "en" : l;
    }

    /** Langues acceptées par ipwho.is. */
    public static String codeIp() {
        String c = code();
        if (c.equals("fr") || c.equals("es") || c.equals("de") || c.equals("ru") || c.equals("ja")) return c;
        if (c.equals("pt")) return "pt-BR";
        if (c.equals("zh")) return "zh-CN";
        return "en";
    }

    public static Locale locale() {
        return choisie != null ? choisie : Locale.getDefault();
    }

    /** Sens d'écriture défini dans les ressources (meteo_direction = rtl pour l'arabe, le persan, l'ourdou, l'hébreu). */
    public static boolean rtl() {
        return "rtl".equals(t("direction"));
    }

    /** Premier chiffre (0) utilisé par la langue : ٠ en arabe, ۰ en persan, ০ en bengali… */
    private static char zero() {
        if (code().equals("ar")) return '٠';
        try {
            return DecimalFormatSymbols.getInstance(locale()).getZeroDigit();
        } catch (Exception e) {
            return '0';
        }
    }

    private static char pourcent() {
        String c = code();
        return (c.equals("ar") || c.equals("fa") || c.equals("ur")) ? '٪' : '%';
    }

    /** Convertit 0-9 dans les chiffres de la langue du téléphone. */
    public static String chiffres(String s) {
        if (s == null) return null;
        char z = zero();
        char p = pourcent();
        if (z == '0' && p == '%') return s;
        StringBuilder b = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= '0' && c <= '9') b.append((char) (z + (c - '0')));
            else if (c == '%') b.append(p);
            else b.append(c);
        }
        return b.toString();
    }

    /** Même chose en gardant la mise en forme (gras, couleurs…) d'un texte enrichi. */
    public static CharSequence chiffres(CharSequence cs) {
        if (cs == null) return null;
        if (cs instanceof String) return chiffres((String) cs);
        char z = zero();
        char p = pourcent();
        if (z == '0' && p == '%') return cs;
        android.text.SpannableStringBuilder sb = new android.text.SpannableStringBuilder(cs);
        for (int i = 0; i < sb.length(); i++) {
            char c = sb.charAt(i);
            if (c >= '0' && c <= '9') sb.replace(i, i + 1, String.valueOf((char) (z + (c - '0'))));
            else if (c == '%') sb.replace(i, i + 1, String.valueOf(p));
        }
        return sb;
    }

    /** Parcourt l'écran et convertit les chiffres de chaque texte (si la langue a ses propres chiffres). */
    public static void convertir(android.view.View v) {
        if (v == null || (zero() == '0' && pourcent() == '%')) return;
        if (v instanceof android.widget.TextView && !(v instanceof android.widget.EditText)) {
            android.widget.TextView tv = (android.widget.TextView) v;
            CharSequence avant = tv.getText();
            if (avant != null) {
                CharSequence apres = chiffres(avant);
                if (!avant.toString().equals(apres.toString())) tv.setText(apres);
            }
        }
        if (v instanceof android.view.ViewGroup) {
            android.view.ViewGroup g = (android.view.ViewGroup) v;
            for (int i = 0; i < g.getChildCount(); i++) convertir(g.getChildAt(i));
        }
    }

    /** Libellé court d'une heure : "15h", "15:00", "١٥:٠٠"… */
    public static String libelleHeure(String hh) {
        return f("format_heure", hh);
    }

    /** Description d'un code météo WMO. */
    public static String meteo(int code) {
        if (code == 57) code = 56;
        if (code == 67) code = 66;
        if (code == 86) code = 85;
        if (code == 99) code = 96;
        String s = t("wmo_" + code);
        return s.startsWith("wmo_") ? t("wmo_inconnu") : s;
    }

    /** Points cardinaux (8 directions, en partant du nord). */
    public static String[] directions() {
        String[] d = t("directions").split(",");
        return d.length == 8 ? d : new String[]{"N", "NE", "E", "SE", "S", "SW", "W", "NW"};
    }
}
