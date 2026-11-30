# QuickQuiz

An educational Android app for **secondary school learners (13–16)** that turns spare minutes into
retrieval practice. Each session pulls a short set of multiple choice questions from
[Open Trivia DB](https://opentdb.com/), asks the learner to commit to an answer, and records the
result locally so progress can be reviewed later.

The app was built for **CP3406 Assessment 3**. It is an individual project; see the
[AI declaration](#ai-declaration) section before submitting.

---

## Core idea

Retrieval practice (trying to recall an answer before seeing it) is one of the most effective
study techniques, but it only works if it is easy to start and easy to keep going. QuickQuiz
therefore aims for a five-question default session rather than an endless feed:

- **Small, finishable sessions.** The daily goal is 5 questions by default, configurable to 10.
- **Immediate feedback.** Tapping an option reveals whether it was right and shows the correct
answer, so the mistake is corrected while it is still memorable.
- **Visible progress.** Every answer feeds the statistics screen: total answers, accuracy,
accuracy by category, best streak and a seven-day activity chart.
- **No pressure mechanics.** No lives, no countdown, no red badges. The streak is a personal
best, not a penalty.

## Screens

| Screen | File | What it does |
|---|---|---|
| Landing | `ui/screen/landing/LandingScreen.kt` | Entry point: today's goal progress, start button, shortcuts to statistics and settings, privacy note. |
| Activity (quiz) | `ui/screen/activity/QuizScreen.kt` | The learning interaction: question, four options, immediate feedback, next question, end-of-session summary. |
| Settings | `ui/screen/settings/SettingsScreen.kt` | Difficulty, questions per session, feedback sound, and clearing all local data. |
| Statistics | `ui/screen/statistics/StatisticsScreen.kt` | Totals, accuracy, best streak, per-category accuracy and a seven-day bar chart. |

### Screenshots

Captured on a Pixel-class emulator (Android 17, API 37) at 1080 × 2400.

| Landing | Quiz question | Answer feedback |
|---|---|---|
| ![Landing](docs/screenshots/01-landing.png) | ![Question](docs/screenshots/02-quiz-question.png) | ![Feedback](docs/screenshots/03-quiz-feedback.png) |

| Session summary | Statistics | Settings |
|---|---|---|
| ![Summary](docs/screenshots/04-session-result.png) | ![Statistics](docs/screenshots/05-statistics.png) | ![Settings](docs/screenshots/06-settings.png) |

## Requirement coverage

| Assessment requirement | Where it is implemented |
|---|---|
| Kotlin and modern Android APIs | Kotlin 2.1.20, coroutines and Flow throughout |
| Jetpack Compose + Material Design 3 | All four screens; theme in `ui/theme`, single activity in `MainActivity.kt` |
| Four core screens | Landing, Activity, Settings, Statistics |
| Navigation Component | `ui/nav/QuickQuizNavHost.kt` using **type safe routes** (`@Serializable` destinations, `composable<T>` / `toRoute<T>()`) on navigation-compose 2.9 |
| ViewModel + Repository pattern | One `@HiltViewModel` per screen; repositories in `data/repository`, consumed only through interfaces |
| Dependency injection | Hilt (KSP) with `di/AppModule`, `di/DatabaseModule`, `di/RepositoryModule`, plus a `@IoDispatcher` qualifier |
| Networking | Retrofit + OkHttp + kotlinx.serialization against `opentdb.com/api.php`, wrapped by `QuizRepositoryImpl.loadQuestions` |
| Room database | Two entities (`questions`, `attempts`), a type converter for option lists, indexed queries and SQL aggregations in `StatisticsDao` |
| Persistent user statistics | Answer history in Room; best streak and preferences in DataStore; both combined into one `Flow<Statistics>` |
| Non-GUI unit tests | 31 JVM tests in `app/src/test` (models, mapping, repository, view model) |
| GUI tests | 6 Compose tests in `app/src/androidTest` |
| Ethical, professional design | See [Ethics](#ethics-and-privacy) |
| GitHub + README | This file plus the commit guide at the end |

> CP5307 requires WorkManager and runtime permissions on top of the above. This project targets
> CP3406 only and deliberately does not include them, so the submission matches the brief.

## Architecture

```
app/src/main/java/au/edu/jcu/assessment/quickquiz/
├── data/
│   ├── local/       Room: QuizDatabase, entities, DAOs, converters
│   ├── remote/      Retrofit API, DTOs, HtmlDecoder, QuestionMapper
│   └── repository/  QuizRepository(+Impl), SettingsRepository(+Impl)
├── domain/model/    Question, Answer, QuizSession, QuizResult, Statistics, UserSettings
├── di/              Hilt modules and the IO dispatcher qualifier
├── ui/
│   ├── component/   StatCard, EmptyState, difficulty labels
│   ├── nav/         Type safe destinations and NavHost
│   ├── screen/      landing, activity, settings, statistics
│   └── theme/       Colour, type and Material 3 theme
├── MainActivity.kt
└── QuickQuizApplication.kt
```

**Dependency direction** is one way only: `ui → domain ← data`. Screens never touch Retrofit or
Room; view models never build repositories. That is what makes the view model tests run on a
plain JVM with fakes.

**Read path for questions**

1. `QuizViewModel` asks the repository for `dailyGoal` questions at the configured difficulty.
2. The repository calls the API, maps and decodes the payload, and upserts it into Room.
3. If the request fails, it reads the cache. The batch carries `fromCache = true` so the UI can
   show an "Offline questions" badge instead of pretending the data is fresh.
4. Only when the network failed **and** the cache is empty does the screen show an error state.

**Write path for an answer**

`QuizSession.submitAnswer` updates the immutable session (index, streak, best streak), then the
view model persists an `AttemptEntity`. Room re-emits the aggregation flows, so the statistics
screen updates without any manual refresh.

## Tech stack

| Layer | Library | Version |
|---|---|---|
| Build | Android Gradle Plugin / Gradle | 8.11.1 / 8.13 |
| Language | Kotlin, KSP | 2.1.20 / 2.1.20-1.0.31 |
| UI | Compose BOM, Material 3 | 2025.04.01 |
| Navigation | navigation-compose (type safe routes) | 2.9.0 |
| DI | Hilt, hilt-navigation-compose | 2.56.2 / 1.2.0 |
| Persistence | Room, DataStore Preferences | 2.7.1 / 1.1.4 |
| Networking | Retrofit, OkHttp logging, kotlinx.serialization | 2.11.0 / 4.12.0 / 1.8.0 |
| Testing | JUnit4, kotlinx-coroutines-test, Turbine; Compose UI test with Espresso 3.7.0 | see `gradle/libs.versions.toml` |

`minSdk 26`, `targetSdk 36`, `compileSdk 36`, Java 17.

## Build and run

Requirements: Android Studio (Ladybug or newer), JDK 17+, Android SDK Platform 36.

```bash
# Debug build
./gradlew assembleDebug

# Unit tests (no device required)
./gradlew testDebugUnitTest

# Compose UI tests (needs a running emulator or device)
./gradlew connectedDebugAndroidTest
```

The app needs network access on first launch. After one successful session the question cache is
populated, and the quiz keeps working offline at the same difficulty.

## Testing

| Test class | Location | What it proves |
|---|---|---|
| `HtmlDecoderTest` | `test/` | Named, numeric and unknown entities are decoded or left readable |
| `QuestionMapperTest` | `test/` | Payload becomes a readable question, keeps the correct answer among four options, stable ids, rejects incomplete payloads |
| `QuizSessionTest` | `test/` | Index, progress, streak reset, best streak, completion, idempotent submit |
| `QuizRepositoryTest` | `test/` | Network success caches; failure falls back to cache; failure without cache stays a failure; answers persist; statistics aggregate Room + preferences; clear-all resets both |
| `QuizViewModelTest` | `test/` | Loading → active transition, idempotent start across configuration changes, reveal without advancing, persistence on next, session completion and best streak, error state |
| `LandingContentTest` | `androidTest/` | Landing copy renders, start button passes the configured difficulty, shortcuts fire |
| `QuizContentTest` | `androidTest/` | Question and options render, tapping an option reports the selection, revealed state shows feedback and offers the next question |

All 31 JVM tests pass with `./gradlew testDebugUnitTest`. Both Compose classes were run on an
API 37 emulator with `./gradlew connectedDebugAndroidTest`: **6 tests, 0 failures**.

Espresso is pinned to 3.7.0 on purpose. The version that Compose pulls in transitively (3.6.x)
throws `NoSuchMethodException: android.hardware.input.InputManager.getInstance` on API 36/37
emulators, which fails every UI test at `Espresso.onIdle`. Pinning the newer version was the
whole fix: 6 failing tests became 6 passing ones without touching a test file.

## Ethics and privacy

The design decisions that follow from the ethical analysis in Assessment 2:

| Issue | Decision in this app |
|---|---|
| Data minimisation | No account, no sign-in, no analytics. Questions and answers stay in the local Room database. |
| Transparency | The landing screen states that data stays on the device; the offline badge tells the learner when questions are cached rather than fresh. |
| User autonomy | Settings offers "Clear all answers", which deletes the history and resets preferences in one action. |
| Persuasive design | No streak loss, no lives, no red badges, no artificial urgency. The daily goal can be ignored, and reaching it simply stops counting. |
| Accessibility | Text-only feedback (colour is never the only signal), 48 dp minimum touch targets, system font scaling, light and dark themes with Material 3 contrast pairs. |
| Content safety | Only multiple choice questions are requested, and the payload is validated before it reaches the UI. |
| Third party data | Questions come from Open Trivia DB and are cached locally; no personal data is ever sent to the service. |

## AI declaration

The brief allows generative AI for learning Kotlin and Compose when it is declared. The full
signed statement is submitted separately as *Declaration of AI-Generated Material*; the summary
below is its short form.

| Item | Detail |
|---|---|
| Tool used | A general-purpose generative AI assistant (large language model). No AI image, audio or video generation. |
| Scope of generated material | Gradle and project scaffolding, first drafts of the data/domain/UI classes, and suggested fixes for build and test failures. |
| How output was verified | Every file was read and edited; the project was rebuilt from clean; `testDebugUnitTest` (31 tests) and `connectedDebugAndroidTest` (6 tests) were run on an API 37 emulator; screenshots were taken from the running app. |
| What was decided independently | Target age group and concept, the feature set, the four ethical constraints (no account, no analytics, no dangerous permission, no loss-framed streak), and the removal of reminders and leaderboards after the ethical trade-off was examined. |

## Known limitations

- Questions are only in English, because that is what the free API provides.
- The cache is unbounded; a production app would prune rows older than a few weeks.
- No schema migration is defined yet (version 1 only). Adding a migration is the first task
  before changing an entity.
- Session state is not saved across process death; a killed process restarts at the landing screen.

## Commit history

The repository is organised as one commit per layer, so the history reads as the story of the
build rather than a single dump:

```
chore: scaffold Gradle project, version catalogue and wrapper
feat(domain): add question, session and statistics models
feat(data): add Open Trivia DB client, HTML decoding and mapping
feat(data): add Room schema, DAOs and cache queries
feat(data): add repositories with network-first cache fallback
feat(di): wire Hilt modules and application class
feat(ui): add Material 3 theme, shared components and resources
feat(nav): add type-safe navigation graph and activity host
feat(landing): add daily goal landing screen
feat(quiz): add session flow with offline badge and exit guard
feat(settings): add difficulty, session length and data controls
feat(statistics): add totals, category accuracy and week trend
test: add 31 JVM unit tests and Compose UI tests
docs: add README with requirement mapping and AI declaration
build: pin Espresso 3.7.0 so the UI tests run on API 36+
docs: add screenshots captured from the running app
```
