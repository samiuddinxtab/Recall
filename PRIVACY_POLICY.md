# Privacy Policy — Recall

**Effective Date:** December 31, 2026  
**Developer:** Samiuddin (`samiuddinxtab@gmail.com`)  
**Package ID:** `com.aistudio.basiccalc.qvxrmk`

---

## Overview

**Recall** is an offline Android calculator application. Your privacy is fundamental to how Recall is built: the app does **not** collect, store on external servers, sell, or share any personal or usage data.

## Data Collection & Sharing

- **No Internet Access:** Recall does not declare the `INTERNET` permission and cannot transmit any data over a network.
- **No Analytics or Advertising:** Recall contains zero analytics SDKs, zero crash-reporting telemetry, zero advertising networks, and zero tracking identifiers (including Android Advertising ID).
- **No Account Required:** You never need to create an account or sign in to use Recall.

## On-Device Storage

All app state stays locally on your device:

- **Calculation History:** Stored locally in an on-device SQLite (Room) database (`calculator_history.db`) only when **Save calculation history** is enabled in Settings. You can delete individual entries, clear all history, or enable automatic 7-day / 30-day pruning at any time.
- **Preferences & Memory Register:** Your theme, formatting, one-handed layout, and `m = ...` memory value are stored locally via Jetpack DataStore Preferences.
- **Android Auto Backup:** Recall allows standard OS-managed backup (`android:allowBackup="true"`). If you enable Android device backup, Android itself may back up your local app preferences and history to your personal Google account according to your device settings.

## Permissions

- **`android.permission.VIBRATE` (Normal Install-Time Permission):** Used solely to provide optional tactile haptic feedback when you press calculator keys (controllable anytime in **Settings → Haptic feedback**).
- Recall does **not** request camera, microphone, location, contacts, phone, or storage/media permissions.

## User-Initiated External Actions

Recall only opens external apps or links when you explicitly tap an action in the app:

- **Share Calculation / Share QR:** Uses Android's standard share sheet (`FileProvider` temporary PNG in app cache for the optional UPI tip QR code).
- **Links & Email (`About` Screen):** Opening the GitHub repository, issue tracker, Privacy Policy link, or **Contact Developer** (`mailto:`) opens your chosen browser or email app. Emailing the developer includes optional diagnostic lines (app version, device model, Android version) inside your email draft for you to review or edit before sending.
- **Voluntary Indie Tipping (`UPI`):** Tapping **Open App** in the optional tip dialog sends a standard `upi://pay` intent to a UPI app installed on your device. All calculator features are unlocked for every user with zero paywalls, and voluntary tips unlock no digital goods or features.

## Children's Privacy

Recall does not collect personal information from anyone, including children under 13.

## Changes to This Policy

If future updates change how Recall handles permissions or local data, this Privacy Policy will be updated alongside the release notes.

## Contact

If you have any questions about this Privacy Policy, contact:

- **Email:** [samiuddinxtab@gmail.com](mailto:samiuddinxtab@gmail.com)
- **Source & Issues:** [https://github.com/samiuddinxtab/Recall](https://github.com/samiuddinxtab/Recall)
