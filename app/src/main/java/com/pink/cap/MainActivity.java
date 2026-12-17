package com.pink.cap;
import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.webkit.*;
import android.widget.Toast;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

public class MainActivity extends Activity {
  WebView w; ValueCallback<Uri[]> cb;
  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    w = new WebView(this);
    WebSettings s = w.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true);
    s.setMediaPlaybackRequiresUserGesture(false); s.setTextZoom(100);
    w.addJavascriptInterface(new Object() {
      @JavascriptInterface public void save(String name, String text) {
        try {
          ContentValues v = new ContentValues();
          v.put(MediaStore.Downloads.DISPLAY_NAME, name);
          v.put(MediaStore.Downloads.MIME_TYPE, "text/plain");
          v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
          Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
          OutputStream o = getContentResolver().openOutputStream(u);
          o.write(text.getBytes("UTF-8")); o.close();
          toast("تم الحفظ في Downloads: " + name);
        } catch (Exception e) { toast("فشل الحفظ"); }
      }
    }, "Android");
    w.setWebViewClient(new WebViewClient() {
      @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (!"appassets.local".equals(u.getHost())) return null;
        String p = u.getPath(); if (p == null || p.equals("/")) p = "/index.html";
        try {
          InputStream in = getAssets().open("web" + p);
          String m = p.endsWith(".html") ? "text/html" : p.endsWith(".js") || p.endsWith(".mjs") ? "text/javascript"
              : p.endsWith(".wasm") ? "application/wasm" : p.endsWith(".json") ? "application/json" : "application/octet-stream";
          WebResourceResponse res = new WebResourceResponse(m, "UTF-8", in);
          Map<String, String> h = new HashMap<>(); h.put("Access-Control-Allow-Origin", "*");
          res.setResponseHeaders(h);
          return res;
        } catch (Exception e) {
          return new WebResourceResponse("text/plain", "UTF-8", 404, "Not Found", new HashMap<String, String>(), null);
        }
      }
    });
    w.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> c, FileChooserParams p) {
        if (cb != null) cb.onReceiveValue(null);
        cb = c;
        Intent i = new Intent(Intent.ACTION_GET_CONTENT);
        i.addCategory(Intent.CATEGORY_OPENABLE); i.setType("video/*");
        startActivityForResult(i, 1);
        return true;
      }
    });
    setContentView(w);
    w.loadUrl("https://appassets.local/index.html");
  }
  void toast(final String t) { runOnUiThread(new Runnable() { public void run() { Toast.makeText(MainActivity.this, t, Toast.LENGTH_LONG).show(); } }); }
  @Override protected void onActivityResult(int rc, int res, Intent d) {
    if (rc == 1 && cb != null) {
      cb.onReceiveValue(res == RESULT_OK && d != null && d.getData() != null ? new Uri[]{d.getData()} : null);
      cb = null;
    }
  }
}
