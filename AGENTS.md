# AGENTS.md

## Build Commands

- `./gradlew assembleDebug` - Build debug APK
- `./gradlew assembleRelease` - Build release APK
- `./gradlew copyApkToRoot` - Build debug APK and copy to root as `UNGKER.apk`
- `./gradlew test` - Run unit tests

## Architecture

- **Single-module** Android app (root project includes only `:app`)
- **Package**: `com.ungker.ungkeh`
- **Compile/Target SDK**: 36, **Min SDK**: 24
- **Java**: 11

## Toolchain

- **Gradle**: 9.4.1 (wrapper in `gradle/wrapper/`)
- **Kotlin**: 2.2.10 with Compose compiler plugin
- **AGP**: 9.2.1
- Dependencies in `gradle/libs.versions.toml`

## File Summary

### Activities (Entry Points)
| File | Fungsi |
|------|--------|
| `MainActivity.kt` | Main screen UI, dashboard stats, navigation to features |
| `OnboardingActivity.kt` | First-run setup, one step per screen (`Langkah`); answers kept in `ONBOARDING_DRAF` until finished |
| `LockActivity.kt` | Generic lock screen with Quran reading challenge |
| `SholatLockActivity.kt` | Forced lock screen during prayer times |
| `SocialMediaLockActivity.kt` | Lock screen for social media/time limit exceeded |
| `DeepFrictionActivity.kt` | Extra friction overlay for categories (game, video) |

### Services
| File | Fungsi |
|------|--------|
| `UngkerService.kt` | Background foreground service - monitors app usage, manages locks |
| `UngkerAccessibilityService.kt` | Accessibility service - detects blocked apps, shows lock overlay |
| `BootReceiver.kt` | Starts UngkerService on device boot |

### Managers (Business Logic)
| File | Fungsi |
|------|--------|
| `UnlockManager.kt` | Quran unlock logic (5 pages = 30 min unlock) |
| `DeepFrictionManager.kt` | Deep friction logic for categories (social media, game, video) |
| `CreditUtils.kt` | Credit/time management (max 1 hour, daily reset) |
| `CompatibilityUtils.kt` | Device-specific checks (Xiaomi, Oppo, Vivo, Huawei) |

### Data Layer
| File | Fungsi |
|------|--------|
| `data/PreferenceManager.kt` | SharedPreferences wrapper (credit, blocked apps, settings) |
| `data/QuranRepository.kt` | Quran data access abstraction |
| `QuranDatabaseHelper.kt` | SQLite helper; table `ayat` (Tanzil Uthmani text, tajweed ranges, page) for the reader, `chapters` (plain spelling) for quizzes and voice matching. Raise `DATABASE_VERSION` when the asset changes; rebuild it with `tools/buat_quran.py` |

### UI Components
| File | Fungsi |
|------|--------|
| `ui/MainViewModel.kt` | ViewModel for MainActivity |

### Feature Screens
| File | Fungsi |
|------|--------|
| `Mushaf.kt` | Quran reader, list by surah or juz, `Tajwid` colors |
| `Profile.kt` | Profile, badges, settings, `DialogIzin` (promise/parent password) |
| `Statistic.kt` | Usage calculation, weekly chart and details shown in the "Layar" tab |
| `Quizzes.kt` | Islamic quizzes |
| `Applist.kt` | "Layar" tab: usage summary, locked/unlocked app list, unlock dialogs |
| `Berandawidgets.kt` | "Hari ini" tab: sky header, access time, setup warnings |

### Utilities
| File | Fungsi |
|------|--------|
| `Jadwalsholat.kt` | `waktuSholat()`: the only source of today's prayer times; 7 days from AlAdhan (`perbaruiJadwal()`), otherwise calculated |
| `Prayerutils.kt` | Offline prayer time calculation, city list, city search (Open-Meteo), GPS |
| `LocaleManager.kt` | i18n (English/Indonesian) |
| `Theme.kt` | `UngkerTheme`: colors, fonts, shapes for all activities |
| `Layarpenuh.kt` | Immersive mode: `LayarPenuh()` (called by the theme and every dialog), `hindariAtas()`, `tepiLayar` |
| `Langit.kt` | Prayer-period colors, `hitungLangit()`, `BidangLangit` sky panel, `luntur()` soft edge between color areas |
| `Transisi.kt` | Shared transitions: `Ganti`, `AngkaHidup`, `menutup()`, `geser()`, `meluncur()` |
| `Widget.kt` | Home screen widgets (2x1): prayer times and reading streak; redrawn by `perbaruiWidget()` |
| `Kerangkakunci.kt` | `KerangkaKunci`: shared layout of all lock screens |
| `PrayerNotificationReceiver.kt` | Prayer time notification receiver |
| `SplashScreen.kt` | Splash screen composable |
| `ClaudeApiClient.kt` | Claude API client (unused?) |

### Models
- `data/Verse.kt`, `ChapterMeta.kt` - Quran data classes

## UI Redesign

Direction, rules and status: `plan/README.md`.

## Testing

- Unit tests in `app/src/test/java/`
- Example: `ExampleUnitTest.kt`
- Run: `./gradlew test`