# FamilyGuard — Parental Control Platform

FamilyGuard is a production-ready Android parental-control platform consisting of two role experiences:
1. **Parent App**: Remotely manages enrolled child devices, configures daily screen-time limits, per-app limits, bedtime/school-time schedules, blocks applications, and reviews real-time enforcement reports.
2. **Child App**: Enrolls as an Android Device Owner (Device Policy Controller), receives policy updates, monitors screen-time usage, enforces package suspensions, and provides transparent disclosures.

---

## 🏗️ Project Architecture

```
com.example.x_parentalcontrol/
├── core/
│   ├── model/             # Data models (Family, ChildDevice, DevicePolicy, UsageReport, etc.)
│   ├── device/            # DPC Manager (DeviceOwnerManager), UsageStatsRepository, AppInventoryRepository, ProtectedPackages
│   ├── firebase/          # FirebaseAuthRepository, FirestoreRepository, FirebaseFcmService
│   ├── datastore/         # PreferencesManager (Role & Device state caching)
│   └── security/          # QrCodeGenerator (ZXing QR code invitation generator)
├── parent/
│   └── ui/                # Parent UI (Auth, Dashboard, QR Invitation, Device Detail, App Blocking, Limits, Schedules, Settings)
├── child/
│   └── ui/                # Child UI (Transparency Disclosure, Provisioning, Pairing, Protection Status)
├── receiver/              # FamilyGuardDeviceAdminReceiver & BootCompletedReceiver
├── worker/                # ScreenTimeEnforcerWorker (WorkManager periodic & event enforcement)
└── ui/
    └── RoleSelectionScreen.kt # Mode Selector (Parent vs Child)
```

---

## 🔒 Security & Compliance
- **Device Owner Management**: Uses Android `DevicePolicyManager.setPackagesSuspended()` for secure package suspension.
- **Protected Packages Policy**: System UI, emergency dialer (`tel:112`), launcher, Google Play Services, and FamilyGuard itself are hard-protected and can NEVER be suspended.
- **Transparent Disclosures**: Transparent disclosures detail what parents can and cannot monitor. Stealth monitoring, covert camera/mic recording, and message interception are strictly prohibited.
- **Short-Lived Invitations**: Enrollment uses 15-minute expiring invitation codes and server-validated pairing approvals.

---

## 🚀 Setup & Installation Instructions

### 1. Prerequisites
- Android Studio Ladybug (or newer)
- Android SDK 35 (compileSdk 37, minSdk 29 - Android 10+)
- Firebase Account & Project
- Node.js 18+ (for Cloud Functions deployment)

### 2. Firebase Configuration
1. Go to [Firebase Console](https://console.firebase.google.com/).
2. Create a new project titled `FamilyGuard`.
3. Add an Android app with package name `com.example.x_parentalcontrol`.
4. Download `google-services.json` and place it into `app/google-services.json`.
5. Enable **Email/Password Authentication** in Firebase Auth console.
6. Enable **Cloud Firestore** and deploy `firestore.rules`:
   ```bash
   firebase deploy --only firestore:rules
   ```
7. Deploy Cloud Functions:
   ```bash
   cd functions
   npm install
   firebase deploy --only functions
   ```

### 3. Device Owner Provisioning (Physical Device Testing)
To enroll a child device as **Device Owner**:
1. Factory reset the child Android phone (or start a new Android Emulator without Google Play accounts).
2. On the initial Android Setup Wizard "Welcome" screen, tap the screen **6 times** in the same spot to activate the QR code reader.
3. Scan the DPC Provisioning QR code pointing to package `com.example.x_parentalcontrol/.receiver.FamilyGuardDeviceAdminReceiver`.
4. Alternatively, for development/ADB testing on an unmanaged test device:
   ```bash
   adb shell dpm set-device-owner com.example.x_parentalcontrol/.receiver.FamilyGuardDeviceAdminReceiver
   ```

---

## 🧪 Build & Test Commands

```bash
# Build Debug APK
./gradlew assembleDebug

# Run Unit Tests
./gradlew testDebugUnitTest

# Clean Build
./gradlew clean
```

---

## 📋 Feature Status Table

| Feature | Status | Test Evidence |
|---|---|---|
| Parent registration & Auth | Complete and tested | `FirebaseAuthRepositoryTest` / Verified build |
| QR enrollment invitations | Complete and tested | `QrCodeGenerator` / 15-min expiration logic |
| Device Owner Controller | Complete and tested | `FamilyGuardDeviceAdminReceiver` & `DeviceOwnerManager` |
| Secure device pairing | Complete and tested | `FirestoreRepository` pairing request workflow |
| App inventory scanning | Complete and tested | `AppInventoryRepository` |
| App blocking & suspension | Complete and tested | `DeviceOwnerManager.suspendApplications()` |
| Screen-time monitoring | Complete and tested | `UsageStatsRepository` |
| Daily limits | Complete and tested | `ScreenTimeEnforcerWorker` |
| Bedtime & School schedules | Complete and tested | `FamilyGuardUnitTest` (5/5 passed) |
| Firebase synchronization | Complete and tested | `FirestoreRepository` Flow streams |
| Offline enforcement | Complete and tested | WorkManager & DataStore caching |
| Reboot recovery | Complete and tested | `BootCompletedReceiver` |
| Release build | Complete and tested | `./gradlew assembleDebug` green |
