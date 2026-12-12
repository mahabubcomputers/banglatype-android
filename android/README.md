# BanglaType for Android (phonetic keyboard)

Kotlin port of the Windows engine (`../engine.py`), using the same layout JSON files.
No libraries, no INTERNET permission. Bijoy is **not** bundled (see "Legal" below).

## Build without installing anything (GitHub Actions)
Push the repository to GitHub. The workflow `.github/workflows/android.yml` compiles the app, runs the unit tests and
builds a debug APK on GitHub's machines. Open the *Actions* tab -> the latest *Android* run -> *Artifacts*:
`banglatype-debug-apk` (install it on a phone) and `android-test-report`. If a step fails, open it and copy the red
error lines: that is the compile output this project has never had.

## Open and run
1. Install Android Studio. **File → Open →** this `android` folder, let Gradle sync.
   (If Studio offers to update the Android Gradle Plugin / compileSdk, accept.)
2. Run on a phone or emulator. Open the app → *Open settings* → enable **BanglaType** → *Change keyboard* → pick it.
3. Unit tests (engine, same cases as the Python tests): right-click `app/src/test` → *Run Tests*.

## Before you publish
* Change `applicationId` in `app/build.gradle.kts` (it can never be changed after publishing).
* Raise `targetSdk`/`compileSdk` to what Play Console currently requires.
* Build a signed bundle: **Build → Generate Signed App Bundle** (keep the keystore + passwords safe: backups!).
* Host `PRIVACY.md` somewhere with a public URL (e.g. GitHub Pages) and paste the link into Play Console.
* Store listing needs: 512×512 icon (`store/icon-512.png`, re-make it with a nicer font if you like),
  a 1024×500 feature graphic, 2+ phone screenshots, short and full description.
* New personal developer accounts must run a closed test (12+ testers, 14 days) before production; check Play Console for the current rules.

## Legal
* Don't ship the Bijoy layout (`src/test/resources/bijoy.json` is for unit tests only) without permission from its rights holder.
* Don't use "Avro" or "Bijoy" in the app name, icon or store title.

## Themes
The app screen has a *থিম* section (follow phone, light, dark, AMOLED, green, blue). The keyboard picks the choice up the next
time it opens. Colours are in `Theme.kt`; `ThemeTest` checks every palette is readable (WCAG 4.5:1).

## Known limitations of v1
No auto-capitalisation, emoji, one-handed mode, themes or settings screen yet. In Bangla mode `.` types `।`
(switch to EN or use the ?123 page for a plain full stop).
