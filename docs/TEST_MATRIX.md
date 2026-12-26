# DEG Messages verification

## v2.3.3

- Gradle unit tests and release lint passed. All five APK variants were verified against the existing GitHub release signing certificate.
- An isolated Android 17 emulator running the universal release APK received synthetic messages and displayed the inbox, conversation, and OTPs. The Google Play build displayed Settings on a Samsung Galaxy A55 running Android 17.
- The release supports Android 10 and newer. These checks do not establish live carrier MMS behavior or cover every Android version.

## v2.3.0

The release supports installation beginning with Android 10 (API 29). Runtime checks were performed on a OnePlus 11 running Android 16 and, for the SMS regression below, an Android 17 emulator.

| Area | Coverage |
| --- | --- |
| OnePlus in-place upgrade | Version 2.3.0 installed and launched over the existing test installation using its signing identity. |
| Reply keyboard | On the OnePlus, the gap above the keyboard fell from 813 px to 24 px. The reply field accepted test input and returned to the bottom after the keyboard closed. |
| Single-message deletion | Sample conversations verified that Delete from a chat or the OTP tab preserves the other SMS. The previous build reproduced disappearance from a filtered list after deleting the latest OTP. The updated build brought the surviving chat into view on Back. The three existing Zepto SMS rows remained unchanged. |
| Recycle Bin | Emulator checks captured only the selected sample SMS. On the OnePlus, a sample OTP was restored to the conversation and deleted again through the OTP tab. |
| Offline sender logos | Unit tests covered carrier prefixes and category suffixes, recognized headers, and look-alike rejection. The Zepto sample showed its brand logo and original sender ID in the inbox. |
| OTPs, highlights, search, categorization, conversation mapping, and MMS encoding | Covered by the JVM suite. Tests for MMS encoding verify the constructed payload and do not establish delivery over a carrier. |
| Unverified in this release pass | Complete settings toggle combinations, real carrier delivery and reports, both SIMs, live photo/video MMS, fingerprint on different devices, scheduling through reboot and idle modes, full backup and restore combinations, tablet/foldable layouts, every supported Android version, battery, and TalkBack. |

No live SMS or MMS was sent for these checks. Incoming MMS downloads are outside the current implementation.

## Feature preview (unpublished)

- The isolated ARM64 debug preview uses `com.example.messages.preview` (label DEG Messages Preview), so it cannot overwrite either production app or its private metadata. Android SMS data is system-owned: on a real phone do not change default SMS role or send/delete live messages merely for testing. Compose instrumentation uses synthetic records only.
- Pinned library: open Chats > More options > Pinned messages. Long-press a chat message > Pin first. Search pinned text or sender, select an old item, and verify the original message is highlighted. Unpin removes only the pin, not the SMS.
- Find in chat: open chat > Conversation options > Find in chat. Search older than the first 50 messages and tap a result. Verify the highlighted original message and the preserved composer draft. Background messages are not sent.
- Delivery/pickup OTP: synthetic delivery codes can remain on the OTP page for seven days, even after four copies. Ordinary OTP cards still expire after 24 hours/four copies. Automatic cleanup and Move expired OTPs never delete delivery/pickup original SMS. The user can still explicitly delete an individual message.
- JVM regression tests cover pin filtering, exact old-message page calculation, delivery-code recognition and ordinary OTP behavior. Instrumentation covers the pinned lookup view using synthetic rows.

Preview only (does not need the native release-symbol toolchain; uses the native libraries packaged by the existing AndroidX dependencies):

```sh
./gradlew -PpreviewBuild=true :app:assembleDebug :app:testDebugUnitTest :app:assembleDebugAndroidTest
```

The isolated debug APK is under `app/build/outputs/apk/debug/app-arm64-v8a-debug.apk`. Normal release builds remain unchanged; never use the preview flag for a production release.
