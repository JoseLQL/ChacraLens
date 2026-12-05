# ChacraLens — Project Specification (SPEC.md)

> Single source of truth for every contributor and every AI coding agent.
> **Rule #1:** if code and this spec disagree, the spec wins. Change the spec first, then the code.

---

## 1. Overview

**ChacraLens** is a Kotlin Multiplatform app (Android + Desktop JVM) that diagnoses corn (maize) leaf diseases **offline** with an on-device CNN, shows **where** the disease is on the leaf, **tracks whether a treatment works**, and **warns farmers when outbreaks reach their area**.

- **Target users:** yellow hard corn farmers in Cañete, Peru (mobile, in the field, often without signal) and agronomists (desktop, reviewing field data).
- **Contest:** Kotlin Multiplatform Contest 2026–2027 (deadline 2026-12-07 23:59 CET).
- **Judging weights:** creativity 40%, KMP usage / % shared code 40%, Kotlin coding conventions 20%.

**One-liner:**
> ChacraLens diagnoses corn diseases offline, tracks whether treatment works, and warns farmers when outbreaks reach their area.

---

## 2. Scope

### 2.1 Features

| ID | Feature | Priority |
|----|---------|----------|
| F1 | Offline diagnosis (ONNX classifier, 6 classes) | P0 (must) |
| F2 | Result screen with probabilities + disease info card | P0 |
| F3 | Local history (Room) | P0 |
| F4 | Explainability heatmap (occlusion sensitivity) | P1 |
| F5 | Before/After treatment follow-up | P1 |
| F6 | Zone outbreak alerts (Supabase, anonymous) | P1 |
| F7 | Offline-first sync to Supabase | P1 |
| F8 | Disease guide (static catalog) | P2 |

**Cut order if late:** F8 → F6/F7 → F5 → F4. F1–F3 are never cut.

### 2.2 Screens (5)

| # | Screen | Route | Content |
|---|--------|-------|---------|
| 1 | Analyze (home) | `analyze` | Camera/gallery (Android) or drag-and-drop/file chooser (Desktop); sample images for judges; pending follow-ups; last 3 analyses |
| 2 | Result | `result/{analysisId}` | Photo + heatmap toggle; label, confidence, severity color; 6-class probability bars; symptoms/treatment/prevention; "Start follow-up"; "See in guide" |
| 3 | History | `history` | All analyses with sync status (☁️ synced / ⏳ pending); follow-up comparisons (before/after) |
| 4 | Guide | `guide`, `guide/{label}` | Catalog of the 6 classes with sample photo and info card |
| 5 | Settings | `settings` | Zone, farm code, "Sync now", connection status, model info, "Reset data (for judges)" |

**Navigation:** Mobile = bottom bar (Analyze · History · Guide · Settings). Desktop (wide window) = navigation rail. Result is a pushed destination.

**Adaptive layout:** one Compose codebase using window width: compact → single column; expanded → two columns (Result: image left, details right; History: grid).

### 2.3 Non-goals

- No login/email auth (farm code + anonymous only).
- No iOS/Web target in this version.
- No language picker: language follows the system locale (EN default, ES available).
- No push notifications: follow-up reminders are shown in-app on the Analyze screen.
- No object detection / bounding boxes.

---

## 3. ML Model Contract

| Item | Value |
|------|-------|
| Architecture | YOLOv8n-cls (CNN), transfer learning from ImageNet |
| File | `shared/src/commonMain/composeResources/files/best.onnx` (~5.5 MB) |
| Input | `float32 [1, 3, 224, 224]`, NCHW, RGB, values `0..1` (pixel / 255). **No mean/std normalization.** |
| Preprocessing | Resize shortest side to 224 keeping aspect ratio → center crop 224×224 |
| Output | `float32 [1, 6]` — **already softmax probabilities.** Do not apply softmax again. |
| Labels (exact order) | `dano_insectos, mancha_gris, no_hoja, roya_comun, sana, tizon_foliar` |
| Training data | Kaggle Corn/Maize Leaf Disease (PlantVillage + PlantDoc) + Mendeley Corn Leaf Disease (field images) + negatives (COCO128, Imagenette); exact duplicates removed by MD5 |
| Metrics | v1 (5 classes, 3,450 imgs): 96.8% top-1 val · v2 (6 classes, 12,139 imgs): 99.2% top-1 val |

