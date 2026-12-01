package com.meteo.atlas;

import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Locale;

/** JVM checks of the non-UI forecast answer and bulletin code. */
public final class AtlasForecastChecks {
    private static int checks;
    private static void expect(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
        checks++;
    }
    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.ENGLISH);
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        String tomorrow = LocalDate.now(ZoneOffset.UTC).plusDays(1).toString();
        JSONObject d = new JSONObject().put("time", new JSONArray().put(today).put(tomorrow))
            .put("precipitation_probability_max", new JSONArray().put(10).put(65))
            .put("temperature_2m_min", new JSONArray().put(22).put(23))
            .put("temperature_2m_max", new JSONArray().put(31).put(34))
            .put("sunrise", new JSONArray().put(today+"T07:10").put(tomorrow+"T07:10"))
            .put("sunset", new JSONArray().put(today+"T18:26").put(tomorrow+"T18:26"));
        JSONObject current = new JSONObject().put("time",today+"T12:00")
            .put("weather_code",0).put("temperature_2m",26)
            .put("relative_humidity_2m",30).put("wind_speed_10m",15);
        JSONObject m = new JSONObject().put("timezone","UTC").put("daily",d)
            .put("current",current).put("current_units",new JSONObject()
                .put("temperature_2m","°C").put("wind_speed_10m","km/h"))
            .put("daily_units",new JSONObject().put("temperature_2m_min","°C").put("temperature_2m_max","°C"));
        JSONObject p = new JSONObject().put("ville","Test City").put("maj",System.currentTimeMillis()).put("meteo",m);
        expect(AtlasAssistant.answer(p.toString(),false,0).contains("10 %"),"today rain");
        expect(AtlasAssistant.answer(p.toString(),false,1).contains("65 %"),"tomorrow rain");
        expect(AtlasAssistant.answer(p.toString(),false,2).contains("23 – 34 °C"),"tomorrow temperature");
        expect(AtlasAssistant.answer(p.toString(),true,5).contains("07:10"),"sunrise");
        expect(AtlasAssistant.answer(p.toString(),true,4).contains("Not enough data"),"missing air data");
        expect(AtlasAssistant.answer(p.toString(),true,0).contains("Saved data, not live"),"saved label");
        expect(AtlasVoice.bulletin(p.toString(),false).contains("26 degrees Celsius"),"voice temperature");
        expect(AtlasVoice.bulletin(p.toString(),true).contains("Saved data, not live"),"voice saved label");
        current.remove("temperature_2m");
        expect(!AtlasVoice.bulletin(p.toString(),true).contains("0 degrees Celsius"),"missing temperature not zero");
        p.put("maj",System.currentTimeMillis()-49L*3600000L);
        expect(AtlasAssistant.answer(p.toString(),true,0).contains("Not enough data"),"expired answer");
        expect(AtlasVoice.bulletin(p.toString(),true).isEmpty(),"expired narration");
        System.out.println("Passed "+checks+" forecast checks");
    }
}
