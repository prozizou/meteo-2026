# Atlas Data Saver — phase 3

## Modes

- Off (default): preserves the existing foreground refresh behavior.
- Automatic: uses Android's metered-network classification (not a mobile/Wi-Fi assumption).
- Always: applies on all networks.

When active, automatic opening and saved-city selection can reuse a matching, compatible local snapshot less than 30 minutes old. A known GPS fix must be within 1 km of the stored self location; on automatic opening the last known position may be used without a fresh fix and is labelled as such. Explicit refresh, pull-to-refresh and the My Location button bypass the reuse policy, but retain the offline fallback. The 16-day forecast and existing air-quality/astronomy requests are retained on actual downloads.

The rain map becomes an explicit full-screen action; no automatic map WebView is started in this mode. Closing full-screen radar destroys its WebView. On a reused snapshot, the current-data warning banner and Intelligence remain hidden; the date and refresh prompt are shown. Offline mode still takes precedence. Background alert and widget scheduling, including the existing 30-minute interval, are unchanged. Automatic mode is evaluated during requests/rendering, not by a continuous network listener. Savings are not measured yet; no percentage is claimed.

## NWS

Import AtlasDataSaver.java and reconcile the exported MainActivity.java and Radar.java changes with the corresponding Java/logic in NWS before regenerating. Binary Sketchware logic/view unchanged. New text is French/English with English fallback. No new permissions, dependencies or services.

## Manual validation (not run)

- Off vs Automatic on metered cellular, metered Wi-Fi, unmetered Wi-Fi; Always on both.
- Verify an opening with compatible cache <30 min issues no foreground forecast, geolocation or map requests; cache >=30 min triggers normal download.
- Switch saved cities, switch units, corrupt cache, simulate position movement >1 km and airplane mode; ensure no incorrect location or unit is displayed.
- Refresh manually with a fresh cache; verify weather requests proceed and the timestamp is updated after success.
- Verify opening/closing radar in Data Saver with a network trace; no WebView request until tap, no continuing polling after dismiss.
- Change mode, theme and language, then restart; verify settings persisted and no duplicate cards.
- Confirm existing background alert and widget behavior unaffected. Use Android Studio Network Inspector or equivalent to measure transferred bytes before/after, keeping identical places and forecast settings.
- Compile/test on Android 7–16 before release.

No Android build or runtime/network benchmark executed.
