# Security & Privacy Policy

## Privacy Guarantee

Lexicon is engineered to keep all user activity strictly on-device across **both iOS and Android**:

- **No network requests** for dictionary search, entry lookup, learning modes, or pronunciation.
- **Android OS-enforced isolation:** `android/app/src/main/AndroidManifest.xml` does **not** request `android.permission.INTERNET`.
- **iOS Privacy Manifest:** [Lexicon/Resources/PrivacyInfo.xcprivacy](Lexicon/Resources/PrivacyInfo.xcprivacy) declares `NSPrivacyTracking = false` and zero collected data types.
- **No tracking, ads, or analytics SDKs.**
- **No accounts, logins, or cloud syncing.**
- **Local storage only:** Favourites, collections, personal notes, history, and spaced repetition progress live inside `user_data.sqlite` on the user's device.
- **Automated CI enforcement:** Both `ci.yml` (iOS) and `android-ci.yml` (Android) fail automatically if forbidden network or tracking APIs/permissions are introduced.

## Supported Versions

| Version | Platform | Supported |
| --- | --- | :---: |
| `1.0.x` | iOS 18.0+ | ✅ |
| `1.0.x` | Android 8.0+ | ✅ |

## Reporting a Vulnerability

If you discover a security or privacy issue (for example, an unintended data leak, SQL injection risk, or unsafe handling of exported files/database inputs):

1. Please **do not** open a public issue with exploit details.
2. Use GitHub's **Private Vulnerability Reporting** under the repository's **Security** tab.
3. Include a clear description, affected platform/file(s), and reproduction steps.

We aim to acknowledge reports promptly and release a fix as soon as verified.
