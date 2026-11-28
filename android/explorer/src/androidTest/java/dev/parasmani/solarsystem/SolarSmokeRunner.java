package dev.parasmani.solarsystem;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebView;
import java.io.File;
import java.io.FileOutputStream;
import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Device-level checks against the real, offline Android WebView. No test library download. */
public final class SolarSmokeRunner extends Instrumentation {
    private Activity activity;
    private WebView web;
    private boolean layoutOnly;
    private boolean arOnly;
    private final StringBuilder report = new StringBuilder();

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        layoutOnly = arguments != null && "true".equals(arguments.getString("layoutOnly"));
        arOnly = arguments != null && "true".equals(arguments.getString("arOnly"));
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
            if (arOnly) {
                runArChecks();
                result.putString("stream", "\n" + report + "\nAR CHECKS PASSED\n");
                finish(Activity.RESULT_OK, result);
                return;
            }
            Intent launch = new Intent(getTargetContext(), SolarActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity = startActivitySync(launch);
            runOnMainSync(() -> {
                ViewGroup content = activity.findViewById(android.R.id.content);
                web = (WebView) content.getChildAt(0);
                activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);
            });
            await("!!document.querySelector('canvas') && !!window.solarGoBack && !document.querySelector('.loading-screen')", 90000);
            check("WebGL 2 context", "!!document.querySelector('canvas').getContext('webgl2')");
            check("No rendering error", "!document.querySelector('[role=alert]')");
            PackageInfo info = getTargetContext().getPackageManager().getPackageInfo(
                getTargetContext().getPackageName(), PackageManager.GET_PERMISSIONS);
            if (info.requestedPermissions != null && Arrays.asList(info.requestedPermissions).contains("android.permission.INTERNET"))
                throw new AssertionError("Offline APK unexpectedly requests Internet permission");
            note("PASS: APK has no Internet permission");
            screenshot("android-overview-portrait.png");

