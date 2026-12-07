# SoundFlow

Native Android app that changes the phone sound profile on a schedule.
Kotlin, Jetpack Compose, Material 3, Room, AlarmManager, BroadcastReceiver, DataStore.
No network access. No backend. No ads.

## Build status

The source was written without access to the Android SDK or Maven repositories, so it has not been compiled yet.
The first Gradle sync and build must be done on a machine with Android Studio or the Android SDK.
If the build reports an error, fix it from the message. The code uses only stable APIs listed in `app/build.gradle.kts`.

## Requirements

* Android Studio Ladybug (2024.2) or newer, or the command line tools
* JDK 17
* Android SDK platform 35

## Build the debug APK

    ./gradlew assembleDebug

Output: `app/build/outputs/apk/debug/app-debug.apk`

Install on a connected phone:

    adb install -r app/build/outputs/apk/debug/app-debug.apk

Or open the folder in Android Studio and press Run.

## First run

1. Open **Automation** and tap **Open** next to Do Not Disturb access. Turn SoundFlow on. Android requires this before an app can switch to or from Silent.
2. On Android 12 and newer tap **Allow** next to Exact alarms and enable it. Without it schedules still run but can be a few minutes late.
3. Allow notifications if you want change notices.
4. Open **Schedules** and tap **New schedule**.

## Screens

| Screen | Purpose |
| --- | --- |
| Home | Current profile, quick switch, automation switch, next change, later today, warnings, last successful change |
| Schedules | List, enable or disable, add, edit, delete |
| Edit schedule | Time, mode, repeat days, name, enabled |
| Sound | Manual control with a description of each mode |
| Automation | Master switch, notification switch, live permission status, reliability notes |

## How scheduling works

* One alarm is armed at any time. It is the earliest next trigger of all enabled schedules.
* When the alarm fires the receiver finds every trigger that is due since the last run and applies only the newest one.
* The time of the last handled trigger is stored in DataStore. A repeated broadcast cannot apply the same trigger twice.
* After a reboot or an app update the alarm is armed again and a missed trigger from the last 24 hours is applied.
* After a clock or time zone change the alarm is armed again and nothing is replayed.
* If two schedules share the same time the one created later wins.
* A manual change stays until the next schedule runs.

## Android limits and what the app does about them

| Limit | Behavior |
| --- | --- |
| Silent needs Do Not Disturb access | Status is shown on Home, Sound, Automation and the editor. The change is not attempted without it and the reason is shown |
| Exact alarms need user approval on Android 12 and newer | Falls back to an inexact alarm that is allowed in Doze. The Automation screen explains the delay |
| The system can reject or override a ringer change | The mode is read back after every change. Success is only reported if the system shows the new mode |
| Do Not Disturb can keep a phone quiet in Normal mode | A notice is shown when Do Not Disturb is on |
| Force stop cancels all alarms | Open the app once to arm them again |
| Samsung One UI can put unused apps to sleep | A battery note appears on Samsung devices only. Set the app to Unrestricted and remove it from sleeping app lists |

## Project layout

    app/src/main/java/com/soundflow/app
      data/         Room entity and DAO, DataStore settings, trigger math
      sound/        AudioManager wrapper with read back verification
      scheduling/   AlarmManager wrapper, automation engine, receiver
      notify/       Notification channels and posts
      ui/           ViewModel, navigation, theme, components, screens

## Versions

minSdk 26, targetSdk 35, compileSdk 35. Android Gradle Plugin 8.7.3, Kotlin 2.0.21, Compose BOM 2024.12.01, Room 2.6.1.
Apps targeting API 35 run unchanged on Android 16.

## Build from a phone with GitHub Actions

The project includes `.github/workflows/build.yml`.
Push the project to a GitHub repository on the `main` branch.
GitHub builds the debug APK in the cloud and attaches `app-debug.apk` to the repository Releases page.
Open that page in the phone browser and download the file.
Build logs are under the Actions tab.
