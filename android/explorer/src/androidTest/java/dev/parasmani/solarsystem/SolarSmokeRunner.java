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
    private final StringBuilder report = new StringBuilder();

    @Override public void onCreate(Bundle arguments) {
        super.onCreate(arguments);
        layoutOnly = arguments != null && "true".equals(arguments.getString("layoutOnly"));
        start();
    }

    @Override public void onStart() {
        Bundle result = new Bundle();
        try {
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
            eval("document.querySelector('[aria-label=\"About and credits\"]').click(); true");
            await("!!document.querySelector('dialog[open]')", 5000);
            check("Author attribution", "document.querySelector('dialog').textContent.includes('Sanghel González') && document.querySelector('dialog').textContent.includes('Parasmani Kushwaha')");
            runOnMainSync(() -> activity.onBackPressed());
            await("!document.querySelector('dialog[open]')", 5000);
            check("Back closes credits", "!document.querySelector('dialog[open]')");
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
