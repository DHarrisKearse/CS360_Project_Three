# Validation record

## Build

- `:app:assembleDebug`: passed.
- `:app:assembleDebugAndroidTest`: passed.
- `:app:lintDebug`: passed with 0 errors. Non-blocking warnings cover optional autofill metadata, English text formatting, unused presentation resources, backup guidance, and availability of a newer build plugin.
- Toolchain: JDK 17, AGP 8.10.1, Gradle 8.11.1, compile/target API 36, minimum API 23.
- The APK is a debug-signed instructor/test build, not a store-ready signed release bundle.

## Runtime checks

Runtime testing uses an Android 10 / API 29 x86_64 emulator with software CPU/GPU emulation.

- DatabaseTest: 6 tests passed. Covers the empty shell; registration and successful/failed login; username/password/item validation; create/read/update/delete; duplicate SKU rollback; positive-to-zero transitions and restocking; persistence after database reopen; and account-specific alert settings persistence.
- SmsGateTest with SEND_SMS revoked: passed. The SMS gateway is not called, and inventory CRUD remains available.
- SmsGateTest with SEND_SMS granted: passed. An enabled positive-to-zero transition calls the gateway; an unchanged zero quantity and disabled settings do not send again.

- EmulatorSmsTest: passed using the real SmsManager send path to the emulator-only destination +15555215556. A platform send-result callback was received; this is not proof of real carrier or recipient delivery.
- UiFlowTest: passed registration through Create Account, form-based item creation, populated grid display, form-based quantity editing, SMS settings navigation, and logout. All 10 functional checks across the five test runs passed.
- Screenshots were captured, but the software emulator displayed a **System UI is not responding** overlay. A clean, unobstructed visual review on a local accelerated emulator or physical device remains outstanding. The dialog identified the emulator System UI, not Stockroom.
- The packaged build additionally includes an API 35+ system-bar icon contrast style adjustment. It was rebuilt and linted successfully; that newer-Android styling still needs device/API 35+ visual verification.

## Release checks still required

A virtual-modem send/callback cannot prove real carrier or recipient delivery. Test the release candidate on a phone with an active SIM and the user's intended carrier before deployment. Complete the broader Android 6/13/16/17 compatibility matrix, large-text/TalkBack checks, and production signing/store policy review described in the launch plan. This local application does not provide cloud synchronization, account recovery, or backup/export.
