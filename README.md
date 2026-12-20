# Vectogram

A standard Matrix Android client crafted with Jetpack Compose, designed to faithfully mirror the interaction experience and visual layout of Telegram Android 12.1.1.

## Features

- **Matrix Protocol & E2EE**: Powered by `matrix-rust-sdk` (`org.matrix.rustcomponents:sdk-android`), supporting password login, instant cached cold start with background sync, recovery key setup/restore, and SAS emoji cross-verification.
- **Telegram Android 12.1.1 UX**:
  - Three built-in themes: White, Dark Gray, and Pure Black.
  - Configurable message bubble corner radius with proportional media and reply quote corners.
  - Inline last-line timestamps anchored to the bottom-right corner, swipe-to-reply, reactions, rich text/code blocks/spoilers, and room/member profile screens.
  - Relative-displacement infinite chat viewport with strict visible-only composition, zero-jump upward pagination, read-marker initial framing, and off-main-thread rich text precomputation.
  - Auto-playing silent short videos (GIF-like sticker form) and in-app full-screen video player for videos with audio.
  - Optional bridge user suffix rendering (strips trailing `(Telegram)`, `(Discord)`, `(Twitter)` and displays circular platform badges).
- **Stickers & Privacy**:
  - Telegram sticker pack discovery (`t.me/addstickers` and optional Bot API) with pack metadata attached when sending Matrix stickers.
  - System SAF (Storage Access Framework) media picker prioritized for privacy.
- **Localization**: Simplified Chinese (`zh-CN`), Traditional Chinese (`zh-TW`), and English (`en`).
- **Compatibility**: `minSdk 24` (Android 7.0+) up to modern Android releases.

## Module Structure

- `:app` — Application entry point, DI container, Coil authenticated media loader, and Compose navigation.
- `:core:model` — Pure Kotlin domain models and repository contracts.
- `:core:matrix` — Matrix Rust SDK integration, timeline mapping, E2EE/verification, and DataStore preferences.
- `:core:stickers` — Telegram sticker pack discovery, Matrix image pack codec, and emoji catalog.
- `:core:design` — Theme tokens, pruned Miuix icon facade, SAF media picker, bridge badges, and trilingual resources.
- `:feature:auth` — Login, initial sync, security center, key recovery, and global SAS verification overlay.
- `:feature:chats` — Chat list, navigation drawer, user directory search, new chat/group, settings, and sticker pack manager.
- `:feature:chat` — Infinite chat viewport, message bubbles, media/video playback, emoji/sticker pickers, and room/user profiles.

## Build & Test

Requires **JDK 21** and Android SDK (`compileSdk 37`, `targetSdk 35`, `minSdk 24`).

```bash
# Run all JVM unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew :app:assembleDebug
```
