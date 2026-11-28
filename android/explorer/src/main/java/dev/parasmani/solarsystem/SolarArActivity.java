package dev.parasmani.solarsystem;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.provider.Settings;
import android.text.Html;
import android.text.method.LinkMovementMethod;
import android.view.GestureDetector;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.view.WindowManager;
import android.widget.*;
import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Config;
import com.google.ar.core.Session;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import com.google.ar.core.exceptions.UnavailableException;

/** Camera AR with an anchored tabletop solar system and individual planet views. */
public final class SolarArActivity extends Activity {
    private GLSurfaceView surface;
    SolarArRenderer renderer;
    private Session session;
    private TextView status, facts;
    private Button settings, retry;
    private SeekBar size;
    private boolean resumed, drawing, requestedInstall, requestedCamera, noticeAccepted;
    private final Button[] choices = new Button[9];
    private final int ink = 0xffeaf6ff, mint = 0xff9af3d8;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        getWindow().setStatusBarColor(0xff08141d);
        getWindow().setNavigationBarColor(0xff08141d);
        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(0xff08141d);
        surface = new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);
        surface.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        surface.setPreserveEGLContextOnPause(true);
        renderer = new SolarArRenderer(this);
        surface.setRenderer(renderer);
        root.addView(surface, new FrameLayout.LayoutParams(-1, -1));

        GestureDetector taps = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override public boolean onDown(MotionEvent event) { return true; }
            @Override public boolean onSingleTapUp(MotionEvent event) {
                renderer.tap(event.getX(), event.getY()); return true;
            }
        });
        ScaleGestureDetector pinch = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override public boolean onScale(ScaleGestureDetector detector) {
                setScale(renderer.scale * detector.getScaleFactor()); return true;
            }
        });
        surface.setOnTouchListener((view, event) -> {
            pinch.onTouchEvent(event);
            if (!pinch.isInProgress()) taps.onTouchEvent(event);
            return true;
        });

        LinearLayout header = column();
        header.setPadding(dp(18), dp(12), dp(18), dp(14));
        header.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xf208141d, 0xc208141d, 0x0008141d}));
        LinearLayout titleRow = row();
        TextView title = label("SOLAR SYSTEM / AR", 17, ink);
        title.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        titleRow.addView(title, new LinearLayout.LayoutParams(0, -2, 1));
        Button back = button("3D explorer");
        back.setOnClickListener(v -> finish());
        titleRow.addView(back);
        header.addView(titleRow);
        header.addView(label("Designed by Parasmani Kushwaha", 12, 0xffbed0da));
        status = label("Starting camera AR…", 14, mint);
        status.setPadding(0, dp(14), 0, dp(5));
        status.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        header.addView(status);
        settings = button("Camera settings");
        settings.setVisibility(View.GONE);
        settings.setOnClickListener(v -> startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:" + getPackageName()))));
        header.addView(settings);
        retry = button("Retry camera AR");
        retry.setVisibility(View.GONE);
        retry.setOnClickListener(v -> {
            surface.onPause();
            renderer.session = null;
            renderer.resetPlacement();
            if (session != null) {
                if (drawing) session.pause();
                session.close();
                session = null;
            }
            drawing = false;
            requestedInstall = false;
            retry.setVisibility(View.GONE);
            startCamera();
        });
        header.addView(retry);
        root.addView(header, new FrameLayout.LayoutParams(-1, -2, Gravity.TOP));

        LinearLayout panel = column();
        panel.setPadding(dp(16), dp(13), dp(16), dp(12));
        panel.setBackground(new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            new int[]{0xcc08141d, 0xf508141d}));
        HorizontalScrollView scroll = new HorizontalScrollView(this);
        scroll.setHorizontalScrollBarEnabled(false);
        LinearLayout planets = row();
        for (int i = 0; i < choices.length; i++) {
            final int selected = i - 1;
            choices[i] = button(i == 0 ? "Solar system" : SolarArRenderer.NAMES[i - 1]);
            choices[i].setOnClickListener(v -> select(selected));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-2, dp(44));
            lp.setMargins(0, 0, dp(7), 0);
            planets.addView(choices[i], lp);
        }
        scroll.addView(planets);
        panel.addView(scroll);
        facts = label("", 12, 0xffc0d3dd);
        facts.setPadding(dp(2), dp(9), dp(2), dp(5));
        panel.addView(facts);
        LinearLayout controls = row();
        Button pause = button("Pause");
        pause.setOnClickListener(v -> {
            renderer.paused = !renderer.paused;
            pause.setText(renderer.paused ? "Resume" : "Pause");
        });
        controls.addView(pause);
        Button reset = button("Reposition");
        reset.setOnClickListener(v -> surface.queueEvent(renderer::resetPlacement));
        LinearLayout.LayoutParams space = new LinearLayout.LayoutParams(-2, -2);
        space.setMargins(dp(8), 0, dp(12), 0);
        controls.addView(reset, space);
        TextView scaleLabel = label("Scale", 12, ink);
        controls.addView(scaleLabel);
        size = new SeekBar(this);
        size.setContentDescription("AR model scale");
        size.setProgress(24);
        size.setProgressTintList(android.content.res.ColorStateList.valueOf(mint));
        size.setThumbTintList(android.content.res.ColorStateList.valueOf(mint));
        size.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar bar, int value, boolean user) { renderer.scale = .35f + value * .0125f; }
            public void onStartTrackingTouch(SeekBar bar) { }
            public void onStopTrackingTouch(SeekBar bar) { }
        });
        controls.addView(size, new LinearLayout.LayoutParams(0, dp(44), 1));
        panel.addView(controls);
        TextView hint = label("Tap a detected surface to place · Pinch to resize", 11, 0xff9fb6c4);
        hint.setGravity(Gravity.CENTER);
        hint.setPadding(0, dp(7), 0, 0);
        panel.addView(hint);
        TextView privacy = label("AR privacy", 12, mint);
        privacy.setGravity(Gravity.CENTER);
        privacy.setPadding(0, dp(8), 0, dp(4));
        privacy.setOnClickListener(v -> showPrivacyNotice());
        panel.addView(privacy);
        root.addView(panel, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
        setContentView(root);
        select(-1);
        noticeAccepted = getPreferences(MODE_PRIVATE).getBoolean("arPrivacyAccepted", false);
        if (!noticeAccepted) showPrivacyNotice();
    }

    private void showPrivacyNotice() {
        AlertDialog notice = new AlertDialog.Builder(this).setTitle("Before you use camera AR")
            .setMessage(Html.fromHtml("Camera AR uses Google Play Services for AR (ARCore). Its data processing is governed by the "
                + "<a href=\"https://policies.google.com/privacy\">Google Privacy Policy</a>."
                + "<br><br>Camera access lets you scan a surface and place planets in your room. This app does not record or save camera images.", Html.FROM_HTML_MODE_LEGACY))
            .setPositiveButton("Continue", (dialog, which) -> {
                noticeAccepted = true;
                getPreferences(MODE_PRIVATE).edit().putBoolean("arPrivacyAccepted", true).apply();
                startCamera();
            }).setNegativeButton("Back to 3D", (dialog, which) -> finish()).setOnCancelListener(dialog -> finish()).create();
        notice.setOnShowListener(dialog -> ((TextView)notice.findViewById(android.R.id.message))
            .setMovementMethod(LinkMovementMethod.getInstance()));
        notice.show();
    }

    private void select(int selected) {
        renderer.selected = selected;
        for (int i = 0; i < choices.length; i++) {
            choices[i].setTextColor(i == selected + 1 ? 0xff09251f : ink);
            choices[i].setBackground(pill(i == selected + 1 ? mint : 0xdd182c3b));
        }
        facts.setText(selected < 0 ? "Sun + eight orbiting planets · Distances, sizes and speeds are illustrative."
            : SolarArRenderer.NAMES[selected] + " · " + SolarArRenderer.FACTS[selected]);
    }

    private void setScale(float value) {
        float clamped = Math.max(.35f, Math.min(1.6f, value));
        renderer.scale = clamped;
        size.setProgress(Math.round((clamped - .35f) / .0125f));
    }

    void message(String text) { runOnUiThread(() -> { if (!isFinishing()) status.setText(text); }); }

    void serviceError(String text) {
        runOnUiThread(() -> {
            if (!isFinishing()) {
                status.setText(text);
                retry.setVisibility(View.VISIBLE);
            }
        });
    }

    @Override protected void onResume() {
        super.onResume(); resumed = true;
        if (noticeAccepted) startCamera();
    }

    private void startCamera() {
        if (!resumed || drawing || !noticeAccepted) return;
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            if (!requestedCamera) {
                requestedCamera = true;
                requestPermissions(new String[]{Manifest.permission.CAMERA}, 7);
            } else {
                message("Camera permission is needed for AR. You can still use the 3D explorer.");
                settings.setVisibility(View.VISIBLE);
            }
            return;
        }
        settings.setVisibility(View.GONE);
        try {
            if (session == null) {
                if (ArCoreApk.getInstance().checkAvailability(this) == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE) {
                    message("Camera AR is not supported on this phone. Return to the 3D explorer."); return;
                }
                if (ArCoreApk.getInstance().requestInstall(this, !requestedInstall) == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    requestedInstall = true;
                    message("Install or update Google Play Services for AR, then return."); return;
                }
                session = new Session(this);
                Config config = new Config(session);
                config.setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL);
                config.setFocusMode(Config.FocusMode.AUTO);
                session.configure(config);
            }
            session.resume();
            renderer.session = session;
            surface.onResume();
            drawing = true;
        } catch (UnavailableException | CameraNotAvailableException | SecurityException | com.google.ar.core.exceptions.FatalException error) {
            serviceError("AR could not start. Check camera access and Google Play Services for AR, then tap Retry.");
            android.util.Log.w("SolarAR", "Could not start camera AR", error);
        }
    }

    @Override public void onRequestPermissionsResult(int request, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(request, permissions, results);
        if (request == 7) startCamera();
    }

    @Override protected void onPause() {
        resumed = false;
        surface.onPause(); // Stop session.update() on the GL thread before pausing the session.
        renderer.session = null;
        if (drawing) { session.pause(); drawing = false; }
        super.onPause();
    }

    @Override protected void onDestroy() {
        renderer.resetPlacement();
        if (session != null) { session.close(); session = null; }
        super.onDestroy();
    }

    private LinearLayout column() { LinearLayout v = new LinearLayout(this); v.setOrientation(LinearLayout.VERTICAL); return v; }
    private LinearLayout row() { LinearLayout v = new LinearLayout(this); v.setGravity(Gravity.CENTER_VERTICAL); return v; }
    private TextView label(String text, int sp, int color) {
        TextView v = new TextView(this); v.setText(text); v.setTextSize(sp); v.setTextColor(color); return v;
    }
    private Button button(String title) {
        Button b = new Button(this); b.setText(title); b.setTextSize(12); b.setAllCaps(false);
        b.setTextColor(ink); b.setMinHeight(0); b.setMinimumHeight(dp(44)); b.setMinWidth(0); b.setMinimumWidth(0);
        b.setPadding(dp(14), dp(7), dp(14), dp(7)); b.setBackground(pill(0xdd182c3b)); return b;
    }
    private GradientDrawable pill(int color) {
        GradientDrawable bg = new GradientDrawable(); bg.setColor(color); bg.setCornerRadius(dp(22)); return bg;
    }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
}
