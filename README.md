# Solar System AR

Place the Sun and all eight orbiting planets on a real table or floor with your Android camera. Walk around the anchored model, switch to an individual planet, or use the offline 3D explorer to inspect planets and moons.

**Designed by Parasmani Kushwaha** · [Android APK](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases/download/v1.1.1/Solar-System-AR.apk) · [GitHub Releases](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases) · [Installation guide](delivery/INSTALL.txt)

<p align="center">
  <img src="docs/images/solar-system-showcase.png" width="460" alt="Solar System 3D showcase with all eight orbital paths visible in Webots">
</p>

## Run camera AR on Android

1. Check that your phone is on the [ARCore supported-device list](https://developers.google.com/ar/devices). The app requires Android 7.0 or later. Install or update [Google Play Services for AR](https://play.google.com/store/apps/details?id=com.google.ar.core) if prompted.
2. Download **Solar-System-AR.apk** from Releases and open it on your phone. Android may ask you to allow APK installation from the app that opened the file. If you already installed a workshop build, update it using the APK signed by the same key.
3. Open **Solar System AR**, tap **Place in AR**, accept the privacy notice, and grant camera access.
4. Point the camera at a well-lit, textured table or floor. Move the phone slowly until the target ring appears, then tap the surface to place the solar system.
5. Walk around the model. Use the planet selector, **Scale**, **Pause**, or **Reposition** to explore.

The offline 3D explorer runs on compatible Android phones with OpenGL ES 3.0 and a current Android System WebView. The app bundles its planet textures and does not save camera images. [Verification notes](delivery/VERIFICATION.txt)

## From the workshop prototype to the solar system

<p align="center">
  <img src="docs/images/workshop-prototype-saturn.jpg" width="240" alt="Earlier Planets AR workshop prototype showing Saturn over a real phone camera feed">
</p>

*Saturn in the original [Planets AR workshop project](https://github.com/parasmani-dev/XR-Workshop). The app in this repository adds surface placement for a model of all eight planets.*

## Desktop simulation

Open [SolarSystem.wbt](webots/worlds/SolarSystem.wbt) in **Webots R2025a** and start the simulation. Click a planet or press **1–8** to focus it. Press **0** or **B** for the overview, **Space** to pause, and **[** or **]** to change speed. Drag to move the view and use **+** or **−** to zoom.

## Build or download the workshop pack

The [Releases page](https://github.com/parasmani-dev/Advancced-XR-Workshop/releases) provides the signed workshop APK, a ZIP with the Android and Webots source plus the APK, the installation guide, and an APK checksum. The APK uses the development signing key for workshop installation.

To build from source, install Node.js 22.12+, JDK 21+, and Android SDK 36.1. Run from the repository root.

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-apk.ps1
```

The Gradle `explorer` module writes `delivery/Solar-System-AR.apk`.

## Credits

The workshop edition adapts an open-source visualization and bundles planetary imagery. Software and artwork notices are in [THIRD_PARTY_NOTICES.txt](solar-system/public/THIRD_PARTY_NOTICES.txt), the [MIT license](solar-system/LICENSE), and the APK. Sizes, distances, and animation speeds are illustrative.
