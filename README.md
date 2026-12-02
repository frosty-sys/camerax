
<div align="center">

  # Pixel Pro Camera

  ***Android camera application built with CameraX and Camera2 featuring manual Pro Photo/Video controls, resilient Video capture, compact `502×410` layout support, and up-to-200-frame photo & astrophotography stacking***

  [![Repository](https://img.shields.io/badge/GitHub-frosty--sys%2Fcamerax-181717?style=flat-square&logo=github)](https://github.com/frosty-sys/camerax)
  [![Latest release](https://img.shields.io/github/v/release/frosty-sys/camerax?style=flat-square)](https://github.com/frosty-sys/camerax/releases/latest)
  [![Android 6+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/about/versions/6.0)
  [![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![CameraX & Camera2](https://img.shields.io/badge/Camera-CameraX%20%26%20Camera2-4285F4?style=flat-square)](https://developer.android.com/training/camerax)
  [![Issues](https://img.shields.io/github/issues/frosty-sys/camerax?style=flat-square)](https://github.com/frosty-sys/camerax/issues)
</div>

<br>

**Pixel Pro Camera** ([frosty-sys/camerax](https://github.com/frosty-sys/camerax)) is an Android camera application built on CameraX and Camera2. It combines hardware-clamped manual Pro Photo and Pro Video controls, a compact viewfinder-first HUD, a resilient multi-stream Video recording pipeline with fallback encoding, and a constant-memory multi-frame stacking engine supporting up to 200 exposures across general photography and Astrophotography modes.

---

## 🌟 Key Features

### 🎛️ Pro Photo & Pro Video Controls
- **1:1 Fine-Tick Ruler & Pointer Tracking:** Replaces misaligned slider overlays with direct pixel-accurate tap and horizontal drag tracking aligned 1:1 with the ruler ticks and active indicator dot.
- **Maximized Live Viewfinder:** Moves bottom controls and quick-stop chips in Pro Photo and Pro Video into compact Material 3 Tonal Spot top dropdown pills (`Tune ▾` and inline `Focus · AF ▾`, `ISO ▾`, `Shutter ▾`, `WB ▾`, `EV ▾` selectors), freeing up substantial screen area for the live preview.
- **Persistent Header & Uniform 6-Column HUD:** Keeps `Reset`, `Save`, quick-stop presets (including `Tone` styles), and the `MANUAL` / `AUTO` toggle accessible even when the fine-tick dial strip is collapsed, with equal height across all 6 parameter columns.
- **Unified Style & Look Strip:** Combines saved custom styles and built-in film/digicam LUT presets into a single compact horizontal strip inside the Pro HUD `Tone` tab.
- **Hardware-Clamped Camera2 Pipeline:**
  - Calculates manual Kelvin white-balance RGGB gains (`COLOR_CORRECTION_GAINS`) with Auto White Balance (`AWB`) disabled in manual WB mode.
  - Clamps ISO, shutter speed, and focus distance to the active camera sensor's supported hardware ranges.
  - Restricts Pro Video shutter speeds to video-appropriate intervals (`1/8000` to `1/24`) instead of multi-second still exposures, and clamps shutter values automatically when switching into Pro Video.
  - Applies target FPS ranges and `CONTINUOUS_VIDEO` autofocus in video modes while restricting video stabilization to Video modes so electronic stabilization does not interfere with or crop still Photo/Pro Photo captures.

### 🎥 Video & Pro Video Pipeline
- **Compact, Non-Clipping Top Status Bar:** Organizes resolution (`4K` / `FHD`), tappable FPS badge (`Auto` / `24p` / `30p` / `60p` / `120p` / `5x`), `HDR` / `HDR10` toggles, Pro controls dropdown, Sound toggle, speech enhancement, recording/paused timer pill, mic meter, and full settings (`?`) into a compact, horizontally scrollable row.
- **Dedicated Active-Recording Controls:** Replaces idle gallery and camera-flip buttons during recording with **Capture Photo** (left) and **Pause / Resume** (right), displays a red record indicator on the idle video shutter, adds a subtle recording/paused border frame, dims the mode carousel during capture, and removes duplicate floating Sound/HDR overlays over the histogram.
- **Priority Stream Binding & Recording Guards:** Reorders CameraX use-case binding to prioritize `Preview` + `VideoCapture` (preventing failures on 2-stream hardware) with target FPS and API 33+ 10-bit HLG HDR plus automatic SDR fallback, blocks mid-recording camera rebinds, and guards against accidental mode or camera-flip switches while recording.
- **Audio & Fallback MP4 Encoding:** Honors Cinematic Pan audio muting and includes a fallback `MediaCodec` MP4 encoder that matches the codec's native SemiPlanar (`NV12`) and Planar (`I420`) YUV color formats.

### 📚 Photo & Astrophotography Stacking (Up to 200 Frames)
- **Constant-Memory Streaming Accumulator:** Uses `IncrementalFrameAccumulator` to accumulate multi-frame RGB channels incrementally in `O(1)` memory, allowing up to 200 exposures to be stacked without out-of-memory errors.
- **Multi-Mode Stacking & 200-Frame Astrophotography:** Supports configurable `photoStackCount` (`1`–`200`) across **Photo**, **Pro Photo**, **Portrait**, **Night Sight**, **Macro Focus**, **Action Pan**, and **Long Exposure**, and raises **Astrophotography** (`astroStackCount`) up to `200` exposures (`6`–`200` slider; `8`–`200` presets).
- **Full Effect, Session & RAW Preservation:** Preserves mode-specific processing (Portrait/Macro bokeh, Film & Digicam LUTs, Pro WB/EV adjustments, and optional RAW DNG output), updates external capture sessions, and allows tapping the shutter anytime mid-stack to merge and save all frames collected up to that point.
- **Quick, Full & Compact UI Controls:** Adds a `Stack` tile with preset chips (`1x` Off, `8x`, `16x`, `25x`, `50x`, `100x`, `150x`, `200x`) and a `1`–`200` slider in quick photo controls, matching controls in full camera settings and the `502×410` compact settings `Shoot` tab, plus a clickable `⊞ Stack N` viewfinder status indicator.

---

## 📋 System Requirements

- **Operating System:** Android 6.0 or later
- **Hardware:** Android device with Camera2 / CameraX camera hardware support
- **Capabilities:** Supported resolutions, high frame rates (`60p`/`120p`/`5x`), 10-bit HLG HDR (`API 33+`), manual sensor controls (ISO, shutter speed, focus distance, RGGB color correction gains), and RAW DNG capture vary by device camera hardware and HAL implementation.

> Hardware capabilities and supported sensor ranges are queried dynamically at runtime and clamped per active lens.

---

## 📥 Installation

### Option 1: Install Prebuilt APK from GitHub Releases

1. Open the [Releases page](https://github.com/frosty-sys/camerax/releases) for `frosty-sys/camerax` and download the latest APK asset on your Android device.
2. Open the downloaded APK file from your file manager or browser downloads.
3. When prompted by Android, allow installation from unknown sources for your browser or file manager, then tap **Install**.

### Option 2: Install Over ADB

Download the APK from [Releases](https://github.com/frosty-sys/camerax/releases) (or build it locally), connect your Android device with USB debugging enabled, and run:

```bash
adb install app-debug.apk

```

To update an existing installation without clearing app data:

```bash
adb install -r app-debug.apk

```

---

## 🎛️ Camera Modes & Controls Overview

### Viewfinder & Top Bar Controls

* **Pro Mode (`Tune ▾` & Quick-Stop Pills):** Open `Tune ▾` in Pro Photo or Pro Video to switch between Photo/Video, open Quick Settings, or adjust Styles (Pro Photo) and Video Stabilization (Pro Video). Tap `Focus · AF ▾`, `ISO ▾`, `Shutter ▾`, `WB ▾`, or `EV ▾` in the header row for preset stops, or drag the 1:1 fine-tick ruler for granular manual control.
* **Stacking Controls (`Stack` & `⊞ Stack N`):** Select preset frame counts (`1x` Off up to `200x`) or dial in any exact count from `1` to `200` (`6` to `200` in Astrophotography) via Quick Controls, Full Settings, the `502×410` compact `Shoot` tab, or the clickable `⊞ Stack N` badge in the viewfinder. During multi-frame capture, tap the shutter button early to immediately merge and save the frames captured so far.
* **Video Controls:** Tap the FPS badge in the top bar to cycle frame rates (`Auto`, `24p`, `30p`, `60p`, `120p`, `5x`), toggle HDR/HDR10 or audio options, and use the bottom action buttons during active recording to snap still photos or pause/resume recording without stopping the session.

### Compact Layout (`502×410`)

* Maintains isolated `502×410` compact layout proportions across modes, including compact `Shoot` tab chip selectors for Photo Stacking and Astrophotography up to `200x`, while keeping non-Pro mode behavior intact.

---

## 🔐 Permissions & Privacy

Pixel Pro Camera requires standard Android camera and media permissions to capture photos and video:

* **Camera:** Required for live viewfinder preview, still capture, multi-frame stacking, and video recording.
* **Microphone / Record Audio:** Required for capturing audio tracks in Video and Pro Video modes (muted when Cinematic Pan audio muting is active).
* **Storage / Media Access:** Required for saving captured JPEG/RAW DNG photos and MP4 videos to device storage.

---

## 🔧 Development Setup

### Prerequisites

* Android Studio with Kotlin and Android Gradle Plugin support
* JDK 17 or newer
* Android SDK targeting the project's configured `compileSdk` (with Android 6.0+ backward compatibility)
* A physical Android device with Camera2 hardware support (recommended for testing manual controls, HDR10, and multi-frame stacking)

### Clone and Build

```bash
git clone [https://github.com/frosty-sys/camerax.git](https://github.com/frosty-sys/camerax.git)
cd camerax

```

Open the project in Android Studio and allow Gradle to sync, or build from the command line:

```bash
./gradlew assembleDebug

```

Install the debug build on a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk

```

---

## 🧪 Testing

Compile the project and unit-test Kotlin sources:

```bash
./gradlew compileDebugUnitTestKotlin

```

Run local JVM unit tests:

```bash
./gradlew testDebugUnitTest

```

> **Offline Build Note:** In offline or sandboxed environments without network access, Gradle compilation (`compileDebugUnitTestKotlin`) succeeds cleanly, though Robolectric test execution may fail if its runtime Android SDK jar is not already cached locally.

### Manual Device Verification Checklist

Before submitting changes to camera pipelines or Pro/Video UI, verify on a physical device:

* **Pro Photo & Pro Video:** 1:1 ruler drag/tap alignment, `Reset`/`Save`/`MANUAL`/`AUTO` header persistence when collapsed, Kelvin WB gains, and hardware clamping for ISO, shutter (`1/8000`–`1/24` in Pro Video), and focus distance.
* **Video & Pro Video:** Top status bar fit across narrow widths, FPS switching, HDR10-to-SDR fallback on 2-stream devices, pause/resume and in-recording still capture, and fallback MP4 color formats (`NV12` / `I420`).
* **Photo & Astro Stacking:** Frame counts from `1` to `200` (`6`–`200` in Astro), memory stability during 200-frame runs, early shutter merge, LUT/bokeh/RAW preservation, and `502×410` compact layout behavior.

---

## 🛠️ Troubleshooting

### HDR10 or high-FPS video fails to start on a device

Some devices only support 2 concurrent camera streams or lack 10-bit HLG (`API 33+`) hardware encoding. The app automatically prioritizes `Preview` + `VideoCapture` and falls back from HDR10/3-stream configurations to SDR recording.

### Manual ISO, shutter speed, or focus stops at a specific limit

Manual values are clamped to the active camera lens's reported Camera2 sensor ranges (`SENSOR_INFO_SENSITIVITY_RANGE`, `SENSOR_INFO_EXPOSURE_TIME_RANGE`, `LENS_INFO_MINIMUM_FOCUS_DISTANCE`). Ultra-wide or telephoto lenses often have narrower manual ranges than the main wide sensor.

### Video recording appears cropped compared to Photo mode

Electronic Image Stabilization (EIS) applies a sensor crop in Video modes. Video stabilization is automatically disabled during still Photo and Pro Photo captures so still framing matches the full sensor field of view.

### Stopping a 200-frame stack early

You do not need to cancel or lose a long stack—tap the shutter button at any point during capture to merge and save all frames accumulated so far.

---

## 🤝 Contributing

Contributions, bug reports, and feature requests are welcome.

1. Search existing [issues](https://www.google.com/url?sa=E&source=gmail&q=https://github.com/frosty-sys/camerax/issues) before opening a new one.
2. Keep pull requests focused and verify compilation with `./gradlew compileDebugUnitTestKotlin`.
3. When reporting camera-pipeline or hardware-specific issues, include your **device model**, **Android version**, **active lens**, and **reproduction steps**.

* [View repository](https://github.com/frosty-sys/camerax)
* [Report a bug](https://www.google.com/search?q=https://github.com/frosty-sys/camerax/issues/new)
* [Request a feature](https://www.google.com/search?q=https://github.com/frosty-sys/camerax/issues/new)
* [View open pull requests](https://www.google.com/search?q=https://github.com/frosty-sys/camerax/pulls)

```

```
