# Color Flow

An Android puzzle game. Connect matching color dots with continuous flows and fill the whole board.

- 1000 levels from 5×5 to 12×12, each with exactly one solution, plus a daily challenge
- Classic, Time Challenge, Move Limit, Locked Cells, One-Way Flow and Color Mix levels
- Five themes, hints, undo and stars, all offline
- AdMob banner, interstitial and rewarded ads, and an optional one-time Pro purchase

## Project layout

| Path | What it holds |
| --- | --- |
| `core` | Game rules, uniqueness solver and level generator, in plain Kotlin |
| `app` | The Android app: Compose UI, view models, Room, ads and billing |
| `store/en-US` | Google Play text |
| `scripts` | Build checks that CI runs |

## Build and test

You need JDK 17 or newer and the Android SDK.

```
./gradlew :app:assembleDebug
./gradlew :core:test :app:testDebugUnitTest
```

The app tests also write the Play Store icon, feature graphic and screenshots to `app/build/store-listing`.

`./gradlew :core:generateLevels` rebuilds the level packs. Don't change them after a release, because players' results are stored by level number.

## Release

Set the public version in `version.properties`. GitHub Actions sets the version code from the run number, then tests, builds, signs and verifies the debug APK, release APK and AAB. Download them from the workflow run.

The workflow reads these repository settings:

| Kind | Names |
| --- | --- |
| Secrets | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` |
| Variables | `ADMOB_APP_ID`, `ADMOB_BANNER_ID`, `ADMOB_INTERSTITIAL_ID`, `ADMOB_REWARDED_ID` |

Without the AdMob variables the release shows Google's test ads, so set them before a public release. Pro needs a one-time product with the ID `pro_upgrade` in Play Console.

The Fredoka font is used under the [SIL Open Font License](licenses/Fredoka-OFL.txt).
