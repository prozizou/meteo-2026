# Atlas Intelligence — phase 1

This branch contains the Java helper and a hook in the exported MainActivity. The Sketchware `logic` file is binary; it was not modified. If NWS regenerates MainActivity from blocks, add the following line in the `_afficherMeteo` block, after the existing calls rendering the forecast and before the final status and `Langue.convertir(vscroll_main)`:

```java
AtlasIntelligence.render(this, linear_details, _donnees);
```

Import `files/java/AtlasIntelligence.java` in Java Manager if it is not already present. Do not add the call twice. The card uses the parent of `linear_details` if it is a LinearLayout, and replaces its previous instance. It reads the existing payload, has no new permission, dependency, API or network request. French and English are implemented; other locales currently fall back to English. It uses data units rather than current settings for cached values, and does not produce advice from data older than 3 hours at render time. It is a forecast heuristic, not an official warning or AI model.

## Manual checks (not executed)

- Compile signed test AAB from NWS; verify the hook survives regeneration and the card appears below weather details.
- Refresh, change location, switch light/dark theme and check there is only one card and its data reflects the displayed forecast.
- Test Celsius/Fahrenheit, km/h, m/s, mph and knots, partial/missing values, no network and cached data older than 3 hours.
- Test near midnight and time-zone/DST transitions; duplicated/skipped local hours may affect the approximate analysis window. Test French, English and RTL devices (English fallback for untranslated locales).
- Confirm a two-hour favorable forecast is treated as indicative, not a safety guarantee. Verify existing permissions and alerts are unchanged.

No Android build or device tests have been run. Do not publish to production before these checks.