### 3.1 Decision rules

- `label == no_hoja` → show "No corn leaf detected", no info card, do not save as disease.
- `confidence < 0.60` → show "Uncertain result, retake the photo with better light"; allow saving.
- Severity (UI color only): `sana` → green; disease with confidence ≥ 0.85 → red; 0.60–0.85 → amber.

### 3.2 Heatmap (occlusion sensitivity) — commonMain only

1. Run base inference → target class `c`, base probability `p`.
2. Split the 224×224 input into a **7×7 grid** (32 px patches).
3. For each patch: replace its pixels with `0.5`, run inference, record `drop = max(0, p - p_occluded[c])`.
4. Normalize drops to `0..1` → `Heatmap(grid = 7, values: FloatArray)`.
5. Render as a semi-transparent overlay (Compose `Canvas`), bilinear-looking by drawing scaled rects with alpha.
6. Runs on `Dispatchers.Default`; computed on demand when the user enables the toggle; cached per analysis.

---

## 4. Architecture

**Clean Architecture (ports & adapters) + MVVM**, package-by-feature, shared Gradle module (`shared`) plus thin entry-point modules (`androidApp`, `desktopApp`) with strict package boundaries (ready to split into Gradle modules later without code changes).

- **MVVM** structures the presentation layer (Screen → ViewModel → UiState).
- **Clean / Hexagonal** structures the whole app: domain is the core; repository and platform **interfaces are ports**; Room, Supabase, ONNX Android and ONNX JVM are **adapters**; the Compose UI is the driving adapter.

### 4.1 Layers and dependency rule

```
presentation  ──▶  domain  ◀──  data
                     ▲
                platform (interfaces in domain/core, implementations via expect/actual or platform source sets)
```

- **domain**: pure Kotlin. Models, repository **interfaces**, use cases. No Compose, no Room, no Supabase, no Android/JVM APIs.
- **data**: repository implementations, Room entities/DAOs, Supabase data sources, mappers.
- **presentation**: Compose screens, ViewModels, UiState, navigation.
- **platform**: implementations of platform interfaces (ONNX runtime, image decoding, image picking, file storage, connectivity).

Dependencies always point **inward** (to domain). Domain never imports data or presentation.

### 4.2 SOLID mapping

| Principle | How it is applied |
|-----------|-------------------|
| **S** — Single Responsibility | One use case per action (`DiagnoseLeafUseCase`, `ComputeHeatmapUseCase`, ...). Preprocessing, inference, and decision rules are separate classes. |
| **O** — Open/Closed | New classes/crops are added via `DiseaseCatalog` data (JSON) and model swap, not by editing `when` chains in UI. |
| **L** — Liskov | Every `LeafClassifier` implementation (Android ONNX, JVM ONNX, `FakeLeafClassifier` for tests) is interchangeable. |
| **I** — Interface Segregation | Small interfaces: `LeafClassifier`, `ImageDecoder`, `ImageStorage`, `ConnectivityMonitor`, `SyncScheduler`. No god-interfaces. |
| **D** — Dependency Inversion | ViewModels depend on use cases; use cases depend on repository/platform **interfaces**; Koin wires implementations. |

**High cohesion:** each feature package owns its screen, ViewModel, and UI state. Shared logic lives in `core`.
**Low coupling:** features talk only through domain use cases and navigation routes, never by importing each other's ViewModels.

### 4.3 Package structure

