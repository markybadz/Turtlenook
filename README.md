# Turtlenook: Phase 1 MVP (Android)

**Play title:** Turtlenook: Calm Plan for Kids
**Promise:** The calm plan built around your child.
**Tagline:** Big Feelings. Small Steps. Better Days.

Kotlin · Jetpack Compose · Material 3 · Room · offline-only. No internet permission, no ads,
no analytics, no accounts in the cloud. Every feature is unlocked; billing comes in a later phase.

---

## 1. Open and run it

1. Install the latest **Android Studio** (it bundles the JDK and Android SDK).
2. *File → Open…* and choose this `Turtlenook` folder (the one with `settings.gradle.kts`).
3. Let Gradle sync. It downloads AGP 8.13, Kotlin 2.2.21, Compose BOM 2025.09.01 and Room 2.7.2.
   If Studio suggests a newer AGP or library version, it is safe to accept.
4. Pick an emulator or a phone (Android 8.0 / API 26 or newer) and press **Run ▶**.

Command line: `./gradlew assembleDebug` builds `app/build/outputs/apk/debug/app-debug.apk`.

## 2. What is in Phase 1

| Feature | Where |
|---|---|
| Welcome, non-medical disclaimer, parental consent | `ui/onboarding/OnboardingScreens.kt` |
| Parent registration: name + PIN (PBKDF2-hashed, 5-try lockout) | `ParentSetupScreen`, `domain/PinHasher.kt`, `domain/PinLockout.kt`, `ui/parent/PinGateScreen.kt` |
| Child profile (nickname, optional age, animal avatar, comfort object), several children supported | `ui/parent/ChildEditScreen.kt` |
| Sensory preferences (sound, light, touch, colours, reduce motion, extra-quiet mode, breathing on/off and pace, sounds on or off) | `ui/parent/SensorySettingsScreen.kt` |
| **One-tap Calm Mode**: full-screen, bars hidden, screen kept on, dim toggle, comfort-object reminder, optional feelings row, child's own activities, "I'm done" always visible | `ui/calm/CalmModeScreen.kt` |
| Calming activities: 20 built-in (bubble breathing, digital glitter jar, finger-trace loop, generated soft sound, picture cards), parent switches on/off, reorders, adds their own | `data/db/SeedActivities.kt`, `ui/calm/ActivityScreen.kt`, `ui/parent/ActivityManagerScreen.kt`, `ActivityEditScreen.kt` |
| Emotion identification: 8 drawn feeling faces, child or parent-assisted (size + note), kind reply, Calm Mode offered not forced | `ui/child/EmotionCheckInScreen.kt`, `ui/components/FeelingFace.kt` |
| Daily feelings history (14 days, no scores), auto-deleted after 90 days | `ui/parent/FeelingsHistoryScreen.kt` |
| Meltdown guide (one tap from Child home, no PIN) incl. emergency numbers | `ui/parent/InfoScreens.kt` → `SafetyScreen` |
| **Teacher-share calm plan PDF** (preview, optional note, share sheet) | `ui/share/` |
| Erase all data / forgot-PIN reset (type ERASE to confirm) | `ParentSettingsScreen`, `PinGateScreen` |

## 3. Project layout

```
app/src/main/java/com/turtlenook/app/
├─ TurtlenookApplication.kt   AppContainer (manual DI), seeding, 90-day retention
├─ MainActivity.kt            Compose entry point
├─ domain/                    Pure Kotlin: enums, validation, PIN hashing, lockout
├─ data/db/                   Room entities, DAOs, database, built-in activity content
├─ data/repository/           Repositories (validation + error handling), session store
└─ ui/
   ├─ theme/                  Low-saturation palettes, no dynamic colour
   ├─ components/             Feeling faces, big tiles, PIN pad, shared widgets
   ├─ navigation/             NavHost + AppViewModel (parent / active child / sensory state)
   ├─ onboarding/  child/  calm/  parent/  share/
app/src/main/res/             strings (app name lives only here), icon, backup rules, FileProvider paths
app/src/test/                 JVM unit tests
app/src/androidTest/          Room/repository tests on a device or emulator
```

