package dev.parasmani.solarsystem;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.webkit.ConsoleMessage;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import com.google.ar.core.ArCoreApk;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Collections;

/** A completely offline, hardware-accelerated container for the selected demo. */
public final class SolarActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private WebView webView;
    private volatile String arAvailability = "checking";

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            getOnBackInvokedDispatcher().registerOnBackInvokedCallback(
                android.window.OnBackInvokedDispatcher.PRIORITY_DEFAULT, this::handleBack);
        }
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        getWindow().getDecorView().setSystemUiVisibility(0);
        webView = new WebView(this);
        webView.addJavascriptInterface(new Object() {
            @JavascriptInterface public String availability() { return arAvailability; }
            @JavascriptInterface public void openAr() {
                runOnUiThread(() -> {
                    if (("supported".equals(arAvailability) || "unknown".equals(arAvailability)) && !isFinishing())
                        startActivity(new Intent(SolarActivity.this, SolarArActivity.class));
                });
            }
        }, "SolarAndroid");
        webView.setBackgroundColor(Color.BLACK);
        webView.setOverScrollMode(WebView.OVER_SCROLL_NEVER);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        settings.setMediaPlaybackRequiresUserGesture(true);
        settings.setSupportMultipleWindows(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            settings.setSafeBrowsingEnabled(true);
        }
        WebView.setWebContentsDebuggingEnabled(
            (getApplicationInfo().flags & android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        webView.setWebChromeClient(new WebChromeClient() {
            @Override public boolean onConsoleMessage(ConsoleMessage message) {
                if (message.messageLevel() == ConsoleMessage.MessageLevel.ERROR) {
                    Log.e("SolarSystem", message.message() + " at " + message.lineNumber());
                }
                return true;
            }
        });
        webView.setWebViewClient(new WebViewClient() {
            @Override public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if (!"https".equals(uri.getScheme()) || !HOST.equals(uri.getHost())) {
                    return error(403, "External resource blocked");
                }
                String path = uri.getPath();
                if (path == null || path.equals("/")) path = "/index.html";
                if (path.contains("..") || path.contains("\\")) return error(403, "Invalid asset path");
                try {
                    return new WebResourceResponse(mime(path), null, 200, "OK",
                        Collections.singletonMap("Cache-Control", "no-store"),
                        getAssets().open(path.substring(1)));
                } catch (IOException exception) {
                    Log.e("SolarSystem", "Missing offline asset: " + path);
                    return error(404, "Asset not found");
                }
            }

            @Override public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("https".equals(uri.getScheme()) && HOST.equals(uri.getHost())) return false;
                if ("https".equals(uri.getScheme())) {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); }
                    catch (android.content.ActivityNotFoundException ignored) { }
                }
                return true;
            }

            @Override public boolean onRenderProcessGone(WebView view, RenderProcessGoneDetail detail) {
                view.destroy();
                new android.app.AlertDialog.Builder(SolarActivity.this)
                    .setTitle("Restart the solar system")
                    .setMessage("The graphics session stopped. Restart to continue exploring.")
                    .setPositiveButton("Restart", (dialog, which) -> recreate())
                    .setNegativeButton("Close", (dialog, which) -> finish())
                    .setCancelable(false).show();
                webView = null;
                return true;
            }
        });
        setContentView(webView);
        webView.loadUrl("https://" + HOST + "/index.html?platform=android");
    }

    private static WebResourceResponse error(int code, String message) {
        return new WebResourceResponse("text/plain", "UTF-8", code, message,
            Collections.emptyMap(), new ByteArrayInputStream(message.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
    }

    private static String mime(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".js")) return "text/javascript";
        if (path.endsWith(".css")) return "text/css";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".webp")) return "image/webp";
        if (path.endsWith(".json")) return "application/json";
        if (path.endsWith(".txt") || path.endsWith(".md")) return "text/plain";
        return "application/octet-stream";
    }

    @Override public void onBackPressed() {
        handleBack();
    }

    private void handleBack() {
        if (webView == null) { finish(); return; }
        if (webView.canGoBack()) { webView.goBack(); return; }
        webView.evaluateJavascript("Boolean(window.solarGoBack && window.solarGoBack())", result -> {
            if (!"true".equals(result)) finish();
        });
    }

    @Override protected void onPause() {
        if (webView != null) webView.onPause();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        if (webView != null) webView.onResume();
        ArCoreApk.getInstance().checkAvailabilityAsync(this, availability -> {
            arAvailability = availability.isSupported() ? "supported"
                : availability == ArCoreApk.Availability.UNSUPPORTED_DEVICE_NOT_CAPABLE ? "unavailable" : "unknown";
        });
    }

    @Override protected void onDestroy() {
        if (webView != null) { webView.destroy(); webView = null; }
        super.onDestroy();
    }
}