```
shared/src/
├── commonMain/kotlin/com/chacralens/app/
│   ├── App.kt                          # Root composable: theme + navigation
│   ├── di/                             # Koin modules (appModule, dataModule, domainModule, platformModule expect)
│   ├── core/
│   │   ├── model/                      # Shared value types (AppResult, DispatcherProvider)
│   │   ├── ui/                         # Theme, colors, typography, reusable components
│   │   └── util/                       # Time, ids, formatting
│   ├── ml/                             # Model contract: Labels, Preprocessor, LeafClassifier (interface), HeatmapCalculator
│   ├── domain/
│   │   ├── model/                      # Analysis, Prediction, Disease, Heatmap, FollowUp, ZoneAlert, Zone, SyncStatus
│   │   ├── repository/                 # AnalysisRepository, FollowUpRepository, AlertRepository, SettingsRepository, DiseaseCatalogRepository
│   │   └── usecase/                    # See §6
│   ├── data/
│   │   ├── local/                      # Room: AppDatabase, entities, DAOs, mappers
│   │   ├── remote/                     # Supabase: client factory, DTOs, data sources
│   │   ├── catalog/                    # Disease catalog loader (JSON from composeResources)
│   │   ├── settings/                   # Settings storage
│   │   ├── sync/                       # SyncEngine (offline-first)
│   │   └── repository/                 # Repository implementations
│   ├── platform/                       # expect declarations: ImageDecoder, ImagePicker, ImageStorage, ConnectivityMonitor, databaseBuilder
│   └── feature/
│       ├── analyze/                    # AnalyzeScreen, AnalyzeViewModel, AnalyzeUiState
│       ├── result/                     # ResultScreen, ResultViewModel, HeatmapOverlay
│       ├── history/                    # HistoryScreen, HistoryViewModel, FollowUpComparison
│       ├── guide/                      # GuideScreen, GuideDetailScreen, GuideViewModel
│       └── settings/                   # SettingsScreen, SettingsViewModel
├── commonMain/composeResources/
│   ├── files/best.onnx
│   ├── files/diseases.json             # Disease catalog content (EN + ES)
│   ├── files/samples/*.jpg             # 6 sample images (one per class) for judges
│   ├── values/strings.xml              # English (default)
│   └── values-es/strings.xml           # Spanish
├── androidMain/kotlin/com/chacralens/app/platform/   # actuals: ONNX (onnxruntime-android), BitmapFactory, photo picker/camera, files, connectivity
├── jvmMain/kotlin/com/chacralens/app/platform/   # actuals: ONNX (onnxruntime JVM), ImageIO, file chooser + drag-and-drop, files, connectivity
└── commonTest/                         # Unit tests with fakes
```

**Modules (generated by the KMP wizard):**
- `shared/` — all app code (commonMain, androidMain, jvmMain, commonTest). This is where 95% of the work happens.
- `androidApp/` — Android entry point only (Application, MainActivity, manifest). Calls `App()` from `shared`.
- `desktopApp/` — Desktop entry point only (`main()` with `Window`). Calls `App()` from `shared`.

**Shared-code target:** ≥ 85% of Kotlin lines in `commonMain`. Measure with `cloc` before submission and report it in the README.

---

## 5. Domain Models

```kotlin
enum class DiseaseLabel(val key: String) {
    INSECT_DAMAGE("dano_insectos"), GRAY_LEAF_SPOT("mancha_gris"), NOT_A_LEAF("no_hoja"),
    COMMON_RUST("roya_comun"), HEALTHY("sana"), LEAF_BLIGHT("tizon_foliar")
}

data class Prediction(
    val label: DiseaseLabel,
    val confidence: Float,
    val probabilities: Map<DiseaseLabel, Float>,
)

enum class SyncStatus { PENDING, SYNCED, FAILED, LOCAL_ONLY }

data class Analysis(
    val id: String,                 // UUID
    val createdAt: Instant,
    val imagePath: String,          // local file path (app storage)
    val prediction: Prediction,
    val zone: Zone?,
    val syncStatus: SyncStatus,
)

data class Heatmap(val gridSize: Int, val values: FloatArray)

data class FollowUp(
    val id: String,
    val baselineAnalysisId: String,
    val dueAt: Instant,             // baseline + 7 days
    val followUpAnalysisId: String?,
)

data class TreatmentOutcome(        // derived, not stored
    val before: Analysis,
    val after: Analysis,
    val delta: Float,               // after.prob[baseline label] - before.prob[baseline label]
    val verdict: Verdict,           // IMPROVING (delta <= -0.20), STABLE, WORSENING (delta >= 0.10)
)

enum class Zone { SAN_VICENTE, IMPERIAL, NUEVO_IMPERIAL, QUILMANA, CERRO_AZUL, SAN_LUIS, MALA, LUNAHUANA, OTHER }

data class ZoneAlert(val zone: Zone, val label: DiseaseLabel, val casesLast7Days: Int)

data class Disease(
    val label: DiseaseLabel,
    val name: String, val scientificName: String?,
    val symptoms: List<String>, val treatment: List<String>, val prevention: List<String>,
    val sampleImage: String,
)
```

