# SentinelGuard – Antivirus & Internet Security
**Tagline:** Advanced Protection. Safer Digital Life.

## 1. Google Play Store Listing
- **App Title (13 chars):** SentinelGuard
- **Short Description (78 chars):** Offline-capable antivirus, no-root firewall, Wi-Fi guard & multilingual anti-scam.
- **Full Description:**
  SentinelGuard delivers comprehensive, transparent, no-root cybersecurity for Android:
  - **Multi-Layer Antivirus Scanner:** SHA-256 signature verification, YARA-compatible rules, static APK manifest & certificate analysis, ZIP-slip/decompression-bomb safety, and EICAR verification.
  - **Real-Time Shield & Scheduled Scans:** Scans newly installed/updated apps and runs battery-efficient WorkManager background checks.
  - **Internet Security & No-Root Firewall:** Local Android VpnService per-app Wi-Fi/Mobile controls, Quad9 & Cloudflare Safe DNS, URL reputation checker, and custom Domain/IP rules—without HTTPS MITM decryption.
  - **Wi-Fi Security Scanner:** Audits encryption (Open/WEP/WPA2/WPA3), DNS, gateway, captive portal, and HTTPS TLS validation.
  - **Multilingual Anti-Scam & QR Guard:** Detects English, Hindi (हिन्दी), and Bengali (বাংলা) phishing/UPI/bKash/KYC scams and inspects QR codes before opening.
  - **Privacy Advisor & Device Security Audit:** Audits 14 sensitive permission groups and calculates a transparent 0–100 security configuration score.
  - **Encrypted Quarantine & Keystore File Vault:** Hardware-backed AES-256-GCM encryption gated by BiometricPrompt, plus CSPRNG password generator, HIBP k-Anonymity breach check, SHA-256 file verifier, and PDF/CSV reports.

## 2. Store Visual Assets
- `store_assets/play_store_icon_512x512.png` (512 × 512 px)
- `store_assets/feature_graphic_1024x500.png` (1024 × 500 px)

## 3. Release Notes (v1.0.0)
- Initial production release of SentinelGuard with 25 functional security screens.
- Added English, Hindi (हिन्दी), and Bengali (বাংলা) UI localization and anti-scam rules.
- Added hardware Android Keystore AES-256-GCM Vault & Quarantine with Biometric authentication.

## 4. Malware Database Update Architecture
- Local signatures are persisted in Room (`threat_signatures`) with SHA-256 manifest digest verification.
- Monotonic version tracking (`lastKnownGoodDbVersion`) blocks rollback/downgrade attacks.
- Automatic baseline recovery restores verified signatures if a write is interrupted.

## 5. Known Limitations & Supported Feature Matrix (No-Root Android Sandbox)
| Capability | Offline | Online | Android No-Root Notes |
| --- | :---: | :---: | --- |
| SHA-256 / YARA / APK Static Scan | Yes | Yes | Uses Storage Access Framework for user files/folders |
| Real-Time New App Scan | Yes | Yes | Uses `PACKAGE_ADDED` / `PACKAGE_REPLACED` |
| No-Root Firewall & Safe DNS | Yes | Yes | Android allows 1 active `VpnService` at a time; zero HTTPS MITM |
| Wi-Fi Encryption & DNS Audit | Yes | Yes | SSID requires optional coarse location; TLS check needs internet |
| Anti-Scam (EN/HI/BN) & QR Scanner | Yes | Yes | Uses Share/Paste (zero SMS permission) + CameraX/ML Kit |
| Device Audit & Privacy Advisor | Yes | Yes | Bootloader prop may be SELinux-restricted (explicitly disclosed) |
| Encrypted Quarantine & Vault | Yes | Yes | Hardware-backed Android Keystore AES-256-GCM + BiometricPrompt |
| HIBP Breach Check | No | Yes | k-Anonymity (only 5-char SHA-1 prefix transmitted) |
