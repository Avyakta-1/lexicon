<div align="center">

<img src="docs/assets/icon.png" width="112" height="112" alt="Lexicon App Icon" />

# Lexicon

**A 100% offline, native English dictionary for iPhone & Android.**

Built with **Swift 6 / SwiftUI** on iOS and **Kotlin / Jetpack Compose** on Android — sharing a single SQLite/FTS5 dictionary engine. Zero ads, zero tracking, zero accounts, zero network dependencies.

[![iOS 18.0+](https://img.shields.io/badge/iOS-18.0%2B-111827?style=flat-square&logo=apple&logoColor=white)](https://developer.apple.com/ios/)
[![Swift 6](https://img.shields.io/badge/Swift-6.0-F05138?style=flat-square&logo=swift&logoColor=white)](https://swift.org/)
[![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](android/README.md)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose_M3-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](android/README.md)
[![License: MIT](https://img.shields.io/badge/License-MIT-2C4A6E?style=flat-square)](LICENSE)
[![Release](https://img.shields.io/github/v/release/Avyakta-1/lexicon?style=flat-square&color=2C4A6E)](https://github.com/Avyakta-1/lexicon/releases/latest)
[![iOS CI](https://img.shields.io/github/actions/workflow/status/Avyakta-1/lexicon/ci.yml?branch=main&style=flat-square&label=iOS%20CI)](https://github.com/Avyakta-1/lexicon/actions/workflows/ci.yml)
[![Android CI](https://img.shields.io/github/actions/workflow/status/Avyakta-1/lexicon/android-ci.yml?branch=main&style=flat-square&label=Android%20CI)](https://github.com/Avyakta-1/lexicon/actions/workflows/android-ci.yml)

[Download Android APK](https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/Lexicon-v1.0.0-android.apk) · [Latest Release](https://github.com/Avyakta-1/lexicon/releases/latest) · [Android Docs](android/README.md) · [Architecture](ARCHITECTURE.md) · [Attributions](ATTRIBUTIONS.md) · [Contributing](CONTRIBUTING.md) · [Report a Bug](https://github.com/Avyakta-1/lexicon/issues/new?template=bug_report.yml)

</div>

---

## Downloads

| Platform | Download | Notes |
| --- | --- | --- |
| **Android (8.0+)** | [**Lexicon-v1.0.0-android.apk**](https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/Lexicon-v1.0.0-android.apk) (~40.6 MB, `v1.0.1`) | Signed release APK (`debuggable=false`), bundled offline dictionary, zero `INTERNET` permission. |
| **iOS (18.0+)** | Build from Xcode (see [iOS Quick Start](#ios-quick-start)) | Requires [`lexicon.sqlite.gz`](https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/lexicon.sqlite.gz) (~29 MB). |
| **Dictionary DB** | [**lexicon.sqlite.gz**](https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/lexicon.sqlite.gz) (~29 MB compressed / ~79 MB raw) | Shared across both iOS and Android apps. |

---

## Screenshots (iOS)

| Light Mode | Dark Mode |
| :---: | :---: |
| <img src="docs/assets/home-light.png" width="280" alt="Lexicon Home Screen in Light Mode" /> | <img src="docs/assets/home-dark.png" width="280" alt="Lexicon Home Screen in Dark Mode" /> |

---

## Why Lexicon?

Most dictionary apps wrap web views, track every search, or lock core features behind subscriptions. **Lexicon** ships the entire indexed dictionary directly inside the app bundle so it opens instantaneously — even in Airplane Mode.

| Dataset Metric | Count | Verified Source |
| --- | ---: | --- |
| Headwords | `128,063` | Open English WordNet 2026 (`CC BY 4.0`) |
| Definitions / Senses | `185,181` | Open English WordNet 2026 (`CC BY 4.0`) |
| Words with Examples | `36,528` | Open English WordNet 2026 (`CC BY 4.0`) |
| US IPA Transcriptions | `40,077` | `ipa-dict` / `cmudict-ipa` (`MIT`) & OEWN 2026 |
| UK IPA Transcriptions | `11,752` | Open English WordNet 2026 (`CC BY 4.0`) |
| Etymology Lineages | `24,776` | Etymological WordNet (`CC BY-SA 3.0`) |
| Word of the Day Pool | `7,550` | Ranked with `FrequencyWords` (`CC BY-SA 4.0`) |

> **Zero GPL data.** British English `en_UK.txt` from `ipa-dict` (GPL 3.0-derived) is intentionally excluded. Full licensing terms live in [ATTRIBUTIONS.md](ATTRIBUTIONS.md) and inside both apps under **Settings → Data Sources & Licenses**.

---

## Features (iOS & Android)

- **Instant Local Search** — Exact lookup, inflection resolution (`aardwolves` → `aardwolf`), B-tree prefix autocomplete, FTS5 trigram substring matching, FTS5 definition search (with indexed `LIKE` fallback on older Android SQLite builds), and typo correction (Soundex + prefix bucket + Damerau-Levenshtein, plus offline `UITextChecker` on iOS).
- **Rich Editorial Entries** — Serif headwords (toggleable), US/UK IPA, parts of speech, numbered definitions, contextual examples, tappable synonyms/antonyms/related words, inflected forms, and multi-hop etymology lineages.
- **Personal Vocabulary** — Favourites, custom collections, personal notes, search & view history, and **CSV / JSON / Plain Text** export — persisted atomically on-device in SQLite.
- **4 Distinct Offline Learning Modes**
  - **Flashcards** — Spaced repetition (SM-2) flip cards with `Again / Hard / Good / Easy` intervals
  - **Active Recall** — Type the word from its definition with masked example sentences and progressive hints
  - **Word → Meaning** — 4-option multiple-choice definition quiz
  - **Meaning → Word** — 4-option multiple-choice word quiz
- **Offline Pronunciation**
  - **iOS:** On-device `AVSpeechSynthesizer` with automatic **Neural → Enhanced → Compact** voice ranking (novelty and robotic legacy Eloquence voices excluded), voice picker, speed control, and preview.
  - **Android:** On-device `TextToSpeech` prioritizing non-network high-quality voices, with accent and speed controls.
- **Word Discovery** — Deterministic offline **Word of the Day**, **Random Word**, and 6 curated **Explore Vocabulary** categories.
- **Accessibility & Design** — Light/Dark Mode (true OLED `#000000` dark mode), iOS 26-inspired floating Liquid Glass bottom tab bar and segmented controls on **both** iOS and Android, Dynamic Type / scalable fonts, VoiceOver / TalkBack labels, haptic feedback, and a clean 5-tab native layout (`Home`, `Search`, `Favourites`, `Learn`, `Settings`).

---

## Supported Devices

### iPhone (iOS 18.0+)
Works on every iPhone supporting **iOS 18 or later** (~85 MB app size):
- **iPhone 17 series:** iPhone 17, iPhone Air, iPhone 17 Pro, iPhone 17 Pro Max
- **iPhone 16 series:** iPhone 16e, iPhone 16, iPhone 16 Plus, iPhone 16 Pro, iPhone 16 Pro Max
- **iPhone 15 series:** iPhone 15, iPhone 15 Plus, iPhone 15 Pro, iPhone 15 Pro Max
- **iPhone 14 series:** iPhone 14, iPhone 14 Plus, iPhone 14 Pro, iPhone 14 Pro Max
- **iPhone 13 series:** iPhone 13 mini, iPhone 13, iPhone 13 Pro, iPhone 13 Pro Max
- **iPhone 12 series:** iPhone 12 mini, iPhone 12, iPhone 12 Pro, iPhone 12 Pro Max
- **iPhone 11 series:** iPhone 11, iPhone 11 Pro, iPhone 11 Pro Max
- **iPhone X series:** iPhone XR, iPhone XS, iPhone XS Max
- **iPhone SE:** 2nd generation (2020), 3rd generation (2022)

### Android (Android 8.0+ / API 26+)
Works on phones running **Android 8.0 Oreo or newer** (~40.6 MB signed release APK; extracts `lexicon.sqlite` once on first launch in ~1 second). Features the same floating Liquid Glass tab bar, true OLED Dark Mode, and segmented controls as the iOS version.

---

## Android Quick Start

### Install Directly (No Computer Needed)
1. Download [**Lexicon-v1.0.0-android.apk**](https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/Lexicon-v1.0.0-android.apk) on your Android phone.
2. Tap the downloaded APK and allow **Install unknown apps** if prompted.
3. Open **Lexicon** — it extracts the bundled dictionary locally on first launch and works 100% offline.

> **Verify APK Integrity:** Signed with V2 certificate `CN=Lexicon Dictionary, O=Avyakta, L=India, C=IN` (SHA-256: `2837fa7174ee18dd320f3da8f595965e8106772a9b6d0445d394ab9d89615754`). If upgrading from an early debug build, uninstall the old app once first. Third-party AV scanners may still flag newly sideloaded APKs outside Google Play despite zero `INTERNET` permission — see [CHANGELOG.md](CHANGELOG.md).

### Build from Source
See [android/README.md](android/README.md) for full details:
```bash
git clone https://github.com/Avyakta-1/lexicon.git
cd lexicon
curl -fsSL https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/lexicon.sqlite.gz \
  -o android/app/src/main/assets/lexicon.sqlite.bin
cd android
./gradlew testDebugUnitTest assembleDebug
```

---

## iOS Quick Start

### Prerequisites
- macOS with **Xcode 16+** (verified on Xcode 27.0 / Swift 6.4)
- **iOS 18.0+** deployment target
- Optional: [`xcodegen`](https://github.com/yonaskolb/XcodeGen) if adding or moving Swift source files

### 1. Clone & download the dictionary database
```bash
git clone https://github.com/Avyakta-1/lexicon.git
cd lexicon
curl -fsSL https://github.com/Avyakta-1/lexicon/releases/download/v1.0.0/lexicon.sqlite.gz \
  | gunzip > Lexicon/Resources/lexicon.sqlite
```

*(Or rebuild from source: `bash DataPipeline/download_sources.sh && python3 DataPipeline/build_lexicon_db.py && cp DataPipeline/lexicon.sqlite Lexicon/Resources/lexicon.sqlite`.)*

### 2. Open & run in Xcode
```bash
open Lexicon.xcodeproj
```
- **Simulator:** Pick any iPhone simulator (iOS 18.0+) and press **⌘R**.
- **Physical iPhone:** Enable **Automatically manage signing**, choose your **Team**, set a unique **Bundle Identifier**, set **Code Signing Allowed** to **Yes**, enable **Developer Mode** on your iPhone, press **⌘R**, and trust your certificate under **Settings → General → VPN & Device Management**.

### 3. Run unit tests
```bash
xcodebuild -project Lexicon.xcodeproj -scheme Lexicon \
  -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
```

> **Better offline voice tip:** Download Apple's **Enhanced** or **Premium** voices in **Settings → Accessibility → Read & Speak → Voices** — Lexicon automatically selects them.

---

## Project Structure

```text
lexicon/
├── Lexicon/              # Native iOS app (Swift 6, SwiftUI, SQLite/FTS5)
│   ├── App/              # @main entry point & 5-tab RootTabView
│   ├── Models/           # Sendable domain models (Word, Vocabulary, Learning)
│   ├── Services/         # SQLite engines, SM-2 scheduler, SpeechService, AppSettings
│   ├── DesignSystem/     # Theme, typography, haptics, reusable HIG components
│   ├── Features/         # Home, Search, Entry, Favourites, Learn, Settings
│   └── Resources/        # Assets.xcassets, Info.plist, PrivacyInfo.xcprivacy, Licenses/
├── LexiconTests/         # iOS XCTest suite
├── android/              # Native Android app (Kotlin, Jetpack Compose, Material 3)
│   ├── app/src/main/     # DictionaryDatabase, DatabaseInstaller, UserVocabularyStore, UI
│   ├── app/src/test/     # Android JVM unit tests
│   └── README.md         # Android setup & build guide
├── DataPipeline/         # download_sources.sh & build_lexicon_db.py (reproducible ETL)
├── .github/workflows/    # ci.yml (iOS) & android-ci.yml (Android APK + Release upload)
├── docs/assets/          # README screenshots & app icon
├── project.yml           # XcodeGen project specification
├── ARCHITECTURE.md       # System design & SQLite schema
├── ATTRIBUTIONS.md       # Full linguistic dataset credits & licenses
├── CHANGELOG.md          # Release history
├── CONTRIBUTING.md       # Contribution guidelines
└── SECURITY.md           # Privacy guarantees & vulnerability reporting
```

---

## Known Limitations
- **Closed-class words & proper nouns:** Built on Open English WordNet 2026 (`n`, `v`, `a`, `r`). Grammar function words (e.g. `the`, `and`, `because`, `with`, `she`, `they`) and proper names are not yet included.
- **Audio recordings:** Spoken pronunciation uses on-device speech synthesis (`AVSpeechSynthesizer` / `TextToSpeech`) rather than bundled studio recordings (128k MP3 recordings would add ~1.2–2.5 GB).
- **UK IPA & Etymology coverage:** UK IPA (`11,752` words) comes solely from OEWN 2026; etymology (`24,776` headwords) is shown wherever Etymological WordNet provides verified lineages and omitted elsewhere.

---

## Privacy & License
- **Privacy:** Zero ads, zero analytics, zero accounts, zero network calls. On **iOS**, [PrivacyInfo.xcprivacy](Lexicon/Resources/PrivacyInfo.xcprivacy) declares no tracking or collected data. On **Android**, `AndroidManifest.xml` does **not** request `android.permission.INTERNET`. See [SECURITY.md](SECURITY.md).
- **Source Code:** [MIT License](LICENSE).
- **Dictionary Data:** Retains original open licenses (`CC BY 4.0`, Princeton WordNet License, `MIT`, `CC BY-SA 4.0`, `CC BY-SA 3.0`) — see [ATTRIBUTIONS.md](ATTRIBUTIONS.md).
