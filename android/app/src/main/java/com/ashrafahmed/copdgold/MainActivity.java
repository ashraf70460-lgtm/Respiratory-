package com.ashrafahmed.copdgold;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.provider.MediaStore;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Collections;

/**
 * COPD GOLD for Android: a full-screen window onto https://copd-gold2026.vercel.app.
 * The site's own service worker gives offline use and its version check gives automatic updates,
 * so new GOLD content reaches the app without installing a new APK. Patient data stays in this
 * app's private web storage on the phone.
 */
public class MainActivity extends Activity {

    static final String HOST = "copd-gold2026.vercel.app";
    static final String ORIGIN = "https://" + HOST;
    static final String START_URL = ORIGIN + "/?source=android";
    static final String OFFLINE_URL = "file:///android_asset/offline.html";

    /** Runs before the page's own scripts: marks the app as installed and routes print/save to Android. */
    static final String BRIDGE_JS =
        "(function(){" +
        " if (window.__copdAndroid) return; window.__copdAndroid = true;" +
        " var mm = window.matchMedia && window.matchMedia.bind(window);" +
        " if (mm) window.matchMedia = function(q){ if (/display-mode:\\s*standalone/.test(q)) {" +
        "   return {matches:true, media:q, onchange:null, addListener:function(){}, removeListener:function(){}," +
        "     addEventListener:function(){}, removeEventListener:function(){}, dispatchEvent:function(){return false;}}; }" +
        "   return mm(q); };" +
        " window.print = function(){ CopdAndroid.print(document.title || 'COPD GOLD report'); };" +
        " var click = HTMLAnchorElement.prototype.click;" +
        " HTMLAnchorElement.prototype.click = function(){" +
        "   var href = this.href || '', name = this.getAttribute('download');" +
        "   if (name !== null && /^(blob:|data:)/.test(href)) {" +
        "     fetch(href).then(function(r){ return r.blob(); }).then(function(b){" +
        "       var fr = new FileReader();" +
        "       fr.onload = function(){ var s = String(fr.result); CopdAndroid.saveFile(name || 'copd-gold-file'," +
        "         b.type || 'application/octet-stream', s.substring(s.indexOf(',') + 1)); };" +
        "       fr.readAsDataURL(b); });" +
        "     return; }" +
        "   return click.apply(this, arguments); };" +
        "})();";

    private WebView web;
    private ValueCallback<Uri[]> filePick;
    private boolean printing;
    private static final int PICK_FILE = 41;

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " COPDGoldAndroid/" + BuildConfigVersion.name(this));

        web.addJavascriptInterface(new Bridge(), "CopdAndroid");
        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(web, BRIDGE_JS, Collections.singleton(ORIGIN));
        }

        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest req) {
                Uri u = req.getUrl();
                if (HOST.equals(u.getHost()) || "file".equals(u.getScheme())) return false;
                openOutside(u);   // links to goldcopd.org, PubMed, etc. open in the browser
                return true;
            }

            @Override
            public void onPageStarted(WebView v, String url, android.graphics.Bitmap icon) {
                // Fallback for old WebView versions without document-start scripts.
                if (url != null && url.startsWith(ORIGIN)
                        && !WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                    v.evaluateJavascript(BRIDGE_JS, null);
                }
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest req, WebResourceError err) {
                // First launch with no internet and nothing cached yet: show a friendly retry page.
                if (req.isForMainFrame()) v.loadUrl(OFFLINE_URL);
            }
        });

        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (filePick != null) filePick.onReceiveValue(null);
                filePick = cb;
                try {
                    startActivityForResult(p.createIntent(), PICK_FILE);
                } catch (ActivityNotFoundException e) {
                    filePick = null;
                    return false;
                }
                return true;
            }
        });

        if (state != null) {
            web.restoreState(state);
        } else {
            Uri link = getIntent() != null ? getIntent().getData() : null;
            web.loadUrl(link != null && HOST.equals(link.getHost()) ? link.toString() : START_URL);
        }
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        Uri link = intent.getData();
        if (link != null && HOST.equals(link.getHost())) web.loadUrl(link.toString());
    }

    @Override
    protected void onActivityResult(int req, int code, Intent data) {
        if (req == PICK_FILE && filePick != null) {
            filePick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(code, data));
            filePick = null;
            return;
        }
        super.onActivityResult(req, code, data);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (printing) {
            printing = false;
            // Same as a browser after its print dialog: the page restores its normal layout.
            web.postDelayed(() -> web.evaluateJavascript(
                    "window.dispatchEvent(new Event('afterprint'))", null), 300);
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    private void openOutside(Uri u) {
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u));
        } catch (ActivityNotFoundException e) {
            toast("No app can open this link.");
        }
    }

    private void toast(String msg) {
        runOnUiThread(() -> Toast.makeText(this, msg, Toast.LENGTH_LONG).show());
    }

    /** Calls from the page. */
    final class Bridge {

        @JavascriptInterface
        public void print(String title) {
            runOnUiThread(() -> {
                PrintManager pm = (PrintManager) getSystemService(Context.PRINT_SERVICE);
                String job = (title == null || title.isEmpty()) ? "COPD GOLD report" : title;
                PrintDocumentAdapter adapter = web.createPrintDocumentAdapter(job);
                pm.print(job, adapter, new PrintAttributes.Builder()
                        .setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
                printing = true;   // the page's print layout is tidied in onResume, after the dialog closes
            });
        }

        @JavascriptInterface
        public void reload() {
            runOnUiThread(() -> web.loadUrl(START_URL));
        }

        @JavascriptInterface
        public void saveFile(String name, String mime, String base64) {
            try {
                byte[] bytes = Base64.decode(base64, Base64.DEFAULT);
                String safe = name.replaceAll("[\\\\/:*?\"<>|]", "_");
                Uri uri;
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.Downloads.DISPLAY_NAME, safe);
                    cv.put(MediaStore.Downloads.MIME_TYPE, mime);
                    cv.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/COPD GOLD");
                    uri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (uri == null) throw new IllegalStateException("Could not create the file");
                    try (OutputStream out = getContentResolver().openOutputStream(uri)) {
                        out.write(bytes);
                    }
                    toast("Saved to Downloads/COPD GOLD: " + safe);
                } else {
                    File dir = new File(getExternalFilesDir(null), "Download");
                    if (!dir.exists() && !dir.mkdirs()) throw new IllegalStateException("No storage");
                    File f = new File(dir, safe);
                    try (FileOutputStream out = new FileOutputStream(f)) {
                        out.write(bytes);
                    }
                    uri = FileProvider.getUriForFile(MainActivity.this, getPackageName() + ".files", f);
                    toast("Saved: " + safe);
                }
                Intent share = new Intent(Intent.ACTION_SEND)
                        .setType(mime)
                        .putExtra(Intent.EXTRA_STREAM, uri)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                runOnUiThread(() -> startActivity(Intent.createChooser(share, "Open or share " + safe)));
            } catch (Exception e) {
                toast("Could not save the file: " + e.getMessage());
            }
        }
    }

    /** Reads versionName without depending on generated BuildConfig. */
    static final class BuildConfigVersion {
        static String name(Context c) {
            try {
                return c.getPackageManager().getPackageInfo(c.getPackageName(), 0).versionName;
            } catch (Exception e) {
                return "1";
            }
        }
    }
}
