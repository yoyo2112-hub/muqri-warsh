package dev.yusuf.muqriwarsh;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.PermissionRequest;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.TextView;

import java.io.IOException;

/**
 * Muqriʾ Warsh: the recitation teacher, in its own app.
 *
 * The screen is a WebView over the app's own files (assets/www, the build of client/ in this repository), served
 * from 127.0.0.1 by {@link AssetServer}: a secure origin for the microphone, no server of anyone else's, and
 * everything except the Gemini session works with the phone offline.
 *
 * The reciter's Gemini key is entered in the app and kept by the page in localStorage. It is copied into the app's
 * own preferences as well, and put back if it is ever missing (a changed port would otherwise lose it), so the key
 * survives restarts and updates. It is never sent anywhere but Google's own endpoints.
 */
public class MainActivity extends Activity {
    private static final String TAG = "MuqriWarsh";
    private static final int REQ_MIC = 41;
    private static final String KEY_PREF = "gemini_key"; // the same key the page keeps in localStorage
    private static final String PORT_PREF = "port";

    private WebView web;
    private AssetServer server;
    private SharedPreferences prefs;
    private PermissionRequest pendingMic; // the page asked for the mic; the Android permission decides
    private boolean seeded; // the saved key was put back into the page (once per run)

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        prefs = getSharedPreferences("app", MODE_PRIVATE);

        // the prayer mode: the screen goes dark by itself but must stay on
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);

        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#101634"));
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);        // the key, the past sessions, the settings
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false); // the teacher's voice must come without a tap
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setJavaScriptCanOpenWindowsAutomatically(false);
        s.setSupportMultipleWindows(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_NEVER_ALLOW);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setTextZoom(100);

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                syncKey();
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onPermissionRequest(final PermissionRequest request) {
                runOnUiThread(() -> grantMic(request));
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                // the page's own log, in `adb logcat -s MuqriWarsh` (handy on a real phone)
                Log.i(TAG, m.message() + "  (" + m.sourceId() + ":" + m.lineNumber() + ")");
                return true;
            }
        });

        server = new AssetServer(getAssets(), "www");
        int port;
        try {
            port = server.start(prefs.getInt(PORT_PREF, AssetServer.FIRST_PORT));
        } catch (IOException e) {
            Log.e(TAG, "the local server could not start", e);
            showError(e.getMessage());
            return;
        }
        prefs.edit().putInt(PORT_PREF, port).apply();
        web.loadUrl("http://127.0.0.1:" + port + "/");
    }

    /** The page wants the microphone: grant it if Android has, and ask the reciter once if it has not. */
    private void grantMic(PermissionRequest request) {
        boolean mic = false;
        for (String r : request.getResources()) if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(r)) mic = true;
        if (!mic) {
            request.deny();
            return;
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            request.grant(new String[] {PermissionRequest.RESOURCE_AUDIO_CAPTURE});
            return;
        }
        pendingMic = request;
        requestPermissions(new String[] {Manifest.permission.RECORD_AUDIO}, REQ_MIC);
    }

    @Override
    public void onRequestPermissionsResult(int code, String[] permissions, int[] results) {
        super.onRequestPermissionsResult(code, permissions, results);
        if (code != REQ_MIC) return;
        PermissionRequest request = pendingMic;
        pendingMic = null;
        if (request == null) return;
        if (results.length > 0 && results[0] == PackageManager.PERMISSION_GRANTED) {
            request.grant(new String[] {PermissionRequest.RESOURCE_AUDIO_CAPTURE});
        } else {
            request.deny(); // the page says why, in its own words
        }
    }

    /** The key in the page and the key in the app's preferences, kept the same, so a restart never loses it. */
    private void syncKey() {
        web.evaluateJavascript(
                "(function(){try{return localStorage.getItem('musammi_gemini_key')||''}catch(e){return ''}})()",
                value -> {
                    String inPage = unquote(value);
                    if (!inPage.isEmpty()) {
                        prefs.edit().putString(KEY_PREF, inPage).apply();
                        seeded = false;
                        return;
                    }
                    String saved = prefs.getString(KEY_PREF, "");
                    if (!saved.isEmpty() && !seeded) {
                        seeded = true;
                        web.evaluateJavascript(
                                "try{localStorage.setItem('musammi_gemini_key'," + quote(saved) + ")}catch(e){}", null);
                        web.reload();
                    }
                });
    }

    /** evaluateJavascript hands back a JSON value: null, or a quoted string. */
    private static String unquote(String json) {
        if (json == null) return "";
        String v = json.trim();
        if (v.isEmpty() || v.equals("null")) return "";
        if (v.length() >= 2 && v.charAt(0) == '"' && v.charAt(v.length() - 1) == '"') {
            v = v.substring(1, v.length() - 1);
        }
        return v.replace("\\\"", "\"").replace("\\\\", "\\").replace("\\n", "\n").replace("\\/", "/");
    }

    private static String quote(String s) {
        StringBuilder b = new StringBuilder(s.length() + 16).append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' || c == '\\') b.append('\\');
            if (c < 0x20) b.append(String.format("\\u%04x", (int) c));
            else b.append(c);
        }
        return b.append('"').toString();
    }

    private void showError(String detail) {
        TextView v = new TextView(this);
        v.setText("The app's own files could not be served.\n\n" + (detail == null ? "" : detail));
        v.setTextColor(Color.WHITE);
        v.setBackgroundColor(Color.parseColor("#101634"));
        v.setGravity(Gravity.CENTER);
        v.setPadding(48, 48, 48, 48);
        setContentView(v);
    }

    @Override
    public void onBackPressed() {
        finish(); // the app has its own screens; back leaves it, as a launcher app should
    }

    @Override
    protected void onDestroy() {
        if (server != null) server.stop();
        if (web != null) {
            web.loadUrl("about:blank");
            web.destroy();
            web = null;
        }
        super.onDestroy();
    }
}
