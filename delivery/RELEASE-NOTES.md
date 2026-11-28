## Solar System AR for Android

Install **Solar-System-AR.apk** and choose **Place in AR**. On an ARCore-supported phone, scan a textured floor or tabletop, then tap to place the Sun and eight orbiting planets. The APK includes the offline 3D explorer and bundles its models and textures.

This update recovers placement when a world anchor stops tracking, handles tracking loss during a tap, and fixes the Saturn ring shader's gap calculation. The README includes project images, device requirements and installation steps.

## Download

- **Solar-System-AR.apk** is the signed APK for Android 7.0 and later.
- **Solar-System-Workshop.zip** includes the APK, Android and Webots source, README images and installation notes.
- **SHA256.txt** covers the APK and workshop ZIP.
- **INSTALL.txt** and **VERIFICATION.txt** document setup and what was tested.

## Verification

The signed APK was built, checked for alignment, and installed on an Android 14 emulator. The app opened the native AR screen. The emulator's virtual camera configuration prevented ARCore from starting a tracking session. Live camera tracking and placement remain to be verified on an [ARCore-supported Android phone](https://developers.google.com/ar/devices).
