# MotoTrack — IoT Motorcycle Tracking & Anti-Theft System (CS403 MCO2)

**MotoTrack** is an IoT-based real-time motorcycle tracking and anti-theft monitoring system that combines an **ESP8266 TX/RX hardware unit**, a **cloud-hosted Google Apps Script & Firebase backend**, and a **native Android application** built with Kotlin and Jetpack Compose. Designed as a zero-subscription alternative to commercial GPS trackers, MotoTrack provides live GPS tracking, movement/vibration detection, location history logging, and instant push notifications.

---

## Key Features

- **Real-Time GPS Tracking:** Polls live latitude and longitude coordinates every 10 seconds and renders the motorcycle's location on an interactive OpenStreetMap view (`osmdroid`) with haptic vibration feedback on updates.
- **Anti-Theft Motion Detection & Alerts:** Uses an **ADXL345** 3-axis accelerometer on the hardware unit to detect unauthorized movement or vibration, paired with real-time push notifications via **OneSignal**.
- **Location History with Reverse Geocoding:** Automatically logs past coordinates and resolves them into readable street/city addresses using Android Geocoder with local caching and 10-second auto-refresh.
- **Secure User Authentication:** Protects account access with **Firebase Authentication** (Login, Sign-Up, and persistent sessions).
- **Easy Wi-Fi Provisioning:** Supports ESP8266 SoftAP / Captive Portal configuration for quick network setup.
- **Zero Monthly Subscription:** Runs on open-source mapping (OpenStreetMap France tiles) and free-tier cloud services (Google Apps Script, Google Sheets, Firebase Auth, and OneSignal).

---

## Repository Structure

```text
MotoTrack_MCO2/
├── app/                                      # Native Android Studio application (Kotlin / Jetpack Compose)
├── firmware/                                 # Arduino C++ firmware for ESP8266 TX and RX units
│   ├── [MotoTrack_TX]/                       # Transmitter code (GPS + ADXL345)
│   └── [MotoTrack_RX]/                       # Receiver code (ESP8266 Wi-Fi + Cloud Upload)
├── schematics/                               # Circuit wiring and schematic diagrams (TX & RX)
├── gradle/                                   # Gradle wrapper configuration
├── CS403 - System Architecture (MotoTrack).pdf  # Full system architecture documentation
├── build.gradle.kts                          # Top-level Gradle build configuration
└── settings.gradle.kts                       # Android project module settings
