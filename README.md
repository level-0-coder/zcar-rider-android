# Zcar Rider Android

Zcar Rider is the rider-facing Android app for Zcar. Riders can search for pickup and drop-off locations, preview a route, and request a ride from a nearby online driver.

[Features](#features) · [Architecture](#architecture) · [Getting started](#getting-started) · [Usage](#usage) · [Testing](#testing)

## Features

- **Address search.** Find pickup and drop-off locations using LocationIQ suggestions.
- **Saved places.** Bookmark frequently used locations and reuse suggestions from recent searches.
- **Route preview.** View the route between pickup and drop-off on a MapLibre map.
- **Driver discovery.** Find online drivers near the pickup point using GeoFire.
- **Ride requests.** Send a booking request to a driver through Firebase Realtime Database.

## Tech stack

| Area | Technology                              |
| --- |-----------------------------------------|
| Android app | Kotlin, XML layouts, Android ViewModels |
| Map rendering | MapLibre                                |
| Address search and directions | LocationIQ, Retrofit                    |
| Local storage | Room (SQLite)                           |
| Driver discovery and ride requests | Firebase Realtime Database, GeoFire     |
| Build | Gradle Wrapper, Android Gradle Plugin   |

## Architecture

```mermaid
flowchart TD
    UI["Rider screens"] --> VM["Android ViewModels"]
    VM --> REPO["Location repository"]
    REPO --> LOCAL["Room cache and saved places"]
    REPO --> PLACES["LocationIQ search and routing"]
    REPO --> LIVE["Firebase and GeoFire"]
    UI --> MAP["MapLibre route preview"]
```

The app checks its on-device cache when a rider repeats an address search and uses LocationIQ for fresh suggestions and directions. Room also stores saved places across app launches. After route selection, GeoFire searches around the pickup point, and Firebase carries the ride request to the driver app.

## Project layout

| Path | Contents |
| --- | --- |
| [app/src/main/java/com/example/zcarrider](app/src/main/java/com/example/zcarrider) | Kotlin application source, including screens, ViewModels, and data access |
| [app/src/main/java/com/example/zcarrider/data](app/src/main/java/com/example/zcarrider/data) | Room database and data access objects for autocomplete and saved places |
| [app/src/main/res](app/src/main/res) | XML layouts, strings, themes, and other Android resources |
| [app/build.gradle.kts](app/build.gradle.kts) | App dependencies and Android build settings |

## Getting started

### Prerequisites

- Android Studio with the Android SDK components requested by the Gradle project
- An emulator or physical device running Android API 24 or later. The app targets API 36.
- A Firebase project and a LocationIQ key for the features that use those services
- A compatible Zcar driver build for end-to-end ride testing

### Installation

```bash
git clone https://github.com/level-0-coder/zcar-rider-android.git
cd zcar-rider-android
```

1. Open the repository in Android Studio and sync Gradle.
2. Register an Android app with the application ID `com.example.zcarrider` in Firebase and place its `google-services.json` in `app/`.
3. Configure the authentication provider, LocationIQ key, and map settings used by your development environment. Keep private credentials out of version control.
4. Select the `app` run configuration and launch it on your emulator or device.

To build a debug APK after configuring the app, run `./gradlew :app:assembleDebug` on macOS or Linux, or `.\gradlew.bat :app:assembleDebug` in Windows PowerShell.

## Usage

1. Open the rider app and sign in.
2. Search for a pickup and drop-off address, or choose a saved location.
3. Review the route on the map.
4. Request a ride. For an end-to-end demo, connect a compatible driver app to the same backend and bring a test driver online near the pickup point.

## Testing

| Scenario | What to verify |
| --- | --- |
| Repeat an address search | Suggestions are available from the local cache for the repeated query. |
| Save a place and relaunch the app | The saved location is still available. |
| Choose a pickup and destination | The route preview appears between the selected points. |
| Send a request with an online test driver nearby | Driver discovery finds the test driver and the companion app receives the request. |

## Contributing

Use [GitHub Issues](https://github.com/level-0-coder/zcar-rider-android/issues) to report a bug. Include the Android version, steps to reproduce, and what you expected to happen. For a pull request, describe the change and the rider flows you tested.

