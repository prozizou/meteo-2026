# Atlas Voice — phase 4

Atlas Voice adds an accessible, user-initiated Listen/Stop button near the current weather card. It narrates the displayed location, timestamp, weather conditions, temperature, humidity, wind and daily maximum hourly precipitation probability when available. Missing values are omitted. Cached data are explicitly described as saved, not live. Snapshots older than 48 hours are rejected when playback is requested. The language of the bulletin is French when the app is French, English otherwise (including the other 38 app languages; translations are not implemented yet).

Only a matching installed Android TTS voice that reports no network requirement is selected. There is no app-managed speech API, microphone permission, recording, audio upload, automatic narration, or background playback. If there is no suitable local voice, the user is prompted to install one in Android settings. A third-party system TTS engine is responsible for its own behavior; verify offline behavior in airplane mode and review its privacy practices before release. Playback is stopped when data change, the screen is stopped/destroyed, or the user taps Stop. Engine initialization is deferred until the user taps Listen.

## Required Android manifest integration

For target API 30 and above, Android documents a package visibility query for the TTS service: https://developer.android.com/reference/android/speech/tts/TextToSpeech.Engine

Add this to the generated AndroidManifest.xml as a direct child of manifest (NOT inside application; merge into an existing queries element if present):

```xml
<queries>
    <intent>
        <action android:name="android.intent.action.TTS_SERVICE" />
    </intent>
</queries>
```

The existing NWS Injection/androidmanifest/app_components.txt is for application children and is not a valid place for this query. The manifest-root injection format was not verified in this repository. The query must therefore be configured in NWS's manifest editor or the exported Android project and checked in the final merged manifest. Do not request QUERY_ALL_PACKAGES.

## NWS integration

Import files/java/AtlasVoice.java and reconcile the MainActivity.java changes in NWS, including onStop and onDestroy lifecycle hooks, _afficherMeteo and _masquerDonneesMeteo. Binary logic/view unchanged. Verify the generated Java and manifest before building.

## Manual tests (not executed)

- API 24 and API 30–36 with French/English offline voice installed; enable airplane mode and play a cached bulletin. Confirm no app network request attributable to speech.
- Missing voice, disabled engine, network-only voice, failed initialization, repeated rapid Listen/Stop, slow initialization and unsupported app language; check clear failure or English fallback.
- Refresh, switch location, go Home, rotate/recreate, and finish activity during narration; check that old speech stops and engine resources are released.
- Celsius/Fahrenheit and all wind units, missing optional fields, invalid or old snapshot, dates around midnight; verify spoken values match displayed snapshot.
- Verify accessibility, RTL, volume, media interruptions, dark/light appearance, privacy disclosure and Google Play Data Safety against actual final TTS engine behavior.
- Build signed test AAB and inspect merged manifest. No Android compilation, audio playback or device tests performed in this repository.