---

## 6. Use Cases (domain/usecase)

| Use case | Responsibility |
|----------|----------------|
| `DiagnoseLeafUseCase(imageBytes)` | Decode + preprocess + classify → `Prediction` |
| `SaveAnalysisUseCase(bytes, prediction, zone)` | Store image file + insert `Analysis` (status PENDING or LOCAL_ONLY) |
| `ComputeHeatmapUseCase(analysisId)` | Occlusion heatmap for the predicted class (cached) |
| `ObserveHistoryUseCase()` | `Flow<List<Analysis>>` newest first |
| `GetAnalysisUseCase(id)` | Single analysis |
| `StartFollowUpUseCase(analysisId)` | Create `FollowUp` due in 7 days |
| `ObservePendingFollowUpsUseCase()` | Follow-ups due and not completed |
| `CompleteFollowUpUseCase(followUpId, newAnalysisId)` | Link second analysis |
| `EvaluateTreatmentUseCase(followUpId)` | Build `TreatmentOutcome` |
| `ObserveZoneAlertsUseCase(zone)` | Remote alerts with local cache; empty if offline/no config |
| `SyncNowUseCase()` | Trigger `SyncEngine` |
| `GetDiseaseCatalogUseCase()` / `GetDiseaseUseCase(label)` | Guide content |
| `ObserveSettingsUseCase()` / `UpdateZoneUseCase` / `UpdateFarmCodeUseCase` | Settings |
| `ResetAllDataUseCase()` | Wipe local DB + images (judges utility) |

Use cases are small classes with a single `operator fun invoke(...)`.

---

## 7. Platform Abstractions

Interfaces live in commonMain (`ml/` or `platform/`); implementations in platform source sets. Prefer **interface + platform class injected by Koin** over `expect class`, so tests can use fakes.

| Interface | Android | Desktop (JVM) |
|-----------|---------|---------------|
| `LeafClassifier` | `onnxruntime-android` `OrtSession` | `onnxruntime` `OrtSession` |
| `ImageDecoder` (bytes → NCHW FloatArray, resize + center crop) | `BitmapFactory` | `ImageIO` + `java.awt` |
| `ImagePicker` (UI-level, composable launcher) | Photo Picker + camera (`ActivityResultContracts`) | `JFileChooser` + Compose drag-and-drop |
| `ImageStorage` (save/load/delete image files) | `context.filesDir/images` | `~/.chacralens/images` |
| `ConnectivityMonitor` (`Flow<Boolean>`) | `ConnectivityManager` callback | Periodic reachability check |
| `databaseBuilder()` | Room Android builder | Room JVM builder (`~/.chacralens/chacralens.db`) |

`Preprocessor` math (resize/crop/normalize indexes, NCHW layout) and `HeatmapCalculator` are **commonMain**; only pixel extraction is platform-specific.

---

## 8. Data Layer

### 8.1 Local (source of truth)

**Implemented:** SQLite through `androidx.sqlite` with the bundled driver (`BundledSQLiteDriver`), all in `commonMain`, so Android and Desktop run the same SQLite and the same SQL. No code generation, no KSP, no extra Gradle plugin. Database file `chacralens.db` in the app's private folder (Android: `filesDir/chacralens`, Desktop: `~/.chacralens`). Photos stay as files (`images/<id>.jpg`) behind the `FileStore` port; only metadata goes in the database.

Tables:

