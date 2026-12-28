package com.maha609im.hisabkhata;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import java.io.OutputStream;

public class MainActivity extends Activity {

    // The live site (Cloudflare). Change this one line if your site address changes.
    static final String SITE = "https://hisab-khata.maha609im.workers.dev/";

    private WebView web;

    // File upload: remembers who is waiting for the chosen photo
    private static final int PICK_FILE = 1;
    private ValueCallback<Uri[]> fileCallback;

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        web = new WebView(this);
        web.setBackgroundColor(Color.WHITE);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        applyCacheMode();

        web.addJavascriptInterface(new Bridge(), "V111");
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> callback, FileChooserParams params) {
                if (fileCallback != null) fileCallback.onReceiveValue(null);
                fileCallback = callback;
                try {
                    startActivityForResult(params.createIntent(), PICK_FILE);
                } catch (Exception e) {
                    fileCallback = null;
                    return false;
                }
                return true;
            }
        });
        web.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                String host = Uri.parse(SITE).getHost();
                if (u.getHost() != null && u.getHost().equals(host)) return false;
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, u));
                } catch (Exception ignored) {
                }
                return true;
            }
        });

        if (saved == null) web.loadUrl(SITE);
        else web.restoreState(saved);
    }

    /** Gives the chosen photo back to the website. */
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != PICK_FILE || fileCallback == null) return;
        fileCallback.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(resultCode, data));
        fileCallback = null;
    }

    /** Online: always check the site for a new version. Offline: open the last saved copy. */
    @SuppressWarnings("deprecation")
    private void applyCacheMode() {
        boolean online = false;
        try {
            ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
            NetworkInfo n = cm.getActiveNetworkInfo();
            online = n != null && n.isConnected();
        } catch (Exception ignored) {
        }
        web.getSettings().setCacheMode(online ? WebSettings.LOAD_DEFAULT : WebSettings.LOAD_CACHE_ELSE_NETWORK);
    }

    @Override
    protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        web.saveState(out);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        web.onPause();
    }

    @Override
    protected void onResume() {
        super.onResume();
        applyCacheMode();
        web.onResume();
    }

    private void shareText(String text) {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_SUBJECT, getString(R.string.backup_title));
        i.putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(i, null));
    }

    /** Called from the website's JavaScript as window.V111 */
    public class Bridge {
        /** Same value as the APP_KEY secret of the website repo. It lets this app use /api/data. */
        @JavascriptInterface
        public String key() {
            return BuildConfig.APP_KEY;
        }

        /** The mail button: open Android's share sheet with the backup text. */
        @JavascriptInterface
        public void share(final String text) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        shareText(text);
                    } catch (Exception ignored) {
                    }
                }
            });
        }

        /** The download button: save the backup file into the Downloads folder. */
        @JavascriptInterface
        public void save(final String name, final String text) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    if (Build.VERSION.SDK_INT >= 29) {
                        try {
                            ContentValues v = new ContentValues();
                            v.put(MediaStore.MediaColumns.DISPLAY_NAME, name);
                            v.put(MediaStore.MediaColumns.MIME_TYPE, "application/json");
                            v.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                            Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                            OutputStream o = getContentResolver().openOutputStream(u);
                            o.write(text.getBytes("UTF-8"));
                            o.close();
                            Toast.makeText(MainActivity.this, R.string.backup_saved, Toast.LENGTH_SHORT).show();
                            return;
                        } catch (Exception ignored) {
                        }
                    }
                    // Android 8/9, or saving failed: share the backup instead
                    try {
                        shareText(text);
                    } catch (Exception ignored) {
                    }
                }
            });
        }
    }
}
