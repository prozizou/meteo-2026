# Audit Météo Pro Atlas 1.1

Static inspection completed; no Android compilation or runtime validation performed.

Corrections: cancel obsolete GPS requests, guard obsolete forecast/background results, refresh saved-data labels and expiry while the screen is visible, update the watched location on Data Saver cache hits, scope alert deduplication by location, clean up speech callbacks and radar resources, limit cache size and update draft privacy disclosures. A JVM test runner with 11 assertions is available in tests; it has not been executed.

The encrypted Sketchware logic was synchronized with the exported MainActivity.java: 16 existing moreblock bodies and initializeLogic's source block were replaced; extra private members and lifecycle overrides are carried in the last radar moreblock's raw Java source. AES round-trip was verified. The layout and existing 40 locale resources were retained; new module texts are French/English with English fallback. NWS project metadata is version 1.1 / code 15, app label Météo Pro Atlas, package com.meteo.atlas. Import/regenerate in NWS and verify the raw source block remains intact, the generated Java compiles, all five modules are visible, and lifecycle hooks are present. Confirm minSdk 24, targetSdk 36 and version code greater than the last Play upload.

Remaining: add the TTS visibility query at the manifest root (see docs/atlas-voice.md), test local voices, inspect merged manifest, run regression tests on devices, measure network use, verify third-party terms and Play Data Safety. No APK/AAB release or verified device compatibility is asserted. Do not commit or distribute signing credentials; select the original signing key locally.
