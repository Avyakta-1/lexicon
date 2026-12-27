# Contributing to Lexicon

Thank you for your interest in improving **Lexicon**! Contributions — bug fixes, linguistic data improvements, accessibility enhancements, and documentation — are welcome for both **iOS** and **Android**.

## iOS Setup

1. Fork and clone:
   ```bash
   git clone https://github.com/<your-username>/lexicon-ios.git
   cd lexicon-ios
   ```
2. Download the offline dictionary database:
   ```bash
   curl -fsSL https://github.com/Avyakta-1/lexicon-ios/releases/download/v1.0.0/lexicon.sqlite.gz \
     | gunzip > Lexicon/Resources/lexicon.sqlite
   ```
3. Open `Lexicon.xcodeproj` in Xcode 16+ (or run `xcodegen generate` after adding/moving Swift files).
4. Run unit tests:
   ```bash
   xcodebuild -project Lexicon.xcodeproj -scheme Lexicon \
     -destination 'platform=iOS Simulator,name=iPhone 17 Pro' test
   ```

## Android Setup

1. Download the compressed dictionary database as `lexicon.sqlite.bin` (`.bin` prevents `aapt2` from stripping `.gz`):
   ```bash
   curl -fsSL https://github.com/Avyakta-1/lexicon-ios/releases/download/v1.0.0/lexicon.sqlite.gz \
     -o android/app/src/main/assets/lexicon.sqlite.bin
   ```
2. Run unit tests and assemble the debug APK (requires JDK 17):
   ```bash
   cd android
   ./gradlew testDebugUnitTest assembleDebug
   ```

## Engineering Principles

- **100% Offline-First:** Never introduce `URLSession`, `INTERNET` permission, streaming audio, remote APIs, or network dependencies for core dictionary features.
- **Privacy by Default:** No analytics, ads, tracking SDKs, or mandatory accounts.
- **Minimal Dependencies:** Prefer Apple and Android system frameworks over third-party SDKs.
- **Strict Safety:** iOS builds with `SWIFT_VERSION = 6.0` and `SWIFT_STRICT_CONCURRENCY = complete`.
- **License Hygiene:** Never commit GPL-licensed or unverified dictionary datasets. Every bundled dataset must be redistributable, documented in `ATTRIBUTIONS.md`, and include its license notice in both `Lexicon/Resources/Licenses/` and `android/app/src/main/assets/licenses/`.
- **No Fabricated Data:** Never invent missing definitions, IPA transcriptions, or etymologies — omit unavailable fields gracefully.

## Pull Request Checklist

- [ ] Relevant CI passes (`iOS CI` and/or `Android CI`).
- [ ] Unit tests pass locally where applicable.
- [ ] UI changes verified in both Light Mode and OLED Dark Mode.
- [ ] No personal signing teams, secrets, keystores, or large binary files (`*.sqlite`, `*.bin`, `*.gz`, `*.apk`) committed to git.
- [ ] `README.md` / `ARCHITECTURE.md` / `ATTRIBUTIONS.md` updated if applicable.

## Reporting Bugs & Requesting Features

Please use the [GitHub Issue Templates](https://github.com/Avyakta-1/lexicon-ios/issues/new/choose) and specify your platform (iOS/Android), OS version, and steps to reproduce.
