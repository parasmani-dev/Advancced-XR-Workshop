package dev.parasmani.planets;

import android.Manifest;
import android.app.Activity;
import android.content.pm.PackageManager;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import com.google.ar.core.*;
import com.google.ar.core.exceptions.*;

public class PlanetActivity extends Activity {
    private GLSurfaceView surface;
    private PlanetRenderer renderer;
    private TextView status;
    private Session session;
    private boolean requestedInstall, requestedCamera, resumed, drawing;
    private String name;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        name = getIntent().getStringExtra("planet");
        if (!GalleryActivity.isPlanet(name)) { finish(); return; }
        FrameLayout frame = new FrameLayout(this);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(2);
        surface.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        surface.setPreserveEGLContextOnPause(true);
        renderer = new PlanetRenderer(this, name);
        surface.setRenderer(renderer);
        frame.addView(surface);
        Button back = new Button(this);
        back.setText("Back");
        back.setOnClickListener(v -> finish());
        FrameLayout.LayoutParams backPos = new FrameLayout.LayoutParams(-2, -2, Gravity.TOP | Gravity.START);
        backPos.setMargins(16, 16, 16, 16);
        frame.addView(back, backPos);
        status = new TextView(this);
        status.setTextSize(18); status.setTextColor(0xfffaf8ef);
        status.setBackgroundColor(0xe0101c2c);
        status.setPadding(28, 20, 28, 24);
        status.setAccessibilityLiveRegion(android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE);
        frame.addView(status, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(frame);
        message("Starting the camera…");
    }

    void message(String detail) {
        runOnUiThread(() -> {
            if (!isFinishing()) status.setText(detail.isEmpty() ? name : name + "\n" + detail);
        });
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (renderer != null) startCamera();
    }

    private void startCamera() {
        if (!resumed || drawing) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (!requestedCamera) {
                requestedCamera = true;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, 1);
            } else message("Allow camera access in Android Settings, then return.");
            return;
        }
        try {
            if (session == null) {
                ArCoreApk service = ArCoreApk.getInstance();
                if (service.checkAvailability(this) == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE) {
                    message("This phone does not support ARCore."); return;
                }
                if (service.requestInstall(this, !requestedInstall) == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    requestedInstall = true;
                    message("Install Google Play Services for AR to continue."); return;
                }
                session = new Session(this);
                Config config = new Config(session);
                config.setPlaneFindingMode(Config.PlaneFindingMode.DISABLED);
                config.setFocusMode(Config.FocusMode.AUTO);
                session.configure(config);
            }
            session.resume();
            renderer.session = session;
            surface.onResume();
            drawing = true;
        } catch (UnavailableException | CameraNotAvailableException | SecurityException e) {
            message("AR is unavailable. Check camera access and update Google Play Services for AR.");
            android.util.Log.w("PlanetsAR", "Could not start AR", e);
        }
    }

    @Override public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code == 1) startCamera();
    }

    @Override protected void onPause() {
        resumed = false;
        if (surface != null) surface.onPause();
        if (drawing) {
            renderer.session = null;
            session.pause();
            drawing = false;
        }
        super.onPause();
    }

    @Override protected void onDestroy() {
        if (renderer != null) renderer.releaseAnchor();
        if (session != null) session.close();
        super.onDestroy();
    }
}
