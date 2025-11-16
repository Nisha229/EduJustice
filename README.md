# EduJusticeAI (Kotlin + Jetpack Compose + Firebase)

Minimal MVP implementing:
- Registration, Login, Anonymous sign-in
- Dashboard navigation
- 5 complaint forms with anonymous toggle and optional image upload (Storage)
- Firestore writes per complaint
- AI Emotion Scanner (dummy)
- My Complaints list

## Requirements
- Android Studio Iguana+ (AGP 8.8)
- JDK 17 compatible toolchain
- Firebase project (Auth, Firestore, Storage)

## Firebase Setup (Android)
1. In Firebase Console, create a project and add an Android app with package `com.example.edujustice`.
2. Download `google-services.json` and place it at:
   - `app/google-services.json`
3. Enable Authentication providers:
   - Email/Password
   - Anonymous
4. Create Firestore in Native mode. For quick demo, temporary permissive rules (not for production):
   ```
   rules_version = '2';
   service cloud.firestore {
     match /databases/{database}/documents {
       match /{document=**} {
         allow read, write: if true;
       }
     }
   }
   ```
5. Storage demo rules (temporary, not for production):
   ```
   rules_version = '2';
   service firebase.storage {
     match /b/{bucket}/o {
       match /{allPaths=**} {
         allow read, write: if true;
       }
     }
   }
   ```

## Build & Run (Windows)
- Sync Gradle in Android Studio, or run:
  - `gradlew :app:assembleDebug`
- Run on a device/emulator:
  - `gradlew :app:installDebug` then launch

## App Structure
- `app/src/main/java/com/example/edujustice/MainActivity.kt` — NavHost + routes
- `ui/screens/*` — Compose screens
- `ui/screens/complaints/ComplaintFormScreen.kt` — shared form UI
- `services/FirebaseService.kt` — Auth, Firestore, Storage helpers

## Notes
- Images are uploaded to `complaints/{uid or anon}/{timestamp}.jpg`.
- Firestore `complaints` document fields:
  - `userId`, `category`, `description`, `imageURL`, `isAnonymous`, `timestamp`, `status` (Submitted)
- Keep demo rules only for local demo; tighten before shipping.
