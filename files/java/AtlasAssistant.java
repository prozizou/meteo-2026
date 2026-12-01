package com.meteo.atlas;

import android.app.Activity;
import android.app.AlertDialog;
import android.graphics.Typeface;
import android.text.InputFilter;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import org.json.JSONArray;
import org.json.JSONObject;
import java.text.Normalizer;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

/** Local question/answer interface. No generative AI, network or stored conversation. */
public final class AtlasAssistant {
    private static final String TAG = "atlas_assistant_card";
    private static final long HOUR = 3600000L;
    private final Activity activity;
    private View card;
    private AlertDialog dialog;

    public AtlasAssistant(Activity activity) { this.activity = activity; }

    private static String tr(String fr, String en) { return AtlasOffline.tr(fr, en); }
    private static final String[][] QUESTIONS = {
        {"Va-t-il pleuvoir aujourd'hui ?", "Will it rain today?"},
        {"Va-t-il pleuvoir demain ?", "Will it rain tomorrow?"},
        {"Quelles températures demain ?", "What are tomorrow's temperatures?"},
        {"Quel vent demain ?", "How windy will it be tomorrow?"},
        {"Quelle est la qualité de l'air ?", "What is the air quality?"},
        {"Quand le soleil se lève et se couche ?", "When are sunrise and sunset?"},
        {"Quel créneau météo pour sortir ?", "When might weather be favorable outdoors?"}
    };
    private static String question(int i) { return tr(QUESTIONS[i][0], QUESTIONS[i][1]); }
    private static String normalize(String s) {
        return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", " ").trim();
    }
    private static int intent(String s) {
        String n = normalize(s);
        for (int i=0; i<QUESTIONS.length; i++)
            for (String q : QUESTIONS[i]) if (n.equals(normalize(q))) return i;
        String[][] aliases = {
            {"pluie aujourd hui", "rain today", "pleuvra t il aujourd hui"},
            {"pluie demain", "rain tomorrow", "pleuvra t il demain"},
            {"temperature demain", "temperatures demain", "temperature tomorrow", "fera t il chaud demain"},
            {"vent demain", "wind tomorrow", "rafales demain"},
            {"qualite de l air", "air quality", "aqi", "poussiere", "dust"},
            {"soleil", "sunrise sunset", "lever coucher du soleil"},
            {"sortir", "activites exterieures", "outdoor activities"}
        };
        for (int i=0; i<aliases.length; i++)
            for (String a : aliases[i]) if (n.equals(a)) return i;
        return -1;
    }

