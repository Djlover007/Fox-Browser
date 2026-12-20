package de.foxbrowser.app;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.HttpAuthHandler;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;

import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.ProxyConfig;
import androidx.webkit.ProxyController;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

// Fox Browser: Chrome-Erweiterungen (Manifest V3) ohne Chrome.
// Jede Erweiterung bekommt eine unsichtbare Hintergrundseite (http://<id>.localhost/), ein Popup als Blatt
// und ihre Content-Scripts in den Tabs. foxext-shim.js baut dort chrome.* nach; hier passiert alles,
// was nur nativ geht: Speicher, Tabs, Cookies, Proxy samt Anmeldung, Abrufe ohne CORS.
public class FoxExt {

    static FoxExt inst;

    private static final String SUFFIX = ".localhost";
    private static final int LOG_MAX = 400;

    final KiwiPlugin kp;
    final Activity act;
    final Context ctx;
    final Handler main = new Handler(Looper.getMainLooper());
    final ExecutorService io = Executors.newFixedThreadPool(3);
    final File root;
    final SecureRandom rnd = new SecureRandom();
    final Map<String, Ext> exts = new LinkedHashMap<>();
    final Map<Integer, Integer> opener = new HashMap<>();
    private String shim;
    private int rid = 0;

    // Proxy: je Bereich (regular / incognito_session_only) die zuletzt gesetzten Werte
    private final Map<String, JSONObject> proxyVal = new HashMap<>();
    private String proxyOwner = null;
    private String proxyHost = null;
    private int proxyPort = 0;
    private final Map<String, int[]> authTries = new HashMap<>();
    private final Map<Integer, HttpAuthHandler> authWait = new HashMap<>();

    static class Pend {
        Ext ext;
        JavaScriptReplyProxy back;
        long cb;
    }

    private final Map<Integer, Pend> pend = new HashMap<>();
    // Antwort-Kanaele der Tabs: Nachrichten dorthin gehen nur verpackt mit dem Schluessel des Tabs
    private final java.util.WeakHashMap<JavaScriptReplyProxy, Integer> tabOfProxy = new java.util.WeakHashMap<>();
    // Was Content-Scripts duerfen (wie in Chrome): Nachrichten und Speicher, sonst nichts
    private static final Set<String> CONTENT_OPS = new HashSet<>(java.util.Arrays.asList("hello", "send", "resp", "storage"));

    static class CS {
        List<String> matches = new ArrayList<>(), exclude = new ArrayList<>(), js = new ArrayList<>(), css = new ArrayList<>();
        String runAt = "document_idle";
        String code;
    }

    static class Ext {
        String id, name, version;
        File dir;
        JSONObject manifest;
        JSONObject meta;
        boolean enabled = true;
        String key;
        WebView bg;
        boolean bgReady;
        JavaScriptReplyProxy bgProxy;
        final List<String> bgQueue = new ArrayList<>();
        Dialog popup;
        WebView popupWv;
        JavaScriptReplyProxy popupProxy;
        JSONObject local = new JSONObject();
        JSONObject session = new JSONObject();
        JSONObject sync = new JSONObject();
        boolean localDirty;
        final Map<Integer, JavaScriptReplyProxy> tabProxy = new HashMap<>();
        final Map<Integer, String> tabKey = new HashMap<>();
        final List<CS> cs = new ArrayList<>();
        JSONArray menus = new JSONArray();
        final Map<Integer, String[]> badge = new HashMap<>();
        String[] gBadge = new String[]{"", "#666666", ""};
        final ArrayDeque<String> logs = new ArrayDeque<>();
    }

