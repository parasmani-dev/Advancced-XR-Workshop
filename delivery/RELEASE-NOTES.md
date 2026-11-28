# Solar System AR — Workshop Edition 1.2.0

**Designed by Parasmani Kushwaha**

A handheld camera AR solar system and offline 3D explorer for the AR/VR workshop.

- Scan a table or floor, tap to place the Sun and eight orbiting planets, and walk around the anchored scene.
- Inspect individual planets, Earth's Moon and Saturn's rings.
- Resize with pinch or Scale, pause motion, and reposition the model.
- Retry camera AR after an interruption, with clearer startup and availability handling.
- Explore the offline 3D scene and run the companion Webots world.
- Install one APK with ARM32, ARM64, x86 and x86-64 native libraries.
- Find real project screenshots, controls, setup instructions and downloads in the README.

Download **Solar-System-AR.apk** to install the app, or **Solar-System-Workshop.zip** for the APK, source, Webots project, screenshots and instructions. **SHA256.txt** verifies the APK bytes.

Camera AR requires an ARCore-supported Android phone, Google Play Services for AR and camera permission. Android 7.0+, OpenGL ES 3.0 and a current Android System WebView are required. This is camera AR; headset VR is not included. Model sizes, distances and speeds are illustrative.

See **VERIFICATION.txt** and **ar-runtime-verification.txt** for the exact tested binary and completed runtime checks. The APK uses development signing for workshop installation, with the same application ID and signing key as earlier workshop builds. Store publishing is not configured.

**Testing scope:** the signed build 6 passed live ARCore camera tracking, horizontal-plane anchoring and all eight planet controls in an Android Emulator. Animation, scale and repeat placement passed on build 5 with identical renderer code. The complete runtime suite did not pass consistently: virtual tracking was intermittent, including after background/resume. A corrected foreground test observed tracking resume, but fresh placement after exiting and reopening AR timed out. No physical phone was tested. The screenshots are actual emulator captures, not phone-camera validation.

Required software and artwork license notices are bundled with the app and source.