            if (!layoutOnly) {
            String[] planets = {"Mercury", "Venus", "Earth", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune"};
            for (String planet : planets) {
                eval("window.solarGoBack(); true");
                await("!!document.querySelector('[aria-label=\"Open planet menu\"]')", 5000);
                eval("document.querySelector('[aria-label=\"Open planet menu\"]').click(); true");
                await("!!document.querySelector('.planet-drawer')", 5000);
                eval("Array.from(document.querySelectorAll('.drawer-item')).find(b=>b.textContent.trim()==='" + planet + "').click(); true");
                await("document.querySelector('.planet-name')?.textContent.trim()==='" + planet + "'", 15000);
                check(planet + " selected", "document.querySelector('[aria-live=polite]').textContent.includes('" + planet + "')");
                if (planet.equals("Saturn")) {
                    eval("document.querySelector('[aria-label=\"Pause simulation\"]').click(); true");
                    Thread.sleep(3500);
                    screenshot("android-saturn-portrait.png");
                    check("Portrait model stays above facts", "document.querySelector('canvas').getBoundingClientRect().bottom <= document.querySelector('.planet-info-panel').getBoundingClientRect().top + 2");
                    eval("document.querySelector('[aria-label=\"Resume simulation\"]').click(); true");
                }
            }
            eval("document.querySelector('[aria-label=\"Pause simulation\"]').click(); true");
            check("Pause simulation", "!!document.querySelector('[aria-label=\"Resume simulation\"]')");
            eval("document.querySelector('[aria-label=\"Resume simulation\"]').click(); true");
            check("Resume simulation", "!!document.querySelector('[aria-label=\"Pause simulation\"]')");
            check("Speed control", "!!document.querySelector('[aria-label=\"Simulation speed\"]')");
            eval("(()=>{const s=document.querySelector('[aria-label=\"Simulation speed\"]'); Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(s,'6'); s.dispatchEvent(new Event('input',{bubbles:true})); return true;})()");
            await("document.querySelector('.time-control__value').textContent.includes('10')", 5000);
            note("PASS: Speed adjustment reaches 10x");
            eval("(()=>{const s=document.querySelector('[aria-label=\"Simulation speed\"]'); Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value').set.call(s,'3'); s.dispatchEvent(new Event('input',{bubbles:true})); return true;})()");
            await("document.querySelector('.time-control__value').textContent.trim()==='1×'", 5000);
            eval("document.querySelector('[aria-label=\"About Solar System 3D\"]').click(); true");
            await("!!document.querySelector('dialog[open]')", 5000);
            check("Designer credit", "document.querySelector('dialog').textContent.includes('Designed by Parasmani Kushwaha')");
            runOnMainSync(() -> activity.onBackPressed());
            await("!document.querySelector('dialog[open]')", 5000);
            check("Back closes information", "!document.querySelector('dialog[open]')");
            runOnMainSync(() -> activity.onBackPressed());
            await("document.querySelector('[aria-live=polite]').textContent.includes('Overview')", 5000);
            check("Back returns to overview", "document.querySelector('[aria-live=polite]').textContent.includes('Overview')");
            }

            runOnMainSync(() -> activity.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE));
            await("window.innerWidth > window.innerHeight", 10000);
            await("!!document.querySelector('[aria-label=\"Navigate to Earth\"]')", 5000);
            eval("document.querySelector('[aria-label=\"Navigate to Earth\"]').click(); true");
            await("document.querySelector('.planet-name')?.textContent.trim()==='Earth'", 15000);
            Thread.sleep(2500);
            screenshot("android-earth-landscape.png");
            check("Landscape rendering", "!!document.querySelector('canvas').getContext('webgl2') && !document.querySelector('[role=alert]')");
            check("Landscape controls clear of facts", "document.querySelector('.time-control').getBoundingClientRect().right < document.querySelector('.planet-info-panel').getBoundingClientRect().left");
            check("Landscape navigation clears header", "document.querySelector('.planet-nav').getBoundingClientRect().top >= document.querySelector('.app-header').getBoundingClientRect().bottom");
            result.putString("stream", "\n" + report + "\nALL CHECKS PASSED\n");
            finish(Activity.RESULT_OK, result);
        } catch (Throwable failure) {
            note("FAIL: " + failure);
            result.putString("stream", "\n" + report + "\n" + android.util.Log.getStackTraceString(failure));
            finish(Activity.RESULT_CANCELED, result);
        }
    }

    private void runArChecks() throws Exception {
        // The first-use notice is checked separately; isolate camera/session checks from dialog timing.
        getTargetContext().getSharedPreferences("SolarArActivity", Activity.MODE_PRIVATE).edit()
            .putBoolean("arPrivacyAccepted", true).commit();
        Intent launch = new Intent(getTargetContext(), SolarArActivity.class);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        activity = startActivitySync(launch);
        Thread.sleep(1500);
        android.view.accessibility.AccessibilityNodeInfo root = getUiAutomation().getRootInActiveWindow();
        if (root != null) {
            for (android.view.accessibility.AccessibilityNodeInfo node : root.findAccessibilityNodeInfosByText("Continue"))
                if (node.getText() != null && "Continue".equalsIgnoreCase(node.getText().toString()))
                    node.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK);
        }
        note("PASS: Camera AR activity launches");
        SolarArActivity ar = (SolarArActivity)activity;
        long deadline = android.os.SystemClock.elapsedRealtime() + 90000;
        while (ar.renderer.session == null && android.os.SystemClock.elapsedRealtime() < deadline) Thread.sleep(300);
        if (ar.renderer.session == null) throw new AssertionError("AR session did not start; inspect camera/service status");
        note("PASS: Real ARCore session started");
        deadline = android.os.SystemClock.elapsedRealtime() + 60000;
        while ((Long)arField(ar, "lastFrame") == 0 && android.os.SystemClock.elapsedRealtime() < deadline) Thread.sleep(300);
        if ((Long)arField(ar, "lastFrame") == 0) throw new AssertionError("Camera did not reach ARCore TRACKING");
        note("PASS: ARCore camera reaches TRACKING with live camera frames");
        screenshot("android-ar-camera.png");
        int w = (Integer)arField(ar, "width"), h = (Integer)arField(ar, "height");
        deadline = android.os.SystemClock.elapsedRealtime() + 90000;
        while (arField(ar, "anchor") == null && android.os.SystemClock.elapsedRealtime() < deadline) {
            ar.renderer.tap(w * .5f, h * .58f);
            Thread.sleep(1000);
        }
        if (arField(ar, "anchor") == null) throw new AssertionError("No detected horizontal plane accepted placement");
        note("PASS: Real horizontal-plane hit test creates an AR anchor");
        Thread.sleep(1000);
        screenshot("android-ar-solar-system.png");
        for (int selected = -1; selected < 8; selected++) {
            final String title = selected < 0 ? "Solar system" : SolarArRenderer.NAMES[selected];
            runOnMainSync(() -> findButton(activity.findViewById(android.R.id.content), title).performClick());
            if (ar.renderer.selected != selected) throw new AssertionError("AR planet control: " + title);
            Thread.sleep(250);
            if (selected == 5) screenshot("android-ar-saturn.png");
        }
        note("PASS: All eight native planet controls select their AR models");
        runOnMainSync(() -> findButton(activity.findViewById(android.R.id.content), "Pause").performClick());
        if (!ar.renderer.paused) throw new AssertionError("AR pause control");
        runOnMainSync(() -> findButton(activity.findViewById(android.R.id.content), "Resume").performClick());
        if (ar.renderer.paused) throw new AssertionError("AR resume control");
        note("PASS: AR pause and resume controls");
        runOnMainSync(() -> {
            Intent home = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            activity.startActivity(home);
        });
        Thread.sleep(1800);
        launch.addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT);
        getTargetContext().startActivity(launch);
        Thread.sleep(2500);
        if (ar.renderer.session == null) throw new AssertionError("AR session did not resume");
        note("PASS: Camera AR survives background/resume");
        screenshot("android-ar-resumed.png");
    }

    private android.widget.Button findButton(android.view.View view, String title) {
        if (view instanceof android.widget.Button && title.contentEquals(((android.widget.Button)view).getText()))
            return (android.widget.Button)view;
        if (view instanceof ViewGroup) for (int i = 0; i < ((ViewGroup)view).getChildCount(); i++) {
            android.widget.Button match = findButton(((ViewGroup)view).getChildAt(i), title);
            if (match != null) return match;
        }
        return null;
    }

    private Object arField(SolarArActivity ar, String name) throws Exception {
        java.lang.reflect.Field sf = SolarArActivity.class.getDeclaredField("surface"); sf.setAccessible(true);
        android.opengl.GLSurfaceView surface = (android.opengl.GLSurfaceView)sf.get(ar);
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<Object> value = new AtomicReference<>();
        AtomicReference<Throwable> failure = new AtomicReference<>();
        surface.queueEvent(() -> {
            try {
                java.lang.reflect.Field field = SolarArRenderer.class.getDeclaredField(name); field.setAccessible(true);
                value.set(field.get(ar.renderer));
            } catch (Throwable error) { failure.set(error); }
            finally { done.countDown(); }
        });
        if (!done.await(10, TimeUnit.SECONDS)) throw new AssertionError("AR GL thread did not respond");
        if (failure.get() != null) throw new AssertionError(failure.get());
        return value.get();
    }

    private String eval(String script) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<String> value = new AtomicReference<>();
        runOnMainSync(() -> web.evaluateJavascript(script, output -> { value.set(output); done.countDown(); }));
        if (!done.await(15, TimeUnit.SECONDS)) throw new AssertionError("WebView response timed out");
        return value.get();
    }
    private void await(String expression, long timeout) throws Exception {
        long deadline = android.os.SystemClock.elapsedRealtime() + timeout;
        do {
            if ("true".equals(eval("Boolean(" + expression + ")"))) return;
            Thread.sleep(150);
        } while (android.os.SystemClock.elapsedRealtime() < deadline);
        throw new AssertionError("Timed out: " + expression + " / " + eval("document.body.innerText.slice(0,800)"));
    }
    private void check(String name, String expression) throws Exception {
        if (!"true".equals(eval("Boolean(" + expression + ")"))) throw new AssertionError(name);
        note("PASS: " + name);
    }
    private void note(String text) {
        report.append(text).append('\n');
        Bundle progress = new Bundle(); progress.putString("stream", text + "\n"); sendStatus(0, progress);
    }
    private void screenshot(String name) throws Exception {
        android.view.accessibility.AccessibilityNodeInfo active = getUiAutomation().getRootInActiveWindow();
        if (active != null) {
            if (!getTargetContext().getPackageName().contentEquals(active.getPackageName())) {
                throw new AssertionError("An OS overlay obscures the app: " + active.getPackageName());
            }
            active.recycle();
        }
        Bitmap bitmap = getUiAutomation().takeScreenshot();
        if (bitmap == null) throw new AssertionError("Could not capture " + name);
        File file = new File(activity.getExternalFilesDir(null), name);
        try (FileOutputStream output = new FileOutputStream(file)) { bitmap.compress(Bitmap.CompressFormat.PNG, 100, output); }
        bitmap.recycle();
        note("CAPTURE: " + file);
    }
}
