# Feature Plan: Epic 7 — Settings

## Goal
Deliver the secondary **Settings** screen (`SettingsKey`, reached via the hamburger drawer's bottom Settings entry), adhering to the Stitch design (`settings.png` / `settings.html`) with 4 distinct sections: Proactive Coach Notifications, Language Preferences with dynamic LTR/RTL shell support, About & Support, and Account Actions (Identity, Log Out, and Account Deletion).

---

## Slices

### Slice 1: Proactive Coach Notifications, Quiet Hours & Mock Notification Engine
- **Capability:** Load, display, and toggle notification preferences (`Skipped Meal Reminders`, `Hydration Alerts`) and configure `Quiet Hours` window (`HH:mm`), persisting optimistically to local `PreferencesStore` and syncing via `PATCH /api/v1/users/settings`, with emerald switches and a quiet hours time picker dialog; build a complete local mock notification pipeline (`NotificationNotifier` platform channels + mock trigger respecting quiet hours/preferences) that simulates nudges and is structured to be drop-in replaced by FCM in Epic 9.
- **Layers Touched:** `:feature:settings:api`, `:feature:settings:domain`, `:feature:settings:data`, `:feature:settings:presentation`, `:feature:settings:ui`, `:mock-backend`, `:androidApp`.

### Slice 2: App & Coach Language Preferences + Shell RTL/LTR Integration
- **Capability:** Select `System` / `English` / `עברית` via segmented pill control, persisting language preference and syncing via `PATCH /api/v1/users/settings`, exposing `LanguagePreferenceProvider` to update app layout direction (`LTR` / `RTL`) and strings live in `App.kt`.
- **Layers Touched:** `:feature:settings:api`, `:feature:settings:domain`, `:feature:settings:data`, `:feature:settings:presentation`, `:feature:settings:ui`, `:core:designsystem`, `:shared`.

### Slice 3: Account Identity, Log Out, Destructive Account Deletion & About/Support Shell
- **Capability:** Host the full `SettingsScreen` under `SettingsKey` with back navigation, display logged-in identity (initial, email, provider badge), handle mailto feedback & legal links, execute Log Out (clearing session and local caches), and execute Delete Account with confirmation dialog (`DELETE /api/v1/users/me` cascading local data wipe and redirecting to Auth).
- **Layers Touched:** `:feature:settings:api`, `:feature:settings:domain`, `:feature:settings:data`, `:feature:settings:presentation`, `:feature:settings:ui`, `:mock-backend`, `:shared`.

---

## Architectural Decisions & Open Questions
1. **Module Structure:** Introduce `:feature:settings:{api, domain, data, presentation, ui}` in `client/settings.gradle.kts` matching the established multiplatform architecture.
2. **Notification Pipeline & FCM Readiness:** A pure domain `NotificationNotifier` interface abstracts the OS display (Android NotificationManager + NotificationChannels for `skipped_meals` and `hydration_alerts`). A `MockNotificationTrigger` simulates proactive alerts respecting quiet hours and toggle states. When FCM is wired in Epic 9, `BiteCoachMessagingService` simply routes payloads into `NotificationNotifier.post(notification)`.
3. **Quiet Hours Dialog:** Use a lightweight custom modal dialog matching the design tokens (`surface-container-lowest`, rounded corners, 24h format) for start and end times (`22:00 – 08:00` default).
4. **External Links:** Use `LocalUriHandler` for `mailto:support@bitecoach.ai`, `https://bitecoach.ai/privacy`, and `https://bitecoach.ai/terms`.
5. **Session Cleanup:** Account deletion calls `DELETE /api/v1/users/me`, invokes `UserSessionDataCleaner` (wiping Room database and DataStore caches), clears the session in `AuthRepository`, and triggers navigation to Auth.