    FoxExt(KiwiPlugin kp, Activity act) {
        this.kp = kp;
        this.act = act;
        this.ctx = act.getApplicationContext();
        root = new File(ctx.getFilesDir(), "ext");
        root.mkdirs();
        inst = this;
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                ProxyController.getInstance().clearProxyOverride(main::post, () -> {});
            }
        } catch (Throwable e) {
            // egal
        }
        loadAll();
        main.postDelayed(this::startAll, 1200);
    }

    // ---------------------------------------------------------------- Laden, Installieren, Entfernen

    private String shim() {
        if (shim != null) return shim;
        try (InputStream in = ctx.getAssets().open("public/foxext-shim.js")) {
            shim = new String(readAll(in), StandardCharsets.UTF_8);
        } catch (Throwable e) {
            shim = "function __foxExtApi(){throw new Error('foxext-shim.js fehlt');}";
        }
        return shim;
    }

    private File listFile() {
        return new File(root, "list.json");
    }

    private void loadAll() {
        try {
            JSONArray a = new JSONArray(readText(listFile()));
            for (int i = 0; i < a.length(); i++) {
                JSONObject m = a.getJSONObject(i);
                try {
                    Ext e = open(m.getString("id"), m);
                    exts.put(e.id, e);
                } catch (Throwable x) {
                    KiwiPlugin.logTo(ctx, "Erweiterung nicht lesbar: " + m.optString("name") + " (" + x.getMessage() + ")");
                }
            }
        } catch (Throwable e) {
            // noch keine Erweiterungen
        }
    }

    private void saveList() {
        JSONArray a = new JSONArray();
        for (Ext e : exts.values()) {
            try {
                e.meta.put("id", e.id);
                e.meta.put("name", e.name);
                e.meta.put("on", e.enabled);
            } catch (Throwable x) {
                // egal
            }
            a.put(e.meta);
        }
        writeText(listFile(), a.toString());
    }

    private Ext open(String id, JSONObject meta) throws Exception {
        Ext e = new Ext();
        e.id = id;
        e.dir = new File(root, id);
        e.meta = meta == null ? new JSONObject() : meta;
        e.manifest = new JSONObject(stripBom(readText(new File(e.dir, "manifest.json"))));
        e.name = e.manifest.optString("name", id);
        if (e.name.startsWith("__MSG_")) e.name = id;
        e.version = e.manifest.optString("version", "");
        e.enabled = e.meta.optBoolean("on", true);
        e.key = token();
        try {
            e.local = new JSONObject(readText(new File(root, id + ".local.json")));
        } catch (Throwable x) {
            e.local = new JSONObject();
        }
        JSONArray c = e.manifest.optJSONArray("content_scripts");
        if (c != null) {
            for (int i = 0; i < c.length(); i++) {
                JSONObject o = c.getJSONObject(i);
                CS s = new CS();
                addAll(s.matches, o.optJSONArray("matches"));
                addAll(s.exclude, o.optJSONArray("exclude_matches"));
                addAll(s.js, o.optJSONArray("js"));
                addAll(s.css, o.optJSONArray("css"));
                s.runAt = o.optString("run_at", "document_idle");
                e.cs.add(s);
            }
        }
        return e;
    }

    private static void addAll(List<String> l, JSONArray a) {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) l.add(a.optString(i));
    }

    /** ZIP (Base64) entpacken und als Erweiterung einrichten. Liefert die ID. */
    String install(String b64) throws Exception {
        byte[] zip = Base64.decode(b64, Base64.DEFAULT);
        File tmp = new File(root, "_neu_" + System.currentTimeMillis());
        tmp.mkdirs();
        String tmpCanon = tmp.getCanonicalPath() + File.separator;
        int count = 0;
        long total = 0;
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry en;
            byte[] buf = new byte[16384];
            while ((en = z.getNextEntry()) != null) {
                String n = en.getName().replace('\\', '/');
                if (n.startsWith("/") || n.contains("../") || n.startsWith("__MACOSX/")) continue;
                File f = new File(tmp, n);
                if (!f.getCanonicalPath().startsWith(tmpCanon)) continue;
                if (en.isDirectory()) {
                    f.mkdirs();
                    continue;
                }
                if (++count > 3000) throw new Exception("Zu viele Dateien in der ZIP");
                f.getParentFile().mkdirs();
                try (OutputStream out = new FileOutputStream(f)) {
                    int r;
                    while ((r = z.read(buf)) > 0) {
                        total += r;
                        if (total > 80L * 1024 * 1024) throw new Exception("ZIP zu groß");
                        out.write(buf, 0, r);
                    }
                }
            }
        }
        // manifest.json direkt oder in genau einem Unterordner
        File base = tmp;
        if (!new File(tmp, "manifest.json").exists()) {
            File[] ks = tmp.listFiles();
            if (ks != null && ks.length == 1 && ks[0].isDirectory() && new File(ks[0], "manifest.json").exists()) base = ks[0];
            else {
                deleteTree(tmp);
                throw new Exception("Keine manifest.json in der ZIP – ist das wirklich eine Chrome-Erweiterung?");
            }
        }
        JSONObject man = new JSONObject(stripBom(readText(new File(base, "manifest.json"))));
        String name = man.optString("name", "Erweiterung");
        String id = idFor(name);
        Ext old = exts.get(id);
        if (old != null) stop(old);
        File dir = new File(root, id);
        deleteTree(dir);
        if (!base.renameTo(dir)) {
            deleteTree(tmp);
            throw new Exception("Erweiterung konnte nicht gespeichert werden");
        }
        deleteTree(tmp);
        JSONObject meta = old != null ? old.meta : new JSONObject();
        meta.put("on", true);
        if (!meta.has("pcShift")) meta.put("pcShift", 100);
        Ext e = open(id, meta);
        exts.put(id, e);
        saveList();
        log(e, "Installiert: " + e.name + " " + e.version);
        start(e);
        return id;
    }

    void remove(String id) {
        Ext e = exts.remove(id);
        if (e == null) return;
        stop(e);
        if (id.equals(proxyOwner)) clearProxy();
        deleteTree(e.dir);
        new File(root, id + ".local.json").delete();
        saveList();
    }

    void setEnabled(String id, boolean on) {
        Ext e = exts.get(id);
        if (e == null) return;
        e.enabled = on;
        saveList();
        if (on) start(e);
        else {
            stop(e);
            if (id.equals(proxyOwner)) clearProxy();
        }
    }

    void setPc(String id, String host, int shift) {
        Ext e = exts.get(id);
        if (e == null) return;
        try {
            e.meta.put("pcHost", host == null ? "" : host.trim());
            e.meta.put("pcShift", shift);
        } catch (Throwable x) {
            // egal
        }
        saveList();
        JSObject o = ev(e, "pc");
        o.put("pc", pcCfg(e));
        toBg(e, o.toString());
        toProxy(e.popupProxy, o.toString());
        log(e, host == null || host.trim().isEmpty() ? "PC-Verbindung aus" : "PC-Verbindung: " + host.trim() + " (Port +" + shift + ")");
    }

    private JSONObject pcCfg(Ext e) {
        JSONObject o = new JSONObject();
        try {
            o.put("host", e.meta.optString("pcHost", ""));
            o.put("shift", e.meta.optInt("pcShift", 100));
        } catch (Throwable x) {
            // egal
        }
        return o;
    }

    private String idFor(String name) throws Exception {
        byte[] h = MessageDigest.getInstance("SHA-256").digest(("fox:" + name).getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 16; i++) {
            sb.append((char) ('a' + ((h[i] >> 4) & 15)));
            sb.append((char) ('a' + (h[i] & 15)));
        }
        return sb.toString();
    }

    private String token() {
        byte[] b = new byte[18];
        rnd.nextBytes(b);
        return Base64.encodeToString(b, Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING);
    }

    // ---------------------------------------------------------------- Hintergrundseite

    private void startAll() {
        for (Ext e : exts.values()) if (e.enabled) start(e);
    }

    @SuppressLint("SetJavaScriptEnabled")
    void start(final Ext e) {
        if (e.bg != null || !e.enabled) return;
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
            log(e, "Diese WebView-Version ist zu alt für Erweiterungen. Bitte „Android System WebView“ aktualisieren.");
            return;
        }
        WebView wv = new WebView(act);
        setup(e, wv, "bg");
        e.bg = wv;
        e.bgReady = false;
        e.bgProxy = null;
        e.key = token();
        try {
            ViewGroup rootView = act.findViewById(android.R.id.content);
            FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(1, 1);
            wv.setAlpha(0f);
            rootView.addView(wv, 0, lp);
        } catch (Throwable x) {
            // ohne Fenster laeuft sie trotzdem
        }
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return serve(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                return !isOwn(e, r.getUrl());
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                main.postDelayed(() -> bgLoaded(e), 250);
            }
        });
        wv.loadUrl(origin(e) + "__fox/bg.html");
        log(e, "Hintergrund gestartet");
    }

    private void bgLoaded(Ext e) {
        if (e.bg == null || e.bgReady) return;
        e.bgReady = true;
        String seen = e.meta.optString("seenVersion", "");
        JSObject o = ev(e, "installed");
        if (seen.isEmpty()) o.put("reason", "install");
        else if (!seen.equals(e.version)) {
            o.put("reason", "update");
            o.put("prev", seen);
        } else o = ev(e, "startup");
        try {
            e.meta.put("seenVersion", e.version);
        } catch (Throwable x) {
            // egal
        }
        saveList();
        String first = o.toString();
        if (e.bgProxy != null) {
            post(e.bgProxy, first);
            for (String q : e.bgQueue) post(e.bgProxy, q);
            e.bgQueue.clear();
        } else e.bgQueue.add(0, first);
    }

    void stop(Ext e) {
        if (e.popup != null) {
            try {
                e.popup.dismiss();
            } catch (Throwable x) {
                // egal
            }
        }
        if (e.bg != null) {
            try {
                ViewGroup p = (ViewGroup) e.bg.getParent();
                if (p != null) p.removeView(e.bg);
                e.bg.destroy();
            } catch (Throwable x) {
                // egal
            }
        }
        e.bg = null;
        e.bgReady = false;
        e.bgProxy = null;
        e.bgQueue.clear();
        e.tabProxy.clear();
        e.session = new JSONObject();
        flushLocal(e);
    }

    void reload(Ext e) {
        stop(e);
        start(e);
    }

    @SuppressLint("SetJavaScriptEnabled")
    private void setup(final Ext e, WebView wv, final String kind) {
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_ALWAYS_ALLOW);
        s.setMediaPlaybackRequiresUserGesture(false);
        Set<String> rule = new HashSet<>();
        rule.add("http://" + e.id + SUFFIX);
        WebViewCompat.addWebMessageListener(wv, "FoxExt", rule, (view, message, src, isMain, reply) -> {
            if (!isMain) return;
            onMsg(e, kind, -1, message.getData(), reply);
        });
        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                String lv = m.messageLevel() == ConsoleMessage.MessageLevel.ERROR ? "FEHLER " : m.messageLevel() == ConsoleMessage.MessageLevel.WARNING ? "Warnung " : "";
                String src = m.sourceId() == null ? "" : m.sourceId().replace(origin(e), "");
                log(e, ("popup".equals(kind) ? "[Popup] " : "") + lv + m.message() + (lv.isEmpty() || src.isEmpty() ? "" : "  (" + src + ":" + m.lineNumber() + ")"));
                return true;
            }

            @Override
            public void onCloseWindow(WebView w) {
                if ("popup".equals(kind)) closePopup(e);
            }
        });
    }

    String origin(Ext e) {
        return "http://" + e.id + SUFFIX + "/";
    }

    private boolean isOwn(Ext e, Uri u) {
        return u != null && (e.id + SUFFIX).equals(u.getHost());
    }

    // ---------------------------------------------------------------- Popup als Blatt

    String optionsPage(Ext e) {
        String o = e.manifest.optString("options_page", "");
        JSONObject ou = e.manifest.optJSONObject("options_ui");
        if (o.isEmpty() && ou != null) o = ou.optString("page", "");
        return o == null ? "" : o.replaceAll("^/+", "");
    }

    void openOptions(String id) {
        Ext e = exts.get(id);
        if (e == null || !e.enabled) return;
        if (e.bg == null) start(e);
        String o = optionsPage(e);
        if (!o.isEmpty()) kp.extNewTab(origin(e) + o, true);
    }

    @SuppressLint("SetJavaScriptEnabled")
    void openPopup(final String id) {
        final Ext e = exts.get(id);
        if (e == null || !e.enabled) return;
        if (e.bg == null) start(e);
        if (e.popup != null) return;
        String page = popupPage(e);
        if (page.isEmpty()) {
            JSObject o = ev(e, "actionClick");
            o.put("tab", tabObj(kp.extCur()));
            toBg(e, o.toString());
            return;
        }
        final Dialog d = new Dialog(act);
        d.requestWindowFeature(Window.FEATURE_NO_TITLE);
        WebView wv = new WebView(act);
        setup(e, wv, "popup");
        wv.setBackgroundColor(Color.WHITE);
        wv.setWebViewClient(new WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return serve(r.getUrl());
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                Uri u = r.getUrl();
                if (isOwn(e, u)) return false;
                String sc = u.getScheme();
                if ("http".equals(sc) || "https".equals(sc)) {
                    closePopup(e);
                    kp.extNewTab(u.toString(), true);
                    return true;
                }
                closePopup(e);
                kp.extExternal(u.toString());
                return true;
            }
        });
        FrameLayout box = new FrameLayout(act);
        box.setBackgroundColor(Color.WHITE);
        box.addView(wv, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        d.setContentView(box);
        Window w = d.getWindow();
        if (w != null) {
            w.setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            int h = (int) (act.getResources().getDisplayMetrics().heightPixels * 0.82);
            w.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, h);
            w.setGravity(Gravity.BOTTOM);
            w.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        }
        d.setCanceledOnTouchOutside(true);
        d.setOnDismissListener(x -> {
            try {
                wv.destroy();
            } catch (Throwable t) {
                // egal
            }
            if (e.popup == d) {
                e.popup = null;
                e.popupWv = null;
                e.popupProxy = null;
            }
        });
        e.popup = d;
        e.popupWv = wv;
        e.popupProxy = null;
        wv.loadUrl(origin(e) + page.replaceAll("^/+", ""));
        d.show();
    }

    private String popupPage(Ext e) {
        String forced = e.meta.optString("popup", null);
        if (forced != null) return forced;
        JSONObject a = e.manifest.optJSONObject("action");
        if (a == null) a = e.manifest.optJSONObject("browser_action");
        if (a == null) a = e.manifest.optJSONObject("page_action");
        return a == null ? "" : a.optString("default_popup", "");
    }

    void closePopup(Ext e) {
        Dialog d = e.popup;
        if (d != null) main.post(() -> {
            try {
                d.dismiss();
            } catch (Throwable x) {
                // egal
            }
        });
    }

    // ---------------------------------------------------------------- Dateien der Erweiterung ausliefern

    /** Aufruf aus normalen Tabs: Webseiten bekommen nur, was die Erweiterung freigibt (web_accessible_resources). */
    WebResourceResponse serveTab(Uri u) {
        if (u == null || u.getHost() == null || !u.getHost().endsWith(SUFFIX)) return null;
        String id = u.getHost().substring(0, u.getHost().length() - SUFFIX.length());
        Ext e = exts.get(id);
        String p = u.getPath() == null ? "/" : Uri.decode(u.getPath()).replaceAll("^/+", "");
        if (e == null || !e.enabled || p.startsWith("__fox/") || !webAccessible(e, p)) {
            return resp(404, "text/plain", "Nicht gefunden".getBytes(StandardCharsets.UTF_8));
        }
        return serve(u);
    }

    private static boolean webAccessible(Ext e, String path) {
        JSONArray a = e.manifest.optJSONArray("web_accessible_resources");
        if (a == null) return false;
        List<String> globs = new ArrayList<>();
        for (int i = 0; i < a.length(); i++) {
            Object o = a.opt(i);
            if (o instanceof String) globs.add((String) o);
            else if (o instanceof JSONObject) addAll(globs, ((JSONObject) o).optJSONArray("resources"));
        }
        for (String g : globs) {
            g = g.replaceAll("^/+", "");
            StringBuilder re = new StringBuilder("^");
            for (char c : g.toCharArray()) re.append(c == '*' ? ".*" : Pattern.quote(String.valueOf(c)));
            if (path.matches(re.append("$").toString())) return true;
        }
        return false;
    }

    /** Fuer Hintergrund und Popup: alles unter http://<id>.localhost/ kommt aus dem Erweiterungsordner. */
    WebResourceResponse serve(Uri u) {
        try {
            if (u == null || u.getHost() == null || !u.getHost().endsWith(SUFFIX)) return null;
            String id = u.getHost().substring(0, u.getHost().length() - SUFFIX.length());
            Ext e = exts.get(id);
            if (e == null) return resp(404, "text/plain", "Erweiterung nicht installiert".getBytes(StandardCharsets.UTF_8));
            String p = u.getPath() == null ? "/" : u.getPath();
            if (p.equals("/__fox/bg.html")) return resp(200, "text/html", bgHtml(e).getBytes(StandardCharsets.UTF_8));
            if (p.equals("/__fox/boot.js")) {
                String kind = "popup".equals(u.getQueryParameter("ctx")) ? "popup" : "bg";
                return resp(200, "text/javascript", boot(e, kind).getBytes(StandardCharsets.UTF_8));
            }
            File f = new File(e.dir, Uri.decode(p).replaceAll("^/+", ""));
            if (!f.getCanonicalPath().startsWith(e.dir.getCanonicalPath() + File.separator) || !f.isFile()) {
                return resp(404, "text/plain", "Nicht gefunden".getBytes(StandardCharsets.UTF_8));
            }
            byte[] data = readAll(new FileInputStream(f));
            String mime = mime(f.getName());
            if (mime.equals("text/html")) {
                String html = new String(data, StandardCharsets.UTF_8);
                String tag = "<script src=\"/__fox/boot.js?ctx=popup\"></script>";
                Matcher m = Pattern.compile("<head[^>]*>", Pattern.CASE_INSENSITIVE).matcher(html);
                if (m.find()) html = html.substring(0, m.end()) + tag + html.substring(m.end());
                else html = tag + html;
                data = html.getBytes(StandardCharsets.UTF_8);
            }
            return resp(200, mime, data);
        } catch (Throwable x) {
            return resp(500, "text/plain", String.valueOf(x.getMessage()).getBytes(StandardCharsets.UTF_8));
        }
    }

    private String bgHtml(Ext e) {
        StringBuilder sb = new StringBuilder("<!doctype html><html><head><meta charset=\"utf-8\"><title>")
            .append(esc(e.name)).append("</title><script src=\"/__fox/boot.js?ctx=bg\"></script>");
        JSONObject b = e.manifest.optJSONObject("background");
        if (b != null) {
            String sw = b.optString("service_worker", "");
            if (!sw.isEmpty()) {
                boolean mod = "module".equals(b.optString("type"));
                sb.append("<script").append(mod ? " type=\"module\"" : "").append(" src=\"/").append(esc(sw.replaceAll("^/+", ""))).append("\"></script>");
            }
            JSONArray sc = b.optJSONArray("scripts");
            if (sc != null) for (int i = 0; i < sc.length(); i++) {
                sb.append("<script src=\"/").append(esc(sc.optString(i).replaceAll("^/+", ""))).append("\"></script>");
            }
            String page = b.optString("page", "");
            if (!page.isEmpty()) sb.append("<script>location.replace('/").append(esc(page.replaceAll("^/+", ""))).append("')</script>");
        }
        return sb.append("</head><body></body></html>").toString();
    }

    private String boot(Ext e, String kind) {
        JSONObject c = cfg(e, kind, e.key);
        return shim() + "\n;window.chrome=__foxExtApi(" + c + ");try{delete window.browser;}catch(e){}\n";
    }

    private JSONObject cfg(Ext e, String kind, String key) {
        JSONObject c = new JSONObject();
        try {
            c.put("ctx", kind);
            c.put("id", e.id);
            c.put("k", key);
            c.put("manifest", e.manifest);
            c.put("pc", pcCfg(e));
            if ("content".equals(kind)) c.put("ch", KiwiPlugin.EXT_CH);
        } catch (Throwable x) {
            // egal
        }
        return c;
    }

    private static WebResourceResponse resp(int code, String mime, byte[] data) {
        Map<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        h.put("Cache-Control", "no-store");
        String enc = mime.startsWith("text/") || mime.endsWith("json") || mime.endsWith("javascript") ? "utf-8" : null;
        String reason = code == 200 ? "OK" : code == 404 ? "Not Found" : "Error";
        return new WebResourceResponse(mime, enc, code, reason, h, new ByteArrayInputStream(data));
    }

    private static String mime(String n) {
        String l = n.toLowerCase(Locale.ROOT);
        if (l.endsWith(".html") || l.endsWith(".htm")) return "text/html";
        if (l.endsWith(".js") || l.endsWith(".mjs")) return "text/javascript";
        if (l.endsWith(".css")) return "text/css";
        if (l.endsWith(".json")) return "application/json";
        if (l.endsWith(".png")) return "image/png";
        if (l.endsWith(".jpg") || l.endsWith(".jpeg")) return "image/jpeg";
        if (l.endsWith(".gif")) return "image/gif";
        if (l.endsWith(".webp")) return "image/webp";
        if (l.endsWith(".svg")) return "image/svg+xml";
        if (l.endsWith(".ico")) return "image/x-icon";
        if (l.endsWith(".ttf")) return "font/ttf";
        if (l.endsWith(".otf")) return "font/otf";
        if (l.endsWith(".woff")) return "font/woff";
        if (l.endsWith(".woff2")) return "font/woff2";
        if (l.endsWith(".wasm")) return "application/wasm";
        if (l.endsWith(".txt")) return "text/plain";
        return "application/octet-stream";
    }

    // ---------------------------------------------------------------- Tabs: Content-Scripts und Ereignisse

    /** Bei jedem neuen Tab: Bruecke fuer Content-Scripts. */
    void attachTab(final KiwiPlugin.Tab t) {
        try {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) return;
            Set<String> all = new HashSet<>();
            all.add("*");
            WebViewCompat.addWebMessageListener(t.wv, "FoxExt", all, (view, message, src, isMain, reply) -> {
                if (!isMain) return;
                String d = message.getData();
                try {
                    JSONObject o = new JSONObject(d);
                    Ext e = exts.get(o.optString("x"));
                    if (e == null || !e.enabled) return;
                    String k = e.tabKey.get(t.id);
                    if (k == null || !k.equals(o.optString("k"))) return;
                    synchronized (tabOfProxy) {
                        tabOfProxy.put(reply, t.id);
                    }
                    onMsg(e, "content", t.id, o.has("p") ? o.getString("p") : d, reply);
                } catch (Throwable x) {
                    // unlesbar: weg damit
                }
            });
        } catch (Throwable e) {
            // ohne Erweiterungen weiter
        }
    }

    void tabOpened(int id, int from) {
        if (from > 0) opener.put(id, from);
    }

    void tabStarted(KiwiPlugin.Tab t, String url) {
        if (exts.isEmpty() || url == null) return;
        for (Ext e : exts.values()) e.tabProxy.remove(t.id);
        JSONObject ch = new JSONObject();
        try {
            ch.put("status", "loading");
            ch.put("url", url);
        } catch (Throwable x) {
            // egal
        }
        tabEvent(t, ch);
    }

    void tabUrl(KiwiPlugin.Tab t, String url) {
        if (exts.isEmpty() || url == null) return;
        JSONObject ch = new JSONObject();
        try {
            ch.put("url", url);
        } catch (Throwable x) {
            // egal
        }
        tabEvent(t, ch);
    }

    void tabCommit(KiwiPlugin.Tab t, String url) {
        inject(t, url, false);
    }

    void tabFinished(KiwiPlugin.Tab t, String url) {
        if (exts.isEmpty()) return;
        JSONObject ch = new JSONObject();
        try {
            ch.put("status", "complete");
        } catch (Throwable x) {
            // egal
        }
        tabEvent(t, ch);
        inject(t, url, true);
    }

    void tabTitle(KiwiPlugin.Tab t, String title) {
        if (exts.isEmpty()) return;
        JSONObject ch = new JSONObject();
        try {
            ch.put("title", title);
        } catch (Throwable x) {
            // egal
        }
        tabEvent(t, ch);
    }

    void tabActivated(int id) {
        for (Ext e : exts.values()) {
            if (!e.enabled) continue;
            JSObject o = ev(e, "tabActivated");
            o.put("tabId", id);
            toBg(e, o.toString());
        }
    }

    void tabClosed(int id) {
        opener.remove(id);
        for (Ext e : exts.values()) {
            e.tabProxy.remove(id);
            e.tabKey.remove(id);
            e.badge.remove(id);
            if (!e.enabled) continue;
            JSObject o = ev(e, "tabRemoved");
            o.put("tabId", id);
            toBg(e, o.toString());
        }
    }

    private void tabEvent(KiwiPlugin.Tab t, JSONObject change) {
        for (Ext e : exts.values()) {
            if (!e.enabled) continue;
            JSObject o = ev(e, "tabUpdated");
            o.put("tabId", t.id);
            o.put("change", change);
            o.put("tab", tabObj(t));
            toBg(e, o.toString());
        }
    }

    private void inject(KiwiPlugin.Tab t, String url, boolean idle) {
        if (exts.isEmpty() || t.incognito || url == null || !url.startsWith("http")) return;
        for (Ext e : exts.values()) {
            if (!e.enabled) continue;
            for (int i = 0; i < e.cs.size(); i++) {
                CS s = e.cs.get(i);
                boolean late = "document_idle".equals(s.runAt);
                if (late != idle) continue;
                if (!matches(s, url)) continue;
                String k = e.tabKey.get(t.id);
                if (k == null) {
                    k = token();
                    e.tabKey.put(t.id, k);
                }
                t.wv.evaluateJavascript(contentCode(e, s, i, k), null);
            }
        }
    }

    private String contentCode(Ext e, CS s, int n, String key) {
        if (s.code == null) {
            StringBuilder css = new StringBuilder();
            for (String c : s.css) {
                try {
                    css.append(readText(new File(e.dir, c.replaceAll("^/+", "")))).append('\n');
                } catch (Throwable x) {
                    log(e, "CSS fehlt: " + c);
                }
            }
            StringBuilder js = new StringBuilder();
            for (String f : s.js) {
                try {
                    js.append(readText(new File(e.dir, f.replaceAll("^/+", "")))).append("\n;\n");
                } catch (Throwable x) {
                    log(e, "Skript fehlt: " + f);
                }
            }
            s.code = "var __foxcss=" + JSONObject.quote(css.toString()) + ";\n"
                + "if(__foxcss){try{var __st=document.createElement('style');__st.textContent=__foxcss;(document.head||document.documentElement).appendChild(__st);}catch(e){}}\n"
                + "try{\n" + js + "\n}catch(e){console.error('[" + e.name.replace("'", "") + "]',e);}\n";
        }
        String guard = "__foxx_" + e.id + "_" + n;
        return "(function(){var W=window;if(W['" + guard + "']||!(W['" + KiwiPlugin.EXT_CH + "']||W.FoxExt))return;W['" + guard + "']=1;\n"
            + shim() + "\nvar chrome=__foxExtApi(" + cfg(e, "content", key) + "),browser=undefined;\n"
            + s.code + "})();";
    }

    private boolean matches(CS s, String url) {
        boolean ok = false;
        for (String p : s.matches) if (match(p, url)) {
            ok = true;
            break;
        }
        if (!ok) return false;
        for (String p : s.exclude) if (match(p, url)) return false;
        return true;
    }

    static boolean match(String pat, String url) {
        try {
            if (pat.equals("<all_urls>")) return url.startsWith("http://") || url.startsWith("https://");
            int se = pat.indexOf("://");
            if (se < 0) return false;
            String sc = pat.substring(0, se);
            String rest = pat.substring(se + 3);
            int sl = rest.indexOf('/');
            String host = sl < 0 ? rest : rest.substring(0, sl);
            String path = sl < 0 ? "/*" : rest.substring(sl);
            Uri u = Uri.parse(url);
            String us = u.getScheme(), uh = u.getHost();
            if (us == null || uh == null) return false;
            if (sc.equals("*")) {
                if (!us.equals("http") && !us.equals("https")) return false;
            } else if (!sc.equals(us)) return false;
            uh = uh.toLowerCase(Locale.ROOT);
            host = host.toLowerCase(Locale.ROOT);
            int colon = host.indexOf(':');
            if (colon > 0) host = host.substring(0, colon);
            if (!host.equals("*")) {
                if (host.startsWith("*.")) {
                    String b = host.substring(2);
                    if (!uh.equals(b) && !uh.endsWith("." + b)) return false;
                } else if (!uh.equals(host)) return false;
            }
            String up = u.getEncodedPath() == null ? "/" : u.getEncodedPath();
            if (u.getEncodedQuery() != null) up += "?" + u.getEncodedQuery();
            StringBuilder re = new StringBuilder("^");
            for (char c : path.toCharArray()) {
                if (c == '*') re.append(".*");
                else re.append(Pattern.quote(String.valueOf(c)));
            }
            return up.matches(re.append("$").toString());
        } catch (Throwable e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- Nachrichten aus JavaScript

    private void onMsg(Ext e, String kind, int tabId, String data, JavaScriptReplyProxy reply) {
        JSONObject m;
        try {
            m = new JSONObject(data);
        } catch (Throwable x) {
            return;
        }
        if (!"content".equals(kind) && !e.key.equals(m.optString("k"))) return;
        String op = m.optString("op");
        long cb = m.optLong("cb", 0);
        if ("content".equals(kind) && !CONTENT_OPS.contains(op)) {
            log(e, "Blockiert: Seite/Content-Script wollte \"" + op + "\"");
            if (cb > 0) err(e, reply, cb, "Not available in content scripts: " + op);
            return;
        }
        try {
            switch (op) {
                case "hello":
                    if ("bg".equals(kind)) {
                        e.bgProxy = reply;
                        if (e.bgReady) {
                            for (String q : e.bgQueue) post(reply, q);
                            e.bgQueue.clear();
                        }
                    } else if ("popup".equals(kind)) e.popupProxy = reply;
                    else e.tabProxy.put(tabId, reply);
                    break;
                case "send":
                    sendToBg(e, kind, tabId, m.opt("msg"), reply, cb);
                    break;
                case "tabsSend":
                    sendToTab(e, kind, tabId, m.optInt("tabId", -1), m.opt("msg"), reply, cb);
                    break;
                case "resp": {
                    Pend p = pend.remove(m.optInt("rid"));
                    if (p != null) {
                        JSObject o = ev(p.ext, null);
                        o.put("cb", p.cb);
                        o.put("res", m.opt("res") == null ? JSONObject.NULL : m.opt("res"));
                        post(p.back, o.toString());
                    }
                    break;
                }
                case "storage":
                    ok(e, reply, cb, storage(e, m.optString("area"), m.optString("act"), m.opt("arg")));
                    break;
                case "tabs":
                    tabs(e, m.optString("act"), m.opt("arg"), m.opt("arg2"), reply, cb, tabId);
                    break;
                case "cookies":
                    cookies(e, m.optString("act"), m.optJSONObject("arg"), reply, cb, tabId);
                    break;
                case "proxy":
                    proxy(e, m.optString("act"), m.optJSONObject("arg"), reply, cb);
                    break;
                case "authResp":
                    authAnswer(m.optInt("rid"), m.optJSONObject("res"));
                    break;
                case "action":
                    ok(e, reply, cb, action(e, m.optString("act"), m.optJSONObject("arg")));
                    break;
                case "menus":
                    e.menus = m.optJSONArray("list") == null ? new JSONArray() : m.optJSONArray("list");
                    break;
                case "fetch":
                    fetch(e, m, reply, cb);
                    break;
                case "exec": {
                    KiwiPlugin.Tab t = kp.extTab(m.optInt("tabId", tabId));
                    if (t == null || t.incognito) {
                        err(e, reply, cb, "No tab with id");
                        break;
                    }
                    t.wv.evaluateJavascript(m.optString("code"), r -> {
                        JSONArray a = new JSONArray();
                        JSONObject one = new JSONObject();
                        try {
                            one.put("frameId", 0);
                            one.put("result", r == null || r.equals("null") ? JSONObject.NULL : new JSONArray("[" + r + "]").get(0));
                        } catch (Throwable x) {
                            // egal
                        }
                        a.put(one);
                        ok(e, reply, cb, a);
                    });
                    break;
                }
                case "closePopup":
                    closePopup(e);
                    break;
                case "note": {
                    JSObject o = new JSObject();
                    o.put("text", e.name + ": " + m.optString("text"));
                    kp.extEvent("note", o);
                    break;
                }
                case "reload":
                    main.post(() -> reload(e));
                    break;
                default:
                    if (cb > 0) err(e, reply, cb, "Nicht unterstützt: " + op);
            }
        } catch (Throwable x) {
            log(e, "FEHLER bei " + op + ": " + x);
            if (cb > 0) err(e, reply, cb, String.valueOf(x.getMessage()));
        }
    }

    private JSONObject sender(Ext e, String kind, int tabId) {
        JSONObject s = new JSONObject();
        try {
            s.put("id", e.id);
            if ("content".equals(kind)) {
                KiwiPlugin.Tab t = kp.extTab(tabId);
                s.put("tab", tabObj(t));
                s.put("frameId", 0);
                s.put("url", t == null ? "" : t.url);
                s.put("origin", t == null ? "" : originOf(t.url));
            } else {
                s.put("url", origin(e) + ("popup".equals(kind) ? popupPage(e).replaceAll("^/+", "") : "__fox/bg.html"));
                s.put("origin", "http://" + e.id + SUFFIX);
            }
        } catch (Throwable x) {
            // egal
        }
        return s;
    }

    private void sendToBg(Ext e, String kind, int tabId, Object msg, JavaScriptReplyProxy back, long cb) {
        if ("bg".equals(kind)) {
            // Hintergrund an Popup (falls offen)
            if (e.popupProxy == null) {
                err(e, back, cb, "Could not establish connection. Receiving end does not exist.");
                return;
            }
            deliver(e, e.popupProxy, msg, sender(e, kind, tabId), back, cb);
            return;
        }
        if (e.bg == null) start(e);
        int r = ++rid;
        Pend p = new Pend();
        p.ext = e;
        p.back = back;
        p.cb = cb;
        pend.put(r, p);
        JSObject o = ev(e, "msg");
        o.put("rid", r);
        o.put("msg", msg == null ? JSONObject.NULL : msg);
        o.put("sender", sender(e, kind, tabId));
        toBg(e, o.toString());
        // Popup bekommt runtime.sendMessage aus Tabs ebenfalls (wie in Chrome)
        if ("content".equals(kind) && e.popupProxy != null) {
            JSObject p2 = ev(e, "msg");
            p2.put("rid", 0);
            p2.put("msg", msg == null ? JSONObject.NULL : msg);
            p2.put("sender", sender(e, kind, tabId));
            post(e.popupProxy, p2.toString());
        }
        main.postDelayed(() -> {
            Pend q = pend.remove(r);
            if (q != null) {
                JSObject t = ev(e, null);
                t.put("cb", q.cb);
                t.put("res", JSONObject.NULL);
                post(q.back, t.toString());
            }
        }, 120000);
    }

    private void sendToTab(Ext e, String kind, int from, int tabId, Object msg, JavaScriptReplyProxy back, long cb) {
        JavaScriptReplyProxy target = e.tabProxy.get(tabId);
        if (target == null) {
            err(e, back, cb, "Could not establish connection. Receiving end does not exist.");
            return;
        }
        deliver(e, target, msg, sender(e, kind, from), back, cb);
    }

    private void deliver(Ext e, JavaScriptReplyProxy target, Object msg, JSONObject sender, JavaScriptReplyProxy back, long cb) {
        int r = ++rid;
        Pend p = new Pend();
        p.ext = e;
        p.back = back;
        p.cb = cb;
        pend.put(r, p);
        JSObject o = ev(e, "msg");
        o.put("rid", r);
        o.put("msg", msg == null ? JSONObject.NULL : msg);
        o.put("sender", sender);
        post(target, o.toString());
        main.postDelayed(() -> {
            Pend q = pend.remove(r);
            if (q != null) err(e, q.back, q.cb, "The message port closed before a response was received.");
        }, 60000);
    }

    private void toBg(Ext e, String json) {
        if (!e.enabled) return;
        if (e.bg == null) start(e);
        if (e.bgProxy != null && e.bgReady) post(e.bgProxy, json);
        else {
            if (e.bgQueue.size() > 500) e.bgQueue.remove(0);
            e.bgQueue.add(json);
        }
    }

    private void toProxy(JavaScriptReplyProxy p, String json) {
        if (p != null) post(p, json);
    }

    private void broadcast(Ext e, String json) {
        toBg(e, json);
        toProxy(e.popupProxy, json);
        for (JavaScriptReplyProxy p : new ArrayList<>(e.tabProxy.values())) post(p, json);
    }

    private void post(final JavaScriptReplyProxy p, final String raw) {
        if (p == null) return;
        Integer tid;
        synchronized (tabOfProxy) {
            tid = tabOfProxy.get(p);
        }
        String out = raw;
        if (tid != null) {
            try {
                Ext e = exts.get(new JSONObject(raw).optString("x"));
                String k = e == null ? null : e.tabKey.get(tid);
                if (k == null) return;
                out = "{\"k\":" + JSONObject.quote(k) + ",\"d\":" + raw + "}";
            } catch (Throwable x) {
                return;
            }
        }
        final String json = out;
        Runnable r = () -> {
            try {
                p.postMessage(json);
            } catch (Throwable x) {
                // Seite schon weg
            }
        };
        if (Looper.myLooper() == Looper.getMainLooper()) r.run();
        else main.post(r);
    }

    private JSObject ev(Ext e, String name) {
        JSObject o = new JSObject();
        o.put("x", e.id);
        if (name != null) o.put("ev", name);
        return o;
    }

    private void ok(Ext e, JavaScriptReplyProxy back, long cb, Object res) {
        if (cb <= 0) return;
        JSObject o = ev(e, null);
        o.put("cb", cb);
        o.put("res", res == null ? JSONObject.NULL : res);
        post(back, o.toString());
    }

    private void err(Ext e, JavaScriptReplyProxy back, long cb, String msg) {
        if (cb <= 0) return;
        JSObject o = ev(e, null);
        o.put("cb", cb);
        o.put("err", msg);
        post(back, o.toString());
    }

    // ---------------------------------------------------------------- storage

    private JSONObject areaObj(Ext e, String a) {
        if ("session".equals(a)) return e.session;
        if ("sync".equals(a)) return e.sync;
        if ("managed".equals(a)) return new JSONObject();
        return e.local;
    }

    private Object storage(Ext e, String area, String act, Object arg) throws Exception {
        JSONObject s = areaObj(e, area);
        JSONObject out = new JSONObject();
        JSONObject changes = new JSONObject();
        switch (act) {
            case "get":
                if (arg == null || arg == JSONObject.NULL) {
                    Iterator<String> it = s.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        out.put(k, s.get(k));
                    }
                } else if (arg instanceof String) {
                    if (s.has((String) arg)) out.put((String) arg, s.get((String) arg));
                } else if (arg instanceof JSONArray) {
                    JSONArray a = (JSONArray) arg;
                    for (int i = 0; i < a.length(); i++) {
                        String k = a.optString(i);
                        if (s.has(k)) out.put(k, s.get(k));
                    }
                } else if (arg instanceof JSONObject) {
                    JSONObject d = (JSONObject) arg;
                    Iterator<String> it = d.keys();
                    while (it.hasNext()) {
                        String k = it.next();
                        out.put(k, s.has(k) ? s.get(k) : d.get(k));
                    }
                }
                return out;
            case "set": {
                JSONObject d = arg instanceof JSONObject ? (JSONObject) arg : new JSONObject();
                Iterator<String> it = d.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    JSONObject c = new JSONObject();
                    if (s.has(k)) c.put("oldValue", s.get(k));
                    Object v = d.get(k);
                    c.put("newValue", v);
                    s.put(k, v);
                    changes.put(k, c);
                }
                break;
            }
            case "remove": {
                List<String> ks = new ArrayList<>();
                if (arg instanceof String) ks.add((String) arg);
                else if (arg instanceof JSONArray) for (int i = 0; i < ((JSONArray) arg).length(); i++) ks.add(((JSONArray) arg).optString(i));
                for (String k : ks) {
                    if (!s.has(k)) continue;
                    JSONObject c = new JSONObject();
                    c.put("oldValue", s.get(k));
                    s.remove(k);
                    changes.put(k, c);
                }
                break;
            }
            case "clear": {
                List<String> ks = new ArrayList<>();
                Iterator<String> it = s.keys();
                while (it.hasNext()) ks.add(it.next());
                for (String k : ks) {
                    JSONObject c = new JSONObject();
                    c.put("oldValue", s.get(k));
                    s.remove(k);
                    changes.put(k, c);
                }
                break;
            }
            default:
                throw new Exception("storage." + act + " unbekannt");
        }
        if (changes.length() > 0) {
            if ("local".equals(area) || "sync".equals(area)) saveLocalSoon(e);
            JSObject o = ev(e, "storage");
            o.put("changes", changes);
            o.put("area", area);
            broadcast(e, o.toString());
        }
        return JSONObject.NULL;
    }

    private void saveLocalSoon(final Ext e) {
        if (e.localDirty) return;
        e.localDirty = true;
        main.postDelayed(() -> flushLocal(e), 400);
    }

    private void flushLocal(final Ext e) {
        e.localDirty = false;
        final String s = e.local.toString();
        io.execute(() -> writeText(new File(root, e.id + ".local.json"), s));
    }

    // ---------------------------------------------------------------- tabs

    JSONObject tabObj(KiwiPlugin.Tab t) {
        JSONObject o = new JSONObject();
        if (t == null) return o;
        try {
            o.put("id", t.id);
            o.put("index", kp.extIndex(t.id));
            o.put("windowId", 1);
            o.put("active", kp.extCurId() == t.id);
            o.put("highlighted", kp.extCurId() == t.id);
            o.put("selected", kp.extCurId() == t.id);
            o.put("pinned", false);
            o.put("audible", t.playing);
            o.put("discarded", false);
            o.put("autoDiscardable", true);
            o.put("incognito", t.incognito);
            o.put("url", t.url == null ? "" : t.url);
            o.put("title", t.title == null ? "" : t.title);
            o.put("status", t.progress < 100 ? "loading" : "complete");
            o.put("width", 400);
            o.put("height", 800);
            Integer op = opener.get(t.id);
            if (op != null) o.put("openerTabId", op);
        } catch (Throwable x) {
            // egal
        }
        return o;
    }

    private void tabs(Ext e, String act, Object arg, Object arg2, JavaScriptReplyProxy back, long cb, int fromTab) throws Exception {
        switch (act) {
            case "query": {
                JSONObject q = arg instanceof JSONObject ? (JSONObject) arg : new JSONObject();
                JSONArray out = new JSONArray();
                for (KiwiPlugin.Tab t : kp.extTabs()) {
                    if (q.has("active") && q.optBoolean("active") != (kp.extCurId() == t.id)) continue;
                    if (q.has("incognito") && q.optBoolean("incognito") != t.incognito) continue;
                    if (q.has("status") && !q.optString("status").equals(t.progress < 100 ? "loading" : "complete")) continue;
                    if (q.has("url")) {
                        Object u = q.get("url");
                        boolean hit = false;
                        if (u instanceof JSONArray) {
                            for (int i = 0; i < ((JSONArray) u).length(); i++) if (match(((JSONArray) u).optString(i), t.url)) hit = true;
                        } else hit = match(String.valueOf(u), t.url);
                        if (!hit) continue;
                    }
                    if (q.has("title") && !String.valueOf(t.title).matches(globRe(q.optString("title")))) continue;
                    out.put(tabObj(t));
                }
                ok(e, back, cb, out);
                return;
            }
            case "get": {
                KiwiPlugin.Tab t = kp.extTab(toInt(arg, -1));
                if (t == null) err(e, back, cb, "No tab with id: " + arg + ".");
                else ok(e, back, cb, tabObj(t));
                return;
            }
            case "update": {
                int id = (arg == null || arg == JSONObject.NULL) ? ("content".equals(senderKind(fromTab)) ? fromTab : kp.extCurId()) : toInt(arg, -1);
                KiwiPlugin.Tab t = kp.extTab(id);
                if (t == null) {
                    err(e, back, cb, "No tab with id: " + id + ".");
                    return;
                }
                JSONObject p = arg2 instanceof JSONObject ? (JSONObject) arg2 : new JSONObject();
                String url = p.optString("url", "");
                if (!url.isEmpty()) kp.extLoad(t, resolve(e, url));
                if (p.optBoolean("active", false) || p.optBoolean("highlighted", false)) kp.extSelect(t.id);
                ok(e, back, cb, tabObj(t));
                return;
            }
            case "create": {
                JSONObject p = arg instanceof JSONObject ? (JSONObject) arg : new JSONObject();
                String url = p.optString("url", "");
                boolean active = p.optBoolean("active", true);
                KiwiPlugin.Tab t = kp.extNewTab(url.isEmpty() ? "" : resolve(e, url), active);
                if (t == null) err(e, back, cb, "Tab konnte nicht geöffnet werden");
                else {
                    if (p.has("openerTabId")) opener.put(t.id, p.optInt("openerTabId"));
                    ok(e, back, cb, tabObj(t));
                }
                return;
            }
            case "remove": {
                JSONArray ids = arg instanceof JSONArray ? (JSONArray) arg : new JSONArray();
                for (int i = 0; i < ids.length(); i++) kp.extClose(ids.optInt(i, -1));
                ok(e, back, cb, null);
                return;
            }
            case "reload": {
                int id = (arg == null || arg == JSONObject.NULL) ? kp.extCurId() : toInt(arg, -1);
                KiwiPlugin.Tab t = kp.extTab(id);
                if (t != null) t.wv.reload();
                ok(e, back, cb, null);
                return;
            }
            default:
                err(e, back, cb, "tabs." + act + " nicht unterstützt");
        }
    }

    private String senderKind(int fromTab) {
        return fromTab > 0 ? "content" : "ext";
    }

    private String resolve(Ext e, String url) {
        if (url.matches("^[a-zA-Z][a-zA-Z0-9+.-]*:.*")) return url;
        return origin(e) + url.replaceAll("^/+", "");
    }

    private static String globRe(String g) {
        StringBuilder re = new StringBuilder("^");
        for (char c : g.toCharArray()) {
            if (c == '*') re.append(".*");
            else if (c == '?') re.append('.');
            else re.append(Pattern.quote(String.valueOf(c)));
        }
        return re.append("$").toString();
    }

    private static int toInt(Object o, int d) {
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (Throwable x) {
            return d;
        }
    }

    // ---------------------------------------------------------------- cookies

    private void cookies(Ext e, String act, JSONObject a, JavaScriptReplyProxy back, long cb, int fromTab) throws Exception {
        CookieManager cm = CookieManager.getInstance();
        if (a == null) a = new JSONObject();
        switch (act) {
            case "stores": {
                JSONArray ids = new JSONArray();
                for (KiwiPlugin.Tab t : kp.extTabs()) if (!t.incognito) ids.put(t.id);
                JSONObject st = new JSONObject();
                st.put("id", "0");
                st.put("tabIds", ids);
                ok(e, back, cb, new JSONArray().put(st));
                return;
            }
            case "getAll":
            case "get": {
                String url = a.optString("url", "");
                String dom = a.optString("domain", "").replaceAll("^\\.+", "");
                if (url.isEmpty() && !dom.isEmpty()) url = "https://" + dom + "/";
                if (url.isEmpty()) {
                    ok(e, back, cb, "get".equals(act) ? null : new JSONArray());
                    return;
                }
                String host = Uri.parse(url).getHost();
                String raw = cm.getCookie(url);
                JSONArray out = new JSONArray();
                if (raw != null) {
                    for (String part : raw.split(";")) {
                        String p = part.trim();
                        if (p.isEmpty()) continue;
                        int eq = p.indexOf('=');
                        String n = eq < 0 ? "" : p.substring(0, eq);
                        String v = eq < 0 ? p : p.substring(eq + 1);
                        if (a.has("name") && !a.optString("name").equals(n)) continue;
                        JSONObject c = new JSONObject();
                        c.put("name", n);
                        c.put("value", v);
                        c.put("domain", dom.isEmpty() ? host : dom);
                        c.put("hostOnly", dom.isEmpty());
                        c.put("path", "/");
                        c.put("secure", url.startsWith("https"));
                        c.put("httpOnly", false);
                        c.put("session", true);
                        c.put("sameSite", "unspecified");
                        c.put("storeId", "0");
                        out.put(c);
                    }
                }
                if ("get".equals(act)) ok(e, back, cb, out.length() > 0 ? out.get(0) : null);
                else ok(e, back, cb, out);
                return;
            }
            case "set": {
                String url = a.optString("url", "");
                String host = Uri.parse(url).getHost();
                if (host == null) {
                    err(e, back, cb, "Ungültige Adresse für Cookie");
                    return;
                }
                StringBuilder c = new StringBuilder();
                c.append(a.optString("name", "")).append('=').append(a.optString("value", ""));
                c.append("; Path=").append(a.optString("path", "/"));
                if (a.has("domain")) c.append("; Domain=").append(a.optString("domain"));
                if (a.optBoolean("secure", false)) c.append("; Secure");
                if (a.optBoolean("httpOnly", false)) c.append("; HttpOnly");
                String ss = a.optString("sameSite", "");
                if ("no_restriction".equals(ss)) c.append("; SameSite=None");
                else if ("lax".equals(ss)) c.append("; SameSite=Lax");
                else if ("strict".equals(ss)) c.append("; SameSite=Strict");
                if (a.has("expirationDate")) {
                    SimpleDateFormat f = new SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss 'GMT'", Locale.US);
                    f.setTimeZone(java.util.TimeZone.getTimeZone("GMT"));
                    c.append("; Expires=").append(f.format(new Date((long) (a.optDouble("expirationDate") * 1000))));
                }
                final String line = c.toString();
                final String u = url;
                final JSONObject fa = a;
                cm.setCookie(u, line, done -> {
                    cm.flush();
                    JSONObject res = new JSONObject();
                    try {
                        res.put("name", fa.optString("name"));
                        res.put("value", fa.optString("value"));
                        res.put("domain", fa.has("domain") ? fa.optString("domain") : host);
                        res.put("path", fa.optString("path", "/"));
                        res.put("secure", fa.optBoolean("secure"));
                        res.put("httpOnly", fa.optBoolean("httpOnly"));
                        res.put("hostOnly", !fa.has("domain"));
                        res.put("session", !fa.has("expirationDate"));
                        res.put("storeId", "0");
                    } catch (Throwable x) {
                        // egal
                    }
                    if (Boolean.TRUE.equals(done)) ok(e, back, cb, res);
                    else err(e, back, cb, "Cookie wurde abgelehnt");
                });
                return;
            }
            case "remove": {
                String url = a.optString("url", "");
                String name = a.optString("name", "");
                Uri u = Uri.parse(url);
                String host = u.getHost();
                if (host == null) {
                    ok(e, back, cb, null);
                    return;
                }
                String path = u.getPath() == null || u.getPath().isEmpty() ? "/" : u.getPath();
                String exp = "=; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Max-Age=0";
                List<String> doms = new ArrayList<>();
                doms.add(null);
                doms.add(host);
                String[] parts = host.split("\\.");
                for (int i = 1; i < parts.length - 1; i++) {
                    StringBuilder d = new StringBuilder();
                    for (int j = i; j < parts.length; j++) d.append(j > i ? "." : "").append(parts[j]);
                    doms.add(d.toString());
                }
                for (String d : doms) {
                    for (String p : new String[]{path, "/"}) {
                        cm.setCookie(url, name + exp + "; Path=" + p + (d == null ? "" : "; Domain=" + d));
                        cm.setCookie(url, name + exp + "; Path=" + p + "; Secure" + (d == null ? "" : "; Domain=" + d));
                    }
                }
                cm.flush();
                JSONObject res = new JSONObject();
                res.put("url", url);
                res.put("name", name);
                res.put("storeId", "0");
                ok(e, back, cb, res);
                return;
            }
            default:
                err(e, back, cb, "cookies." + act + " nicht unterstützt");
        }
    }

    // ---------------------------------------------------------------- Proxy

    private void proxy(Ext e, String act, JSONObject a, JavaScriptReplyProxy back, long cb) throws Exception {
        if (a == null) a = new JSONObject();
        String scope = a.optString("scope", "regular");
        if (a.optBoolean("incognito", false)) scope = "incognito_session_only";
        switch (act) {
            case "get": {
                JSONObject v = proxyVal.get(scope);
                JSONObject r = new JSONObject();
                boolean mine = v != null && e.id.equals(proxyOwner);
                r.put("levelOfControl", !WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE) ? "not_controllable"
                    : mine ? "controlled_by_this_extension" : proxyOwner != null && !proxyOwner.equals(e.id) ? "controlled_by_other_extensions" : "controllable_by_this_extension");
                r.put("value", mine ? v : new JSONObject().put("mode", "system"));
                r.put("incognitoSpecific", false);
                ok(e, back, cb, r);
                return;
            }
            case "set": {
                JSONObject v = a.optJSONObject("value");
                if (v == null) v = new JSONObject();
                String mode = v.optString("mode", "system");
                if (mode.equals("system") || mode.equals("direct") || mode.equals("auto_detect")) proxyVal.remove(scope);
                else proxyVal.put(scope, v);
                proxyOwner = proxyVal.isEmpty() ? null : e.id;
                applyProxy(e, back, cb);
                return;
            }
            case "clear":
                proxyVal.remove(scope);
                if (proxyVal.isEmpty()) proxyOwner = null;
                applyProxy(e, back, cb);
                return;
            default:
                err(e, back, cb, "proxy." + act + " nicht unterstützt");
        }
    }

    /** Alle Bereiche zusammen auf die WebView-Proxy-Einstellung abbilden. */
    private void applyProxy(final Ext e, final JavaScriptReplyProxy back, final long cb) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
            if (proxyVal.isEmpty()) ok(e, back, cb, null);
            else err(e, back, cb, "Diese WebView kann keinen Proxy setzen (Android System WebView aktualisieren)");
            return;
        }
        String target = null;
        List<String> domains = new ArrayList<>();
        List<String> bypass = new ArrayList<>();
        boolean all = false;
        for (JSONObject v : proxyVal.values()) {
            String mode = v.optString("mode");
            if (mode.equals("fixed_servers")) {
                JSONObject rules = v.optJSONObject("rules");
                JSONObject sp = rules == null ? null : rules.optJSONObject("singleProxy");
                if (sp == null && rules != null) sp = rules.optJSONObject("proxyForHttps");
                if (sp == null && rules != null) sp = rules.optJSONObject("proxyForHttp");
                if (sp != null) {
                    target = proxyUrl(sp.optString("scheme", "http"), sp.optString("host"), sp.optInt("port", 0));
                    all = true;
                    JSONArray bl = rules.optJSONArray("bypassList");
                    if (bl != null) for (int i = 0; i < bl.length(); i++) bypass.add(bl.optString(i));
                }
            } else if (mode.equals("pac_script")) {
                JSONObject pac = v.optJSONObject("pacScript");
                String data = pac == null ? "" : pac.optString("data", "");
                Matcher m = Pattern.compile("var\\s+rules\\s*=\\s*(\\[.*?\\]);", Pattern.DOTALL).matcher(data);
                if (!m.find()) {
                    err(e, back, cb, "Dieses PAC-Skript versteht Fox Browser nicht");
                    return;
                }
                try {
                    JSONArray rules = new JSONArray(m.group(1));
                    for (int i = 0; i < rules.length(); i++) {
                        JSONObject r = rules.getJSONObject(i);
                        String t = r.optString("target", "DIRECT").trim();
                        String[] tp = t.split("\\s+");
                        if (tp.length < 2) continue;
                        String sch = tp[0].equalsIgnoreCase("SOCKS5") || tp[0].equalsIgnoreCase("SOCKS") ? "socks5" : tp[0].equalsIgnoreCase("HTTPS") ? "https" : "http";
                        int c = tp[1].lastIndexOf(':');
                        if (c < 0) continue;
                        String nt = proxyUrl(sch, tp[1].substring(0, c), toInt(tp[1].substring(c + 1), 0));
                        if (target != null && !target.equals(nt)) {
                            log(e, "Mehrere Proxys gleichzeitig gehen hier nicht – nur der neueste gilt");
                            domains.clear();
                        }
                        target = nt;
                        JSONArray ds = r.optJSONArray("domains");
                        if (ds != null) for (int j = 0; j < ds.length(); j++) domains.add(ds.optString(j));
                    }
                    if (data.matches("(?s).*return\\s+\"PROXY [^\"]+\";\\s*\\}\\s*$")) all = true;
                } catch (Throwable x) {
                    err(e, back, cb, "PAC-Regeln unlesbar");
                    return;
                }
            }
        }
        final ProxyController pc = ProxyController.getInstance();
        if (target == null) {
            proxyHost = null;
            proxyPort = 0;
            pc.clearProxyOverride(main::post, () -> {
                log(e, "Proxy aus");
                kp.extEvent("extProxy", new JSObject());
                ok(e, back, cb, null);
            });
            return;
        }
        ProxyConfig.Builder b = new ProxyConfig.Builder().addProxyRule(target);
        if (all) {
            for (String d : bypass) b.addBypassRule(d);
            b.addBypassRule("localhost").addBypassRule("127.0.0.1").addBypassRule("*.localhost");
        } else {
            if (!WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE_REVERSE_BYPASS)) {
                err(e, back, cb, "Proxy nur für einzelne Seiten braucht eine neuere Android System WebView");
                return;
            }
            for (String d : domains) {
                if (d.isEmpty()) continue;
                b.addBypassRule(d);
                b.addBypassRule("*." + d);
            }
            b.setReverseBypassEnabled(true);
        }
        Uri pu = Uri.parse(target);
        proxyHost = pu.getHost() == null ? null : pu.getHost().toLowerCase(Locale.ROOT);
        proxyPort = pu.getPort();
        final String desc = target + (all ? " (alles)" : " für " + android.text.TextUtils.join(", ", domains));
        try {
            pc.setProxyOverride(b.build(), main::post, () -> {
                log(e, "Proxy aktiv: " + desc);
                JSObject o = new JSObject();
                o.put("on", true);
                o.put("desc", desc);
                kp.extEvent("extProxy", o);
                ok(e, back, cb, null);
            });
        } catch (Throwable x) {
            log(e, "FEHLER Proxy: " + x.getMessage());
            err(e, back, cb, "Proxy nicht gesetzt: " + x.getMessage());
        }
    }

    private static String proxyUrl(String scheme, String host, int port) {
        String h = host.contains(":") && !host.startsWith("[") ? "[" + host + "]" : host;
        return scheme + "://" + h + (port > 0 ? ":" + port : "");
    }

    void clearProxy() {
        proxyVal.clear();
        proxyOwner = null;
        proxyHost = null;
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.PROXY_OVERRIDE)) {
                ProxyController.getInstance().clearProxyOverride(main::post, () -> kp.extEvent("extProxy", new JSObject()));
            }
        } catch (Throwable x) {
            // egal
        }
    }

    /** Anmeldung am Proxy: fragt die Erweiterung (webRequest.onAuthRequired). */
    boolean auth(KiwiPlugin.Tab t, final HttpAuthHandler h, String host, String realm) {
        if (proxyOwner == null || proxyHost == null || host == null) return false;
        if (!proxyHost.equalsIgnoreCase(host)) return false;
        final Ext e = exts.get(proxyOwner);
        if (e == null || !e.enabled) return false;
        long now = System.currentTimeMillis();
        int[] tr = authTries.get(host);
        if (tr == null || now - (long) tr[1] * 1000 > 20000) {
            tr = new int[]{0, (int) (now / 1000)};
            authTries.put(host, tr);
        }
        if (++tr[0] > 3) {
            log(e, "Proxy-Anmeldung abgelehnt – Zugangsdaten passen nicht");
            h.cancel();
            return true;
        }
        final int r = ++rid;
        authWait.put(r, h);
        JSONObject d = new JSONObject();
        try {
            d.put("requestId", String.valueOf(r));
            d.put("url", t == null ? "" : t.url);
            d.put("method", "GET");
            d.put("tabId", t == null ? -1 : t.id);
            d.put("frameId", 0);
            d.put("type", "main_frame");
            d.put("isProxy", true);
            d.put("scheme", "basic");
            d.put("realm", realm == null ? "" : realm);
            JSONObject ch = new JSONObject();
            ch.put("host", host);
            ch.put("port", proxyPort);
            d.put("challenger", ch);
            d.put("timeStamp", (double) now);
        } catch (Throwable x) {
            // egal
        }
        JSObject o = ev(e, "auth");
        o.put("rid", r);
        o.put("details", d);
        toBg(e, o.toString());
        main.postDelayed(() -> {
            HttpAuthHandler w = authWait.remove(r);
            if (w != null) w.cancel();
        }, 20000);
        return true;
    }

    private void authAnswer(int r, JSONObject res) {
        HttpAuthHandler h = authWait.remove(r);
        if (h == null) return;
        JSONObject c = res == null ? null : res.optJSONObject("authCredentials");
        if (c != null) h.proceed(c.optString("username"), c.optString("password"));
        else h.cancel();
    }

    // ---------------------------------------------------------------- action (Symbol, Zaehler)

    private Object action(Ext e, String act, JSONObject a) throws Exception {
        if (a == null) a = new JSONObject();
        int tab = a.has("tabId") ? a.optInt("tabId", -1) : -1;
        String[] b = tab >= 0 ? e.badge.get(tab) : e.gBadge;
        if (b == null) {
            b = new String[]{e.gBadge[0], e.gBadge[1], e.gBadge[2]};
            if (tab >= 0) e.badge.put(tab, b);
        }
        switch (act) {
            case "setBadgeText":
                b[0] = a.optString("text", "");
                break;
            case "setBadgeBackgroundColor": {
                Object c = a.opt("color");
                if (c instanceof JSONArray) {
                    JSONArray ca = (JSONArray) c;
                    b[1] = String.format(Locale.ROOT, "#%02x%02x%02x", ca.optInt(0), ca.optInt(1), ca.optInt(2));
                } else if (c != null) b[1] = String.valueOf(c);
                break;
            }
            case "setTitle":
                b[2] = a.optString("title", "");
                break;
            case "getBadgeText":
                return b[0];
            case "getBadgeBackgroundColor":
                return new JSONArray().put(0).put(0).put(0).put(255);
            case "getTitle":
                return b[2].isEmpty() ? e.name : b[2];
            case "setPopup":
                e.meta.put("popup", a.optString("popup", ""));
                return null;
            case "getPopup":
                return origin(e) + popupPage(e).replaceAll("^/+", "");
            case "openPopup":
                main.post(() -> openPopup(e.id));
                return null;
            case "setBadgeTextColor":
                return null;
            default:
                return null;
        }
        JSObject o = new JSObject();
        o.put("id", e.id);
        o.put("tab", tab);
        o.put("text", b[0]);
        o.put("color", b[1]);
        o.put("title", b[2]);
        kp.extEvent("extBadge", o);
        return null;
    }

    // ---------------------------------------------------------------- Abrufe ohne CORS (wie host_permissions)

    private void fetch(final Ext e, final JSONObject m, final JavaScriptReplyProxy back, final long cb) {
        io.execute(() -> {
            HttpURLConnection c = null;
            try {
                String url = m.getString("url");
                String method = m.optString("method", "GET");
                JSONObject hd = m.optJSONObject("headers");
                Object bodyO = m.opt("body");
                String body = bodyO == null || bodyO == JSONObject.NULL ? null : String.valueOf(bodyO);
                boolean cred = "include".equals(m.optString("cred"));
                int hops = 0;
                while (true) {
                    c = (HttpURLConnection) new URL(url).openConnection();
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(60000);
                    c.setRequestMethod(method);
                    c.setRequestProperty("User-Agent", kp.extUa());
                    if (hd != null) {
                        Iterator<String> it = hd.keys();
                        while (it.hasNext()) {
                            String k = it.next();
                            c.setRequestProperty(k, hd.optString(k));
                        }
                    }
                    if (cred) {
                        String ck = CookieManager.getInstance().getCookie(url);
                        if (ck != null) c.setRequestProperty("Cookie", ck);
                    }
                    if (body != null && !method.equals("GET") && !method.equals("HEAD")) {
                        c.setDoOutput(true);
                        try (OutputStream os = c.getOutputStream()) {
                            os.write(body.getBytes(StandardCharsets.UTF_8));
                        }
                    }
                    int code = c.getResponseCode();
                    if (cred) {
                        List<String> sc = c.getHeaderFields().get("Set-Cookie");
                        if (sc != null) for (String s : sc) CookieManager.getInstance().setCookie(url, s);
                    }
                    if (code >= 300 && code < 400 && c.getHeaderField("Location") != null && hops++ < 10) {
                        url = new URL(new URL(url), c.getHeaderField("Location")).toString();
                        if (code == 303 || ((code == 301 || code == 302) && method.equals("POST"))) {
                            method = "GET";
                            body = null;
                        }
                        c.disconnect();
                        continue;
                    }
                    InputStream in = code >= 400 ? c.getErrorStream() : c.getInputStream();
                    byte[] data = in == null ? new byte[0] : readAll(in);
                    if (data.length > 30 * 1024 * 1024) throw new Exception("Antwort zu groß");
                    JSONObject h = new JSONObject();
                    for (Map.Entry<String, List<String>> en : c.getHeaderFields().entrySet()) {
                        if (en.getKey() == null) continue;
                        String k = en.getKey().toLowerCase(Locale.ROOT);
                        if (k.equals("set-cookie")) continue;
                        h.put(k, android.text.TextUtils.join(", ", en.getValue()));
                    }
                    JSONObject r = new JSONObject();
                    r.put("status", code);
                    r.put("statusText", c.getResponseMessage() == null ? "" : c.getResponseMessage());
                    r.put("headers", h);
                    r.put("url", url);
                    r.put("body", Base64.encodeToString(data, Base64.NO_WRAP));
                    ok(e, back, cb, r);
                    return;
                }
            } catch (Throwable x) {
                err(e, back, cb, String.valueOf(x.getMessage()));
            } finally {
                if (c != null) c.disconnect();
            }
        });
    }

    // ---------------------------------------------------------------- Fuer die Oberflaeche

    JSArray list(int curTab) {
        JSArray a = new JSArray();
        for (Ext e : exts.values()) {
            JSObject o = new JSObject();
            o.put("id", e.id);
            o.put("name", e.name);
            o.put("version", e.version);
            o.put("desc", e.manifest.optString("description", ""));
            o.put("on", e.enabled);
            o.put("running", e.bg != null);
            o.put("popup", !popupPage(e).isEmpty());
            o.put("options", !optionsPage(e).isEmpty());
            o.put("pcHost", e.meta.optString("pcHost", ""));
            o.put("pcShift", e.meta.optInt("pcShift", 100));
            o.put("icon", icon(e));
            o.put("menus", e.menus);
            JSArray cmds = new JSArray();
            JSONObject cs = e.manifest.optJSONObject("commands");
            if (cs != null) {
                Iterator<String> it = cs.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if (k.startsWith("_execute")) continue;
                    JSObject c = new JSObject();
                    c.put("name", k);
                    c.put("desc", cs.optJSONObject(k) == null ? k : cs.optJSONObject(k).optString("description", k));
                    cmds.put(c);
                }
            }
            o.put("commands", cmds);
            String[] b = e.badge.get(curTab);
            if (b == null) b = e.gBadge;
            o.put("badge", b[0]);
            o.put("badgeColor", b[1]);
            o.put("title", b[2]);
            o.put("proxy", e.id.equals(proxyOwner));
            a.put(o);
        }
        return a;
    }

    private String icon(Ext e) {
        try {
            JSONObject ic = e.manifest.optJSONObject("icons");
            String best = null;
            int bs = 0;
            if (ic != null) {
                Iterator<String> it = ic.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    int s = toInt(k, 0);
                    if (best == null || (s >= 48 && (bs < 48 || s < bs)) || (bs < 48 && s > bs)) {
                        best = ic.optString(k);
                        bs = s;
                    }
                }
            }
            if (best == null) return "";
            File f = new File(e.dir, best.replaceAll("^/+", ""));
            if (!f.isFile() || f.length() > 400000) return "";
            return "data:" + mime(f.getName()) + ";base64," + Base64.encodeToString(readAll(new FileInputStream(f)), Base64.NO_WRAP);
        } catch (Throwable x) {
            return "";
        }
    }

    String logText(String id) {
        Ext e = exts.get(id);
        if (e == null) return "";
        StringBuilder sb = new StringBuilder();
        synchronized (e.logs) {
            for (String l : e.logs) sb.append(l).append('\n');
        }
        return sb.toString();
    }

    void menuClick(String id, String menu) {
        Ext e = exts.get(id);
        if (e == null) return;
        JSObject o = ev(e, "menuClick");
        o.put("id", menu);
        o.put("tab", tabObj(kp.extCur()));
        toBg(e, o.toString());
    }

    void command(String id, String name) {
        Ext e = exts.get(id);
        if (e == null) return;
        JSObject o = ev(e, "command");
        o.put("name", name);
        o.put("tab", tabObj(kp.extCur()));
        toBg(e, o.toString());
    }

    void log(Ext e, String line) {
        String t = new SimpleDateFormat("HH:mm:ss", Locale.GERMANY).format(new Date());
        String l = line.length() > 2000 ? line.substring(0, 2000) + " …" : line;
        synchronized (e.logs) {
            e.logs.addLast(t + "  " + l);
            while (e.logs.size() > LOG_MAX) e.logs.removeFirst();
        }
    }

    // ---------------------------------------------------------------- Hilfen

    private static String originOf(String u) {
        try {
            Uri x = Uri.parse(u);
            return x.getScheme() + "://" + x.getHost() + (x.getPort() > 0 ? ":" + x.getPort() : "");
        } catch (Throwable e) {
            return "";
        }
    }

    private static String esc(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;").replace("'", "&#39;");
    }

    private static String stripBom(String s) {
        return s.startsWith("﻿") ? s.substring(1) : s;
    }

    static byte[] readAll(InputStream in) throws Exception {
        try (InputStream i = in) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int r;
            while ((r = i.read(buf)) > 0) bo.write(buf, 0, r);
            return bo.toByteArray();
        }
    }

    private static String readText(File f) throws Exception {
        return new String(readAll(new FileInputStream(f)), StandardCharsets.UTF_8);
    }

    private static void writeText(File f, String s) {
        try {
            File tmp = new File(f.getPath() + ".tmp");
            try (OutputStream o = new FileOutputStream(tmp)) {
                o.write(s.getBytes(StandardCharsets.UTF_8));
            }
            if (!tmp.renameTo(f)) {
                f.delete();
                tmp.renameTo(f);
            }
        } catch (Throwable e) {
            // egal
        }
    }

    private static void deleteTree(File f) {
        if (f == null || !f.exists()) return;
        File[] ks = f.listFiles();
        if (ks != null) for (File k : ks) deleteTree(k);
        f.delete();
    }
}
