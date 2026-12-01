# Atlas Assistant — phase 5

Local, deterministic question/answer UI attached to the displayed weather snapshot. Seven suggested questions cover today's/tomorrow's highest hourly precipitation probability, tomorrow's min/max temperature and wind/gusts, air quality/dust, sunrise/sunset, and a potentially favorable outdoor window. A limited exact-phrase matcher supports French/English questions and aliases. It deliberately rejects unsupported questions rather than inventing answers, including questions about other places. Select a location first. No external AI, network request, account, new permission or conversation storage.

Dates are resolved in the forecast location's timezone. Units are taken from the payload. Missing data are omitted or produce an unavailable response. Saved data and download time are explicitly identified; snapshots older than 48 hours are rejected. Outdoor estimates require a snapshot no older than 3 hours and matching consecutive hourly samples in the next 24 hours. They are not a safety guarantee and do not incorporate hourly UV or air quality. Daylight and wind/rain/temperature thresholds are heuristic. Around DST transitions ambiguous local forecast timestamps may affect window selection. The dialog closes when the displayed forecast changes or the activity is destroyed. French/English interface; English fallback otherwise.

## NWS integration

Import AtlasAssistant.java and reconcile exported MainActivity.java with the corresponding code in NWS. Binary logic/view are unchanged. Confirm the earlier Atlas Voice manifest query is applied before compiling.

## Manual checks (not executed)

- Open assistant, tap each of seven questions, compare with displayed forecast JSON and correct units.
- Test French/English aliases, accents/punctuation, unsupported questions and other cities. No unsupported answer should be fabricated.
- Test location timezone versus phone timezone, midnight, tomorrow missing from forecast and DST.
- Test missing/null arrays, incomplete hours, no suitable weather window, old snapshots, offline and Data Saver modes.
- Verify dialog closes when location/data changes or screen is destroyed; no duplicate cards after refresh.
- Test dark/light and RTL, accessibility, font scaling and API 24–36.
- Verify no new network requests from assistant with a network trace.

No Android build or runtime tests have been executed.