Database tables (Room, version 1): `parent`, `child_profile`, `sensory_preference`, `emotion_entry`,
`calming_activity`, `calming_plan_item`. Child rows cascade-delete everything that belongs to them, and
child queries are always scoped by `parent_id`. The schema JSON is exported to `app/schemas/` on build.
Before changing any table after release, add a Room `Migration` so families keep their data.

## 4. How to test

**Automated**
- `./gradlew testDebugUnitTest`: validation, PIN hashing and lockout, content-safety rules (13 tests).
- `./gradlew connectedDebugAndroidTest` (emulator running): starter plan, custom activity order,
  cascade delete, PIN never stored (4 tests).

**Manual walk-through (about 10 minutes)**
1. Fresh install → Welcome. "Continue" stays disabled until the consent box is ticked.
2. Parent setup: try PIN `1234` (rejected: sequence), `1111` (rejected), mismatched confirm (rejected), then a valid PIN.
3. Add a child with only a nickname → Sensory settings → set Light = "Very sensitive" (palette switches to Low light) → Finish.
4. Child home: tap **CALM**. Status bar hides, 6 activities show, "I'm done" exits at once. Tap 🌙 Dimmer: fewer choices, darker.
5. Open Bubble breathing, Glitter jar (tap to shake), Trace the loop. Turn on *Reduce motion* in Parent Mode and check they become still.
6. Soft sound: hidden until Parent Mode → Sensory → "Allow soft sounds". It fades in quietly; leaving the screen stops it.
7. "How I feel" → pick Angry → kind reply + "Find something calming". Pick Happy → no Calm Mode offer.
8. Parents/Guardian → wrong PIN 5 times → 30-second lock. Correct PIN → Parent Mode.
9. Calming activities: switch some off, move one to the top, add "Fish tank". Calm Mode reflects the changes.
10. Turn breathing off → Bubble breathing disappears from Calm Mode.
11. Feelings history shows today's check-ins; delete one.
12. Share calm plan → Create PDF and share → open it in a PDF viewer.
13. Airplane mode: everything still works.
14. Add a second child, switch between them, delete one. Parent settings → Erase all data → back to Welcome.

## 5. Renaming or changing the package id

- App name: `app/src/main/res/values/strings.xml` (`app_name`). Nothing else hard-codes it.
- Package id on Google Play: `applicationId` in `app/build.gradle.kts`. The Kotlin `namespace` can stay
  as is. Choose the final id before the first upload: it can never change after publishing.

## 6. Before uploading to Google Play

- Create an upload key (*Build → Generate Signed App Bundle*), keep the keystore out of git, and enable Play App Signing.
- Play Store icon (512×512): `store/turtlenook_play_icon_512.png`.
- Build `./gradlew bundleRelease` (R8 minify + resource shrinking are on).
- Target audience includes children → the app is in the **Families** programme: no ads SDK, no
  analytics SDK, no external links in Child Mode. Turtlenook already meets these. The manifest also
  strips `com.google.android.gms.permission.AD_ID`, so no library can add the advertising ID later.
  Before adding any SDK, check it is on Google's Families self-certified list.
- **Data safety form:** "No data collected" and "No data shared" are accurate for this build (no internet permission; the calm-plan PDF is only shared when the parent chooses to).
- A **privacy policy URL** is still required for apps aimed at children. `PRIVACY_POLICY.md` is a draft to host.
- Store text and screenshots must not claim to treat, cure, diagnose or prevent anything.
- `targetSdk 36` meets the Play requirement in force since 31 Aug 2026.
- Recommended before launch: content review by a licensed OT or developmental paediatrician, and supervised testing with 20–30 parents.

## 7. Not in Phase 1 (planned)

Episode journal and recovery tracking, visual routines and timers, parent dashboard and weekly reports,
rewards, cloud sync / Firebase, Premium billing, translations (move UI text into `strings.xml` first).
