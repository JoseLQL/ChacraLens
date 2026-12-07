<p align="center"><img src="docs/logo.png" width="128" alt="ChacraLens logo"></p>

# ChacraLens

[![CI](https://github.com/JoseLQL/ChacraLens/actions/workflows/ci.yml/badge.svg)](https://github.com/JoseLQL/ChacraLens/actions/workflows/ci.yml)
[![License: Apache 2.0](https://img.shields.io/badge/License-Apache_2.0-blue.svg)](LICENSE)
![Kotlin Multiplatform](https://img.shields.io/badge/Kotlin-Multiplatform-7F52FF?logo=kotlin&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20Desktop-2E7D32)

**Offline corn leaf disease diagnosis for small farmers, with explainable AI, treatment follow-up and cited agronomic guidance.**
One Kotlin Multiplatform codebase for an Android phone in the field and a Desktop computer at the agronomist's office.

> *Chacra* is how farmers in Peru call their plot of land.

<!-- Screenshots: add images to docs/screenshots/ and they will show here -->
| Analyze | Result + heatmap | Follow-up | Assistant | Desktop |
|---|---|---|---|---|
| ![](docs/screenshots/analyze.png) | ![](docs/screenshots/result.png) | ![](docs/screenshots/followup.png) | ![](docs/screenshots/assistant.png) | ![](docs/screenshots/desktop.png) |

**⬇ Ready-to-install builds (Android APK and Windows MSI): [Releases](https://github.com/JoseLQL/ChacraLens/releases/latest)**

**▶ Demo video (3 min, Android + Desktop): [watch on Google Drive](https://drive.google.com/file/d/1dkCswIH-KekUKecafKZftRCfhUDv7gSz/view?usp=sharing)**

## Why

I study in Cañete, a farming valley on the coast of Peru where corn is one of the main crops. Leaf diseases such as common rust and leaf blight, and pests such as the fall armyworm, can cut yields when they are noticed late. Many farmers do not have an agronomist nearby, and in the field there is often no mobile signal.

ChacraLens answers three questions with a photo, **without internet**:

1. **What does my leaf have?** On-device AI classifies the leaf into 6 classes.
2. **Why does the app say that?** A heatmap shows the part of the leaf that drove the diagnosis.
3. **Is the treatment working?** A follow-up photo 7 days later is compared with the first one.

## Features

| | Feature | Where it runs |
|---|---|---|
| 🌽 | **On-device diagnosis**: common rust, leaf blight, gray leaf spot, insect (fall armyworm) damage, healthy, or not a leaf. YOLOv8n-cls exported to ONNX (~5.5 MB); the result screen shows the inference time. | Android + Desktop, offline |
| 🔥 | **Explainability heatmap** (occlusion sensitivity on a 7×7 grid) over the photo. | Shared Kotlin |
| 🚫 | **"Not a leaf" guard**: a plant color check rejects photos of dogs, floors, faces before trusting the model. | Shared Kotlin |
| 📅 | **Treatment follow-up**: schedule a new photo of the same plant in 7 days; the app says *improving / stable / worsening* from the change in disease probability. | Shared Kotlin |
| 💬 | **Offline assistant**: answers 22 common questions (identification, prevention, armyworm control, when to use fungicide) from a curated knowledge base. Every answer **cites its source** (INIA Peru, Crop Protection Network, Ohio State, Iowa State, FAO). No generated text, so it cannot invent products or doses. | Shared Kotlin |
| 📖 | **Disease guide** with symptoms, treatment and prevention, also with sources. | Shared Kotlin |
| 🗂️ | **History** with filters by disease, stored in **SQLite** on the device. | Shared Kotlin |
| ☁️ | **Optional cloud sync** (Supabase): background backup every 30 s, and the same *farm code* on phone and desktop shows the same analyses on both. | Shared Kotlin (Ktor) |
| 🌐 | English and Spanish UI; adaptive layout (bottom bar on phones, navigation rail on tablets, landscape and wide windows); system back button on Android and Esc on Desktop. | Shared Compose UI |

## Try it in 2 minutes (for judges)

No farm or corn leaf needed: the app ships with sample photos.

1. Install the ready-made build or run from source (see [Run](#run)). No keys or extra configuration are needed.
2. **Analyze** tab → under *Try a sample*, tap **Leaf blight** → see the diagnosis, the probabilities and the inference time.
3. Tap **Show heatmap** → the highlighted area is where the model looked.
4. Tap **Save**, then **Check treatment in 7 days**.
5. To see the follow-up without waiting 7 days: tap the bell (top right of Analyze) → on the pending follow-up tap **Choose file** (Desktop) or **Gallery** (Android) → as the "after" photo use a healthy leaf, for example [`samples/sana.jpg`](shared/src/commonMain/composeResources/files/samples/sana.jpg) from this repo → the app reports **Improving** with a before/after comparison.
6. **Assistant** tab → tap a suggested question, or type *"¿cómo controlo el cogollero?"* or *"how do I prevent rust?"* → the answer shows its source.
7. **Analyze** a photo that is not a plant (any object or a pet, from the gallery or the file chooser) → the app answers **"Not a corn leaf"** instead of inventing a disease.
8. **History** tab → filter by disease. **Guide** tab → read any disease card.

## Run

### Option A: install the ready-made builds (fastest)

Download from [Releases](https://github.com/JoseLQL/ChacraLens/releases/latest):

| Platform | File | Requirements | Install |
|---|---|---|---|
| Android | `androidApp-debug.apk` | Android 7.0 (API 24) or newer | Open the APK on the phone and allow **Install unknown apps** for your browser or file manager when asked. |
| Windows | `ChacraLens-1.0.0.msi` | Windows 10 or 11, 64-bit | Double-click the MSI. If SmartScreen appears, choose **More info → Run anyway** (the installer is not code-signed). Java is bundled; nothing else to install. |

The release builds include the demo cloud backend, so sync between phone and desktop works out of the box (see [Cloud sync](#optional-cloud-sync)).

### Option B: build from source

#### Requirements

- JDK 17 or newer (CI uses 21)
- Android SDK (Android Studio or IntelliJ IDEA with the Android plugin) for the Android app
- Android 7.0 (API 24) or newer, emulator or device

#### Commands

```bash
git clone https://github.com/JoseLQL/ChacraLens.git
cd ChacraLens

# Desktop (Windows, macOS, Linux)
./gradlew :desktopApp:run

# Android: build the APK and install it on a running emulator/device
./gradlew :androidApp:installDebug

# All shared tests (includes the real ONNX model and SQLite)
./gradlew :shared:jvmTest
```

On Windows use `gradlew.bat` instead of `./gradlew`. In the IDE you can also run `desktopApp` (`main()` in `Main.kt`) and `androidApp` from the run widget.

Desktop installers: `./gradlew :desktopApp:packageDistributionForCurrentOS` (MSI on Windows, DMG on macOS, DEB on Linux).

### Optional: cloud sync

The app works **100 % offline** without any configuration. The ready-made builds in Releases already sync with the demo backend. To enable sync when building from source:

1. Create a free project at [supabase.com](https://supabase.com) and run [`docs/supabase.sql`](docs/supabase.sql) in its SQL editor.
2. Copy `local.properties.example` to `local.properties` and fill in `SUPABASE_URL` and the **publishable / anon** key (never the service role key).
3. Rebuild. In **Settings** (gear icon, top right of Analyze), write the same farm code on the phone and on the desktop: an analysis saved on the phone appears on the desktop within 30 seconds.

`local.properties` is git-ignored. A Gradle task turns the two values into a generated `CloudConfig` object at build time.

**Privacy:** each device gets a random farm code such as `CHACRA-K7Q3-9XZP` (about 8.5 × 10¹¹ combinations). Every request sends it in an `x-farm-code` header, and Row Level Security in the database only lets a request insert or read the rows of that code, so one farm cannot list another farm's analyses even with the public key from the app. Only the diagnosis label, confidence, date, device type and a 256 px leaf thumbnail are uploaded; no name or location.

## Architecture

```mermaid
flowchart LR
    subgraph Platform["androidMain / jvmMain (~9 %)"]
        ORT[ONNX Runtime<br/>classifier]
        DEC[Image decoder]
        PICK[Camera / gallery<br/>file chooser]
        FS[File storage]
    end
    subgraph Shared["commonMain (~91 %)"]
        UI[Compose UI<br/>4 tabs + screens]
        VM[ViewModels]
        UC[Use cases<br/>Diagnose, Save, Follow-up,<br/>Sync, Assistant]
        ML[DiagnosisEngine<br/>Preprocessor, DecisionRules,<br/>PlantColorCheck, Heatmap]
        PORTS{{Ports}}
        DB[(SQLite<br/>androidx.sqlite bundled)]
        NET[Supabase over Ktor]
    end
    UI --> VM --> UC --> PORTS
    UC --> ML
    PORTS --> DB
    PORTS --> NET
    PORTS -.-> ORT & DEC & PICK & FS
```

- **Clean Architecture (ports and adapters) + MVVM**, package by feature, Koin for dependency injection.
- **About 91 % of the Kotlin code is in `commonMain`** (3,202 of 3,522 non-blank, non-import lines). The platform code is limited to what really differs: running ONNX Runtime, decoding images, the camera / file picker, file paths and thumbnails.
- Domain and ML logic (preprocessing, decision rules, heatmap, plant color check, follow-up verdicts, assistant matching) are plain Kotlin with no platform or UI dependency, so they are unit-tested in `commonTest`.
- **Offline-first:** SQLite on the device is the source of truth; the UI observes it through `Flow`. Supabase is only a background backup: each analysis is `PENDING`, `SYNCED` or `FAILED`, and failures retry on the next cycle.
- Platform apps are thin: `androidApp` and `desktopApp` only start `App()` with their platform Koin module.

```
shared/src/
├── commonMain/kotlin/com/chacralens/app/
│   ├── ml/            DiagnosisEngine, Preprocessor, DecisionRules, PlantColorCheck, HeatmapCalculator
│   ├── domain/        model, ports, use cases (incl. SyncEngine, AssistantMatcher)
│   ├── data/          db (SQLite), remote (Supabase), catalog (samples, knowledge base)
│   ├── feature/       analyze, result, history, followup, assistant, guide, settings
│   ├── core/ui/       theme and shared components
│   └── navigation/    small back-stack navigator
├── androidMain/       ONNX Runtime (Android), camera/gallery, BitmapFactory decoder
├── jvmMain/           ONNX Runtime (JVM), file chooser, ImageIO decoder
├── commonTest/        unit tests for ML rules, domain and navigation
└── jvmTest/           real model on sample photos, SQLite repositories, knowledge base checks
```

## The AI model

YOLOv8n-cls trained with transfer learning on 12,139 images (Kaggle and Mendeley corn leaf datasets, plus COCO128 / Imagenette images for the "not a leaf" class), exported to ONNX. Validation accuracy: 99.2 %.

**That number is optimistic**, and the model has known limits:

- Some datasets publish augmented copies of the same leaf, which can fall into both training and validation splits.
- It is a closed-set classifier with over-confident scores: before the color check, a photo of a dog was labeled leaf blight at ~90 %.

How the app deals with this (color check, 60 % uncertainty rule, heatmap) and what comes next are in the **[model card](docs/MODEL.md)**.

## Agronomic content

The guide and the assistant are written for this app in plain language, based on extension publications listed in **[docs/KNOWLEDGE_SOURCES.md](docs/KNOWLEDGE_SOURCES.md)**. The app never gives product names or doses. The content has not been reviewed by an agronomist yet: it is general guidance, not advice for a specific field.

## Tests

43 tests: `./gradlew :shared:jvmTest`

- Preprocessing, decision rules, diagnosis engine, plant color check, heatmap (log-margin occlusion)
- Treatment outcome verdicts, assistant matching (including questions it must refuse)
- Navigation back stack
- Real ONNX model on the bundled samples, SQLite repositories (including migration from the old JSON format), knowledge base integrity (every answer cites a source, both languages present)

CI runs the tests and builds the Desktop and Android apps on every push.

## Tech stack

Kotlin 2.4 · Compose Multiplatform 1.13 · ONNX Runtime 1.22 · androidx.sqlite 2.7 (bundled SQLite) · Ktor 3 · kotlinx.serialization · kotlinx.coroutines · Koin 4 · Supabase (PostgREST + Storage) · YOLOv8 (Ultralytics) for training

## Limitations and future work

- Model accuracy needs an honest group-split evaluation and field photos from Cañete farms labeled by an agronomist.
- The color check does not reject green objects that are not corn (grass, other plants).
- The release APK is a debug build (~98 MB) that bundles ONNX Runtime and SQLite native libraries for four CPU types. Per-ABI APKs and an R8-optimized release build would bring the download to about 20–25 MB.
- Large camera photos are decoded at full size for thumbnails; downsampling them would make long histories smoother on low-end phones.
- Follow-up reminders are shown inside the app; system notifications are not implemented yet.
- An on-device small language model (for example Gemma 3 1B) could rephrase assistant answers while staying grounded on the cited knowledge base and fully offline.
- iOS target: the shared code is ready; it needs the iOS image decoder, ONNX Runtime binding and picker.

## Essay

The contest essay is in [ESSAY.md](ESSAY.md).

## Author

**Jose Luis Quispe Lopez**, Systems Engineering student (8th semester), Universidad Nacional de Cañete (UNDC), Peru.
Built for the [Kotlin Multiplatform Contest 2026](https://kotlinconf.com/contest/).

## License

[Apache License 2.0](LICENSE)