    public void hide() {
        if (dialog != null) { dialog.dismiss(); dialog = null; }
        if (card != null) card.setVisibility(View.GONE);
    }
    public void render(View anchor, final String raw, final boolean saved) {
        hide();
        if (card != null && card.getParent() instanceof ViewGroup)
            ((ViewGroup)card.getParent()).removeView(card);
        if (!(anchor.getParent() instanceof LinearLayout)) return;
        LinearLayout parent = (LinearLayout)anchor.getParent();
        View old = parent.findViewWithTag(TAG);
        if (old != null && old.getParent() == parent) parent.removeView(old);
        LinearLayout panel = new LinearLayout(activity);
        card = panel;
        panel.setTag(TAG);
        panel.setOrientation(LinearLayout.VERTICAL);
        int pad = dp(16);
        panel.setPadding(pad,pad,pad,pad);
        Theme.carte(panel, activity.getResources().getDisplayMetrics().density, 24);
        label(panel, "Atlas Assistant", 20, true, Theme.texte);
        label(panel, tr("Posez une question sur les prévisions de ce lieu.",
                "Ask a question about this location's forecast."), 14, false, Theme.texte2);
        Button open = button(panel, tr("Ouvrir l’assistant", "Open assistant"));
        open.setOnClickListener(v -> show(raw, saved));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.setMargins(0,dp(8),0,dp(12));
        parent.addView(panel,parent.indexOfChild(anchor)+1,p);
    }
    private int dp(int n) { return Math.round(n*activity.getResources().getDisplayMetrics().density); }
    private TextView label(LinearLayout panel, String text, int size, boolean bold, int color) {
        TextView v = new TextView(activity);
        v.setText(text); v.setTextSize(size); v.setTextColor(color);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        v.setPadding(0,dp(4),0,dp(8));
        panel.addView(v,new LinearLayout.LayoutParams(-1,-2));
        return v;
    }
    private Button button(LinearLayout panel, String text) {
        Button b = new Button(activity);
        b.setAllCaps(false); b.setText(text); b.setMinHeight(dp(48));
        b.setTextColor(Theme.BLANC); b.setBackground(Theme.arrondi(Theme.ACCENT,dp(14)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(6); panel.addView(b,p);
        return b;
    }
    private void show(final String raw, final boolean saved) {
        if (activity.isFinishing() || activity.isDestroyed()) return;
        if (dialog != null) dialog.dismiss();
        ScrollView scroll = new ScrollView(activity);
        LinearLayout body = new LinearLayout(activity);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(12),dp(20),dp(16));
        body.setBackgroundColor(Theme.carte);
        scroll.addView(body);
        String city = "";
        try { city = new JSONObject(raw).optString("ville"); } catch (Exception ignored) {}
        label(body, city, 17,true,Theme.texte);
        label(body, tr("Assistant local à questions prédéfinies. Les réponses concernent uniquement ce lieu.",
                "Local assistant with supported questions. Answers apply only to this location."),13,false,Theme.texte2);
        final TextView result = label(body, tr("Choisissez une question.", "Choose a question."),16,false,Theme.texte);
        result.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        result.setPadding(dp(12),dp(12),dp(12),dp(12));
        result.setBackground(Theme.arrondi(Theme.tuile,dp(14)));
        for (int i=0;i<QUESTIONS.length;i++) {
            final int q=i;
            button(body,question(i)).setOnClickListener(v -> result.setText(Langue.chiffres(answer(raw,saved,q))));
        }
        EditText input = new EditText(activity);
        input.setTextColor(Theme.texte); input.setHintTextColor(Theme.texte2);
        input.setHint(tr("Ex. pluie demain", "E.g. rain tomorrow"));
        input.setSingleLine(true);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(160)});
        input.setInputType(android.text.InputType.TYPE_CLASS_TEXT);
        body.addView(input,new LinearLayout.LayoutParams(-1,-2));
        button(body,tr("Demander", "Ask")).setOnClickListener(v -> {
            int q=intent(input.getText().toString());
            result.setText(q<0 ? tr("Question non reconnue. Utilisez une question proposée ; pour une autre ville, sélectionnez-la d’abord.",
                    "Question not recognized. Choose a suggested question; to ask about another city, select it first.")
                    : Langue.chiffres(answer(raw,saved,q)));
        });
        label(body,tr("Estimations, pas des alertes officielles ni une garantie de sécurité.",
                "Estimates, not official warnings or a safety guarantee."),12,false,Theme.texte2);
        dialog=new AlertDialog.Builder(activity).setTitle("Atlas Assistant").setView(scroll)
                .setPositiveButton(tr("Fermer","Close"),null).create();
        dialog.show();
    }

    private static String unavailable() { return tr("Données insuffisantes pour répondre. Actualisez la météo.",
            "Not enough data to answer. Refresh the forecast."); }
    private static double num(JSONArray a,int i) {
        return a==null || a.isNull(i) ? Double.NaN : a.optDouble(i,Double.NaN);
    }
    private static double field(JSONObject o,String k) { return o==null || o.isNull(k) ? Double.NaN : o.optDouble(k,Double.NaN); }
    private static boolean finite(double n) { return !Double.isNaN(n) && !Double.isInfinite(n); }
    private static String unit(JSONObject u,String k) { return u==null ? "" : u.optString(k); }
    private static SimpleDateFormat format(String pattern, TimeZone zone) {
        SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.US);
        f.setLenient(false); f.setTimeZone(zone); return f;
    }
    private static int index(JSONArray a,String value) {
        if (a==null) return -1;
        for(int i=0;i<a.length();i++) if(value.equals(a.optString(i)))return i;
        return -1;
    }
    private static TimeZone zone(JSONObject m) {
        String id=m.optString("timezone","");
        if(id.isEmpty()) return null;
        TimeZone z=TimeZone.getTimeZone(id);
        if ("GMT".equals(z.getID()) && !"GMT".equals(id)) return null;
        return z;
    }
    private static String localHour(JSONArray a,int i,String date) {
        String v=a==null?"":a.optString(i,"");
        return v.length()>=16 && v.startsWith(date+"T") ? v.substring(11,16) : "";
    }
    static String answer(String raw,boolean saved,int q) {
        try {
            JSONObject p=new JSONObject(raw);
            long stamp=p.optLong("maj",0), now=System.currentTimeMillis(), age=now-stamp;
            if(stamp<=0||age< -300000L||age>48*HOUR)return unavailable();
            JSONObject m=p.getJSONObject("meteo");
            String header=tr("Données téléchargées : ","Downloaded data: ")
                    +format("dd/MM/yyyy HH:mm",TimeZone.getDefault()).format(new Date(stamp))
                    +tr(" (heure du téléphone)."," (device time).");
            if(saved||age>30*60000L)header+=tr(" Données enregistrées, non actualisées."," Saved data, not live.");
            String text;
            if(q==4) text=air(p);
            else {
                TimeZone z=zone(m);
                if(z==null)return unavailable();
                if(q==6) text=outdoor(m,z,now,age);
                else {
                    Calendar cal=Calendar.getInstance(z);cal.setTimeInMillis(now);
                    if(q==1||q==2||q==3)cal.add(Calendar.DAY_OF_YEAR,1);
                    String date=format("yyyy-MM-dd",z).format(cal.getTime());
                    text=daily(m,q,date);
                }
            }
            return header+"\n\n"+text;
        }catch(Exception e){return unavailable();}
    }
    private static String daily(JSONObject m,int q,String date)throws Exception {
        JSONObject d=m.getJSONObject("daily"),u=m.optJSONObject("daily_units");
        int i=index(d.optJSONArray("time"),date);
        if(i<0)return unavailable();
        String prefix=date+" — ";
        if(q==0||q==1){
            double r=num(d.optJSONArray("precipitation_probability_max"),i);
            if(!finite(r)||r<0||r>100)return unavailable();
            return prefix+tr("Probabilité horaire maximale de précipitations : ","Highest hourly precipitation probability: ")
                    +Math.round(r)+" %. "+tr("Cela ne représente pas la probabilité de pluie sur toute la journée.",
                    "This is not the probability of rain across the whole day.");
        }
        if(q==2){
            double lo=num(d.optJSONArray("temperature_2m_min"),i),hi=num(d.optJSONArray("temperature_2m_max"),i);
            String a=unit(u,"temperature_2m_min"),b=unit(u,"temperature_2m_max");
            if(!finite(lo)||!finite(hi)||lo>hi||!a.equals(b)||(!"°C".equals(a)&&!"°F".equals(a)))return unavailable();
            return prefix+tr("Températures minimale et maximale prévues : ","Forecast low and high: ")
                    +Math.round(lo)+" – "+Math.round(hi)+" "+a+".";
        }
        if(q==3){
            double w=num(d.optJSONArray("wind_speed_10m_max"),i),g=num(d.optJSONArray("wind_gusts_10m_max"),i);
            String wu=unit(u,"wind_speed_10m_max"),gu=unit(u,"wind_gusts_10m_max");
            String s="";
            if(finite(w)&&w>=0&&finite(kmh(w,wu)))s+=tr("Vent maximal : ","Maximum wind: ")+Math.round(w)+" "+wu+". ";
            if(finite(g)&&g>=0&&finite(kmh(g,gu)))s+=tr("Rafales maximales : ","Maximum gusts: ")+Math.round(g)+" "+gu+".";
            return s.isEmpty()?unavailable():prefix+s;
        }
        if(q==5){
            String a=localHour(d.optJSONArray("sunrise"),i,date),b=localHour(d.optJSONArray("sunset"),i,date);
            if(a.isEmpty()&&b.isEmpty())return unavailable();
            return prefix+tr("Heures locales. ","Local times. ")+
                    (a.isEmpty()?"":tr("Lever : ","Sunrise: ")+a+". ")+
                    (b.isEmpty()?"":tr("Coucher : ","Sunset: ")+b+".");
        }
        return unavailable();
    }
    private static String air(JSONObject p){
        JSONObject a=p.optJSONObject("air");
        if(a==null)return unavailable();
        JSONObject c=a.optJSONObject("current"),u=a.optJSONObject("current_units");
        double aqi=field(c,"us_aqi"),dust=field(c,"dust");
        String s="";
        if(finite(aqi)&&aqi>=0)s+=tr("Indice de qualité de l’air US : ","US air quality index: ")+Math.round(aqi)+". ";
        if(finite(dust)&&dust>=0&&!unit(u,"dust").isEmpty())s+=tr("Poussière : ","Dust: ")+Math.round(dust)+" "+unit(u,"dust")+".";
        if(s.isEmpty())return unavailable();
        String t=c.optString("time","");
        return tr("Estimation du modèle, heure locale : ","Model estimate, local time: ")+t+"\n"+s;
    }
    private static double kmh(double v,String u){
        if("km/h".equals(u))return v;
        if("m/s".equals(u))return v*3.6;
        if("mph".equals(u))return v*1.609344;
        if("kn".equals(u)||"knots".equals(u))return v*1.852;
        return Double.NaN;
    }
    private static double celsius(double v,String u){
        if("°C".equals(u))return v;
        if("°F".equals(u))return (v-32)*5/9;
        return Double.NaN;
    }
    private static String outdoor(JSONObject m,TimeZone z,long now,long age)throws Exception{
        if(age>3*HOUR)return tr("Actualisez les prévisions avant de rechercher un créneau.",
                "Refresh the forecast before looking for a weather window.");
        JSONObject h=m.getJSONObject("hourly"),u=m.getJSONObject("hourly_units");
        JSONArray t=h.getJSONArray("time"),temp=h.optJSONArray("temperature_2m"),rain=h.optJSONArray("precipitation_probability"),
                wind=h.optJSONArray("wind_speed_10m"),gust=h.optJSONArray("wind_gusts_10m"),
                code=h.optJSONArray("weather_code"),day=h.optJSONArray("is_day");
        SimpleDateFormat f=format("yyyy-MM-dd'T'HH:mm",z), display=format("dd/MM HH:mm",z);
        int run=0,best=0,count=0;long previous=Long.MIN_VALUE,start=0,bestStart=0;
        for(int i=0;i<t.length();i++){
            String iso=t.optString(i);
            long ts;
            try {
                ts=f.parse(iso).getTime();
                if(!iso.equals(f.format(new Date(ts))))continue;
            } catch(Exception e){continue;}
            if(ts<now||ts>=now+24*HOUR)continue;
            double tc=celsius(num(temp,i),unit(u,"temperature_2m")),r=num(rain,i),
                    w=kmh(num(wind,i),unit(u,"wind_speed_10m")),g=kmh(num(gust,i),unit(u,"wind_gusts_10m")),
                    c=num(code,i),d=num(day,i);
            boolean complete=finite(tc)&&r>=0&&r<=100&&finite(w)&&w>=0&&finite(g)&&g>=0&&c>=0&&c<=99&&(d==0||d==1);
            if(complete)count++;
            if(ts!=previous+HOUR)run=0;
            if(complete&&d==1&&tc>=15&&tc<=32&&r<=20&&w<=30&&g<=45&&c<=3){
                if(run==0)start=ts;
                if(++run>best){best=run;bestStart=start;}
            }else run=0;
            previous=ts;
        }
        if(count<2)return unavailable();
        if(best<2)return tr("Aucun créneau d’au moins deux points horaires consécutifs répondant aux critères n’a été trouvé dans les données disponibles.",
                "No window of at least two consecutive hourly points matching the criteria was found in available data.");
        return tr("Créneau météo potentiellement favorable, heures locales : ","Potentially favorable weather window, local times: ")
                +display.format(new Date(bestStart))+" – "+display.format(new Date(bestStart+(best-1)*HOUR))
                +tr(". Estimation selon la température, le vent, la pluie et la lumière du jour. Vérifiez aussi les UV, la qualité de l’air et les alertes officielles.",
                ". Estimate based on temperature, wind, rain and daylight. Also check UV, air quality and official warnings.");
    }
}
