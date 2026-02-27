# LookAway 🛡️

> **Software-based screen privacy protection for Android — no root, no hardware required.**

LookAway is a production-ready Android application that uses GPU shader rendering and on-device AI to make your screen content difficult to read from off-axis viewing angles. It provides **perceptual privacy enhancement** for everyday environments like offices, public transport, and coffee shops.

---

## Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        LookAway App                              │
│                                                                  │
│  ┌────────────┐   ┌─────────────┐   ┌──────────────────────┐   │
│  │  UI Layer  │   │  ViewModel  │   │    Domain / UseCases  │   │
│  │  (Compose) │◄──│  (Hilt DI) │◄──│   (Clean Arch)       │   │
│  └────────────┘   └─────────────┘   └──────────────────────┘   │
│                                              │                   │
│       ┌──────────────────────────────────────┤                   │
│       ▼                                      ▼                   │
│  ┌──────────────────┐          ┌─────────────────────────┐      │
│  │  Overlay Engine  │          │  Data Layer (DataStore)  │      │
│  │  GLSurfaceView   │          │  PrivacyPreferences      │      │
│  │  4 GLSL Shaders  │          └─────────────────────────┘      │
│  └──────────────────┘                                            │
│       │                                                          │
│       ▼                                                          │
│  ┌──────────────────────────────────────────────────────┐       │
│  │                  AI/Camera Pipeline                    │       │
│  │  CameraX (front) → FaceAnalyzer (ML Kit) → Gaze       │       │
│  │  GazeEstimator (Kalman) → ShoulderSurfDetector        │       │
│  │  RiskMeter → DashboardViewModel                        │       │
│  └──────────────────────────────────────────────────────┘       │
│                                                                  │
│  ┌─────────────────────┐   ┌────────────────────────────┐      │
│  │  Hardware Awareness  │   │  Adaptive Environment       │      │
│  │  DisplayInfoProvider │   │  AmbientLightManager        │      │
│  │  OLED/refresh rate   │   │  Lux → Intensity scaling    │      │
│  └─────────────────────┘   └────────────────────────────┘      │
└─────────────────────────────────────────────────────────────────┘
```

---

## Tech Stack

| Concern             | Technology                          |
|---------------------|-------------------------------------|
| Language            | Kotlin 2.1                          |
| Architecture        | Clean Architecture + MVVM           |
| DI                  | Hilt 2.54                           |
| UI                  | Jetpack Compose (Material 3)        |
| Async               | Coroutines + Flow                   |
| GPU Rendering       | OpenGL ES 3.0 (GLSurfaceView)       |
| Camera              | CameraX 1.4                         |
| Face Detection      | ML Kit Face Detection               |
| Persistence         | DataStore Preferences               |
| Min SDK             | 26 (Android 8.0)                    |

---

## Module Overview

### Module A — Privacy Overlay Engine

The core rendering engine lives in `overlay/`:

- **`PrivacyOverlayService`** — Foreground service that manages an always-on-top `GLSurfaceView` via `WindowManager`. Includes a persistent notification with a quick-disable action.
- **`OverlayRenderer`** — `GLSurfaceView.Renderer` that owns 4 compiled GLSL shader programs. On each frame, it selects the active program, uploads uniforms from `PrivacySettings`, and renders a full-screen quad.
- **`PermissionManager`** — Centralised permission checker for `SYSTEM_ALERT_WINDOW`, battery optimization, and notifications.

### Module B — AI / Camera Pipeline

Located in `ai/`:

- **`CameraController`** — Lifecycle-aware CameraX wrapper binding the front camera to `ImageAnalysis`. No preview is shown — analysis only.
- **`FaceAnalyzer`** — `ImageAnalysis.Analyzer` using ML Kit `FaceDetector` (PERFORMANCE_MODE_FAST). Emits `List<DetectedFace>` as a `StateFlow`.
- **`GazeEstimator`** — Maps eye landmarks + head Euler angles to a 2D normalised screen point. A 1D Kalman filter per axis smooths temporal jitter.
- **`ShoulderSurfDetector`** — Debounced multi-face detector. Emits a `ShoulderSurfEvent` after a configurable delay when `faceCount > 1`.
- **`RiskMeter`** — Computes a 0–100 privacy risk score from: face count (40%), head tilt (20%), face distance (20%), ambient brightness (20%).

### Module C — Hardware Awareness

`hardware/DisplayInfoProvider`:
- Reads `Display.getSupportedModes()` for refresh rate
- Heuristic OLED detection from manufacturer + model patterns
- Reads `Settings.System.SCREEN_BRIGHTNESS`

### Module D — Adaptive Environment

`environment/AmbientLightManager`:
- Registers on `TYPE_LIGHT` sensor at `SENSOR_DELAY_NORMAL`
- Exposes lux as `StateFlow<Float>`
- `intensityMultiplier(lux)`: maps 0–500+ lux → 0.3×–1.0× intensity scale

### Module E — Performance

`performance/OverlayLifecycleManager`:
- Registers `ACTION_SCREEN_OFF` / `ACTION_SCREEN_ON` broadcast receivers
- Pauses camera + sensor on screen-off, resumes on screen-on

### Module F — Security & Safety

- No camera frames are stored or logged
- No network requests are made
- All ML Kit models run locally (bundled)
- `backup_rules.xml` and `data_extraction_rules.xml` exclude all app data from cloud backup
- In-app `PrivacyPolicyScreen` explains all data handling

---

## Shader Explanation

### 1. Contrast Collapse (`contrast_collapse.frag`)
```glsl
// L' = L^gamma  (gamma adjustable 0.2–3.0)
vec3 compressed = pow(linear, vec3(u_gamma));
```
Applies a sRGB-aware gamma curve to collapse perceived luminance contrast. At viewing angles, human contrast sensitivity drops significantly, making the gamma-compressed content appear uniform.

### 2. Luminance Mask (`luminance_mask.frag`)
Composites three high-frequency patterns:
- **Blue-noise dithering** — sampled from a tileable 64×64 noise texture with time-based animation
- **Micro vertical lines** — frequency 4–40× adjustable via `u_density`
- **Sub-pixel dot mesh** — 8–80× radial dots
- **Blend mode** — Multiply / Overlay / Screen selectable via integer uniform

### 3. Peripheral Blur (`peripheral_blur.frag`)
```glsl
// Separable 9-tap Gaussian blur with radial falloff
float blurFactor = smoothstep(clearRadius, edgeEnd, dist) * u_intensity;
```
Renders the screen clearly only inside a circular zone centred at `u_gazePoint`. Outside the zone, applies an approximated separable Gaussian with configurable radius (2–25 px) and falloff width.

### 4. Temporal Scramble (`temporal_scramble.frag`)
```glsl
float isMasked = mod(floor(u_time * u_frequency), 2.0);
```
Alternates between clear and checkerboard-patterned frames on every display refresh tick. On-axis viewers integrate frames naturally (persistence of vision). Off-axis viewers with lower contrast sensitivity perceive the pattern frames more strongly.

---

## AI Pipeline

```
Front Camera Frame (YUV_420_888)
        │
        ▼
