# Changelog

All notable changes to **Lexicon** will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.1] — 2026-12-27 (Android)

### Fixed
- **Back button navigation:** Added `BackHandler` support and tab history in `LexiconApp.kt` and `LearnScreen.kt`. Pressing Back or using the back gesture now pops `WordDetail`, `Topic`, `Collection`, `Licenses`, or active study sessions (**Flashcards**, **Active Recall**, **Quizzes**), then returns through previously visited tabs to **Home** before exiting the app.
- **Antivirus false positive ("Suspicious app found" in Avast Mobile Security):** Previously shipped a `debuggable=true` APK signed with the generic `Android Debug` key and an opaque `.bin` asset. Replaced it with:
  - A proper **signed Release APK** (`debuggable = false`, `versionCode = 2`, `versionName = "1.0.1"`) signed with a persistent 4096-bit RSA release key (`CN=Lexicon Dictionary, O=Avyakta, L=India, C=IN`, SHA-256: `2837fa7174ee18dd320f3da8f595965e8106772a9b6d0445d394ab9d89615754`).
  - A transparent, standard **`assets/lexicon.sqlite`** database instead of `assets/lexicon.sqlite.bin`, shrinking the APK download from ~47.1 MB to **~40.6 MB**.

### Note
Users upgrading from the earlier debug-signed APK should uninstall the old copy once before installing the signed release APK. Future releases use the same signing key and will upgrade in place.

---

## [1.0.0] — 2026-12-27

### Added — iOS (Swift 6 / SwiftUI)
- Native **Swift 6 / SwiftUI** iOS application (`iOS 18.0+`) with zero third-party Swift dependencies.
- Bundled offline SQLite + FTS5 dictionary database (`lexicon.sqlite`) containing:
  - **128,063** English headwords and **185,181** senses (Open English WordNet 2026, CC BY 4.0)
  - **40,077** US IPA and **11,752** UK IPA transcriptions (MIT `cmudict-ipa` + OEWN 2026; GPL data excluded)
  - **24,776** multi-hop etymology lineages (Etymological WordNet 2013-02-08, CC BY-SA 3.0)
  - **36,528** words with contextual example sentences
  - **7,550** curated Word of the Day candidates (ranked via FrequencyWords, CC BY-SA 4.0)
- Sub-millisecond local search: exact lookup, inflection reverse lookup, B-tree prefix autocomplete, FTS5 trigram substring matching, FTS5 definition search, and Damerau-Levenshtein + offline `UITextChecker` typo correction.
- Personal vocabulary persistence (`user_data.sqlite`): favourites, custom collections, personal notes, search/viewed history, and CSV/JSON/Plain Text export.
- 4 distinct offline learning modes: **Flashcards** (SM-2), **Active Recall** (typed input with masked examples and progressive hints), **Word → Meaning**, and **Meaning → Word**.
- On-device pronunciation via `AVSpeechSynthesizer` with automatic **Neural → Enhanced → Compact** voice ranking (novelty and robotic legacy Eloquence voices filtered out), voice picker, speaking speed presets, and preview control.
- Light/Dark Mode, toggleable New York serif headwords, Dynamic Type, VoiceOver accessibility, haptics, bespoke app icon, and `PrivacyInfo.xcprivacy`.

### Added — Android (Kotlin / Jetpack Compose)
- Full native **Android 8.0+** (`minSdk = 26`, `targetSdk = 37`) port sharing the exact same `lexicon.sqlite` dataset.
- **Zero `android.permission.INTERNET` permission** — 100% OS-enforced offline privacy.
- Runtime FTS5/trigram capability probe with automatic indexed `LIKE` fallback for older OEM SQLite builds.
- On-device `TextToSpeech` prioritizing high-quality non-network voices, with accent and speed controls.
- Full 5-tab parity (`Home`, `Search`, `Favourites`, `Learn`, `Settings`), including all 4 distinct learning modes, custom collections, notes, and CSV/JSON/Plain Text export.
- **iOS 26-inspired UI:** floating translucent Liquid Glass bottom tab bar, true OLED `#000000` Dark Mode, `#F2F2F7` Light grouped cards, `IosSegmentedControl` pickers, `0.5.dp` hairline dividers, floating glass `Offline` badge, and transparent edge-to-edge system bars.
- Adaptive vector app icon, bundled open-source license notices, and JVM unit tests (`LexiconUnitTest.kt`).
- Automated **Android CI** (`.github/workflows/android-ci.yml`) that verifies zero `INTERNET` permission, runs unit tests, asserts `assets/lexicon.sqlite.bin` is packaged inside the APK via `unzip -l`, and publishes `Lexicon-v1.0.0-android.apk` (~47 MB) directly to Release `v1.0.0`.

### Fixed
- **iOS:** Fixed `HomeView` Explore Vocabulary topic card navigation (`[Int]` → `NavigationPath`), corrected OEWN topic names (`object`, `emotion`, `perception`, `creation`, `temporal`), removed duplicate Practice Modes, refined toolbar `Offline` badge styling, and fixed robotic voice selection in `SpeechService`.
- **Android:** Stored the bundled database asset as `lexicon.sqlite.bin` (with GZIP magic-byte detection and fallback lookup) to prevent Android `aapt2` from stripping `.gz` extensions during packaging.
