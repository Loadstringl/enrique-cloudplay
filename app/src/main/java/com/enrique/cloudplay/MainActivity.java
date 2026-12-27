package com.enrique.cloudplay;

import android.annotation.SuppressLint;
import android.app.AlertDialog;
import android.os.Bundle;
import android.view.ViewGroup;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private static final String HOME = "https://loadstringl.github.io/joyride-free-enrique/cloud.html";
    private static final String BRIDGE =
        "(function(){if(window.__enriqueBridge)return;window.__enriqueBridge=1;" +
        "function post(){try{var d=JSON.parse(localStorage.getItem('userData')||'null');" +
        "if(d&&d.token&&!d.is_guest){(window.opener||window.parent).postMessage({type:'enrique_official_token',token:d.token},'*');return true;}" +
        "}catch(e){}return false;}" +
        "if(!post()){var n=0;var t=setInterval(function(){if(post()||++n>180)clearInterval(t);},400);}" +
        "})();";
    private WebView web;

    private void configure(WebView v) {
        WebSettings s = v.getSettings();
        s.setJavaScriptEnabled(true);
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
        web.setWebViewClient(new WebViewClient() {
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
        web.loadUrl(HOME);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        if (web != null) web.destroy();
        super.onDestroy();
    }
}
