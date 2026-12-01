# Atlas Offline — phase 2

## Behavior

- Saves the most recent successful weather payload per saved city (coordinate key) and separately for My Location.
- Cache-first preview when reopening or refreshing a known location; if no network, skips location detection and forecast requests. On HTTP failure, falls back to the matching snapshot.
- Clearly marks saved snapshots with a full download date/time (device timezone). My Location is labelled last known location, not a fresh GPS fix.
- Limits usable cached snapshots to 48 hours and the added cache to 20 locations including My Location; oversized snapshots above 512000 characters are not stored in the added cache. Evicts expired and oldest entries on writes.
- Rejects snapshots with incompatible temperature/wind units rather than relabeling old values. Legacy cache is migrated only if its source and coordinates match the requested location.
- Hides online radar, live warning banner and Atlas Intelligence when displaying a cached snapshot. Existing widget/notification schedules are not changed. Forecast cards remain snapshots of the original model run, not recomputed current weather; relative hourly/daily labels are replaced where applicable.
- No new API, permission, dependency, account or external storage. French/English; English fallback for other locales.
- Removing a saved city removes the added cache for that coordinate and a matching legacy foreground snapshot. The existing widget/background cache remains independent. Android Clear storage removes local application data.

## NWS integration

The exported Java MainActivity and new AtlasOffline.java are on the feature branch. Binary Sketchware logic/view files are unchanged. Import the helper in Java Manager if necessary and reconcile the full MainActivity changes in NWS's Java editor / corresponding blocks before regenerating; simply importing the helper does not wire it in. Confirm the exported Java survives regeneration. The existing project does not expose a Gradle build in this repository.

## Manual test matrix (not executed)

1. Load GPS location and two saved cities online. Enable airplane mode, restart, select each city, refresh; verify correct snapshot and full timestamp, no radar/live warning banner.
2. Choose an uncached city; ensure old city's weather is not shown under its name. Try a first launch without any cache.
3. Reconnect, refresh; verify status and live features return, with no duplicate cards.
4. Test HTTP failure while connected, rapid city changes and overlapping location callbacks.
5. Test expiry (48h), corrupted cache, incompatible units, 21+ locations and removal/re-addition of a city.
6. Switch theme, language and unit settings offline; check the snapshot is labelled, and wrong units are never silently displayed.
7. Test Android 7 through 16, accessibility, RTL and background alert/widget regression.

Android compilation and runtime tests are pending. No production release has been created.
