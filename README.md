<div align="center">

# Solar System AR

**Designed by Parasmani Kushwaha**

A solar system you can explore on screen — and place in your room.

**Android camera AR · Interactive 3D explorer · Webots simulation**

[Download APK](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/latest/download/Solar-System-AR.apk) · [Workshop pack](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/latest/download/Solar-System-Workshop.zip) · [Releases](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases)

</div>

![The actual Solar System 3D explorer with textured planets and workshop branding](media/solar-system-overview.jpg)

*The bundled 3D explorer, captured from the running project. Camera AR is available inside the Android app on supported phones.*

## Explore the solar system

Place the Sun and eight orbiting planets on a real table or floor, walk around the anchored model, and switch to an individual planet. Explore Earth's Moon and Saturn's rings, adjust the model's scale, pause its motion, or choose a new placement.

The same APK includes an offline 3D explorer with animated camera transitions, planet facts, moons, and touch navigation. A companion world runs in Webots for the workshop's desktop simulation.

<table>
  <tr>
    <td width="50%"><img src="media/earth-explorer.jpg" alt="Earth and its fact panel in the actual 3D explorer"><br><strong>Earth</strong> — planet facts and orbital information.</td>
    <td width="50%"><img src="media/saturn-explorer.jpg" alt="Saturn and its rings in the actual 3D explorer"><br><strong>Saturn</strong> — rings, moons, and a close-up view.</td>
  </tr>
</table>

## Download the workshop package

| File | Use it for |
| --- | --- |
| [Solar-System-AR.apk](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/latest/download/Solar-System-AR.apk) | Install the Android app. |
| [Solar-System-Workshop.zip](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/latest/download/Solar-System-Workshop.zip) | APK, source, Webots world, and workshop instructions. |
| [SHA256.txt](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/latest/download/SHA256.txt) | Verify the APK download. |
| [VERIFICATION.txt](delivery/VERIFICATION.txt) | Read the completed checks and device-testing scope. |

Download from **Releases → Assets**, transfer the APK to your phone, open it, and follow Android's installation prompt. Future versions use the same app ID and signing key so they can update the existing workshop install.

## Use camera AR

<table>
  <tr>
    <td align="center" width="50%"><img src="media/camera-ar-solar-system.png" width="320" alt="The actual Android APK placing the Sun and eight planets in the emulator's virtual room"><br><strong>Solar system in camera AR</strong></td>
    <td align="center" width="50%"><img src="media/camera-ar-saturn.png" width="320" alt="The actual Android APK rendering Saturn with rings over the emulator camera feed"><br><strong>Saturn in camera AR</strong></td>
  </tr>
</table>

*Actual APK captures using the Android Emulator's virtual camera. The background is the simulated test room.*

1. Open the app and choose **Place in AR**.
2. Read the AR privacy notice and allow camera access. Install or update **Google Play Services for AR** if prompted.
3. Slowly scan a well-lit, textured table or floor until the target ring appears.
4. Tap a detected surface to place the solar system. Move the phone around it to see the anchored scene from different angles.
5. Select **Solar system** or a planet. Pinch or use **Scale** to resize, **Pause/Resume** to control motion, and **Reposition** to place it again.

Use **3D explorer** or Android Back to leave camera AR. If a camera or AR service error offers **Retry camera AR**, tap it to start a new session. If tracking pauses, slowly rescan a textured surface with good lighting.

**Verification scope:** live ARCore camera tracking, surface hit-testing, anchoring and all eight planet controls were exercised on the signed v1.2.0 APK using an Android Emulator virtual camera. The same renderer also passed animation, scale and repeat placement checks. Background recovery was intermittent, and a fresh-placement check after reopening AR timed out in the emulator. No physical phone was tested. See the [verification report](delivery/VERIFICATION.txt) for the exact APK and remaining limits.

### Phone requirements

- **Android 7.0+**, OpenGL ES 3.0, and a current Android System WebView.
- Camera AR additionally needs an **[ARCore-supported phone](https://developers.google.com/ar/devices)** and current Google Play Services for AR. Not every Android model supports ARCore.
- The APK includes ARM32, ARM64, x86, and x86-64 native libraries. Hardware support still determines AR availability.
- The 3D explorer runs without camera permission or AR services. AR services may require Internet access for installation or updates; the app's models and textures are bundled.

This is **handheld camera AR**. Headset VR is not included. The app does not record or save camera images. The AR privacy notice remains accessible inside camera AR.

## Controls

| Experience | Controls |
| --- | --- |
| Camera AR | Scan, tap to place, walk around, select a planet, pinch/Scale, Pause/Resume, Reposition. |
| 3D explorer | Drag to orbit, pinch/scroll to zoom, select a planet, change animation speed, close the facts panel. |
| Android Back | Close an overlay, return to the overview, or leave the current experience. |
| Webots | Click a planet or press 1–8; 0/B for overview; Space to pause; brackets for speed; +/− to zoom. |

The 3D explorer supports portrait and landscape. Camera AR uses portrait.

## Run the Webots simulation

Open **`webots/worlds/SolarSystem.wbt`** in Webots R2025a and run it. Drag over the scene to change the viewing angle.

Webots is the companion desktop simulation. The Android APK is built with the Android SDK and uses native ARCore rendering for camera AR.

## Build and run

Prerequisites: Node.js 22.12+, JDK 21+, Android SDK platform 36.1, and an Internet connection for the first dependency installation.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-apk.ps1
```

The `explorer` Gradle module produces **`delivery/Solar-System-AR.apk`**. It uses development signing for workshop installation; store publishing is not configured. Keep the same local signing key for future updates.

For the browser's 3D explorer:

```powershell
npm ci --prefix solar-system
npm run dev --prefix solar-system -- --host 127.0.0.1
```

To serve the production build at `http://127.0.0.1:4173/`, run `node scripts/serve-preview.mjs`.

| Location | Contents |
| --- | --- |
| `android/explorer/` | Android app, camera AR activity, renderer, and device checks. |
| `solar-system/` | Three.js/React 3D explorer and bundled imagery. |
| `webots/` | Solar system world and Python controller. |
| `delivery/` | APK, install notes, checksums, and verification results. |
| `media/` | Actual project screenshots used in this README. |
| `scripts/` | Build, asset preparation, and workshop packaging. |

## Scientific scope and licenses

Planet sizes, orbital distances, and animation speeds are illustrative. This is an educational visualization, not a real-time astronomical ephemeris. Moon counts describe the model's catalog. Mercury's diameter is approximately 4,880 km ([NASA facts](https://science.nasa.gov/mercury/facts/)).

Required software and artwork notices are preserved in the [MIT license](solar-system/LICENSE), [THIRD_PARTY_NOTICES.txt](solar-system/public/THIRD_PARTY_NOTICES.txt), and the APK's bundled license files.
