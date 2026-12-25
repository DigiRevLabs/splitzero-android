# SplitZero — by [DigiRevLabs](https://digirevlabs.com)

> **Part of the [DigiRevLabs](https://digirevlabs.com) Open-Source Suite** — Explore more native apps, browser tools, and retro games at **[digirevlabs.com](https://digirevlabs.com)**.

A clean, 100% offline, zero-account group expense and bill splitter for Android — built in pure Kotlin & Jetpack Compose as an open-source, unlimited alternative to paywalled Splitwise.

## Features
- **Zero Accounts, Zero Daily Limits:** Add unlimited trips, roommate tabs, dinners, and expenses with zero login walls or subscriptions
- **Exact Integer-Cent Math:** Equal and weighted Shares splitting with deterministic remainder distribution (zero penny drift)
- **Minimal-Transfer Settlement Engine:** Automatically simplifies group IOUs into the fewest possible transfers (`Cara → Alice: $40.00`)
- **1-Tap WhatsApp / Text Export:** Share or copy a clean formatted trip summary directly to group chats
- **F-Droid & Privacy Ready:** Requests **zero `INTERNET` permission**, contains zero Firebase/Play Services, and ships reproducible APK builds via GitHub Actions

## Build & Test
```bash
gradle testReleaseUnitTest
gradle assembleRelease
```

## License
MIT License — Copyright (c) 2026 [DigiRevLabs](https://digirevlabs.com).
