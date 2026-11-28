# Solar System 3D — Workshop Edition

**Designed by Parasmani Kushwaha**

An interactive solar system workshop project with an offline Android APK and a companion Webots simulation. Explore eight textured planets, their moons and orbital motion using touch controls and animated camera transitions.

**[Download the Android APK](https://github.com/parasmani-dev/Advancced-XR-Workshop/raw/refs/heads/main/delivery/Solar-System-3D.apk)** · [Installation notes](delivery/INSTALL.txt)

## Android APK

Install `delivery/Solar-System-3D.apk` on an Android phone running Android 7.0 or newer with OpenGL ES 3.0 and a current Android System WebView. The entire renderer and all imagery are bundled. No Internet, camera, account, server, or ARCore service is required by this APK.

- Drag to orbit; pinch to zoom.
- Open the planet menu on a phone to choose any of the eight planets.
- Select a planet for a smooth camera flight, its facts and its moons.
- Hide the information card to explore the full screen.
- Use the bottom controls to pause/resume and change animation speed.
- Android Back closes About/menu, returns from a planet to the overview, then exits.
- Rotate the phone for the landscape layout.
- Open the information button for project details.

This package is an educational 3D explorer. It does **not** overlay planets on the phone's camera. The earlier AR prototype remains separately under `android/app`.

## Webots

Open `webots/worlds/SolarSystem.wbt` in Webots R2025a and run the simulation. This world shares the Android app's catalog and textures; its native Webots rendering and overlay differ from the Android interface.

Controls: click the left-side planet names or press 1–8; 0/B returns to overview; Space pauses/resumes; brackets change speed; +/− zoom; drag over the scene to change the viewing angle. The controller is `webots/controllers/solar_system/solar_system.py`.

Webots is a desktop simulator and does not directly build APKs. The APK is built separately with the Android SDK already installed on this computer. No Unity installation is used.

## Rebuild

Prerequisites: Node.js 22.12+ (tested with 25.2.1), JDK 21+, Android SDK platform 36.1, and an Internet connection for the first dependency installation. Run:

```powershell
powershell -ExecutionPolicy Bypass -File scripts\build-apk.ps1
```

The existing Gradle wrapper builds the `explorer` module. The release APK is signed with the Android development key for workshop installation; production store signing is not configured. Keep the local development keystore if updating the same install later.

## Licenses and scope

This workshop edition adapts open-source visualization code under the [MIT license](solar-system/LICENSE). Upstream source revision: `3a0ff792dd7d874a67315467251eaae1fbde3693`. The original copyright notice is preserved in that license and in the bundled third-party notices. Workshop branding, Android packaging, offline resource serving, Back/lifecycle handling, phone layouts, bundled license notices, educational labels and the companion Webots world are part of this edition.

Planet and Moon maps: Solar System Scope / INOVE, [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/). Other satellite maps: NASA / USGS, as documented upstream. Full licenses are bundled in the APK and in `solar-system/public/THIRD_PARTY_NOTICES.txt`.

Sizes, distances and animation speeds are illustrative. Motion is not a real-time astronomical ephemeris. Mercury's diameter is corrected to approximately 4,880 km using [NASA's Mercury facts](https://science.nasa.gov/mercury/facts/). Moon counts in the information panel describe the model's catalog, rather than a changing census of known moons.

Required software and imagery notices are preserved in the source license files and in the APK's bundled `LICENSE.txt` and `THIRD_PARTY_NOTICES.txt` assets.
