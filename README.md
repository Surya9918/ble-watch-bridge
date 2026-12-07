# BLE Watch Bridge

A prototype pairing an iOS companion app and a Wear OS watch app over Bluetooth Low Energy. The apps include experiments with sensor telemetry and Apple Notification Center Service (ANCS). Pairing, notification access, and background behavior depend on the devices and OS versions.

## iOS

Open [the Xcode project](iOSWatchBridge/iOSWatchBridge.xcodeproj) in Xcode on macOS. Select your signing team and run on a physical iPhone for BLE testing.

## Wear OS

Open [the Wear OS project](WearOSBridge/) in Android Studio and let Gradle sync. Use a physical Wear OS watch for BLE and sensor testing. If the archive's Gradle wrapper cannot start because its JAR is missing, use an installed Gradle version matching the distribution in WearOSBridge/gradle/wrapper/gradle-wrapper.properties to build the project.

Use test notifications and sensor readings when validating the bridge. This source snapshot has no hardware compatibility guarantee.
