<div align="center">
  <h1>🎧 ~ AirQS</h1>
  <p>AirPods battery status in Android Quick Settings</p>
</div>

<p align="center">
  <a href="https://github.com/IwnuplyNotTyan/airqs/actions/workflows/ci.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/IwnuplyNotTyan/airqs/ci.yml" alt="Build Status"/>
  </a>
  <img src="https://img.shields.io/github/license/IwnuplyNotTyan/airqs" alt="License"/>
  <img src="https://img.shields.io/github/stars/IwnuplyNotTyan/airqs" alt="Stars"/>
  <img src="https://img.shields.io/github/last-commit/IwnuplyNotTyan/ariqs" alt="Last Commit"/>
</p>

<p align="center">
  <img src="https://github.com/IwnuplyNotTyan/airqs/blob/main/.github/assets/screenshot.jpg?raw=true" alt="Screenshot" style="border-radius: 15px;" >
</p>


---

# 💖 About

AirQS is a small Android app that shows the battery status of connected AirPods in a Quick Settings tile. Add the **AirPods** tile to Quick Settings, grant Bluetooth permissions, and tap it to refresh the information.

The app combines Bluetooth Low Energy advertisements with Apple Accessory Protocol (AAP) data when available. It can parse proximity advertisements, resolve rotating Bluetooth addresses with saved IRK keys, and display per-device battery readings. Android version, Bluetooth state, permissions, and device availability can affect which readings are available.

AirQS is an independent project. Its battery-reading and device-identification logic is based on **Capod**; this project adapts that approach for Android Quick Settings.

---

# 🪻 Build

## ❄️ Nix

Enter the development environment and build the debug APK:

```sh
nix develop
./scripts/build.sh
```

## ⛏️ Build from source

Requires Android SDK and a Java 17 compatible JDK. Set `ANDROID_HOME` to your SDK location, then run:

```sh
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

---

## 👩‍💻 Project

- Android application ID: `dev.airqs`
- Minimum Android version: Android 10 (API 29)
- Main interface: Android Quick Settings tile

---

## 📄 License

[MIT](https://github.com/IwnuplyNotTyan/Airqs/blob/main/LICENSE).

<div align="center">
  <h1>Made with ❤️</h1>
</div>
