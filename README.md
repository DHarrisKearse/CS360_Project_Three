# Stockroom Inventory — Project Three

Dhandeaka Harris-Kearse, CS 360, Option 1 Inventory App

## Open and run

1. Extract this ZIP fully. Open the folder that directly contains `settings.gradle` in Android Studio. Do not add these classes to an unrelated `MainActivity` project.
2. Allow Gradle sync. This project uses AGP 8.10.1, Gradle Wrapper 8.11.1, JDK 17 or a compatible bundled JDK, and Android SDK Platform 36. Install any requested SDK packages.
3. Select the `app` configuration and an API 23+ device/emulator, then Run. `LoginActivity` is the launcher.

A separate debug APK is supplied for instructor testing. It is not a production-signed store release. If a previously installed copy has a different signing certificate, build/run this source with your existing Android Studio debug key to retain that installation's data. Uninstalling or clearing app storage removes the local database.

## First use

The real SQLite database starts empty, without demo accounts or inventory. Enter a username (3–40 letters/numbers/underscores/dots/hyphens) and a password (8–128 characters), then choose Create Account. Successful creation signs you in. Subsequent Log In checks the stored salted password hash; usernames are case-insensitive. Log Out clears the session; records remain stored.

Add Item opens the name, SKU, and quantity form. Use a unique SKU and an integer quantity from 0 to 1,000,000. Save writes to SQLite and refreshes the grid. Edit opens a saved item; + and − adjust its quantity transactionally. Delete asks for confirmation. The grid scrolls horizontally so all quantity controls and Delete buttons remain reachable on narrow screens. The item name, SKU, quantity, and stock status are actual saved values.

## SMS alerts

Open SMS Alert Settings, choose Allow SMS Access, enter the recipient phone number, switch on Enable zero-stock SMS alerts, and choose Save SMS Settings. Carrier charges may apply. A saved quantity that changes from above zero to exactly zero triggers one SMS attempt. A new item created at zero or simply refreshing a zero quantity does not repeatedly send messages. Restocking allows a later zero-stock transition to trigger again.

Permission is checked immediately before every send. Denying/revoking permission disables the SMS feature and does not prevent login or inventory CRUD. Telephony is optional. Devices without SMS support keep all inventory functions. A valid SIM/carrier is required on a physical phone. The app reports a queued send and the platform's sent/error result separately; a carrier error never undoes inventory changes. A sent result is not proof of delivery to the recipient.

For emulator testing, use a virtual recipient such as 5556. Emulators do not prove real carrier delivery. Do not run the emulator-specific integration test on a physical phone; it deliberately refuses physical-device execution.

## Data and code organization

- `InventoryDb`: creates `users`, `inventory_items`, and `alert_settings`; validates inputs and performs parameterized CRUD with transactional quantity updates.
- `PasswordHasher`: random salts and PBKDF2 password derivation; no plaintext passwords in the database or session preferences.
- `StockroomApp`: owns one database helper and a serial background executor.
- `BaseActivity`: login guard, background work callbacks, and system/keyboard insets for modern Android.
- `LoginActivity`, `InventoryActivity`, `ItemFormActivity`, `SmsPermissionActivity`: screen-specific behavior.
- `StockAlertManager` and `SmsSentReceiver`: opt-in, trigger checks, permission checks, sending, and platform send-result feedback.

Accounts on the same device share the warehouse inventory, consistent with Project One. Each account has its own recipient number and SMS preference. This is a local app: there is no cloud synchronization, password recovery, role management, or automatic backup/export. Ordinary app closing and process restarts preserve the database. Uninstalling or clearing storage removes it. Backups, account recovery, larger-data pagination, and multi-device synchronization require separate production work.

## Tests

Instrumentation tests under `app/src/androidTest` cover the empty shell, registration/login failures, duplicate usernames and SKUs, validation, all CRUD actions, persistence after reopening SQLite, settings persistence, zero-stock transitions, and SMS permission gates. Database tests use separate temporary databases and clean them up. UI tests register test accounts in the app database; run them on a disposable emulator.

After installing the app and test APK, the runner is:

```
adb shell am instrument -w -e class com.mobile2app.stockroom.DatabaseTest com.mobile2app.stockroom.test/android.test.InstrumentationTestRunner
```

Run `SmsGateTest` separately with SEND_SMS denied and granted. `UiFlowTest` exercises registration, adding an item, grid refresh, editing, SMS settings navigation, and logout. `EmulatorSmsTest` checks the real SmsManager/virtual-modem callback path only on an emulator; carrier delivery remains a physical-device check.

See `VALIDATION.md` for the checks actually completed during preparation. Do not describe an unrun device test as passed.

## Launch and submission

Submit this project ZIP and the separate launch-plan Word document. The optional APK is a debug build. This coursework implementation intentionally includes SEND_SMS as required by the rubric. Public Google Play distribution has additional SMS eligibility restrictions; the launch plan explains the required policy review or alert redesign before public publication.