- `analyses(id TEXT PK, created_at INTEGER, label TEXT, confidence REAL, probabilities TEXT, sync_status TEXT)` + index on `created_at DESC`
- `follow_ups(id TEXT PK, baseline_id TEXT, due_at INTEGER, follow_up_analysis_id TEXT NULL)`
- `settings(key TEXT PK, value TEXT)` (farm code)

Adapters: `SqliteAnalysisRepository`, `SqliteFollowUpRepository`, `SqliteSettingsRepository` behind the existing ports; `ChacraDatabase` serializes access (one connection + mutex) and exposes a change counter so repositories return observable `Flow`s. `LegacyJsonImport` moves the data of the earlier JSON-file version into SQLite once and deletes the JSON files.

UI **always reads from the local database** via `Flow`. Remote data is only written into the local database.

### 8.2 Remote (Supabase, optional)

```sql
create table public.analyses (
  id uuid primary key,
  farm_code text not null,
  zone text,
  label text not null,
  confidence real not null,
  created_at timestamptz not null,
  photo_path text,
  device text not null            -- 'android' | 'desktop'
);

create view public.zone_alerts as
select zone, label, count(*)::int as cases_last_7_days
from public.analyses
where created_at > now() - interval '7 days'
  and label not in ('sana', 'no_hoja')
  and zone is not null
group by zone, label;

alter table public.analyses enable row level security;
create policy "anon insert" on public.analyses for insert to anon with check (true);
create policy "anon read"   on public.analyses for select to anon using (true);
```

Storage bucket: `leaf-thumbs` (public read, anon upload), thumbnails ≤ 256 px JPEG.
Only anonymous, non-personal data is uploaded (no names, no GPS).

### 8.3 Sync algorithm (offline-first)

1. On save: insert locally with `PENDING` (or `LOCAL_ONLY` if Supabase is not configured).
2. `SyncEngine` runs when: app starts, connectivity becomes available, user taps "Sync now".
3. Push: for each `PENDING` → upload thumbnail → upsert row → mark `SYNCED` (on error → `FAILED`, retried next run).
4. Pull (Desktop/agronomist): fetch remote analyses with the same `farm_code` not present locally → insert as `SYNCED`.
5. Alerts: fetch `zone_alerts` for the selected zone → replace `zone_alerts_cache`.
6. Idempotent: upsert by `id` (UUID generated on device).

### 8.4 Configuration and secrets

- `SUPABASE_URL` and `SUPABASE_ANON_KEY` in `local.properties` (git-ignored), exposed via BuildKonfig.
- `local.properties.example` committed with empty values.
- **If keys are missing, the app runs 100% offline**: sync, pull, and alerts are disabled and Settings shows "Cloud sync not configured". Judges must be able to run the app with zero setup.

---

## 9. Presentation Layer

- **MVVM + Unidirectional Data Flow.** Each screen: `XxxUiState` (immutable data class), `XxxEvent` (sealed interface of user actions), `XxxViewModel` exposing `StateFlow<XxxUiState>` and `fun onEvent(event)`.
- One-off effects (navigate, snackbar) via `Channel` → `Flow`.
- Screens are split into a stateful `XxxRoute(viewModel)` and a stateless `XxxScreen(state, onEvent)` for previews and tests.
- Navigation Compose (multiplatform), type-safe routes with `@Serializable` objects.
- `androidx.lifecycle.viewmodel` (multiplatform) + `koinViewModel()`.
- Theme: Material 3, green/earth palette; class colors: roya 🟠, tizón 🔴, mancha gris 🟤, insectos 🟣, sana 🟢, no_hoja ⚪.
- All user-facing text from `composeResources` (`values/` EN, `values-es/` ES). No hardcoded strings in composables.

---

## 10. Disease Catalog Content

`composeResources/files/diseases.json`:

```json
[
  {
    "label": "roya_comun",
    "scientificName": "Puccinia sorghi",
    "sampleImage": "files/samples/roya_comun.jpg",
    "en": { "name": "Common rust", "symptoms": [], "treatment": [], "prevention": [] },
    "es": { "name": "Roya común",  "symptoms": [], "treatment": [], "prevention": [] }
  }
]
```

One entry per label (6). Content is informational; the app shows a disclaimer: "Not a substitute for an agronomist."

