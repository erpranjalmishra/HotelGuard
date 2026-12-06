# HotelGuard

Privacy sweep toolkit for Airbnb & hotel stays combining **LAN camera port probing**, **BLE tracker radar**, **EMF magnetometer anomaly detection**, and **CameraX IR Night Boost & flash glint lens hunting**.

## Features
- **Sweep Overview**: Interactive room inspection checklist with guided safety steps and editorial status cards.
- **Wi-Fi & Camera Sweeper**: Probes local LAN subnets for common RTSP/HTTP streaming & IP camera ports and classifies suspicious hostnames/services.
- **BLE Tracker Radar & EMF Magnetometer**: Scans nearby BLE frames for AirTag / Find My / SmartTag / Tile signatures and monitors magnetic microtesla (`µT`) spikes near mirrors and fixtures.
- **IR Night Boost & Flash Glint Finder**: CameraX live viewfinder with torch toggle and high-contrast overlay for spotting pinhole reflections and infrared LEDs.
- **Editorial Biennale Light & Dark UI**: Warm Ivory Light (`#F7F3EE`) and Pure Black Dark (`#000000`) theme with one-tap Light/Dark toggle.

## Tech Stack
- Kotlin, Jetpack Compose (BOM `2025.08.00`), CameraX `1.4.2`, Android Bluetooth LE APIs, `SensorManager`, `compileSdk 35`, `minSdk 26`.

## Build & Verification
```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```
Prebuilt APK is attached under **Releases (`v1.0.0`)**.

Crafted by [Pranjal Mishra](https://pranjalmishra.dev) · [GitHub](https://github.com/erpranjalmishra).
