# AGENTS.md

## Project

StudyDesk is a personal Android app for checking a timetable, tracking Google Classroom assignments, opening class links, and getting reminders. The README and Gradle project still use the name GSched. The current app has offline Home, Classes, and Profile screens. Use the current code to confirm what is available before starting each change.

## Working in this repository

- Keep the single `app` module and follow its Kotlin, Jetpack Compose Material 3, Navigation, ViewModel, coroutine, and Room patterns. Use Kotlin serialization where the app needs JSON.
- Preserve the `com.studydesk.android` application ID and existing Room database so a same-key APK update can retain device data. Add a Room migration and update the exported schemas in `app/schemas` when the schema changes. Verify upgrades from installed versions affected by the change.
- Keep Google credentials, access tokens, and signing secrets out of source control and logs. Use the minimum Classroom read permissions needed for v1.

## StudyDesk v1

1. **Establish the baseline.** Build the current APK, run the unit tests, and verify the existing timetable works offline. Verify Classroom OAuth setup, account access, and supported fields using current Google documentation before building the integration.
2. **Sync Classroom and add the checklist.** Link enrolled courses to existing timetable subjects. Store assignments by stable Classroom IDs, update changed due dates, and keep completion as local state. Preserve saved tasks and completion through retries and failed refreshes. Checking off a task must leave Classroom unchanged.
3. **Extend Student Home and class shortcuts.** Show today's classes and upcoming incomplete assignments. Display each task's subject and due date when available. Open the linked Classroom course and offer Join Google Meet when the subject has a Meet URL.
4. **Add reminders.** Keep reminder preferences on the phone. Schedule class and deadline notifications, update or cancel them when times or tasks change, and route notification taps to the relevant class or task. Handle Android notification permissions and document device timing limits.
5. **Build and verify the personal APK.** Install it on the target phone. Check offline timetable and checklist access, Classroom import, a teacher-side due-date change, retained completion after sync, correct class links, and both reminder types and tap destinations.

Keep the timetable, cached assignments, checklist progress, and reminder preferences available offline. Classroom refresh and joining Meet use the network. Keep v1 backend-free. Defer Classroom submission, Facebook announcements, and shared online checklists.

## Code map

- `app/src/main/java/com/studydesk/android/ui/student/` contains Home, Classes, Profile, and `StudentViewModel`.
- `app/src/main/java/com/studydesk/android/ui/navigation/StudentNavigation.kt` defines the student navigation routes.
- `app/src/main/java/com/studydesk/android/data/repository/StudentRepository.kt` loads student data. Room entities, DAOs, and migrations live in `data/local/`.

## Verification

From the project root in PowerShell, use JDK 17 or 21 and Android SDK 35.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`. Run `:app:connectedDebugAndroidTest` on a connected device or emulator when a change affects a covered schedule, cached session, or migration behavior. Record which Google Classroom and reminder checks were verified on a real phone.
