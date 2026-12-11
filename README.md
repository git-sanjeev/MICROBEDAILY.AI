# MICROBEDAILY.AI

An Android Jetpack Compose & CameraX environmental hygiene scanner powered by **Gemini Vision AI**.

## Features
- **Live Camera Scanner (`CameraScreen`)**: Real-time camera viewfinder with periodic **Real-Time Gemini Suggestions** HUD, zone hints (`Auto-Detect`, `Kitchen`, `Bedroom`, `Bathroom`, `Living Room`, `Objects`), flash/camera switching, and gallery image import.
- **Two-Step AI Environmental Analysis (`GeminiAiService`)**: Detects the visible area or object (e.g., blanket, sofa, spoon, tub, kitchen), material nature, unhealthy materials, and possible microorganisms, then generates material-safe cleaning steps and a maintenance plan.
- **Interactive Analysis Report (`AnalysisReportScreen`)**: Displays risk level, cleanliness score, microbial breakdown chart, 7-day load trend, root causes, and a checkable cleaning checklist.
- **Scan History & Auth (`PreviousDataScreen`, `UserSession`)**: Local JSON scan history persistence with zone filters, persistent login sessions, password strength meter, and Guest Explorer mode.

## Setup
1. Open the project in Android Studio (`minSdk = 24`, `targetSdk = 37`).
2. Add your Gemini API key to `local.properties` (gitignored):
   ```properties
   GEMINI_API_KEY=your_key_here
   ```
3. Build & run unit tests:
   ```powershell
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
