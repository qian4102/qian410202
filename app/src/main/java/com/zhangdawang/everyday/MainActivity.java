package com.zhangdawang.everyday;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import org.json.JSONObject;

/** WebView 外壳：加载线上工作台，首访注入本地数据，应用内打卡回写原生。 */
public class MainActivity extends Activity {

    // 线上地址，sharecode 必须完整保留
    private static final String URL =
            "https://afdb29577a90f34dd.app.workbuddy.host/?sharecode=KRP5WUTCQU";

    private WebView web;
    private int loadCount = 0;
    private static final String BRIDGE_FLAG = "window.__zdwBridgeReady";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DataStore.init(this);

        web = new WebView(this);
        setContentView(web);

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // localStorage 开关
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        s.setUserAgentString(s.getUserAgentString() + " ZhangDaWangApp/1.0");

        // JS -> 原生：应用内任何保存都会经 setItem 回调到这里
        web.addJavascriptInterface(new Object() {
            @JavascriptInterface
            public void onDataChange(String json) {
                try {
                    new JSONObject(json);               // 校验合法性
                    DataStore.saveJson(getApplicationContext(), json);
                    CheckinWidget.refresh(getApplicationContext());
                } catch (Exception ignored) {}
            }
        }, "NativeBridge");

        web.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                super.onPageFinished(view, url);
                loadCount++;
                // 第一次加载：把原生权威数据写进 localStorage，然后刷新页面让 App 读到它
                if (loadCount == 1) {
                    String json = DataStore.getJson(getApplicationContext());
                    String js = "(function(){try{localStorage.setItem('"
                            + DataStore.localStorageKey() + "', " + jsString(json) + ");}catch(e){}})();";
                    view.evaluateJavascript(js, value -> view.reload());
                    return;
                }
                // 之后的每次加载：安装保存拦截（带标志，避免重复包装）
                installBridge(view);
            }
        });
        web.setWebChromeClient(new WebChromeClient());
        web.loadUrl(URL);
    }

    /** 安装 localStorage 保存拦截：App 内打卡时自动回写原生并刷新小组件。 */
    private void installBridge(WebView view) {
        String js = "(function(){"
                + "if(" + BRIDGE_FLAG + "){return;}"
                + BRIDGE_FLAG + "=true;"
                + "var o=Storage.prototype.setItem;"
                + "Storage.prototype.setItem=function(k,v){o.call(this,k,v);"
                + "if(k==='" + DataStore.localStorageKey() + "'&&window.NativeBridge){"
                + "try{window.NativeBridge.onDataChange(v);}catch(e){}}};"
                + "})();";
        view.evaluateJavascript(js, null);
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 小组件在后台打卡后，回到 App 时用原生数据刷新页面
        if (loadCount > 1 && web != null) {
            String json = DataStore.getJson(getApplicationContext());
            String js = "(function(){try{localStorage.setItem('"
                    + DataStore.localStorageKey() + "', " + jsString(json) + ");"
                    + "location.reload();}catch(e){}})();";
            web.evaluateJavascript(js, null);
        }
    }

    /** 把 Java 字符串安全地转成 JS 字符串字面量（含引号）。 */
    private static String jsString(String s) {
        if (s == null) return "''";
        StringBuilder b = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': b.append("\\\""); break;
                case '\\': b.append("\\\\"); break;
                case '\n': b.append("\\n"); break;
                case '\r': b.append("\\r"); break;
                case '\u2028': b.append("\\u2028"); break;
                case '\u2029': b.append("\\u2029"); break;
                default: b.append(c);
            }
        }
        return b.append('"').toString();
    }
}
