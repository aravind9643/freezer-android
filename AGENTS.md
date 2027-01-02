# Freezer: notes for agents

Start with the shared rules in [android-core's AGENTS.md](https://github.com/aravind9643/android-core/blob/main/AGENTS.md)
(locally `../android-core/AGENTS.md`). This file only adds what is specific to Freezer.

- Package and application ID: `io.aravind9643.freezer`. Release files: `Freezer-<version>-<abi>.apk`.
- Build and test: `mise x java@21.0.13.1+2.0.LTS -- ./gradlew.bat assembleRelease testDebugUnitTest`
  (add `--max-workers=2 "-Dorg.gradle.jvmargs=-Xmx2g"` when other builds are running).

## Specific to Freezer

- Freezer disables other apps through Shizuku, root or device owner. A bug can leave apps disabled, so freezing,
  defrosting and "Defrost all" paths need tests, and nothing may freeze Freezer itself or critical system apps.
- Components Android stores by name, kept in place: `ShortcutActivity`, `admin.FreezerDeviceAdminReceiver`
  (device owner), `service.FreezerNotificationListener`. The Shizuku provider authority is `${applicationId}.shizuku`.
- The app lock also hides app names from launcher shortcuts and blocks screenshots; keep both when touching it.
- Freezer goes online only to check GitHub for updates. Don't add other network use; the privacy policy says so.
- Signing secrets: `RELEASE_KEYSTORE_BASE64`, `RELEASE_KEYSTORE_PASSWORD`, `RELEASE_KEY_ALIAS` (`freezer`),
  `RELEASE_KEY_PASSWORD`.
- Building and installing on a connected phone: follow `.agent/workflows/build_and_install.md`.
