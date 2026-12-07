# Essay

I am Jose Luis Quispe Lopez, an eighth-semester Systems Engineering student at Universidad Nacional de Cañete (UNDC), Peru. I live in San Vicente de Cañete, a farming valley on the coast where corn is one of the main crops.

At university I have worked on machine learning, web and data projects: a YOLOv8 model that detects lesions in dental X-rays, a Laravel and Supabase system for reporting campus infrastructure failures, Hadoop and Spark pipelines for a big data article, network design, and QA automation with JUnit and Appium for an Android point-of-sale app. ChacraLens is my first complete Kotlin Multiplatform application.

The idea came from my valley. Corn leaf diseases such as common rust and leaf blight, and pests such as the fall armyworm, cost harvests when they are noticed late. Many farmers have no agronomist nearby, and in the field there is often no mobile signal. I wanted an app that answers three questions with one photo and without internet: what does my leaf have, why does the app say so, and is my treatment working.

I trained a YOLOv8n classifier on more than 12,000 images, exported it to ONNX and run it on the device. The app shows a heatmap of the region that drove the diagnosis, rejects photos that are not plants, compares a follow-up photo taken seven days later, and answers common questions from a small knowledge base where every answer cites its source.

About 91 percent of the Kotlin code lives in commonMain: Compose Multiplatform UI, the diagnosis logic, SQLite storage with androidx.sqlite, and an offline-first sync with Supabase over Ktor, protected by Row Level Security. Only image decoding, the camera and the ONNX runtime differ between Android and Desktop.

The model still needs field photos labeled by agronomists from Cañete. That is my next step.
