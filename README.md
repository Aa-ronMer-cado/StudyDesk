# GSched

GSched is a personal Android class schedule. Home shows today's classes, Classes shows the weekly timetable, and Profile lets you edit your name, department, year, and photo. These screens work offline.

Open this folder in Android Studio with Android SDK 35 and JDK 17 or 21. From PowerShell, run:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is built at `app/build/outputs/apk/debug/app-debug.apk`.

The existing Android application ID and Room database are retained so an update installed with the same signing key can reuse local data. Google Classroom sync, the task checklist, and reminders are planned features.
