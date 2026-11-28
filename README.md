# Solar System AR — Workshop Edition

**Designed by Parasmani Kushwaha**

An interactive solar system project for the AR/VR workshop. Place the Sun and eight orbiting planets on a real table or floor using your Android camera, walk around the anchored model, or inspect an individual planet. A touch-controlled 3D explorer and a companion Webots simulation are also included.

**[Download the AR preview APK](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/download/v1.1.0/Solar-System-AR.apk)** · [AR preview release](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/tag/v1.1.0) · [Installation notes](delivery/INSTALL.txt)

Camera AR is included as a preview. Real-phone tracking and placement still need verification; see [verification notes](delivery/VERIFICATION.txt).

## Camera AR

1. Install the APK and open **Place in AR** on a supported phone.
2. Read the AR privacy notice, allow camera access, and install or update Google Play Services for AR if prompted.
3. Move the phone slowly over a well-lit, textured table or floor until the target ring appears.
4. Tap the surface to place the solar system. Walk around it to view it from different angles.
5. Choose Solar system or a planet, pinch or use Scale to resize, and use Pause or Reposition as needed.

Camera AR requires an ARCore-supported Android phone and Google Play Services for AR. AR services may need an Internet connection for installation and updates. Model assets are bundled; this app does not record or save camera images. This is a handheld AR experience; headset VR is not included.

## 3D explorer

The 3D explorer works offline, including on phones without AR support. Drag to orbit, pinch to zoom, select a planet, and use the animation controls to pause or change speed. Android Back closes overlays and returns to the overview. The 3D explorer supports portrait and landscape; camera AR uses portrait.

Install on Android 7.0 or newer, with OpenGL ES 3.0 and a current Android System WebView. AR availability also depends on the phone's ARCore support.

## Webots

Open `webots/worlds/SolarSystem.wbt` in Webots R2025a and run the simulation.

Click a planet name or press 1–8; 0/B returns to overview; Space pauses/resumes; brackets change speed; +/− zoom; drag to change the viewing angle. The controller is `webots/controllers/solar_system/solar_system.py`.

Webots is the companion desktop simulation. The Android APK uses native ARCore rendering for camera AR and a bundled Three.js scene for the 3D explorer.

## Build

Prerequisites: Node.js 22.12+, JDK 21+, Android SDK platform 36.1, and an Internet connection for the first dependency installation.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-apk.ps1
```

The Gradle `explorer` module builds `delivery/Solar-System-AR.apk`. The APK uses development signing for workshop installation. Keep the same local signing key for future updates; store publishing is not configured.

## Licenses and scientific scope

Software and artwork license notices are included in [THIRD_PARTY_NOTICES.txt](solar-system/public/THIRD_PARTY_NOTICES.txt), the [MIT license](solar-system/LICENSE), and the APK's bundled license assets.

Sizes, distances and animation speeds are illustrative. Motion is not a real-time astronomical ephemeris. Moon counts describe the model's catalog. Mercury's diameter is approximately 4,880 km ([NASA facts](https://science.nasa.gov/mercury/facts/)).
