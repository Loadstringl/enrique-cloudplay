package com.enrique.cloudplay;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.app.PictureInPictureParams;
import android.os.Bundle;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private static final String HOME = "https://loadstringl.github.io/joyride-free-enrique/cloud.html";
    private static final String DEFAULT_CLOUD = "https://agreed-msie-opponents-brakes.trycloudflare.com";
    private static final String BRIDGE =
        "(function(){if(window.__enriqueBridge)return;window.__enriqueBridge=1;" +
        "function post(){try{var d=JSON.parse(localStorage.getItem('userData')||'null');" +
        "if(d&&d.token&&!d.is_guest){(window.opener||window.parent).postMessage({type:'enrique_official_token',token:d.token},'*');return true;}" +
        "}catch(e){}return false;}" +
        "if(!post()){var n=0;var t=setInterval(function(){if(post()||++n>180)clearInterval(t);},400);}" +
        "})();";
    private static final Pattern FALLBACK = Pattern.compile("FALLBACK\\s*=\\s*\"(https://[^\"]+)\"");
    private final ExecutorService pool = Executors.newSingleThreadExecutor();
    private volatile String cloudBase = DEFAULT_CLOUD;
    private WebView web;

    private static byte[] fetch(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(12000);
            c.setReadTimeout(15000);
            c.setRequestProperty("Cache-Control", "no-cache");
            InputStream in = c.getInputStream();
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
            in.close();
            return out.toByteArray();
        } catch (Exception e) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    private static String resolveCloud() {
        byte[] b = fetch(HOME + "?t=" + System.currentTimeMillis());
        if (b != null) {
            Matcher m = FALLBACK.matcher(new String(b, StandardCharsets.UTF_8));
            if (m.find()) {
                String u = m.group(1);
                int i = u.indexOf("/play");
                return i > 0 ? u.substring(0, i) : u.replaceAll("/$", "");
            }
        }
        return DEFAULT_CLOUD;
    }

    private void configure(WebView v) {
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(v, true);
        WebSettings s = v.getSettings();
        s.setUserAgentString("Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36");
        s.setJavaScriptEnabled(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setSupportMultipleWindows(true);
    }

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        web = new WebView(this);
        configure(web);
        web.addJavascriptInterface(new FloatBridge(), "EnriqueFloat");
        web.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, String url) {
                if (url == null || !url.startsWith("http://localhost/")) return null;
                String path = url.substring("http://localhost".length());
                byte[] body = fetch(cloudBase + path);
                if (body == null) return null;
                String type = path.endsWith(".js") ? "application/javascript"
                    : path.endsWith(".css") ? "text/css"
                    : path.endsWith(".jpg") ? "image/jpeg"
                    : path.endsWith(".png") ? "image/png"
                    : path.endsWith(".webp") ? "image/webp"
                    : "text/html";
                WebResourceResponse r = new WebResourceResponse(type, "utf-8", new ByteArrayInputStream(body));
                r.setResponseHeaders(java.util.Collections.singletonMap("Cache-Control", "no-store"));
                return r;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (url != null && url.startsWith("https://web.cloudmoonapp.com")) {
                    view.evaluateJavascript(BRIDGE, null);
                }
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, android.os.Message resultMsg) {
                WebView popup = new WebView(MainActivity.this);
                configure(popup);
                popup.setWebViewClient(new WebViewClient() {
                    @Override
                    public void onPageFinished(WebView v, String u) {
                        if (u != null && u.startsWith("https://web.cloudmoonapp.com")) {
                            v.evaluateJavascript(BRIDGE, null);
                        }
                    }
                });
                AlertDialog dialog = new AlertDialog.Builder(MainActivity.this)
                    .setView(popup)
                    .setOnCancelListener(d -> popup.destroy())
                    .create();
                dialog.show();
                WebView.WebViewTransport transport = (WebView.WebViewTransport) resultMsg.obj;
                transport.setWebView(popup);
                resultMsg.sendToTarget();
                return true;
            }
        });
        setContentView(web);
        pool.execute(() -> {
            String base = resolveCloud();
            cloudBase = base;
            runOnUiThread(() -> web.loadUrl("http://localhost/play?api=" + base + "&t=" + System.currentTimeMillis()));
        });
    }

    private void enterPip() {
        try {
            enterPictureInPictureMode(new PictureInPictureParams.Builder().build());
        } catch (Exception ignored) {
        }
    }

    private class FloatBridge {
        @JavascriptInterface
        public boolean show() {
            runOnUiThread(MainActivity.this::enterPip);
            return true;
        }
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        enterPip();
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        pool.shutdownNow();
        super.onDestroy();
    }
}