---

## 11. Tech Stack

| Concern | Library |
|---------|---------|
| Language | Kotlin 2.x |
| UI | Compose Multiplatform (Material 3), composeResources |
| Navigation | Navigation Compose (multiplatform) |
| ViewModel | androidx.lifecycle ViewModel (multiplatform) |
| DI | Koin (core, compose, compose-viewmodel) |
| Async | kotlinx.coroutines, Flow |
| Serialization | kotlinx.serialization |
| Time | kotlinx-datetime |
| Local storage | JSON index + image files (kotlinx.serialization) behind `AnalysisRepository` |
| Remote | supabase-kt (postgrest, storage) + Ktor client |
| ML runtime | ONNX Runtime (Android + JVM) |
| Config | BuildKonfig |
| Quality | ktlint (or detekt), GitHub Actions CI |

---

## 12. Coding Standards

- Follow the official **Kotlin Coding Conventions** (naming, formatting, file organization).
- ktlint must pass: `./gradlew ktlintCheck` (CI fails otherwise).
- No platform imports in `commonMain`. No business logic in composables. No Room/Supabase types outside `data/`.
- Prefer `val`, immutable data classes, `sealed interface` for states/events, explicit visibility (`internal` where possible).
- Public functions/classes in `domain` and `ml` get KDoc.
- Functions ≤ ~40 lines; files ≤ ~300 lines; one public top-level class per file.
- Errors: return `AppResult<T>` (sealed: `Success`, `Failure(error)`) from repositories; never crash on network errors.

---

## 13. Testing

- `commonTest` with `kotlin.test` + `kotlinx-coroutines-test`.
- Fakes: `FakeLeafClassifier`, `FakeAnalysisRepository`, `FakeConnectivityMonitor`.
- Required tests: argmax/decision rules, preprocessing index math (NCHW), heatmap normalization, `EvaluateTreatmentUseCase` verdicts, sync state transitions, ViewModels' state on diagnose success/failure.

---

## 14. Implementation Phases

| Phase | Content | Done when |
|-------|---------|-----------|
| 1 | ONNX on Android + Desktop, test screen with 6 samples | Each sample predicts its class on both platforms |
| 2 | Architecture skeleton: Koin, navigation, theme, 5 empty screens, adaptive layout | App navigates on both platforms |
| 3 | F1–F3: Analyze → Result → save → History (Room) | Full offline flow works |
| 4 | F4 heatmap | Toggle shows overlay on Result |
| 5 | F5 follow-up before/after | Comparison visible in History |
| 6 | F7 sync + F6 alerts (Supabase) | Works with keys; app still works without keys |
| 7 | F8 guide + ES strings | Guide navigable; ES locale works |
| 8 | Quality + delivery: ktlint, CI, README, LICENSE (Apache-2.0), screencast, essay, `cloc` report | Submitted before 2026-12-07 23:59 CET |

---

## 15. Rules for AI Coding Agents

1. Read this file before every task. Follow it; do not invent new architecture.
2. Only touch the files the task names. **Do not modify other files.**
3. Put code in `commonMain` unless it needs a platform API listed in §7.
4. Do not add libraries not listed in §11 without asking.
5. Keep the app runnable without Supabase keys.
6. After each task: build Android (`./gradlew :androidApp:assembleDebug`) and Desktop (`./gradlew :desktopApp:run`), run tests, run ktlint, and report results.
7. If something in the spec is ambiguous or impossible, stop and ask instead of guessing.


## Change log

- 2026-12-05: Zone outbreak alerts removed (they need many real users to be meaningful). Settings keeps the farm code (links phone and desktop), cloud sync status, model info and data reset. The `zone` column and `zone_alerts` view in Supabase are no longer used and can be dropped.
- 2026-12-05: Local storage moved from JSON files to SQLite (androidx.sqlite bundled driver, commonMain). Existing JSON data is imported on first launch.
- 2026-12-05: Cloud privacy: random 8-character farm codes (legacy 4-digit codes are replaced), `x-farm-code` header and Row Level Security per farm code (docs/supabase.sql). Model section removed from Settings.
