```markdown
<div align="center">

# Pixel Pro Camera (`camerax`)

***Android camera app built with CameraX and Camera2 featuring Pro Photo/Video controls, Video mode stabilization/recording controls, and up-to-200-frame photo & astrophotography stacking***

[![Repository](https://img.shields.io/badge/GitHub-frosty--sys%2Fcamerax-181717?style=flat-square&logo=github)](https://github.com/frosty-sys/camerax)
[![Android 6+](https://img.shields.io/badge/Android-6.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white)](https://developer.android.com/about/versions/6.0)
[![Kotlin](https://img.shields.io/badge/Kotlin-Android-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![CameraX & Camera2](https://img.shields.io/badge/Camera-CameraX%20%26%20Camera2-4285F4?style=flat-square)](https://developer.android.com/training/camerax)
[![Issues](https://img.shields.io/github/issues/frosty-sys/camerax?style=flat-square)](https://github.com/frosty-sys/camerax/issues)

</div>

<br>

**Pixel Pro Camera** (`https://github.com/frosty-sys/camerax`) is an Android camera application built on CameraX and Camera2. It provides manual Pro Photo and Pro Video controls, streamlined Video capture and recording workflows, compact `502×410` layout support, and constant-memory multi-frame photo and astrophotography stacking up to 200 frames.

---

## 🌟 Key Features

### Pro Photo & Pro Video Controls
- **1:1 Fine-Tick Ruler & Touch Tracking:** Direct pointer drag and tap tracking aligned with the ruler ticks and active indicator dot.
- **Always-Accessible Header & Presets:** Keeps `Reset`, `Save`, the `AUTO`/`MANUAL` toggle, and quick-stop preset dropdowns (`Focus` / `AF`, `ISO`, `Shutter`, `WB`, `EV`, and `Tone`) accessible even when the fine dial strip is collapsed, with uniform 6-column alignment.
- **Compact Viewfinder & Tone Strip:** Moves bottom controls and quick stops into top dropdown pills (`Tune` and quick-stop dropdowns) to give the live viewfinder more space, while combining saved custom styles and built-in film/digicam looks into a single horizontal strip.
- **Hardware-Clamped Camera2 Parameters:** Applies manual Kelvin white-balance RGGB gains (`COLOR_CORRECTION_GAINS`) with AWB disabled in manual mode, clamps ISO, shutter, and focus values to the active sensor's supported range, uses video-appropriate shutter intervals (`1/8000`–`1/24`) in Pro Video, sets target FPS ranges and `CONTINUOUS_VIDEO` AF in video modes, and keeps video stabilization restricted to video modes rather than still Photo/Pro Photo captures.

### Video & Pro Video Pipeline
- **Compact Scrollable Top Bar:** Keeps resolution (`4K`/`FHD`), tappable FPS selection (`Auto`, `24p`, `30p`, `60p`, `120p`, `5x`), HDR/HDR10 indicators, Pro controls dropdown, sound toggle, speech enhancement, recording/pause timer, mic meter, and settings (`?`) accessible without clipping.
- **In-Recording Action Controls:** Replaces idle gallery/flip controls during active recording with **Capture Photo** and **Pause / Resume** controls, adds a recording/paused frame indicator and red record dot on the idle video shutter, dims the mode carousel while recording, and removes duplicate floating Sound/HDR overlays over the histogram.
- **Recording Guard & Fallback Encoding:** Prioritizes `Preview` + `VideoCapture` binding with SDR fallback when HDR10 or 3-stream binding fails, blocks mid-recording rebinds and accidental mode/flip switches during active capture, respects Cinematic Pan audio muting, and includes a fallback MediaCodec MP4 encoder supporting SemiPlanar (`NV12`) and Planar (`I420`) YUV color formats.

### Photo & Astrophotography Stacking (Up to 200 Frames)
- **Constant-Memory Streaming Accumulator:** Uses `IncrementalFrameAccumulator` to accumulate multi-frame RGB channels incrementally in `O(1)` memory for up to 200 frames.
- **General Photo & Astro Modes:** Supports configurable `photoStackCount` (`1`–`200`) across Photo, Pro Photo, Portrait, Night Sight, Macro Focus, Action Pan, and Long Exposure, and raises Astrophotography (`astroStackCount`) up to `200` frames (`6`–`200` slider; `8`–`200` presets).
- **Effect Preservation & Early Merge:** Preserves mode effects (Portrait/Macro bokeh, Film & Digicam LUTs, Pro WB/EV, optional RAW DNG output), updates external capture sessions, and lets you tap the shutter mid-stack to merge and save collected frames early.
- **Quick, Full & Compact Controls:** Provides a `Stack` tile (`1x` Off, `8x`, `16x`, `25x`, `50x`, `100x`, `150x`, `200x` plus `1`–`200` slider) and Astro controls in quick/full settings, matching `502×410` compact settings Shoot tab selectors, and a clickable `⊞ Stack N` status indicator.

---

## 📋 Compatibility & Layout Notes

- **Android Version:** Android 6.0+ compatibility target.
- **Compact Layout Isolation:** Preserves the `502×410` compact layout without altering non-Pro mode behavior outside the intended Video and Stacking updates.
- **Camera Hardware:** Available frame rates, HDR10 support, sensor ranges, and RAW/DNG output depend on the device camera hardware and HAL capabilities.

---

## 🔧 Building & Testing

Clone the repository from [frosty-sys/camerax](https://github.com/frosty-sys/camerax):

```bash
git clone [https://github.com/frosty-sys/camerax.git](https://github.com/frosty-sys/camerax.git)
cd camerax

```

Compile the project and debug unit tests via Gradle:

```bash
./gradlew compileDebugUnitTestKotlin

```

> **Note:** In offline or restricted environments without network access to download runtime Android SDK artifacts, Robolectric test execution may be unable to fetch its runtime Android SDK jar even when app and test Kotlin sources compile cleanly.

---

## 🤝 Contributing & Support

Contributions, bug reports, and feature requests are welcome on [GitHub](https://github.com/frosty-sys/camerax).

* [View repository](https://github.com/frosty-sys/camerax)
* [Report a bug or request a feature](https://www.google.com/url?sa=E&source=gmail&q=https://github.com/frosty-sys/camerax/issues)

```

```
