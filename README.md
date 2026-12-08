# StudyDesk

StudyDesk is a local-first Android timetable and assignment checklist. Home shows today’s classes and upcoming deadlines, Classes shows the weekly timetable, and Profile manages Classroom access and reminders. The timetable, personal tasks, cached Classroom assignments, and completion work offline.

Open this folder in Android Studio with Android SDK 35 and JDK 17 or 21. To build the personal APK, run this from PowerShell.

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```

The debug APK is built at `app/build/outputs/apk/debug/app-debug.apk`. On a connected device or emulator, run `.\gradlew.bat :app:connectedDebugAndroidTest`. Install with `adb install -r app/build/outputs/apk/debug/app-debug.apk`. An in-place upgrade requires the same application ID and signing key. StudyDesk uses package `com.studydesk.android` and Room database `tally-o.db`. Android installs it separately from the earlier `com.tallyo.android` package, which retains its own local data.

## Google Classroom

1. In a Google Cloud project, enable the Google Classroom API and configure Google Auth Platform consent. Register an **Android** OAuth client for `com.studydesk.android` and the SHA-1 of the certificate signing the APK you install. Use `.\gradlew.bat :app:signingReport` for a local debug build or `apksigner verify --print-certs <apk>` for the APK in hand. [Android OAuth certificate setup](https://developers.google.com/android/guides/client-auth)
2. Add the student account as a test user if the app uses an external audience in Testing. The account must be a student in an active Classroom course, and the school’s Workspace administrator must allow OAuth access where applicable. [OAuth app setup](https://developers.google.com/identity/protocols/oauth2/production-readiness/overview)
3. In StudyDesk, open **Profile → Google Classroom → Connect** and confirm which classes to track before assignments sync. Reconnecting asks you to confirm your saved choices. To change them later, use **Choose classes to track** in Profile. Use **Manage courses** to link a Classroom course to a timetable subject. To add a Meet shortcut, open the subject in **Classes** and save its HTTPS Google Meet link.

Under **Google Auth Platform → Data Access**, add `https://www.googleapis.com/auth/classroom.courses.readonly` and `https://www.googleapis.com/auth/classroom.coursework.me.readonly`. The app also requests `openid` and `https://www.googleapis.com/auth/userinfo.profile` to identify the account. If Google requests consent again, reconnect in Profile and allow both Classroom permissions. [Classroom scopes](https://developers.google.com/workspace/classroom/guides/auth)

Classes lists your Classroom courses and any locally saved timetable meetings. Classroom course data does not include weekly meeting times. Assignment sync and reminders use your selected courses. Unchecking a course hides its tasks and cancels their reminders while keeping your cached progress. A personal task can be saved without choosing a subject. Sync runs when the app opens, on manual refresh, and periodically with a six-hour target when Android permits network work. Open **Profile → Light mode** to override your phone's theme. [Classroom courses](https://developers.google.com/workspace/classroom/reference/rest/v1/courses) · [WorkManager timing](https://developer.android.com/reference/androidx/work/PeriodicWorkRequest)

## Reminders

Open **Profile → Notifications** to enable class and assignment reminders independently. Each starts with a 15-minute lead time. Allow notifications and, on supported Android versions, allow alarms and reminders under system settings. A newly scheduled reminder whose lead time has passed can appear immediately if the event is still upcoming. Weekly class times follow the Manila timetable. Classroom deadlines display in the device’s timezone.

Android can delay alarms in idle mode or cancel them when precise-alarm access is revoked. StudyDesk rebuilds scheduled alarms after boot, time changes, and permission grants. [Android alarms](https://developer.android.com/develop/background-work/services/alarms) · [Notification permissions](https://developer.android.com/develop/ui/views/notifications/notification-permission)

The personal APK targets API 35. The API 36 toolchain upgrade and signed App Bundle are tracked as a separate Play testing milestone.
