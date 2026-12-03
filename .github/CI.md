# Android CI

GitHub Actions runs `.github/workflows/ci.yml` on every pull request, push and manual dispatch. The Ubuntu runner installs Java 21 (matching the Gradle daemon toolchain), Android platform 37 and uses the committed Gradle Wrapper. Java source compatibility remains defined by the app itself.

Both Customer and Technician variants must pass their unit tests, Android lint and debug assembly before APK upload. Download `android-debug-apks-<commit>` under **Actions → Android CI → run → Artifacts**; APKs are retained for 14 days. Test/lint reports upload even after failure and are retained for 7 days.

No keystore, production credentials or `google-services.json` is supplied. The existing build skips the Google Services plugin when that file is absent. APKs use Android debug signing and the project's default placeholder/local API configuration, so they are build-validation artifacts; Firebase notifications and authenticated end-to-end journeys are not verified by this pipeline. No Play Store or Firebase distribution is configured.

For branch protection, require `Test, lint and build both Android roles` after the first run. Configure a separate test backend, Firebase project, release signing and distribution target before adding delivery automation.

Local equivalents on Windows, from this repository:

```powershell
.\gradlew.bat :app:testCustomerDebugUnitTest :app:testTechnicianDebugUnitTest --max-workers=2 --no-parallel
.\gradlew.bat :app:lintCustomerDebug :app:lintTechnicianDebug --max-workers=2 --no-parallel
.\gradlew.bat :app:assembleCustomerDebug :app:assembleTechnicianDebug --max-workers=2 --no-parallel
```

Emulator/instrumentation tests require an isolated backend and are not part of this workflow.
