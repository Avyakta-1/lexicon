# Lexicon for Android

Native **Kotlin + Jetpack Compose + Material 3** port of **Lexicon**, sharing the exact same **100% offline** SQLite dictionary database (`128,063` real English headwords, `185,181` senses, IPA, etymology, and examples).

## Privacy Guarantee
`AndroidManifest.xml` does **not** request `android.permission.INTERNET`. Every lookup, search, quiz, flashcard review, and spoken pronunciation runs strictly on-device.

## Features
- **Instant Local Search:** exact lookup, inflection resolution (`aardwolves` → `aardwolf`), B-tree prefix search, FTS5 trigram substring & definition search (with automatic indexed `LIKE` fallback on older OEM SQLite builds), and Soundex + Damerau-Levenshtein typo tolerance
- **Editorial Word Entries:** Serif headwords (toggleable), US/UK IPA chips, offline `TextToSpeech` pronunciation (ranks high-quality non-network voices first), clickable synonyms/antonyms/related words, forms, and multi-hop etymology lineages
- **Personal Vocabulary:** Favourites, custom collections, personal notes, viewed & search history, and **CSV / JSON / Plain Text** export via the Android Share Sheet
- **4 Distinct Offline Practice Modes:**
  1. **Flashcards** — SM-2 spaced repetition flip cards
  2. **Active Recall** — type the word from its meaning with masked examples and progressive hints
  3. **Word → Meaning** — 4-option definition quiz
  4. **Meaning → Word** — 4-option word quiz
- **Settings:** System/Light/Dark theme, Serif toggle, expand examples toggle, US/UK accent, speaking speed (`Slow` / `Clear` / `Natural`), preview button, daily goal, haptics, privacy guarantee, database stats, and bundled license notices

## Requirements
- Android **8.0+** (`minSdk = 26`, `targetSdk = 37`)
- JDK **17**
- Android SDK `platforms/android-37.0` and `build-tools/36.1.0`

## Setup & Build

1. Place `lexicon.sqlite.gz` (~29 MB, from GitHub Releases or `DataPipeline/`) at:
   ```text
   android/app/src/main/assets/lexicon.sqlite.bin
   ```
   *(Renamed to `.bin` so Android's `aapt2` does not strip the `.gz` extension during packaging.)*
   On first launch, Lexicon extracts it atomically into internal app storage (`filesDir/lexicon.sqlite`).
2. Build debug APK & run unit tests:
   ```bash
   cd android
   export JAVA_HOME=/opt/homebrew/opt/openjdk@17/libexec/openjdk.jdk/Contents/Home
   ./gradlew testDebugUnitTest assembleDebug
   ```
3. Install on a connected Android phone (USB debugging enabled):
   ```bash
   adb install -r app/build/outputs/apk/debug/app-debug.apk
   ```
