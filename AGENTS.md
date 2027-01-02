# Koma (copymanga-v2) Engineering Guide

## Module Layout
- `:app` — Application entry, Voyager navigation, screens (`discover`, `detail`, `bookshelf`, `history`, `settings`, `profile`, `novel`, `cartoon`, `portrait`, `download`, `comment`), and Koin DI wiring.
- `:core:design` — Material 3 theme (`CmTheme`, 4 WCAG-AA accent palettes), design tokens (`CmTokens`, `CmSpace`, `CmRadius`), adaptive layout (`LocalCmWindowLayout`), glass surfaces (`Haze`), and shared UI components.
- `:core:network` — CopyManga HTTP client (`CopyMangaApiService`, `CopyMangaApiTransport`), failover line manager, auth/token helpers, and Kotlinx Serialization DTOs.
- `:core:data` — SQLDelight local database (`CopyMangaDatabase`), `BookshelfRepository`, `HistoryRepository`, `DownloadRepository`, `ChapterStorage`, `ReaderPreferences`, and local backup/restore (`LocalBackupService`).
- `:feature:reader` — Native comic reader (`ReaderActivity`, `ReaderScreenContent`, `ReaderViewModel`, `ReaderOverlays`, `WebtoonViewer`, `PagerViewer`, `DoublePageSpreadPlanner`).

## Build & Verification
- **JDK**: Always use **JDK 21** (on Windows, ensure `JAVA_HOME` points to Temurin 21 before running `.\gradlew.bat`).
- **Debug package ID**: `io.github.noctyn.koma.dev`
- **Core commands**:
  - Unit tests: `./gradlew testDebugUnitTest`
  - Debug build: `./gradlew assembleDebug`
  - Android Lint: `./gradlew lintDebug`
- All three checks run automatically in `.github/workflows/ci.yml` on `push` / `pull_request` to `main`.

## Coding Conventions
- Keep single Kotlin files focused (~400–800 lines). Split large screens into `Screen`, `ScreenModel`, and `Components` files within the same package rather than creating unnecessary Gradle modules.
- Preserve WCAG AA contrast (>= 4.5:1) for all accent palettes in `:core:design` (`CmColorContrastTest`).
- **Keep loading skeletons in sync with UI changes**: Whenever you modify a screen's layout, aspect ratio, padding, grid columns, row/line count, or conditional sections, update its corresponding skeleton in `:core:design` (`CmSkeletons.kt` / `CmDetailSkeletons.kt`) in the same change so loading transitions do not jump or mismatch. Use `verticalScroll(rememberScrollState(), enabled = false)` / `horizontalScroll(rememberScrollState(), enabled = false)` on skeleton containers that can exceed the viewport so Compose measures children at their true sizes instead of squashing them.
- Guard Android APIs newer than `minSdk = 26` with `Build.VERSION.SDK_INT` checks or `tools:targetApi` so `lintDebug` stays at 0 errors.
- Never commit keystores, tokens, or secrets into the repository.