ML Kit FaceDetector (PERFORMANCE_MODE_FAST)
        │
        ├─── face bounding boxes
        ├─── eye landmark positions (LEFT_EYE, RIGHT_EYE)
        └─── head Euler angles (Y=yaw, X=pitch, Z=roll)
        │
        ├──► GazeEstimator
        │    • midpoint(leftEye, rightEye) normalised to [0,1]²
        │    • offset by head yaw/pitch
        │    • Kalman filter: K = P / (P + R)
        │    • x̂ₙ = x̂ₙ₋₁ + K(zₙ - x̂ₙ₋₁)
        │    └─► gazePoint → OverlayRenderer (u_gazePoint uniform)
        │
        ├──► ShoulderSurfDetector
        │    • if faces > 1 for ≥ reactionDelayMs → trigger
        │    └─► ShoulderSurfEvent → UI alert + intensity escalation
        │
        └──► RiskMeter
             • score = (faces×20 + tilt×20% + distance×20% + lux×20%)
             └─► RiskScore(0–100) → Dashboard gauge
```

---

## Building

### Prerequisites
- Android Studio Meerkat (2024.3) or later
- JDK 17
- Android SDK 35

### Debug Build
```bash
cd /path/to/LookAway
./gradlew assembleDebug
./gradlew installDebug
```

### Release Build
```bash
./gradlew assembleRelease
# Sign with your keystore:
# keytool -genkey -v -keystore lookaway.jks -alias lookaway -keyalg RSA -keysize 4096 -validity 10000
```

### Run Tests
```bash
./gradlew testDebugUnitTest          # Unit tests
./gradlew lintDebug                  # Lint
```

---

## Testing Scenarios

| Scenario | Expected Result |
|---|---|
| Single face, 0° angle, dim room | LOW risk, subtle effect |
| Single face, 45° head turn | MEDIUM → HIGH risk, escalated intensity |
| Two faces detected | CRITICAL alert, max intensity |
| Screen off | Camera + sensors paused |
| Screen on | Camera + sensors resumed |
| 60Hz vs 120Hz device | Temporal mode auto-adjusts to display Hz |
| App in whitelist gains focus | Overlay auto-activates |
| Quick Tile pressed | Overlay toggled with one tap |
| Boot with startOnBoot=true | Service restarts automatically |

---

## Performance Benchmarks (Target)

| Metric | Target | Notes |
|---|---|---|
| Rendering FPS | ≥60 fps | GPU-accelerated GLSurfaceView |
| CPU usage (overlay active) | <15% | Minimal logic on render thread |
| Camera analysis latency | <100ms | ML Kit fast mode |
| Battery (idle, overlay on) | <5% extra/hr | Sensor at SENSOR_DELAY_NORMAL |
| Memory footprint | <80 MB | Efficient texture reuse |

---

## ProGuard

ProGuard rules are in `app/proguard-rules.pro`. Key kept classes:
- `dagger.hilt.**` — Hilt DI
- `com.google.mlkit.**` — Face detection models
- `kotlinx.serialization.**` — DataStore serialisation
- All `Service`, `BroadcastReceiver`, `TileService` subclasses

---

## Privacy Policy Summary

- ✅ All processing is **on-device**
- ✅ **No camera frames** are stored or transmitted
- ✅ **No network requests** are made
- ✅ User preferences stored locally in DataStore only
- ✅ Cloud backup explicitly disabled
- ⚠️ Camera permission required for AI features only

---

## Legal Disclaimer

LookAway is a **perceptual privacy enhancement tool**. It does not:
- Physically block light emission from the display
- Provide military or security-grade protection
- Guarantee invisibility from optical devices or cameras

It is designed to enhance privacy in everyday casual environments.

---

*LookAway — Perception-Based Privacy Engine*
