package de.foxbrowser.app;

import android.Manifest;
import android.app.Activity;
import android.app.PictureInPictureParams;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.pm.ActivityInfo;
import android.graphics.BitmapFactory;
import android.graphics.Typeface;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import java.security.MessageDigest;
import java.util.Arrays;
import android.database.Cursor;
import android.graphics.Rect;
import android.speech.RecognizerIntent;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.PixelCopy;
import android.webkit.RenderProcessGoneDetail;
import android.content.pm.PackageInfo;
import java.io.Reader;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.io.RandomAccessFile;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import android.graphics.Paint;
import android.graphics.RectF;
import android.print.PrintAttributes;
import android.print.PrintDocumentAdapter;
import android.print.PrintManager;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.net.Uri;
import android.os.Build;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.os.Parcel;
import android.provider.MediaStore;
import android.webkit.JavascriptInterface;
import android.webkit.MimeTypeMap;
import android.provider.Settings;
import android.text.TextUtils;
import android.util.Base64;
import android.util.Rational;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.ConsoleMessage;
import android.webkit.CookieManager;
import android.webkit.GeolocationPermissions;
import android.webkit.HttpAuthHandler;
import android.webkit.JsPromptResult;
import android.webkit.JsResult;
import android.webkit.PermissionRequest;
import android.webkit.SslErrorHandler;
import android.webkit.URLUtil;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebStorage;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.net.http.SslError;
import android.widget.EditText;
import android.widget.FrameLayout;

import androidx.activity.result.ActivityResultLauncher;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.core.content.pm.ShortcutInfoCompat;
import androidx.core.content.pm.ShortcutManagerCompat;
import androidx.core.graphics.drawable.IconCompat;
import androidx.webkit.JavaScriptReplyProxy;
import androidx.webkit.WebMessageCompat;
import com.google.mlkit.vision.barcode.common.Barcode;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanner;
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions;
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.webkit.ProfileStore;
import androidx.webkit.ScriptHandler;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import android.content.SharedPreferences;
import org.json.JSONTokener;
import com.getcapacitor.JSArray;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.io.OutputStream;
import java.util.UUID;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import androidx.biometric.BiometricManager;
import androidx.biometric.BiometricPrompt;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

// Fox Browser: echte WebView-Tabs, die ueber der Oberflaeche (HTML) liegen.
// Die Oberflaeche sagt, wo (setBounds) und welcher Tab sichtbar ist; hier laeuft Laden, Werbeblocker,
// Downloads, Dunkelmodus, Userscripts, Suche auf der Seite und alles, was nur nativ geht.
@CapacitorPlugin(name = "Kiwi")
public class KiwiPlugin extends Plugin {

    static KiwiPlugin instance;
    private static final String INC_PROFILE = "fox_incognito";

    private static final String[] BUILTIN_ADS = {
        "doubleclick.net", "googlesyndication.com", "googleadservices.com", "adservice.google.com", "2mdn.net",
        "google-analytics.com", "pagead2.googlesyndication.com", "googletagservices.com", "adsystem.com",
        "amazon-adsystem.com", "adnxs.com", "adsrvr.org", "criteo.com", "criteo.net", "taboola.com", "outbrain.com",
        "pubmatic.com", "rubiconproject.com", "openx.net", "casalemedia.com", "moatads.com", "scorecardresearch.com",
        "quantserve.com", "hotjar.com", "mixpanel.com", "popads.net", "propellerads.com", "popcash.net",
        "adcolony.com", "applovin.com", "unity3d.com.ads", "mopub.com", "smaato.net", "inmobi.com",
        "exoclick.com", "juicyads.com", "trafficjunky.net", "adsterra.com", "revcontent.com", "mgid.com",
        "zedo.com", "yieldmo.com", "teads.tv", "media.net", "bidswitch.net", "adform.net", "advertising.com",
        "facebook.net", "connect.facebook.net", "ads.twitter.com", "static.ads-twitter.com", "ads.linkedin.com",
        "analytics.tiktok.com", "ads.tiktok.com", "bat.bing.com", "clarity.ms", "fullstory.com", "segment.io"
    };

    // Werbeflaechen, die nach dem Blocken leer stehen bleiben
    private static final String COSMETIC_ADS =
        "ins.adsbygoogle,[id^='google_ads_'],[id^='div-gpt-ad'],[id*='taboola'],[class*='taboola'],[id^='outbrain'],.OUTBRAIN,"
        + ".ad-slot,.ad-container,.ad-wrapper,.ad-banner,.adsbox,.advertisement,.adsbygoogle,[data-ad-slot],[data-google-query-id],"
        + "[aria-label='Advertisement'],[aria-label='Anzeige'],[aria-label='Werbung'],iframe[src*='doubleclick.net'],"
        + "iframe[src*='googlesyndication'],amp-ad,amp-embed[type='taboola'],[id^='ad-slot'],[id^='adslot'],.sticky-ad,.ad-sticky";
    // Bekannte Cookie-Banner (Consent-Tools)
    private static final String COSMETIC_COOKIES =
        "#onetrust-consent-sdk,#onetrust-banner-sdk,#CybotCookiebotDialog,#CybotCookiebotDialogBodyUnderlay,#usercentrics-root,"
        + "#usercentrics-cmp-ui,.fc-consent-root,[id^='sp_message_container'],.qc-cmp2-container,#qc-cmp2-container,#didomi-host,"
        + "#didomi-popup,.cc-window,.cc-banner,#cookie-notice,#cookie-law-info-bar,#cmpbox,#cmpbox2,.cmpboxBG,#truste-consent-track,"
        + ".truste_box_overlay,.truste_overlay,#gdpr-consent-tool-wrapper,.cookie-banner,#cookie-banner,.cookieconsent,#cookieConsent,"
        + "#CookieConsent,.consent-banner,#consent-banner,.cky-consent-container,.cky-overlay,#moove_gdpr_cookie_info_bar,"
        + ".osano-cm-window,#iubenda-cs-banner,.klaro,#BorlabsCookieBox,#borlabs-cookie,.borlabs-cookie,#tarteaucitronRoot,"
        + "#uc-banner-modal,.uc-banner-content,#cmp-app-container,.sp-message-open-overlay";

    static class BlobJob {
        String name, mime;
        OutputStream out;
        Uri uri;
        File file;
        long size;
    }

    // Versteckter Kanal fuer Content-Scripts von Erweiterungen (Name je App-Start zufaellig)
    static final String EXT_CH = "__fx" + Long.toHexString(new java.security.SecureRandom().nextLong() & Long.MAX_VALUE);

    static class Tab {
        SwipeRefreshLayout holder;
        ScriptHandler startScript;
        int id;
        WebView wv;
        boolean incognito, desktop, error;
        volatile boolean playing;
        volatile boolean media;
        boolean isolated;
        String lastClean = "";
        long lastCleanAt;
        String upgrade;
        JavaScriptReplyProxy fillProxy;
        String fillHost = "";
        volatile String url = "";
        String title = "";
        int progress;
        String mobileUa;
        String origUa;
        volatile boolean compat;
        final List<JSONObject> gmMenu = new ArrayList<>();
        volatile int blocked;
        int profile;
        volatile long userNavAt;
    }

    private FrameLayout box;
    private final Map<Integer, Tab> tabs = new HashMap<>();
    private int nextId = 1, curId = -1;
    private int bx, by, bw, bh;
    private boolean shown = true;
    private volatile boolean adblock = true;
    private boolean dark = false;
    private volatile boolean cosmetic = true;
    private volatile boolean cookies = true;
    private boolean pull = true;
    private volatile boolean pwOffer = true;
    private boolean autoPip = true;
    private volatile JSONObject sites = new JSONObject();
    private volatile boolean httpsOnly = false;
    private volatile int dataSaver = 0;
    private volatile boolean askDl = true;

    private boolean metered() {
        try {
            android.net.ConnectivityManager cm = (android.net.ConnectivityManager) getContext().getSystemService(Context.CONNECTIVITY_SERVICE);
            return cm != null && cm.isActiveNetworkMetered();
        } catch (Throwable e) {
            return false;
        }
    }
    private final Set<String> httpOk = java.util.Collections.synchronizedSet(new HashSet<>());
    private boolean inPip = false;
    private long pipExit = 0;
    private JSONObject pwData;
    private final Map<String, JSONObject> pwPending = new ConcurrentHashMap<>();
    private final Map<String, BlobJob> jobs = new ConcurrentHashMap<>();
    private volatile Set<String> blocked = new HashSet<>();
    private JSONArray scripts = new JSONArray();
    private ValueCallback<Uri[]> fileCb;
    private ActivityResultLauncher<Intent> chooser;
    private ActivityResultLauncher<String[]> permLauncher;
    private PermissionRequest pendingReq;
    private String[] pendingRes;
    private GeolocationPermissions.Callback pendingGeo;
    private String pendingOrigin;
    private View customView;
    private WebChromeClient.CustomViewCallback customCb;
    private final Handler main = new Handler(Looper.getMainLooper());
    private volatile FoxFilters filters;
    private volatile boolean useFilters = false;
    private TextToSpeech tts;
    private boolean ttsReady;
    private String ttsLast = "";
    private PluginCall voiceCall;
    private ActivityResultLauncher<Intent> voiceLauncher;
    private final ExecutorService net = Executors.newFixedThreadPool(2);
    private volatile boolean bgPlay = true, clean = true, gpc = true, forceZoom = false, landscape = true;
    private volatile int textZoom = 100;
    private boolean orientSet = false;
    // Hintergrund-Wiedergabe
    private MediaSession msess;
    private Tab mediaTab;
    private String mTitle = "", mArtist = "", mArtFor = "";
    private Bitmap mArt;
    private long mPos, mDur, mPausedAt;
    private float mRate = 1f;
    private boolean mPlaying, mHasNext, mHasPrev, serviceOn;

    // ---------------------------------------------------------------- Start

    @Override
    public void load() {
        instance = this;
        try {
            new FoxExt(this, getActivity());
        } catch (Throwable e) {
            log("Erweiterungen nicht gestartet: " + e);
        }
        try {
            chooser = getActivity().registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                ValueCallback<Uri[]> cb = fileCb;
                fileCb = null;
                if (cb == null) return;
                Uri[] res = null;
                if (r.getResultCode() == Activity.RESULT_OK && r.getData() != null) {
                    res = WebChromeClient.FileChooserParams.parseResult(r.getResultCode(), r.getData());
                }
                cb.onReceiveValue(res);
            });
        } catch (Throwable e) {
            chooser = null;
        }
        try {
            permLauncher = getActivity().registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), map -> {
                boolean all = !map.containsValue(false);
                boolean any = map.containsValue(true);
                if (pendingReq != null) {
                    if (all) pendingReq.grant(pendingRes);
                    else pendingReq.deny();
                    pendingReq = null;
                }
                if (pendingGeo != null) {
                    pendingGeo.invoke(pendingOrigin, any, false);
                    pendingGeo = null;
                }
            });
        } catch (Throwable e) {
            permLauncher = null;
        }
        try {
            voiceLauncher = getActivity().registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), r -> {
                PluginCall c = voiceCall;
                voiceCall = null;
                if (c == null) return;
                if (r.getResultCode() == Activity.RESULT_OK && r.getData() != null) {
                    ArrayList<String> l = r.getData().getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
                    if (l != null && !l.isEmpty()) {
                        JSObject o = new JSObject();
                        o.put("text", l.get(0));
                        c.resolve(o);
                        return;
                    }
                }
                c.reject("cancel");
            });
        } catch (Throwable e) {
            voiceLauncher = null;
        }
        Set<String> s = new HashSet<>();
        for (String h : BUILTIN_ADS) s.add(h);
        blocked = s;
        new Thread(() -> {
            readHostsFile();
            readFilters();
        }).start();
        main.post(this::setupShortcuts);
    }

    // Lange auf das App-Symbol druecken: Neuer Tab, Inkognito, QR-Code
    private void setupShortcuts() {
        try {
            Context c = getContext();
            List<ShortcutInfoCompat> l = new ArrayList<>();
            l.add(scInfo(c, "newtab", "Neuer Tab", "+", false));
            l.add(scInfo(c, "incognito", "Inkognito-Tab", "\uD83D\uDD76", false));
            l.add(scInfo(c, "qr", "QR-Code scannen", "", true));
            ShortcutManagerCompat.setDynamicShortcuts(c, l);
        } catch (Throwable e) {
            log("Kurzbefehle: " + e);
        }
    }

    private ShortcutInfoCompat scInfo(Context c, String id, String label, String glyph, boolean qr) {
        Bitmap b = Bitmap.createBitmap(216, 216, Bitmap.Config.ARGB_8888);
        Canvas cv = new Canvas(b);
        cv.drawColor(0xFFE8640C);
        Paint pt = new Paint(Paint.ANTI_ALIAS_FLAG);
        pt.setColor(0xFFFFFFFF);
        if (qr) {
            pt.setStyle(Paint.Style.STROKE);
            pt.setStrokeWidth(7);
            float[][] at = {{66, 66}, {122, 66}, {66, 122}};
            for (float[] a : at) {
                cv.drawRect(a[0], a[1], a[0] + 28, a[1] + 28, pt);
            }
            pt.setStyle(Paint.Style.FILL);
            for (float[] a : at) cv.drawRect(a[0] + 9, a[1] + 9, a[0] + 19, a[1] + 19, pt);
            cv.drawRect(124, 124, 136, 136, pt);
            cv.drawRect(140, 140, 152, 152, pt);
            cv.drawRect(124, 140, 132, 148, pt);
            cv.drawRect(144, 124, 152, 132, pt);
        } else {
            pt.setTextAlign(Paint.Align.CENTER);
            pt.setTypeface(Typeface.DEFAULT_BOLD);
            pt.setTextSize(glyph.equals("+") ? 96 : 70);
            Paint.FontMetrics fm = pt.getFontMetrics();
            cv.drawText(glyph, 108, 108 - (fm.ascent + fm.descent) / 2, pt);
        }
        Intent i = new Intent(c, getActivity().getClass());
        i.setAction("de.foxbrowser.SHORTCUT");
        i.putExtra("fox_shortcut", id);
        return new ShortcutInfoCompat.Builder(c, "fox_" + id)
            .setShortLabel(label)
            .setIcon(IconCompat.createWithAdaptiveBitmap(b))
            .setIntent(i)
            .build();
    }

    @Override
    protected void handleOnDestroy() {
        try {
            if (tts != null) tts.shutdown();
        } catch (Throwable e) {
            // egal
        }
        tts = null;
        super.handleOnDestroy();
    }

    // ---------------------------------------------------------------- Fehlerprotokoll

    static File logFile(Context c) {
        return new File(c.getFilesDir(), "fox.log");
    }

    static synchronized void logTo(Context c, String msg) {
        try {
            File f = logFile(c);
            if (f.length() > 300000) {
                RandomAccessFile ra = new RandomAccessFile(f, "r");
                long keep = 150000;
                byte[] b = new byte[(int) keep];
                ra.seek(f.length() - keep);
                ra.readFully(b);
                ra.close();
                FileOutputStream fo = new FileOutputStream(f, false);
                fo.write(b);
                fo.close();
            }
            String line = new SimpleDateFormat("dd.MM. HH:mm:ss", Locale.GERMANY).format(new Date()) + "  " + msg + "\n";
            FileOutputStream fo = new FileOutputStream(f, true);
            fo.write(line.getBytes(StandardCharsets.UTF_8));
            fo.close();
        } catch (Throwable e) {
            // Protokoll ist Nebensache
        }
    }

    private void log(String msg) {
        try {
            Context c = getContext();
            if (c != null) logTo(c, msg);
        } catch (Throwable e) {
            // egal
        }
    }

    @PluginMethod
    public void logGet(PluginCall call) {
        JSObject o = new JSObject();
        try {
            Context c = getContext();
            StringBuilder info = new StringBuilder();
            PackageInfo pi = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            info.append("Fox Browser ").append(pi.versionName).append(" (").append(Build.VERSION.SDK_INT >= 28 ? pi.getLongVersionCode() : pi.versionCode).append(")\n");
            info.append("Android ").append(Build.VERSION.RELEASE).append(" (API ").append(Build.VERSION.SDK_INT).append("), ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL).append("\n");
            try {
                PackageInfo wv = WebViewCompat.getCurrentWebViewPackage(c);
                if (wv != null) info.append("WebView ").append(wv.packageName).append(' ').append(wv.versionName).append("\n");
            } catch (Throwable e) {
                // ohne WebView-Version
            }
            info.append("Tabs offen: ").append(tabs.size()).append(", Werbeblocker-Hosts: ").append(blocked.size());
            FoxFilters ff = filters;
            if (ff != null) info.append(", Filterregeln: ").append(ff.netRules + ff.hostRules).append(" Netz, ").append(ff.cssRules).append(" Ausblenden");
            o.put("info", info.toString());
            File f = logFile(c);
            String text = "";
            if (f.exists()) {
                byte[] b = new byte[(int) Math.min(f.length(), 400000)];
                FileInputStream in = new FileInputStream(f);
                int off = 0, n;
                while (off < b.length && (n = in.read(b, off, b.length - off)) > 0) off += n;
                in.close();
                text = new String(b, 0, off, StandardCharsets.UTF_8);
            }
            o.put("text", text);
        } catch (Throwable e) {
            o.put("text", "Protokoll nicht lesbar: " + e.getMessage());
        }
        call.resolve(o);
    }

    @PluginMethod
    public void logAdd(PluginCall call) {
        String t = call.getString("text", "");
        if (t != null && !t.isEmpty()) log(t.length() > 3000 ? t.substring(0, 3000) : t);
        call.resolve();
    }

    @PluginMethod
    public void logClear(PluginCall call) {
        try {
            logFile(getContext()).delete();
        } catch (Throwable e) {
            // egal
        }
        call.resolve();
    }

    static void onTrim(int level) {
        if (instance == null) return;
        if (level == 10 || level == 15 || level >= 60) {
            instance.log("Wenig Arbeitsspeicher (Stufe " + level + ")");
            JSObject o = new JSObject();
            o.put("level", level);
            instance.notifyListeners("memory", o);
        }
    }

    static void deliver(Intent i) {
        if (i == null) return;
        String url = null;
        String mode = "";
        if ("de.foxbrowser.SHORTCUT".equals(i.getAction())) {
            if (instance == null) return;
            String sc = i.getStringExtra("fox_shortcut");
            i.setAction(Intent.ACTION_MAIN);
            JSObject o = new JSObject();
            o.put("url", "");
            o.put("mode", sc == null ? "newtab" : sc);
            instance.notifyListeners("intent", o, true);
            return;
        }
        if (Intent.ACTION_VIEW.equals(i.getAction()) && i.getData() != null) url = i.getData().toString();
        else if (Intent.ACTION_SEND.equals(i.getAction())) url = i.getStringExtra(Intent.EXTRA_TEXT);
        else if (Intent.ACTION_PROCESS_TEXT.equals(i.getAction())) {
            CharSequence cs = i.getCharSequenceExtra(Intent.EXTRA_PROCESS_TEXT);
            url = cs == null ? null : cs.toString();
            String cn = i.getComponent() == null ? "" : i.getComponent().getClassName();
            mode = cn.endsWith("FoxTranslateText") ? "translate" : "search";
        }
        if (url == null || url.isEmpty() || instance == null) return;
        i.setAction(Intent.ACTION_MAIN);
        JSObject o = new JSObject();
        o.put("url", url);
        o.put("mode", mode);
        instance.notifyListeners("intent", o, true);
    }

    // ---------------------------------------------------------------- Bild-im-Bild

    private static final String ORIENT_JS =
        "(function(){try{var e=document.fullscreenElement||document.webkitFullscreenElement;if(e&&e.tagName==='IFRAME')return 'frame';"
        + "var v=e?(e.tagName==='VIDEO'?e:e.querySelector('video')):null;if(!v){var vs=document.querySelectorAll('video');"
        + "for(var i=0;i<vs.length;i++)if(!vs[i].paused){v=vs[i];break}}return v&&v.videoWidth?v.videoWidth+'x'+v.videoHeight:''}catch(x){return ''}})()";

    private static final String PIP_JS =
        "(function(on){var o=document.getElementById('fox-pip');if(o)o.remove();"
        + "[].forEach.call(document.querySelectorAll('[data-foxpip],[data-foxpipa]'),function(e){e.removeAttribute('data-foxpip');e.removeAttribute('data-foxpipa')});"
        + "if(!on)return 'off';"
        + "function pick(list,vid){var best=null,sc=-1;list.forEach(function(v){var r=v.getBoundingClientRect();var s=r.width*r.height+(vid&&!v.paused?1e9:0);if(s>sc&&r.width>40){sc=s;best=v}});return best}"
        + "var v=pick([].slice.call(document.querySelectorAll('video')),true),isv=!!v;"
        + "if(!v)v=pick([].slice.call(document.querySelectorAll('iframe')),false);"
        + "if(!v)return 'none';var r0=v.getBoundingClientRect();v.setAttribute('data-foxpip','1');"
        + "for(var a=v.parentElement;a&&a!==document.documentElement;a=a.parentElement)a.setAttribute('data-foxpipa','1');"
        + "var s=document.createElement('style');s.id='fox-pip';"
        + "s.textContent='[data-foxpip]{position:fixed!important;left:0!important;top:0!important;right:auto!important;bottom:auto!important;width:100vw!important;height:100vh!important;"
        + "max-width:none!important;max-height:none!important;min-width:0!important;z-index:2147483647!important;background:#000!important;object-fit:contain!important;"
        + "transform:none!important;margin:0!important;border:0!important}"
        + "[data-foxpipa]{transform:none!important;filter:none!important;contain:none!important;will-change:auto!important;overflow:visible!important;z-index:2147483647!important}"
        + "html,body{overflow:hidden!important}';"
        + "document.documentElement.appendChild(s);"
        + "if(isv){try{if(v.paused)v.play()}catch(e){}return (v.videoWidth||16)+'x'+(v.videoHeight||9)}"
        + "return Math.round(r0.width)+'x'+Math.round(r0.height)})";

    class FoxMedia {
        private final Tab t;

        FoxMedia(Tab t) {
            this.t = t;
        }

        @JavascriptInterface
        public void state(boolean p) {
            boolean ch = t.playing != p;
            t.playing = p;
            main.post(() -> {
                updateAutoPip();
                if (ch && tabs.get(t.id) == t) emit(t);
            });
        }

        @JavascriptInterface
        public void media(final boolean p, final String title, final String artist, final String art,
                          final double pos, final double dur, final double rate, final boolean next, final boolean prev) {
            main.post(() -> mediaReport(t, p, title, artist, art, pos, dur, rate, next, prev));
        }
    }

    // ---------------------------------------------------------------- Hintergrund-Wiedergabe

    private static boolean fin(double d) {
        return !Double.isNaN(d) && !Double.isInfinite(d);
    }

    private void mediaReport(Tab t, boolean p, String title, String artist, String art, double pos, double dur, double rate,
                             boolean nx, boolean pv) {
        if (tabs.get(t.id) != t) return;
        boolean ch = t.media != p;
        t.media = p;
        if (ch) emit(t);
        if (!p && mediaTab != t) return;
        if (p) mediaTab = t;
        mPlaying = p;
        String host = pwHost(t.url);
        if (t.incognito) {
            mTitle = "Inkognito-Tab";
            mArtist = "Fox Browser";
            art = "";
        } else {
            mTitle = title != null && !title.trim().isEmpty() ? title.trim() : (t.title != null && !t.title.isEmpty() ? t.title : host);
            mArtist = artist != null && !artist.trim().isEmpty() ? artist.trim() : host;
        }
        mPos = fin(pos) && pos > 0 ? (long) (pos * 1000) : 0;
        mDur = fin(dur) && dur > 0 ? (long) (dur * 1000) : 0;
        mRate = fin(rate) && rate > 0 ? (float) rate : 1f;
        mHasNext = nx;
        mHasPrev = pv;
        if (p) {
            mPausedAt = 0;
        } else {
            mPausedAt = System.currentTimeMillis();
            final long at = mPausedAt;
            main.postDelayed(() -> {
                if (!mPlaying && mPausedAt == at) mediaStop();
            }, 10 * 60 * 1000);
        }
        String a = art == null ? "" : art;
        if (!a.equals(mArtFor)) {
            mArtFor = a;
            mArt = null;
            if (a.startsWith("http")) loadArt(a);
        }
        mediaRefresh();
    }

    private void loadArt(final String u) {
        net.execute(() -> {
            try {
                HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
                c.setConnectTimeout(6000);
                c.setReadTimeout(8000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) FoxBrowser");
                InputStream in = c.getInputStream();
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > 3000000) break;
                }
                in.close();
                byte[] d = bo.toByteArray();
                BitmapFactory.Options o = new BitmapFactory.Options();
                o.inJustDecodeBounds = true;
                BitmapFactory.decodeByteArray(d, 0, d.length, o);
                int sz = 1;
                while (Math.max(o.outWidth, o.outHeight) / sz > 640) sz *= 2;
                o = new BitmapFactory.Options();
                o.inSampleSize = sz;
                final Bitmap b = BitmapFactory.decodeByteArray(d, 0, d.length, o);
                if (b == null) return;
                main.post(() -> {
                    if (!u.equals(mArtFor)) return;
                    mArt = b;
                    mediaRefresh();
                });
            } catch (Throwable e) {
                // ohne Bild
            }
        });
    }

    private void mediaRefresh() {
        Tab t = mediaTab;
        if (t == null || !bgPlay || tabs.get(t.id) != t) {
            mediaStop();
            return;
        }
        try {
            if (msess == null) {
                msess = new MediaSession(getContext(), "FoxBrowser");
                msess.setCallback(new MediaSession.Callback() {
                    @Override
                    public void onPlay() {
                        doMedia("play");
                    }

                    @Override
                    public void onPause() {
                        doMedia("pause");
                    }

                    @Override
                    public void onStop() {
                        doMedia("stop");
                    }

                    @Override
                    public void onFastForward() {
                        doMedia("ff");
                    }

                    @Override
                    public void onRewind() {
                        doMedia("rew");
                    }

                    @Override
                    public void onSkipToNext() {
                        doMedia("next");
                    }

                    @Override
                    public void onSkipToPrevious() {
                        doMedia("prev");
                    }

                    @Override
                    public void onSeekTo(long pos) {
                        Tab m = mediaTab;
                        if (m != null && tabs.get(m.id) == m)
                            m.wv.evaluateJavascript("window.__foxMedia&&__foxMedia('seekto'," + (pos / 1000.0) + ")", null);
                    }

                    @Override
                    public void onCustomAction(String action, Bundle extras) {
                        doMedia(action);
                    }
                }, main);
            }
            MediaMetadata.Builder mb = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, mTitle)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, mArtist);
            if (mDur > 0) mb.putLong(MediaMetadata.METADATA_KEY_DURATION, mDur);
            if (mArt != null) mb.putBitmap(MediaMetadata.METADATA_KEY_ART, mArt);
            msess.setMetadata(mb.build());
            long acts = PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                | PlaybackState.ACTION_STOP | PlaybackState.ACTION_FAST_FORWARD | PlaybackState.ACTION_REWIND;
            if (mDur > 0) acts |= PlaybackState.ACTION_SEEK_TO;
            if (mHasNext) acts |= PlaybackState.ACTION_SKIP_TO_NEXT;
            if (mHasPrev) acts |= PlaybackState.ACTION_SKIP_TO_PREVIOUS;
            PlaybackState.Builder pb = new PlaybackState.Builder()
                .setActions(acts)
                .setState(mPlaying ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, mPos, mPlaying ? mRate : 0f);
            if (!mHasPrev) pb.addCustomAction(new PlaybackState.CustomAction.Builder("rew", "10 s zurück", android.R.drawable.ic_media_rew).build());
            if (!mHasNext) pb.addCustomAction(new PlaybackState.CustomAction.Builder("ff", "10 s vor", android.R.drawable.ic_media_ff).build());
            msess.setPlaybackState(pb.build());
            if (!msess.isActive()) msess.setActive(true);
        } catch (Throwable e) {
            log("Mediensteuerung: " + e);
            return;
        }
        Context c = getContext();
        if (serviceOn) {
            try {
                Notification n = buildNotif(c);
                ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).notify(FoxMediaService.NID, n);
            } catch (Throwable e) {
                // egal
            }
        } else if (mPlaying) {
            try {
                ContextCompat.startForegroundService(c, new Intent(c, FoxMediaService.class));
                serviceOn = true;
            } catch (Throwable e) {
                log("Hintergrund-Wiedergabe: " + e);
            }
        }
    }

    private void mediaStop() {
        mediaTab = null;
        mPlaying = false;
        mArt = null;
        mArtFor = "";
        mPausedAt = 0;
        if (msess != null) {
            try {
                msess.setActive(false);
                msess.release();
            } catch (Throwable e) {
                // egal
            }
            msess = null;
        }
        Context c = getContext();
        if (serviceOn) {
            try {
                c.stopService(new Intent(c, FoxMediaService.class));
            } catch (Throwable e) {
                // egal
            }
            serviceOn = false;
        }
        try {
            ((NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE)).cancel(FoxMediaService.NID);
        } catch (Throwable e) {
            // egal
        }
    }

    private void doMedia(String a) {
        Tab t = mediaTab;
        if ("stop".equals(a)) {
            if (t != null && tabs.get(t.id) == t) t.wv.evaluateJavascript("window.__foxMedia&&__foxMedia('pause')", null);
            mediaStop();
            return;
        }
        if (t == null || tabs.get(t.id) != t) {
            mediaStop();
            return;
        }
        String js;
        switch (a) {
            case "play":
                js = "'play',0";
                break;
            case "pause":
                js = "'pause',0";
                break;
            case "toggle":
                js = "'toggle',0";
                break;
            case "ff":
                js = "'seek',10";
                break;
            case "rew":
                js = "'seek',-10";
                break;
            case "next":
                js = "'next',0";
                break;
            case "prev":
                js = "'prev',0";
                break;
            default:
                return;
        }
        t.wv.evaluateJavascript("window.__foxMedia&&__foxMedia(" + js + ")", null);
    }

    static void mediaCommand(final String a) {
        final KiwiPlugin p = instance;
        if (p == null) return;
        p.main.post(() -> p.doMedia(a));
    }

    static void mediaServiceOn(boolean on) {
        final KiwiPlugin p = instance;
        if (p == null) return;
        p.main.post(() -> p.serviceOn = on);
    }

    static Notification mediaNotification(Context c) {
        KiwiPlugin p = instance;
        if (p == null || p.mediaTab == null || p.msess == null) return null;
        try {
            return p.buildNotif(c);
        } catch (Throwable e) {
            return null;
        }
    }

    private PendingIntent mediaPi(Context c, String a) {
        Intent i = new Intent(c, FoxMediaService.class).setAction(a);
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        return PendingIntent.getService(c, a.hashCode(), i, fl);
    }

    @SuppressWarnings("deprecation")
    private Notification buildNotif(Context c) {
        NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        Notification.Builder b;
        if (Build.VERSION.SDK_INT >= 26) {
            if (nm.getNotificationChannel(FoxMediaService.CH) == null) {
                NotificationChannel ch = new NotificationChannel(FoxMediaService.CH, "Wiedergabe", NotificationManager.IMPORTANCE_LOW);
                ch.setDescription("Musik und Videos, die im Hintergrund weiterlaufen");
                ch.setShowBadge(false);
                nm.createNotificationChannel(ch);
            }
            b = new Notification.Builder(c, FoxMediaService.CH);
        } else {
            b = new Notification.Builder(c);
        }
        int fl = PendingIntent.FLAG_UPDATE_CURRENT | (Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0);
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open != null) b.setContentIntent(PendingIntent.getActivity(c, 7, open, fl));
        b.setSmallIcon(mPlaying ? android.R.drawable.ic_media_play : android.R.drawable.ic_media_pause)
            .setContentTitle(mTitle)
            .setContentText(mArtist)
            .setOngoing(mPlaying)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setDeleteIntent(mediaPi(c, "stop"));
        if (mArt != null) b.setLargeIcon(mArt);
        b.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_rew, "10 s zurück", mediaPi(c, "rew")).build());
        b.addAction(new Notification.Action.Builder(mPlaying ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
            mPlaying ? "Pause" : "Abspielen", mediaPi(c, mPlaying ? "pause" : "play")).build());
        b.addAction(new Notification.Action.Builder(android.R.drawable.ic_media_ff, "10 s vor", mediaPi(c, "ff")).build());
        b.addAction(new Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Beenden", mediaPi(c, "stop")).build());
        b.setStyle(new Notification.MediaStyle().setMediaSession(msess.getSessionToken()).setShowActionsInCompactView(0, 1, 2));
        return b.build();
    }

    private void mediaGoneFor(Tab t) {
        t.media = false;
        t.playing = false;
        if (mediaTab == t) mediaStop();
    }

    // ---------------------------------------------------------------- Tracking-Parameter

    private static final Set<String> TRACK = new HashSet<>(Arrays.asList(
        "fbclid", "gclid", "gclsrc", "dclid", "gbraid", "wbraid", "msclkid", "yclid", "twclid", "ttclid", "igshid", "igsh",
        "mc_cid", "mc_eid", "_hsenc", "_hsmi", "__hssc", "__hstc", "__hsfp", "hsctatracking", "mkt_tok", "oly_anon_id",
        "oly_enc_id", "vero_id", "vero_conv", "wickedid", "li_fat_id", "srsltid", "_ga", "_gl", "ref_src", "guce_referrer",
        "guce_referrer_sig", "_branch_match_id", "_branch_referrer", "s_kwcid", "ef_id", "epik", "rb_clickid",
        "pk_campaign", "pk_kwd", "pk_keyword", "pk_source", "pk_medium", "pk_content", "pk_cid"));

    static String cleanUrl(String u) {
        try {
            int q = u.indexOf('?');
            if (q < 0) return u;
            int h = u.indexOf('#', q);
            String base = u.substring(0, q);
            String query = h < 0 ? u.substring(q + 1) : u.substring(q + 1, h);
            String frag = h < 0 ? "" : u.substring(h);
            String host = pwHost(u);
            boolean si = host.endsWith("youtube.com") || host.equals("youtu.be") || host.endsWith("spotify.com");
            StringBuilder sb = new StringBuilder();
            boolean changed = false;
            for (String part : query.split("&", -1)) {
                int e = part.indexOf('=');
                String k = (e < 0 ? part : part.substring(0, e)).toLowerCase(Locale.ROOT);
                if (TRACK.contains(k) || k.startsWith("utm_") || k.startsWith("hsa_") || k.startsWith("mtm_") || (si && k.equals("si"))) {
                    changed = true;
                    continue;
                }
                if (part.isEmpty()) continue;
                if (sb.length() > 0) sb.append('&');
                sb.append(part);
            }
            if (!changed) return u;
            return base + (sb.length() > 0 ? "?" + sb : "") + frag;
        } catch (Throwable e) {
            return u;
        }
    }

    // Kompatibel-Modus: gilt fuer die Seite und alle ihre Unterseiten (z. B. ticketmaster.com auch fuer auth.ticketmaster.com)
    private boolean compatFor(String url) {
        if (url == null || !url.startsWith("http")) return false;
        String h = pwHost(url);
        JSONObject all = sites;
        while (!h.isEmpty()) {
            JSONObject o = all.optJSONObject(h);
            if (o != null && o.optBoolean("cm", false)) return true;
            int i = h.indexOf('.');
            if (i < 0 || h.indexOf('.', i + 1) < 0) return false;
            h = h.substring(i + 1);
        }
        return false;
    }

    // Vor dem Laden: passende Kennung setzen, dann die Zusatz-Kopfzeilen fuer diese Adresse
    private Map<String, String> prepLoad(Tab t, String url) {
        boolean cm = compatFor(url);
        if (cm != t.compat) {
            t.compat = cm;
            applyUa(t);
        }
        return extraHeaders(url);
    }

    private Map<String, String> extraHeaders(String url) {
        Map<String, String> m = new HashMap<>();
        if (gpc && !compatFor(url)) {
            m.put("Sec-GPC", "1");
            m.put("DNT", "1");
        }
        return m;
    }

    private boolean pipSupported() {
        return Build.VERSION.SDK_INT >= 26 && getContext().getPackageManager().hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE);
    }

    private PictureInPictureParams pipParams(int w, int h, boolean auto) {
        if (w <= 0 || h <= 0) {
            w = 16;
            h = 9;
        }
        double r = (double) w / h;
        if (r > 2.39) {
            w = 239;
            h = 100;
        } else if (r < 0.42) {
            w = 42;
            h = 100;
        }
        PictureInPictureParams.Builder b = new PictureInPictureParams.Builder().setAspectRatio(new Rational(w, h));
        if (Build.VERSION.SDK_INT >= 31) {
            b.setAutoEnterEnabled(auto);
            b.setSeamlessResizeEnabled(true);
        }
        return b.build();
    }

    private void updateAutoPip() {
        if (Build.VERSION.SDK_INT < 31 || !pipSupported()) return;
        try {
            Tab t = tabs.get(curId);
            boolean on = autoPip && t != null && t.playing && customView == null;
            getActivity().setPictureInPictureParams(pipParams(16, 9, on));
        } catch (Throwable e) {
            // egal
        }
    }

    private void applyPipLayout(boolean on) {
        Tab t = tabs.get(curId);
        if (t == null) return;
        if (on) {
            t.holder.setLayoutParams(new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            t.holder.setVisibility(View.VISIBLE);
            t.holder.setEnabled(false);
            if (customView == null) t.wv.evaluateJavascript(PIP_JS + "(true)", null);
        } else {
            t.wv.evaluateJavascript(PIP_JS + "(false)", null);
            t.holder.setEnabled(pull);
            place(t);
            applyVisibility();
        }
    }

    static void onPip(boolean on) {
        if (instance == null) return;
        instance.inPip = on;
        if (!on) instance.pipExit = System.currentTimeMillis();
        instance.applyPipLayout(on);
        JSObject o = new JSObject();
        o.put("on", on);
        instance.notifyListeners("pip", o);
    }

    // Unter Android 12 gibt es kein automatisches Bild-im-Bild: beim Verlassen selbst starten
    static void onLeave(Activity a) {
        if (instance == null || Build.VERSION.SDK_INT >= 31 || !instance.autoPip || !instance.pipSupported()) return;
        Tab t = instance.tabs.get(instance.curId);
        if (t == null || !t.playing) return;
        try {
            a.enterPictureInPictureMode(instance.pipParams(16, 9, false));
        } catch (Throwable e) {
            // egal
        }
    }

    // Bild-im-Bild-Fenster weggewischt: Video anhalten
    static void onStopped() {
        if (instance == null || System.currentTimeMillis() - instance.pipExit > 2000) return;
        Tab t = instance.tabs.get(instance.curId);
        if (t != null) t.wv.evaluateJavascript("document.querySelectorAll('video').forEach(function(v){try{v.pause()}catch(e){}})", null);
    }

    @PluginMethod
    public void pip(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            if (!pipSupported()) {
                call.reject("unsupported");
                return;
            }
            Tab t = tabs.get(id);
            if (t == null) {
                call.reject("none");
                return;
            }
            curId = id;
            t.holder.setVisibility(View.VISIBLE);
            t.wv.evaluateJavascript(PIP_JS + "(true)", v -> {
                String r = v == null ? "" : v.replace("\"", "");
                if (r.equals("none") || r.isEmpty() || r.equals("null")) {
                    t.wv.evaluateJavascript(PIP_JS + "(false)", null);
                    applyVisibility();
                    call.reject("none");
                    return;
                }
                int w = 16, h = 9;
                try {
                    String[] p = r.split("x");
                    w = Integer.parseInt(p[0]);
                    h = Integer.parseInt(p[1]);
                } catch (Throwable e) {
                    // 16:9
                }
                try {
                    boolean ok = getActivity().enterPictureInPictureMode(pipParams(w, h, false));
                    if (ok) call.resolve();
                    else call.reject("unsupported");
                } catch (Throwable e) {
                    t.wv.evaluateJavascript(PIP_JS + "(false)", null);
                    applyVisibility();
                    call.reject("unsupported");
                }
            });
        });
    }

    static void onBack(Activity a) {
        if (instance == null) {
            a.finish();
            return;
        }
        if (instance.customView != null) {
            instance.hideCustom();
            return;
        }
        instance.notifyListeners("back", new JSObject());
    }

    private void ui(Runnable r) {
        getActivity().runOnUiThread(r);
    }

    // ---------------------------------------------------------------- Werbeblocker

    private File hostsFile() {
        return new File(getContext().getFilesDir(), "hosts.txt");
    }

    private void readHostsFile() {
        try {
            File f = hostsFile();
            if (!f.exists()) return;
            Set<String> s = new HashSet<>();
            for (String h : BUILTIN_ADS) s.add(h);
            BufferedReader r = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                int c = line.indexOf('#');
                if (c >= 0) line = line.substring(0, c);
                line = line.trim();
                if (line.isEmpty()) continue;
                String[] p = line.split("\\s+");
                if (p.length >= 2 && (p[0].equals("0.0.0.0") || p[0].equals("127.0.0.1")) && !p[1].equals("localhost")
                    && !p[1].equals("0.0.0.0") && !p[1].equals("local") && !p[1].equals("broadcasthost")) s.add(p[1].toLowerCase());
            }
            r.close();
            blocked = s;
        } catch (Throwable e) {
            // eingebaute Liste bleibt
        }
    }

    private boolean isBlocked(String host) {
        if (host == null) return false;
        Set<String> s = blocked;
        String h = host.toLowerCase();
        while (true) {
            if (s.contains(h)) return true;
            int i = h.indexOf('.');
            if (i < 0 || h.indexOf('.', i + 1) < 0) return false;
            h = h.substring(i + 1);
        }
    }

    @PluginMethod
    public void loadHosts(final PluginCall call) {
        new Thread(() -> {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL("https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts").openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(30000);
                c.setRequestProperty("User-Agent", "FoxBrowser");
                if (c.getResponseCode() != 200) {
                    call.reject("HTTP " + c.getResponseCode());
                    return;
                }
                File tmp = new File(getContext().getFilesDir(), "hosts.tmp");
                InputStream in = c.getInputStream();
                FileOutputStream fo = new FileOutputStream(tmp);
                byte[] buf = new byte[32768];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0) {
                    fo.write(buf, 0, n);
                    total += n;
                }
                fo.close();
                in.close();
                if (total < 50000) {
                    call.reject("Liste zu klein");
                    return;
                }
                tmp.renameTo(hostsFile());
                readHostsFile();
                JSObject o = new JSObject();
                o.put("count", blocked.size());
                call.resolve(o);
            } catch (Exception e) {
                call.reject(String.valueOf(e.getMessage()));
            } finally {
                if (c != null) c.disconnect();
            }
        }).start();
    }

    @PluginMethod
    public void info(PluginCall call) {
        JSObject o = new JSObject();
        o.put("blocked", blocked.size());
        o.put("tabs", tabs.size());
        FoxFilters ff = filters;
        o.put("filters", ff == null ? 0 : ff.netRules + ff.hostRules + ff.cssRules);
        call.resolve(o);
    }

    // ---------------------------------------------------------------- Filterlisten (EasyList)

    private static final String[][] FILTER_URLS = {
        {"https://easylist.to/easylist/easylist.txt", "https://easylist-downloads.adblockplus.org/easylist.txt"},
        {"https://easylist.to/easylistgermany/easylistgermany.txt", "https://easylist-downloads.adblockplus.org/easylistgermany.txt"}
    };

    private File filterFile(int i) {
        return new File(getContext().getFilesDir(), "filter" + i + ".txt");
    }

    private void readFilters() {
        try {
            List<Reader> l = new ArrayList<>();
            for (int i = 0; i < FILTER_URLS.length; i++) {
                File f = filterFile(i);
                if (f.exists() && f.length() > 0) l.add(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
            }
            if (l.isEmpty()) return;
            long t0 = System.currentTimeMillis();
            FoxFilters ff = FoxFilters.parse(l);
            filters = ff;
            log("Filterlisten geladen: " + ff.hostRules + " Hosts, " + ff.netRules + " Muster, " + ff.cssRules + " Ausblend-Regeln in "
                + (System.currentTimeMillis() - t0) + " ms");
        } catch (Throwable e) {
            log("Filterlisten nicht lesbar: " + e);
        }
    }

    private boolean fetchTo(String[] urls, File dest) {
        for (String u : urls) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(u).openConnection();
                c.setConnectTimeout(15000);
                c.setReadTimeout(40000);
                c.setRequestProperty("User-Agent", "FoxBrowser");
                if (c.getResponseCode() != 200) continue;
                File tmp = new File(dest.getPath() + ".tmp");
                InputStream in = c.getInputStream();
                FileOutputStream fo = new FileOutputStream(tmp);
                byte[] buf = new byte[32768];
                int n;
                long total = 0;
                while ((n = in.read(buf)) > 0) {
                    fo.write(buf, 0, n);
                    total += n;
                }
                fo.close();
                in.close();
                BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(tmp), StandardCharsets.UTF_8));
                String first = br.readLine();
                br.close();
                if (total < 10000 || first == null || !first.contains("Adblock")) {
                    tmp.delete();
                    continue;
                }
                if (tmp.renameTo(dest)) return true;
            } catch (Throwable e) {
                log("Filterliste " + u + ": " + e.getMessage());
            } finally {
                if (c != null) c.disconnect();
            }
        }
        return false;
    }

    @PluginMethod
    public void loadFilters(final PluginCall call) {
        new Thread(() -> {
            int ok = 0;
            for (int i = 0; i < FILTER_URLS.length; i++) if (fetchTo(FILTER_URLS[i], filterFile(i))) ok++;
            if (ok == 0 && filters == null) {
                call.reject("Listen nicht erreichbar");
                return;
            }
            readFilters();
            FoxFilters ff = filters;
            JSObject o = new JSObject();
            o.put("lists", ok);
            o.put("net", ff == null ? 0 : ff.netRules + ff.hostRules);
            o.put("css", ff == null ? 0 : ff.cssRules);
            call.resolve(o);
        }).start();
    }

    private WebResourceResponse emptyResponse() {
        return new WebResourceResponse("text/plain", "utf-8", new ByteArrayInputStream(new byte[0]));
    }

    private void injectFilterCss(WebView v, String url) {
        FoxFilters ff = filters;
        if (ff == null || !useFilters || url == null || !url.startsWith("http") || !siteFlag(url, "ab", adblock)) return;
        try {
            String h = Uri.parse(url).getHost();
            if (h == null) return;
            String css = ff.css(h);
            if (css.isEmpty()) return;
            v.evaluateJavascript("(function(c){if(document.getElementById('fox-fl'))return;var s=document.createElement('style');s.id='fox-fl';s.textContent=c;"
                + "(document.head||document.documentElement).appendChild(s)})(" + JSONObject.quote(css) + ")", null);
        } catch (Throwable e) {
            // ohne Ausblenden weiter
        }
    }

    // ---------------------------------------------------------------- Tabs

    private FrameLayout box() {
        if (box == null) {
            ViewGroup parent = (ViewGroup) getBridge().getWebView().getParent();
            box = new FrameLayout(getContext());
            parent.addView(box, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        return box;
    }

    private void place(Tab t) {
        FrameLayout.LayoutParams lp = new FrameLayout.LayoutParams(Math.max(1, bw), Math.max(1, bh));
        lp.leftMargin = bx;
        lp.topMargin = by;
        t.holder.setLayoutParams(lp);
    }

    private void applyVisibility() {
        for (Tab t : tabs.values()) {
            boolean on = shown && t.id == curId && customView == null;
            t.holder.setVisibility(on ? View.VISIBLE : View.GONE);
            if (t.id == curId) t.wv.onResume();
            else t.wv.onPause();
        }
    }

    private static String chromeMajor() {
        try {
            android.content.pm.PackageInfo pi = WebView.getCurrentWebViewPackage();
            if (pi != null && pi.versionName != null) {
                java.util.regex.Matcher m = Pattern.compile("^(\\d+)").matcher(pi.versionName);
                if (m.find()) return m.group(1);
            }
        } catch (Throwable e) {
            // Standard
        }
        return "131";
    }

    private static String chromeUa(String ua) {
        return ua.replace("; wv", "").replaceAll("Version/\\d+\\.\\d+ ", "");
    }

    private static String desktopUa(String ua) {
        java.util.regex.Matcher m = Pattern.compile("Chrome/([\\d.]+)").matcher(ua);
        String v = m.find() ? m.group(1) : "120.0.0.0";
        return "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + v + " Safari/537.36";
    }

    private void applyUa(Tab t) {
        WebSettings s = t.wv.getSettings();
        s.setUserAgentString(t.desktop ? desktopUa(t.mobileUa) : (t.compat && t.origUa != null ? t.origUa : t.mobileUa));
        s.setUseWideViewPort(true);
        s.setLoadWithOverviewMode(t.desktop);
    }

    // ---- Blockier-Statistik: je Tab und je Monat
    private long blockMonth = -1, blockAll = -1;
    private String blockKey = "";
    private boolean blockSaveQueued;

    private WebResourceResponse countBlock(Tab t) {
        t.blocked++;
        synchronized (this) {
            loadBlockStats();
            blockMonth++;
            blockAll++;
            if (!blockSaveQueued) {
                blockSaveQueued = true;
                main.postDelayed(this::saveBlockStats, 5000);
            }
        }
        return emptyResponse();
    }

    private synchronized void loadBlockStats() {
        String k = new java.text.SimpleDateFormat("yyyyMM", Locale.ROOT).format(new java.util.Date());
        if (blockMonth >= 0 && k.equals(blockKey)) return;
        SharedPreferences p = getContext().getSharedPreferences("foxstat", Context.MODE_PRIVATE);
        if (!k.equals(blockKey) && blockMonth >= 0) saveBlockStatsNow();
        blockKey = k;
        blockMonth = p.getLong("m" + k, 0);
        blockAll = p.getLong("all", 0);
    }

    private synchronized void saveBlockStatsNow() {
        getContext().getSharedPreferences("foxstat", Context.MODE_PRIVATE).edit()
            .putLong("m" + blockKey, blockMonth).putLong("all", blockAll).apply();
    }

    private void saveBlockStats() {
        synchronized (this) {
            blockSaveQueued = false;
            saveBlockStatsNow();
        }
    }

    @PluginMethod
    public void blockStats(PluginCall call) {
        Tab t = tabs.get(call.getInt("id", -1));
        JSObject o = new JSObject();
        synchronized (this) {
            loadBlockStats();
            o.put("month", blockMonth);
            o.put("all", blockAll);
        }
        o.put("tab", t == null ? 0 : t.blocked);
        call.resolve(o);
    }

    private void emit(Tab t) {
        JSObject o = new JSObject();
        o.put("id", t.id);
        o.put("url", t.url);
        o.put("title", t.title);
        o.put("progress", t.progress);
        o.put("loading", t.progress < 100);
        o.put("back", t.wv.canGoBack());
        o.put("fwd", t.wv.canGoForward());
        o.put("playing", t.playing || t.media);
        o.put("blocked", t.blocked);
        notifyListeners("tab", o);
    }

    private void injectDark(WebView wv, boolean on) {
        String js = on
            ? "(function(){if(document.getElementById('fox-dark'))return;var s=document.createElement('style');s.id='fox-dark';"
              + "s.textContent='html{filter:invert(1) hue-rotate(180deg)!important;background:#fff}"
              + "img,video,picture,canvas,iframe,svg image{filter:invert(1) hue-rotate(180deg)!important}';"
              + "(document.head||document.documentElement).appendChild(s);})()"
            : "(function(){var e=document.getElementById('fox-dark');if(e)e.remove();})()";
        wv.evaluateJavascript(js, null);
    }

    private void runScripts(WebView wv, String url) {
        try {
            for (int i = 0; i < scripts.length(); i++) {
                JSONObject s = scripts.getJSONObject(i);
                if (s.optBoolean("start", false)) continue;
                try {
                    String xre = s.optString("xre", "");
                    if (!xre.isEmpty() && Pattern.compile(xre).matcher(url).find()) continue;
                    if (Pattern.compile(s.optString("re", "^$")).matcher(url).find()) wv.evaluateJavascript(usSource(s), null);
                } catch (Throwable e) {
                    // kaputtes Muster: dieses Skript auslassen
                }
            }
        } catch (Throwable e) {
            // kaputtes Muster: ignorieren
        }
    }

    // ===== Userscripts mit GM-Funktionen (Greasy Fork / Tampermonkey-Art) =====
    private final Map<String, String> gmTok = new HashMap<>();
    private final Map<String, String> usCode = new HashMap<>();
    private boolean gmReinstall;

    private String gmToken(String id) {
        synchronized (gmTok) {
            String k = gmTok.get(id);
            if (k == null) {
                byte[] b = new byte[18];
                new java.security.SecureRandom().nextBytes(b);
                k = Base64.encodeToString(b, Base64.NO_WRAP | Base64.URL_SAFE | Base64.NO_PADDING);
                gmTok.put(id, k);
            }
            return k;
        }
    }

    private SharedPreferences gmPrefs() {
        return getContext().getSharedPreferences("foxgm", Context.MODE_PRIVATE);
    }

    private JSONObject gmVals(String id) {
        try {
            return new JSONObject(gmPrefs().getString(id, "{}"));
        } catch (Throwable e) {
            return new JSONObject();
        }
    }

    private static boolean safeId(String id) {
        return id != null && id.matches("^[a-zA-Z0-9_-]{1,40}$");
    }

    private File usFile(String id) {
        File d = new File(getContext().getFilesDir(), "us");
        if (!d.exists()) d.mkdirs();
        return new File(d, id + ".js");
    }

    private String usCodeOf(String id) {
        if (!safeId(id)) return "";
        synchronized (usCode) {
            String c = usCode.get(id);
            if (c != null) return c;
        }
        String c = "";
        try (FileInputStream in = new FileInputStream(usFile(id))) {
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bo.write(buf, 0, n);
            c = bo.toString("UTF-8");
        } catch (Throwable e) {
            c = "";
        }
        synchronized (usCode) {
            usCode.put(id, c);
        }
        return c;
    }

    /** Fertiger Quelltext eines Userscripts: eigene Skripte schlicht, installierte mit GM-Funktionen. */
    private String usSource(JSONObject s) {
        String id = s.optString("id", "");
        String pre = s.optString("pre", "");
        if (pre.isEmpty() || !safeId(id)) {
            return "(function(){try{" + s.optString("code", "") + "\n}catch(e){}})();";
        }
        String p = pre.replace("__FOXGMTOKEN__", gmToken(id)).replace("__FOXGMVALS__", gmVals(id).toString());
        String at = s.optString("at", "idle");
        String run = "function __run(){try{\n" + usCodeOf(id) + "\n}catch(e){console.error('Userscript '+GM_info.script.name+':',e)}}";
        String when;
        switch (at) {
            case "start":
                when = "__run();";
                break;
            case "body":
                when = "if(document.body)__run();else{var __mo=new MutationObserver(function(){if(document.body){__mo.disconnect();__run()}});__mo.observe(document.documentElement,{childList:true,subtree:true})}";
                break;
            case "end":
                when = "if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',__run);else __run();";
                break;
            default:
                when = "if(document.readyState==='loading')document.addEventListener('DOMContentLoaded',function(){setTimeout(__run,0)});else setTimeout(__run,0);";
        }
        return "(function(){" + p + "\n" + run + "\n" + when + "})();";
    }

    private static boolean privateAddr(java.net.InetAddress a) {
        if (a.isLoopbackAddress() || a.isSiteLocalAddress() || a.isLinkLocalAddress() || a.isAnyLocalAddress() || a.isMulticastAddress()) return true;
        byte[] b = a.getAddress();
        if (b.length == 4) {
            int x = b[0] & 0xff, y = b[1] & 0xff;
            return x == 0 || (x == 100 && y >= 64 && y < 128) || (x == 169 && y == 254) || x >= 224;
        }
        return b.length == 16 && (b[0] & 0xfe) == 0xfc;
    }

    private static void checkPublic(String host) throws Exception {
        if (host == null || host.isEmpty() || isLocalHost(host.toLowerCase())) throw new Exception("Adresse im eigenen Netz ist nicht erlaubt");
        for (java.net.InetAddress a : java.net.InetAddress.getAllByName(host)) {
            if (privateAddr(a)) throw new Exception("Adresse im eigenen Netz ist nicht erlaubt");
        }
    }

    interface HostRule {
        boolean ok(String host);
    }

    /** HTTP-Anfrage fuer Userscripts: nur oeffentliche Adressen, Umleitungen werden einzeln geprueft. */
    private JSONObject gmHttp(String url, String method, JSONObject headers, String data, boolean bin, int timeout,
                              long max, HostRule rule, boolean httpsOnly, boolean cookies) throws Exception {
        String u = url;
        for (int hop = 0; hop < 6; hop++) {
            Uri pu = Uri.parse(u);
            String sc = pu.getScheme() == null ? "" : pu.getScheme().toLowerCase();
            if (!sc.equals("https") && !(sc.equals("http") && !httpsOnly)) throw new Exception("Nur https-Adressen sind erlaubt");
            String host = pu.getHost() == null ? "" : pu.getHost().toLowerCase();
            if (rule != null && !rule.ok(host)) throw new Exception("Das Skript darf " + host + " nicht laden");
            checkPublic(host);
            HttpURLConnection c = (HttpURLConnection) new URL(u).openConnection();
            c.setInstanceFollowRedirects(false);
            c.setConnectTimeout(timeout);
            c.setReadTimeout(timeout);
            c.setRequestMethod(method);
            c.setRequestProperty("User-Agent", chromeUa(WebSettings.getDefaultUserAgent(getContext())));
            if (cookies) {
                String ck = CookieManager.getInstance().getCookie(u);
                if (ck != null && !ck.isEmpty()) c.setRequestProperty("Cookie", ck);
            }
            if (headers != null) {
                java.util.Iterator<String> it = headers.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if (k.matches("^[A-Za-z0-9!#$%&'*+.^_`|~-]+$")) c.setRequestProperty(k, headers.optString(k).replaceAll("[\\r\\n]", " "));
                }
            }
            if (data != null && hop == 0 && !method.equals("GET") && !method.equals("HEAD")) {
                byte[] body = data.getBytes("UTF-8");
                c.setDoOutput(true);
                c.setFixedLengthStreamingMode(body.length);
                c.getOutputStream().write(body);
            }
            int code = c.getResponseCode();
            String loc = c.getHeaderField("Location");
            if (code >= 300 && code < 400 && loc != null && code != 304) {
                u = new URL(new URL(u), loc).toString();
                if (code != 307 && code != 308) {
                    method = "GET";
                    data = null;
                }
                c.disconnect();
                continue;
            }
            InputStream in;
            try {
                in = c.getInputStream();
            } catch (Throwable e) {
                in = c.getErrorStream();
            }
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            if (in != null) {
                byte[] buf = new byte[16384];
                int n;
                while ((n = in.read(buf)) > 0) {
                    bo.write(buf, 0, n);
                    if (bo.size() > max) throw new Exception("Antwort ist zu gross");
                }
                in.close();
            }
            StringBuilder hs = new StringBuilder();
            for (Map.Entry<String, List<String>> e : c.getHeaderFields().entrySet()) {
                if (e.getKey() == null) continue;
                for (String v : e.getValue()) hs.append(e.getKey().toLowerCase()).append(": ").append(v).append("\r\n");
            }
            JSONObject r = new JSONObject();
            r.put("status", code);
            r.put("statusText", c.getResponseMessage() == null ? "" : c.getResponseMessage());
            r.put("headers", hs.toString());
            r.put("url", u);
            if (bin) r.put("b64", Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
            else {
                String cs = "UTF-8";
                String ct = c.getContentType();
                if (ct != null) {
                    java.util.regex.Matcher m = Pattern.compile("charset=\"?([\\w.:-]+)", Pattern.CASE_INSENSITIVE).matcher(ct);
                    if (m.find()) cs = m.group(1);
                }
                try {
                    r.put("text", new String(bo.toByteArray(), cs));
                } catch (Throwable e) {
                    r.put("text", new String(bo.toByteArray(), "UTF-8"));
                }
            }
            c.disconnect();
            return r;
        }
        throw new Exception("Zu viele Umleitungen");
    }

    static boolean isUserJs(String u) {
        try {
            String p = Uri.parse(u).getPath();
            return p != null && p.toLowerCase().endsWith(".user.js");
        } catch (Throwable e) {
            return false;
        }
    }

    private void usInstallEvent(Tab t, String url) {
        JSObject o = new JSObject();
        o.put("id", t.id);
        o.put("url", url);
        notifyListeners("usInstall", o);
    }

    private JSONObject usById(String id) {
        try {
            for (int i = 0; i < scripts.length(); i++) {
                JSONObject s = scripts.getJSONObject(i);
                if (id.equals(s.optString("id"))) return s;
            }
        } catch (Throwable e) {
            // nichts
        }
        return null;
    }

    private static boolean jsonHas(JSONArray a, String v) {
        if (a == null) return false;
        for (int i = 0; i < a.length(); i++) if (v.equals(a.optString(i))) return true;
        return false;
    }

    /** Nachricht eines installierten Userscripts (nur mit dem geheimen Schluessel dieses Skripts). */
    private void gmMessage(Tab t, String data, boolean isMain, String pageHost, androidx.webkit.JavaScriptReplyProxy reply) {
        try {
            if (!isMain || data == null || data.length() > 4_000_000) return;
            JSONObject m = new JSONObject(data);
            final String id = m.optString("id");
            String exp;
            synchronized (gmTok) {
                exp = gmTok.get(id);
            }
            if (exp == null || !exp.equals(m.optString("t"))) return;
            final JSONObject sc = usById(id);
            if (sc == null) return;
            String op = m.optString("op");
            JSONArray ops = sc.optJSONArray("ops");
            String need = op.equals("set") || op.equals("del") ? "val" : op;
            if (!jsonHas(ops, need)) return;
            final JSONObject d = m.optJSONObject("d") == null ? new JSONObject() : m.optJSONObject("d");
            switch (op) {
                case "set":
                case "del": {
                    synchronized (gmPrefs()) {
                        JSONObject v = gmVals(id);
                        String k = d.optString("k");
                        if (op.equals("set")) v.put(k, new JSONTokener(d.optString("v", "null")).nextValue());
                        else v.remove(k);
                        String s = v.toString();
                        if (s.length() > 2_000_000) return;
                        gmPrefs().edit().putString(id, s).apply();
                    }
                    if (!gmReinstall) {
                        gmReinstall = true;
                        new Handler(Looper.getMainLooper()).postDelayed(() -> {
                            gmReinstall = false;
                            for (Tab x : tabs.values()) installStartScript(x);
                        }, 1500);
                    }
                    break;
                }
                case "xhr": {
                    final int rid = d.optInt("rid");
                    final JSONArray con = sc.optJSONArray("connect");
                    final boolean any = con == null || con.length() == 0 || jsonHas(con, "*");
                    final String ph = pageHost == null ? "" : pageHost.toLowerCase();
                    final HostRule rule = h -> {
                        if (any || h.equals(ph)) return true;
                        for (int i = 0; i < con.length(); i++) {
                            String c = con.optString(i).toLowerCase();
                            if (c.equals("self") ? h.equals(ph) : (h.equals(c) || h.endsWith("." + c))) return true;
                        }
                        return false;
                    };
                    final String target = d.optString("url");
                    final String th = Uri.parse(target).getHost() == null ? "" : Uri.parse(target).getHost().toLowerCase();
                    final boolean ck = !d.optBoolean("anon") && !any && (th.equals(ph) || rule.ok(th));
                    net.execute(() -> {
                        JSONObject r;
                        try {
                            int to = d.optInt("timeout", 0);
                            r = gmHttp(target, d.optString("method", "GET").toUpperCase().replaceAll("[^A-Z]", ""), d.optJSONObject("headers"),
                                d.isNull("data") ? null : d.optString("data"), d.optBoolean("bin"), to > 0 ? Math.min(to, 120000) : 30000,
                                25_000_000, rule, false, ck);
                        } catch (java.net.SocketTimeoutException e) {
                            r = new JSONObject();
                            try {
                                r.put("err", "Zeitüberschreitung");
                                r.put("timeout", true);
                            } catch (Throwable x) {
                                // nichts
                            }
                        } catch (Throwable e) {
                            r = new JSONObject();
                            try {
                                r.put("err", String.valueOf(e.getMessage()));
                            } catch (Throwable x) {
                                // nichts
                            }
                        }
                        try {
                            r.put("id", id);
                            r.put("rid", rid);
                        } catch (Throwable x) {
                            // nichts
                        }
                        final String out = r.toString();
                        ui(() -> {
                            try {
                                reply.postMessage(out);
                            } catch (Throwable x) {
                                // Seite ist schon weg
                            }
                        });
                    });
                    break;
                }
                case "tab": {
                    String u = d.optString("url");
                    if (!u.startsWith("https://") && !u.startsWith("http://")) return;
                    JSObject o = new JSObject();
                    o.put("id", t.id);
                    o.put("url", u);
                    o.put("bg", d.optBoolean("bg"));
                    notifyListeners("gmTab", o);
                    break;
                }
                case "clip": {
                    final String txt = d.optString("text");
                    ui(() -> {
                        try {
                            ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                            cm.setPrimaryClip(ClipData.newPlainText("Fox Browser", txt));
                        } catch (Throwable e) {
                            // nichts
                        }
                    });
                    break;
                }
                case "note": {
                    JSObject o = new JSObject();
                    o.put("id", t.id);
                    o.put("name", sc.optString("name"));
                    o.put("title", d.optString("title"));
                    o.put("text", d.optString("text"));
                    notifyListeners("gmNote", o);
                    break;
                }
                case "dl": {
                    String u = d.optString("url");
                    if (!u.startsWith("https://") && !u.startsWith("http://")) return;
                    String nm = d.optString("name").replaceAll("[\\\\/:*?\"<>|\\r\\n]", "_");
                    final String cd = nm.isEmpty() ? null : "attachment; filename=\"" + nm + "\"";
                    final String fu = u;
                    ui(() -> startDownload(fu, chromeUa(WebSettings.getDefaultUserAgent(getContext())), cd, null));
                    break;
                }
                case "menu": {
                    String nonce = d.optString("nonce");
                    if (!nonce.matches("^[a-z0-9]{4,40}$")) return;
                    JSONArray l = d.optJSONArray("list");
                    synchronized (t.gmMenu) {
                        for (int i = t.gmMenu.size() - 1; i >= 0; i--) if (id.equals(t.gmMenu.get(i).optString("sid"))) t.gmMenu.remove(i);
                        for (int i = 0; l != null && i < l.length() && i < 30; i++) {
                            JSONObject e = l.getJSONObject(i);
                            JSONObject o = new JSONObject();
                            o.put("sid", id);
                            o.put("script", sc.optString("name"));
                            o.put("nonce", nonce);
                            o.put("n", e.optInt("i"));
                            o.put("name", e.optString("n"));
                            t.gmMenu.add(o);
                        }
                    }
                    break;
                }
                default:
                    break;
            }
        } catch (Throwable e) {
            // kaputte Nachricht: ignorieren
        }
    }

    @PluginMethod
    public void fetchText(final PluginCall call) {
        final String url = call.getString("url", "");
        net.execute(() -> {
            try {
                JSONObject r = gmHttp(url, "GET", null, null, false, 30000, 8_000_000, null, true, false);
                int st = r.optInt("status");
                if (st < 200 || st >= 300) throw new Exception("Fehler " + st);
                JSObject o = new JSObject();
                o.put("text", r.optString("text"));
                o.put("url", r.optString("url"));
                call.resolve(o);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void usPut(final PluginCall call) {
        final String id = call.getString("id", "");
        final String code = call.getString("code", "");
        if (!safeId(id)) {
            call.reject("bad id");
            return;
        }
        net.execute(() -> {
            try (java.io.FileOutputStream out = new java.io.FileOutputStream(usFile(id))) {
                out.write(code.getBytes("UTF-8"));
                synchronized (usCode) {
                    usCode.put(id, code);
                }
                call.resolve();
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void usGet(final PluginCall call) {
        final String id = call.getString("id", "");
        net.execute(() -> {
            JSObject o = new JSObject();
            o.put("code", usCodeOf(id));
            call.resolve(o);
        });
    }

    @PluginMethod
    public void usDel(final PluginCall call) {
        final String id = call.getString("id", "");
        if (safeId(id)) {
            usFile(id).delete();
            synchronized (usCode) {
                usCode.remove(id);
            }
            gmPrefs().edit().remove(id).apply();
        }
        call.resolve();
    }

    @PluginMethod
    public void gmClear(final PluginCall call) {
        final String id = call.getString("id", "");
        if (safeId(id)) gmPrefs().edit().remove(id).apply();
        ui(() -> {
            for (Tab x : tabs.values()) installStartScript(x);
            call.resolve();
        });
    }

    @PluginMethod
    public void gmMenu(final PluginCall call) {
        Tab t = tabs.get(call.getInt("id", -1));
        JSArray a = new JSArray();
        if (t != null) synchronized (t.gmMenu) {
            for (JSONObject o : t.gmMenu) a.put(o);
        }
        JSObject o = new JSObject();
        o.put("list", a);
        call.resolve(o);
    }

    @PluginMethod
    public void gmMenuRun(final PluginCall call) {
        final Tab t = tabs.get(call.getInt("id", -1));
        final String nonce = call.getString("nonce", "");
        final int n = call.getInt("n", 0);
        if (t == null || !nonce.matches("^[a-z0-9]{4,40}$")) {
            call.resolve();
            return;
        }
        ui(() -> {
            t.wv.evaluateJavascript("window.dispatchEvent(new CustomEvent('" + nonce + "',{detail:" + n + "}))", null);
            call.resolve();
        });
    }

    @PluginMethod
    public void openWith(final PluginCall call) {
        final String u = call.getString("url", "");
        ui(() -> {
            try {
                if (!u.startsWith("http://") && !u.startsWith("https://")) {
                    call.reject("Nur Webadressen");
                    return;
                }
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(u));
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                Intent ch = Intent.createChooser(i, "Öffnen mit");
                ch.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, new android.content.ComponentName[]{
                    new android.content.ComponentName(getContext(), getActivity().getClass())});
                ch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(ch);
                call.resolve();
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void qr(final PluginCall call) {
        final String text = call.getString("text", "");
        net.execute(() -> {
            try {
                java.util.Map<com.google.zxing.EncodeHintType, Object> h = new java.util.HashMap<>();
                h.put(com.google.zxing.EncodeHintType.CHARACTER_SET, "UTF-8");
                h.put(com.google.zxing.EncodeHintType.MARGIN, 2);
                h.put(com.google.zxing.EncodeHintType.ERROR_CORRECTION, com.google.zxing.qrcode.decoder.ErrorCorrectionLevel.M);
                com.google.zxing.common.BitMatrix m = new com.google.zxing.qrcode.QRCodeWriter().encode(text, com.google.zxing.BarcodeFormat.QR_CODE, 0, 0, h);
                int n = m.getWidth(), sc = Math.max(1, 640 / n), sz = n * sc;
                Bitmap b = Bitmap.createBitmap(sz, sz, Bitmap.Config.RGB_565);
                int[] px = new int[sz * sz];
                for (int y = 0; y < sz; y++) for (int x = 0; x < sz; x++) px[y * sz + x] = m.get(x / sc, y / sc) ? 0xFF000000 : 0xFFFFFFFF;
                b.setPixels(px, 0, sz, 0, 0, sz, sz);
                ByteArrayOutputStream bo = new ByteArrayOutputStream();
                b.compress(Bitmap.CompressFormat.PNG, 100, bo);
                JSObject o = new JSObject();
                o.put("data", "data:image/png;base64," + Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
                call.resolve(o);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void clearProfile2(final PluginCall call) {
        ui(() -> {
            try {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                    androidx.webkit.Profile p = ProfileStore.getInstance().getOrCreateProfile(P2_PROFILE);
                    p.getCookieManager().removeAllCookies(null);
                    p.getWebStorage().deleteAllData();
                }
                call.resolve();
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void openExternal(final PluginCall call) {
        final String u = call.getString("url", "");
        ui(() -> {
            if (!u.toLowerCase(Locale.ROOT).matches("^(javascript|file|content|data|blob|about):.*")) externalIntent(u);
            call.resolve();
        });
    }

    private void externalIntent(String u) {
        try {
            Intent i;
            if (u.startsWith("intent:")) {
                i = Intent.parseUri(u, Intent.URI_INTENT_SCHEME);
                i.addCategory(Intent.CATEGORY_BROWSABLE);
                i.setComponent(null);
                i.setSelector(null);
                i.setFlags(i.getFlags() & ~(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION));
                i.setClipData(null);
            } else {
                i = new Intent(Intent.ACTION_VIEW, Uri.parse(u));
            }
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
        } catch (Throwable e) {
            JSObject o = new JSObject();
            o.put("text", "Dafür gibt es keine App.");
            notifyListeners("note", o);
        }
    }

    private String errorPage(String url, String title, String text) {
        String u = TextUtils.htmlEncode(url);
        return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<style>body{font:16px/1.5 system-ui,sans-serif;margin:0;padding:36px 24px;background:#f7f5f2;color:#17130f}"
            + "h1{font-size:23px;margin:18px 0 8px}p{color:#6f685f;margin:6px 0}a{display:inline-block;margin-top:22px;padding:13px 22px;border-radius:14px;"
            + "background:#e8640c;color:#fff;font-weight:700;text-decoration:none}small{word-break:break-all;color:#8a8279}"
            + "@media(prefers-color-scheme:dark){body{background:#0c0c0f;color:#f4f4f6}p{color:#a4a4ae}}</style></head><body>"
            + "<div style='font-size:46px'>🦊</div><h1>" + TextUtils.htmlEncode(title) + "</h1><p>" + TextUtils.htmlEncode(text) + "</p><p><small>" + u
            + "</small></p><a href=\"" + u + "\">Erneut versuchen</a></body></html>";
    }

    private JSONObject siteOf(String url) {
        JSONObject o = sites.optJSONObject(pwHost(url == null ? "" : url));
        return o == null ? new JSONObject() : o;
    }

    private boolean siteFlag(String url, String key, boolean def) {
        JSONObject o = siteOf(url);
        return o.has(key) ? o.optBoolean(key, def) : def;
    }

    private static boolean isLocalHost(String h) {
        if (h == null) return true;
        return h.equals("localhost") || h.endsWith(".localhost") || h.startsWith("127.") || h.startsWith("10.") || h.startsWith("192.168.") || h.endsWith(".local")
            || h.matches("^172\\.(1[6-9]|2\\d|3[01])\\..*");
    }

    private static final String[] SHARED_SUFFIX = {"github.io", "gitlab.io", "myshopify.com", "blogspot.com", "herokuapp.com", "netlify.app",
        "vercel.app", "pages.dev", "workers.dev", "web.app", "firebaseapp.com", "appspot.com", "azurewebsites.net", "cloudfront.net",
        "wordpress.com", "wixsite.com", "glitch.me", "onrender.com", "fly.dev", "s3.amazonaws.com", "amazonaws.com", "translate.goog",
        "ngrok.io", "ngrok-free.app", "repl.co", "weebly.com", "tumblr.com", "substack.com", "neocities.org", "sharepoint.com",
        "my.salesforce.com", "googleusercontent.com", "github.dev", "codeberg.page", "jimdosite.com", "webflow.io", "framer.app"};

    /** Registrierbare Domain ("example.co.uk", "alice.github.io"), damit fremde Kunden gemeinsamer Anbieter nicht als gleiche Seite gelten. */
    static String regDomain(String h) {
        if (h == null) return "";
        h = h.toLowerCase(Locale.ROOT);
        if (h.matches("^[\\d.]+$") || h.indexOf(':') >= 0) return h;
        for (String sfx : SHARED_SUFFIX) {
            if (h.equals(sfx)) return "";
            if (h.endsWith("." + sfx)) {
                String rest = h.substring(0, h.length() - sfx.length() - 1);
                int i = rest.lastIndexOf('.');
                return (i < 0 ? rest : rest.substring(i + 1)) + "." + sfx;
            }
        }
        String[] p = h.split("\\.");
        if (p.length < 2) return h;
        int n = 2;
        String sld = p[p.length - 2];
        if (p[p.length - 1].length() == 2 && p.length >= 3
            && (sld.length() <= 3 || sld.equals("gov") || sld.equals("ac") || sld.equals("com") || sld.equals("net") || sld.equals("org") || sld.equals("edu")))
            n = 3;
        if (p.length < n) return "";
        StringBuilder b = new StringBuilder();
        for (int i = p.length - n; i < p.length; i++) b.append(i > p.length - n ? "." : "").append(p[i]);
        return b.toString();
    }

    private static String baseDomain(String h) {
        if (h == null) return "";
        String[] p = h.split("\\.");
        return p.length <= 2 ? h : p[p.length - 2] + "." + p[p.length - 1];
    }

    private String httpPage(String httpsUrl) {
        String rest = httpsUrl.substring("https://".length());
        String e = TextUtils.htmlEncode(rest);
        return "<!doctype html><html><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'>"
            + "<style>body{font:16px/1.5 system-ui,sans-serif;margin:0;padding:36px 24px;background:#f7f5f2;color:#17130f}"
            + "h1{font-size:23px;margin:18px 0 8px}p{color:#6f685f;margin:6px 0}a{display:inline-block;margin-top:22px;padding:13px 22px;border-radius:14px;"
            + "background:#e8e2dc;color:#17130f;font-weight:700;text-decoration:none}small{word-break:break-all;color:#8a8279}"
            + "@media(prefers-color-scheme:dark){body{background:#0c0c0f;color:#f4f4f6}p{color:#a4a4ae}a{background:#2b2b32;color:#f4f4f6}}</style></head><body>"
            + "<div style='font-size:46px'>🔓</div><h1>Keine sichere Verbindung</h1><p>Diese Seite bietet kein HTTPS an. "
            + "Was du dort eingibst, können andere im Netz mitlesen.</p><p><small>http://" + e + "</small></p>"
            + "<a href=\"foxhttp://" + e + "\">Trotzdem unverschlüsselt öffnen</a></body></html>";
    }

    // Laeuft vor der Seite: Blob-Links nicht zu frueh freigeben, Dateinamen merken, Werbeflaechen und Cookie-Banner ausblenden.
    // Desktop-Seite: wie bei Chrome eine breite Seite (1024 px) statt Handy-Breite, sonst zeigen
    // die meisten modernen Seiten trotz Desktop-Kennung ihr Handy-Layout
    static final String DESK_JS =
        "(function(){try{if(window.top!==window||window.__foxDesk)return;window.__foxDesk=1;var W='width=1024';"
        + "function fix(m){try{if(m.getAttribute('content')!==W)m.setAttribute('content',W)}catch(e){}}"
        + "function all(){[].forEach.call(document.querySelectorAll('meta[name=viewport]'),fix)}"
        + "var mo=new MutationObserver(function(l){for(var i=0;i<l.length;i++){var r=l[i];if(r.type==='attributes'){if(r.target.nodeName==='META'&&String(r.target.name).toLowerCase()==='viewport')fix(r.target)}"
        + "else{for(var j=0;j<r.addedNodes.length;j++){var n=r.addedNodes[j];if(n.nodeName==='META'&&String(n.name).toLowerCase()==='viewport')fix(n);"
        + "else if(n.querySelectorAll)[].forEach.call(n.querySelectorAll('meta[name=viewport]'),fix)}}}});"
        + "mo.observe(document,{childList:true,subtree:true,attributes:true,attributeFilter:['content']});"
        + "document.addEventListener('DOMContentLoaded',all);all();"
        + "addEventListener('load',function(){all();setTimeout(function(){all();mo.disconnect()},8000)})}catch(e){}})();";

    // m.youtube.com -> youtube.com, de.m.wikipedia.org -> de.wikipedia.org (beim Wechsel zur Desktop-Seite)
    static String desktopHostUrl(String url) {
        try {
            if (url == null || !(url.startsWith("http://") || url.startsWith("https://"))) return url;
            Uri u = Uri.parse(url);
            String h = u.getHost();
            if (h == null) return url;
            String lh = h.toLowerCase(Locale.ROOT), nh = null;
            for (String p : new String[]{"m.", "mobile.", "touch."}) {
                if (lh.startsWith(p) && lh.indexOf('.', p.length()) > 0) {
                    nh = lh.substring(p.length());
                    break;
                }
            }
            if (nh == null) {
                int i = lh.indexOf(".m.");
                if (i > 0 && lh.indexOf('.', i + 3) > 0) nh = lh.substring(0, i) + lh.substring(i + 2);
            }
            if (nh == null) return url;
            return u.buildUpon().encodedAuthority(nh + (u.getPort() > 0 ? ":" + u.getPort() : "")).build().toString();
        } catch (Throwable e) {
            return url;
        }
    }

    private String startScript(Tab t) {
        StringBuilder sb = new StringBuilder();
        if (t != null && t.desktop) sb.append(DESK_JS);
        sb.append("(function(){var SITES=").append(sites.toString()).append(";");
        // Erweiterungs-Bruecke vor der Seite sichern und verstecken (die Seite soll den Tab-Schluessel nicht abfangen koennen)
        sb.append("try{if(typeof FoxExt!=='undefined'&&!window['" + EXT_CH + "']){var __xo=FoxExt,__xp=__xo.postMessage.bind(__xo),__xs=JSON.stringify,__xj=JSON.parse,__xr=Object.create(null),__xd=null;");
        sb.append("try{__xd=Function.prototype.call.bind(Object.getOwnPropertyDescriptor(MessageEvent.prototype,'data').get)}catch(e){}");
        sb.append("__xo.addEventListener('message',function(ev){try{var d=__xj(__xd?__xd(ev):ev.data),l=d&&typeof d.k==='string'&&__xr[d.k];if(l)for(var i=0;i<l.length;i++)try{l[i](d.d)}catch(e){}}catch(e){}});");
        sb.append("Object.defineProperty(window,'" + EXT_CH + "',{value:Object.freeze({send:function(k,x,s){__xp(__xs({__proto__:null,k:String(k),x:String(x),p:String(s)}))},");
        sb.append("reg:function(k,f){if(typeof k==='string'&&k&&typeof f==='function')(__xr[k]=__xr[k]||[]).push(f)}}),enumerable:false,configurable:false,writable:false});");
        sb.append("try{delete window.FoxExt}catch(e){}}}catch(e){}");
        // Kompatibel-Modus: an dieser Seite (und in ihren Rahmen) nichts veraendern
        sb.append("function cmp(h){h=String(h||'').toLowerCase().replace(/^(www|m)\\./,'');while(h){var o=SITES[h];if(o&&o.cm)return true;var i=h.indexOf('.');if(i<0||h.indexOf('.',i+1)<0)return false;h=h.slice(i+1)}return false}");
        sb.append("var ht='';try{ht=window.top.location.hostname}catch(e){try{var ao=location.ancestorOrigins;if(ao&&ao.length)ht=new URL(ao[ao.length-1]).hostname}catch(x){}}");
        sb.append("if(cmp(ht)||cmp(location.hostname))return;");
        sb.append("if(window.__foxStart)return;window.__foxStart=1;");
        // Kanal fuer installierte Userscripts: vor der Seite sichern und verstecken
        sb.append("var __FG=null;try{if(typeof FoxGM!=='undefined'){var __o=FoxGM,__gd=null;try{__gd=Function.prototype.call.bind(Object.getOwnPropertyDescriptor(MessageEvent.prototype,'data').get)}catch(e){}");
        sb.append("__FG={p:__o.postMessage.bind(__o),js:JSON.stringify,jp:JSON.parse,h:Object.create(null)};");
        sb.append("__o.addEventListener('message',function(ev){try{var d=__FG.jp(__gd?__gd(ev):ev.data),f=d&&__FG.h[d.id];if(f)f(d)}catch(e){}});");
        sb.append("try{delete window.FoxGM}catch(e){}}}catch(e){}");
        sb.append("try{var R=URL.revokeObjectURL;URL.revokeObjectURL=function(u){setTimeout(function(){try{R.call(URL,u)}catch(e){}},120000)};}catch(e){}");
        sb.append("try{var C=HTMLAnchorElement.prototype.click;HTMLAnchorElement.prototype.click=function(){try{if(this.download)window.__foxDlName=this.download}catch(e){}return C.apply(this,arguments)};}catch(e){}");
        sb.append("document.addEventListener('click',function(e){try{var a=e.target.closest&&e.target.closest('a[download]');if(a)window.__foxDlName=a.getAttribute('download')||''}catch(x){}},true);");
        // Werbeflaechen und Cookie-Banner: globale Einstellung, pro Seite ueberschreibbar
        sb.append("var GAB=").append(adblock && cosmetic).append(",GCK=").append(cookies).append(";");
        sb.append("var hs='';try{hs=window.top.location.hostname}catch(e){hs=location.hostname}hs=String(hs).toLowerCase().replace(/^(www|m)\\./,'');");
        sb.append("var so=SITES[hs]||{},useA=so.ab!=null?so.ab:GAB,useC=so.ck!=null?so.ck:GCK;");
        sb.append("var ADS=").append(JSONObject.quote(COSMETIC_ADS)).append(",CK=").append(JSONObject.quote(COSMETIC_COOKIES)).append(";");
        sb.append("var css=(useA?ADS+'{display:none!important}':'')+(useC?CK+'{display:none!important}':'');");
        sb.append("try{if(so.hide&&so.hide.length)so.hide.forEach(function(x){css+=String(x).replace(/[{}<]/g,'')+'{display:none!important}'})}catch(e){}");
        sb.append("function add(){try{if(!css||document.getElementById('fox-cos'))return;var s=document.createElement('style');s.id='fox-cos';s.textContent=css;(document.head||document.documentElement).appendChild(s)}catch(e){}}");
        sb.append("add();document.addEventListener('DOMContentLoaded',add);");
        sb.append("function unl(){try{if(useC&&document.querySelector(CK)){['html','body'].forEach(function(t){var e=document.querySelector(t);if(e)e.style.setProperty('overflow','auto','important')});");
        sb.append("if(document.body)document.body.classList.remove('modal-open','no-scroll','sp-message-open','overflow-hidden')}}catch(e){}}");
        sb.append("[800,2000,4000,8000].forEach(function(t){setTimeout(unl,t)});");
        // Passwort-Speicher: Anmeldedaten beim Absenden merken, Login-Felder melden
        sb.append("try{var UQ='input[type=email],input[type=text],input[type=tel],input:not([type])';");
        sb.append("function vis(e){var r=e.getBoundingClientRect();return r.width>0&&r.height>0}");
        sb.append("document.addEventListener('change',function(e){var i=e.target;if(i&&i.matches&&i.matches(UQ)&&i.value&&/user|mail|login|name|kunde|konto|account/i.test((i.name||'')+(i.id||'')+(i.autocomplete||'')+(i.type||''))){try{sessionStorage.__foxU=i.value}catch(x){}}},true);");
        sb.append("function grab(f){try{if(window.top!==window)return;var ps=[].slice.call((f&&f.querySelectorAll?f:document).querySelectorAll('input[type=password]')).filter(function(i){return i.value});");
        sb.append("if(!ps.length){var uu=[].slice.call(document.querySelectorAll(UQ)).filter(function(c){return c.value&&vis(c)});if(uu.length){try{sessionStorage.__foxU=uu[uu.length-1].value}catch(x){}}return}");
        sb.append("var p=ps[0],u=null;[].slice.call(document.querySelectorAll(UQ)).forEach(function(c){if(c.value&&(c.compareDocumentPosition(p)&4))u=c});");
        sb.append("var uv=u?u.value:'';if(!uv){try{uv=sessionStorage.__foxU||''}catch(x){}}if(window.top===window&&typeof FoxSave!=='undefined')FoxSave.postMessage(JSON.stringify({u:String(uv),p:String(p.value)}))}catch(e){}}");
        sb.append("document.addEventListener('submit',function(e){grab(e.target)},true);");
        sb.append("document.addEventListener('click',function(e){var b=e.target.closest&&e.target.closest('button,input[type=submit],[role=button],a');if(!b)return;");
        sb.append("var t=((b.innerText||b.value||'')+' '+(b.type||'')+' '+(b.id||'')).toLowerCase();");
        sb.append("if(b.type==='submit'||/anmeld|einlog|login|log in|sign in|signin|weiter|continue|next|submit|bestätig/.test(t))setTimeout(function(){grab(b.form)},0)},true);");
        sb.append("document.addEventListener('keydown',function(e){if(e.key==='Enter'&&e.target&&e.target.type==='password')grab(e.target.form)},true);");
        sb.append("document.addEventListener('focusin',function(e){var i=e.target;if(i&&i.matches&&(i.type==='password'||i.matches(UQ))&&typeof FoxPw!=='undefined')FoxPw.focus()},true);");
        sb.append("}catch(e){}");
        // Login in eingebettetem Rahmen: Rahmen meldet sich, Fox Browser schickt nur diesem Rahmen die Daten
        sb.append("try{if(window.top!==window&&typeof FoxFill!=='undefined'){");
        sb.append("document.addEventListener('focusin',function(e){var i=e.target;if(i&&i.matches&&(i.type==='password'||i.matches(UQ)))FoxFill.postMessage('focus')},true);");
        sb.append("FoxFill.onmessage=function(ev){try{var d=JSON.parse(ev.data);function sv(el,v){var ds=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');ds.set.call(el,v);");
        sb.append("el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}))}");
        sb.append("var pw=[].slice.call(document.querySelectorAll('input[type=password]')).filter(vis)[0],us=null;");
        sb.append("[].slice.call(document.querySelectorAll(UQ)).filter(vis).forEach(function(c){if(!pw||(c.compareDocumentPosition(pw)&4))us=us&&!pw?us:c});");
        sb.append("if(us&&d.u)sv(us,d.u);if(pw)sv(pw,d.p)}catch(x){}}}}catch(e){}");
        // Netzwerk-Mitschnitt (nur Hauptseite): fetch und XHR merken
        sb.append("try{if(window.top===window){var NET=window.__foxNet=[];function rec(o){NET.push(o);if(NET.length>150)NET.shift()}");
        sb.append("function hdrs(h){var o={};try{if(!h)return o;if(typeof Headers!=='undefined'&&h instanceof Headers)h.forEach(function(v,k){o[k]=v});else if(Array.isArray(h))h.forEach(function(p){o[p[0]]=p[1]});else for(var k in h)o[k]=String(h[k])}catch(e){}return o}");
        sb.append("function bod(b){try{if(b==null)return null;if(typeof b==='string')return b.slice(0,8000);if(typeof URLSearchParams!=='undefined'&&b instanceof URLSearchParams)return b.toString().slice(0,8000);");
        sb.append("if(typeof FormData!=='undefined'&&b instanceof FormData){var a=[];b.forEach(function(v,k){a.push(k+'='+(typeof v==='string'?v:'[Datei]'))});return '[FormData] '+a.join('&').slice(0,8000)}");
        sb.append("return '['+((b.constructor&&b.constructor.name)||'Daten')+']'}catch(e){return null}}");
        sb.append("var F=window.fetch;if(F)window.fetch=function(i,o){var e={t:Date.now(),k:'fetch',m:'GET',u:'',h:{},b:null,s:0};try{var rq=(typeof Request!=='undefined'&&i instanceof Request)?i:null;");
        sb.append("e.u=String(rq?rq.url:i);e.m=String((o&&o.method)||(rq&&rq.method)||'GET').toUpperCase();e.h=hdrs((o&&o.headers)||(rq&&rq.headers));e.b=bod(o&&o.body);");
        sb.append("e.c=(o&&o.credentials)||'';e.mo=(o&&o.mode)||'';e.r=(o&&o.referrer)||'';try{e.u=new URL(e.u,location.href).href}catch(x){}rec(e)}catch(x){}");
        sb.append("var pr=F.apply(this,arguments);try{pr.then(function(r){e.s=r.status},function(){e.s=-1})}catch(x){}return pr};");
        sb.append("var XP=XMLHttpRequest.prototype,XO=XP.open,XS=XP.send,XH=XP.setRequestHeader;");
        sb.append("XP.open=function(m,u){try{this.__fx={t:Date.now(),k:'xhr',m:String(m).toUpperCase(),u:String(u),h:{},b:null,s:0};try{this.__fx.u=new URL(this.__fx.u,location.href).href}catch(x){}}catch(x){}return XO.apply(this,arguments)};");
        sb.append("XP.setRequestHeader=function(k,v){try{if(this.__fx)this.__fx.h[k]=v}catch(x){}return XH.apply(this,arguments)};");
        sb.append("XP.send=function(b){var x=this;try{if(x.__fx){x.__fx.b=bod(b);x.__fx.c=x.withCredentials?'include':'';rec(x.__fx);x.addEventListener('loadend',function(){x.__fx.s=x.status})}}catch(e){}return XS.apply(this,arguments)}}}catch(e){}");
        // Greasy Fork / Sleazy Fork: zeigen, welche Skripte schon in Fox installiert sind
        try {
            JSONArray inst = new JSONArray();
            for (int i = 0; i < scripts.length(); i++) {
                JSONObject us = scripts.getJSONObject(i);
                if (us.optString("pre").isEmpty()) continue;
                JSONObject o = new JSONObject();
                o.put("n", us.optString("sname", us.optString("name")));
                o.put("ns", us.optString("ns"));
                o.put("v", us.optString("ver"));
                inst.put(o);
            }
            sb.append("try{if(window.top===window&&/(^|\\.)(greasyfork|sleazyfork)\\.org$/.test(location.hostname)){var IS=").append(inst.toString()).append(";");
            sb.append("var fv=function(n,ns){for(var i=0;i<IS.length;i++)if(IS[i].n===n&&IS[i].ns===(ns||''))return IS[i].v||'0';return null};");
            sb.append("var ex=window.external||{};try{ex.Violentmonkey={getVersion:function(){return Promise.resolve('2.31.0')},isInstalled:function(n,ns){return Promise.resolve(fv(n,ns))}};");
            sb.append("ex.Tampermonkey={getVersion:function(cb){var r={id:'fox',version:'5.3.0'};if(cb)cb(r);return Promise.resolve(r)},isInstalled:function(n,ns,cb){var v=fv(n,ns),r={installed:v!=null,version:v,enabled:true};if(cb)cb(r);return Promise.resolve(r)}}}catch(e){}}}catch(e){}");
        } catch (Throwable e) {
            // egal
        }
        // Userscripts mit Zeitpunkt "Start"
        try {
            for (int i = 0; i < scripts.length(); i++) {
                JSONObject us = scripts.getJSONObject(i);
                if (!us.optBoolean("start", false)) continue;
                String xre = us.optString("xre", "");
                sb.append("try{if(window.top===window&&new RegExp(").append(JSONObject.quote(us.optString("re", "^$"))).append(").test(location.href)")
                    .append(xre.isEmpty() ? "" : "&&!new RegExp(" + JSONObject.quote(xre) + ").test(location.href)").append("){\n")
                    .append(usSource(us)).append("\n}}catch(e){}");
            }
        } catch (Throwable e) {
            // kaputtes Skript: weglassen
        }
        // Medien: melden, ob Video/Musik laeuft (Bild-im-Bild, Hintergrund-Wiedergabe), Steuerung fuer Leiste und Benachrichtigung
        sb.append("var bgOn=function(){};");
        sb.append("try{var MS=new Set(),MH={},sV=false,sM=false,msD=false;");
        // Medientasten-Haken erst, wenn die Seite wirklich Ton oder Video laedt
        sb.append("function msInit(){if(msD)return;msD=true;try{var msn=navigator.mediaSession;if(msn&&msn.setActionHandler){var SAH=msn.setActionHandler.bind(msn);msn.setActionHandler=function(n,f){try{MH[n]=f}catch(e){}return SAH(n,f)}}}catch(e){}}");
        sb.append("document.addEventListener('loadstart',msInit,true);");
        sb.append("function mlist(){var a=[].slice.call(document.querySelectorAll('video,audio'));MS.forEach(function(m){if(a.indexOf(m)<0)a.push(m)});return a}");
        sb.append("function snd(m){return !m.paused&&!m.ended&&!m.muted&&m.volume>0}");
        sb.append("function mpick(){var a=mlist();for(var i=0;i<a.length;i++)if(snd(a[i]))return a[i];for(i=0;i<a.length;i++)if(!a[i].paused&&!a[i].ended)return a[i];");
        sb.append("if(window.__foxLast&&a.indexOf(window.__foxLast)>=0)return window.__foxLast;");
        sb.append("var b=null,bs=-1;a.forEach(function(m){var r=m.getBoundingClientRect?m.getBoundingClientRect():{width:0,height:0};var s=r.width*r.height+(m.currentSrc?1:0);if((m.currentSrc||m.src)&&s>bs){bs=s;b=m}});return b}");
        sb.append("function mrep(e){try{msInit();if(e&&e.type==='playing'&&window.__foxRate&&e.target&&e.target.playbackRate!==window.__foxRate)e.target.playbackRate=window.__foxRate;");
        sb.append("if(typeof FoxMedia==='undefined')return;var a=mlist(),p=null,v=false;a.forEach(function(m){if(snd(m)){if(!p)p=m;if(m.tagName==='VIDEO')v=true}});");
        sb.append("if(p){window.__foxLast=p;bgOn()}var q=p||window.__foxLast;if(v||sV){FoxMedia.state(v);sV=v}");
        sb.append("if(p||sM){var md=null;try{md=navigator.mediaSession&&navigator.mediaSession.metadata}catch(x){}var art='';try{if(md&&md.artwork&&md.artwork.length)art=String(md.artwork[md.artwork.length-1].src||'')}catch(x){}");
        sb.append("FoxMedia.media(!!p,md?String(md.title||''):'',md?String(md.artist||''):'',art,q?+q.currentTime||0:0,q?+q.duration||0:0,q?+q.playbackRate||1:1,!!MH.nexttrack,!!MH.previoustrack);sM=!!p}}catch(x){}}");
        sb.append("var MEV=['play','playing','pause','ended','ratechange','seeked','volumechange','emptied','durationchange'];");
        sb.append("MEV.forEach(function(n){document.addEventListener(n,mrep,true)});");
        sb.append("var HP=HTMLMediaElement.prototype,PL=HP.play;HP.play=function(){try{msInit();if(!this.isConnected&&!MS.has(this)){if(MS.size>20)MS.delete(MS.values().next().value);MS.add(this);var me=this;MEV.forEach(function(n){me.addEventListener(n,mrep)})}}catch(e){}return PL.apply(this,arguments)};");
        sb.append("window.__foxMedia=function(c,v){try{if(c==='next'||c==='prev'){var hn=MH[c==='next'?'nexttrack':'previoustrack'];if(hn){hn({action:c==='next'?'nexttrack':'previoustrack'});return 'ok'}}");
        sb.append("var m=mpick();if(!m)return JSON.stringify({has:false});");
        sb.append("if(c==='play'){if(MH.play&&m.paused)MH.play({action:'play'});else{var pp=m.play();if(pp&&pp.catch)pp.catch(function(){})}}");
        sb.append("else if(c==='pause'){mlist().forEach(function(x){try{x.pause()}catch(e){}})}");
        sb.append("else if(c==='toggle'){if(m.paused){var tp=m.play();if(tp&&tp.catch)tp.catch(function(){})}else m.pause()}");
        sb.append("else if(c==='seek'||c==='next'||c==='prev'){var d=c==='seek'?v:(c==='next'?30:-30);m.currentTime=Math.max(0,Math.min(isFinite(m.duration)?m.duration-0.3:1e9,m.currentTime+d))}");
        sb.append("else if(c==='seekto'){m.currentTime=v}");
        sb.append("else if(c==='rate'){window.__foxRate=v;mlist().forEach(function(x){try{x.playbackRate=v}catch(e){}})}");
        sb.append("return JSON.stringify({has:true,playing:!m.paused&&!m.ended,rate:m.playbackRate,t:m.currentTime||0,d:isFinite(m.duration)?m.duration:0,video:m.tagName==='VIDEO',muted:m.muted})}catch(e){return JSON.stringify({err:String(e)})}}}catch(e){}");
        // Hintergrund-Wiedergabe: Seite gilt immer als sichtbar, damit sie beim Verlassen der App nicht anhaelt
        if (bgPlay) {
            sb.append("var bgD=false;bgOn=function(){if(bgD)return;bgD=true;");
            sb.append("try{['hidden','webkitHidden'].forEach(function(k){Object.defineProperty(document,k,{get:function(){return false},configurable:true})});");
            sb.append("['visibilityState','webkitVisibilityState'].forEach(function(k){Object.defineProperty(document,k,{get:function(){return 'visible'},configurable:true})});");
            sb.append("['visibilitychange','webkitvisibilitychange'].forEach(function(n){window.addEventListener(n,function(e){e.stopImmediatePropagation()},true)})}catch(e){}};");
        }
        // Datenschutz-Signal (Global Privacy Control / Do Not Track)
        if (gpc) {
            sb.append("try{Object.defineProperty(Navigator.prototype,'globalPrivacyControl',{get:function(){return true},configurable:true,enumerable:true})}catch(e){}");
        }
        // Zoom auch dort erlauben, wo die Seite ihn sperrt
        if (forceZoom) {
            sb.append("try{if(window.top===window){var fz=function(){try{[].forEach.call(document.querySelectorAll('meta[name=viewport]'),function(m){var c=m.getAttribute('content')||'';");
            sb.append("var n=c.replace(/user-scalable\\s*=\\s*(no|0)/ig,'user-scalable=yes').replace(/maximum-scale\\s*=\\s*[\\d.]+/ig,'maximum-scale=10');if(n!==c)m.setAttribute('content',n)})}catch(e){}};");
            sb.append("fz();document.addEventListener('DOMContentLoaded',fz);setTimeout(fz,1500);setTimeout(fz,5000)}}catch(e){}");
        }
        sb.append("})();");
        return sb.toString();
    }

    private void installStartScript(Tab t) {
        try {
            if (t.startScript != null) {
                t.startScript.remove();
                t.startScript = null;
            }
            if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
                Set<String> all = new HashSet<>();
                all.add("*");
                t.startScript = WebViewCompat.addDocumentStartJavaScript(t.wv, startScript(t), all);
            }
        } catch (Throwable e) {
            t.startScript = null;
        }
    }

    // Holt eine blob:/data:-Datei aus der Seite und schreibt sie in Teilen nach "Download".
    private void blobDownload(Tab t, String url, String cd, String mime) {
        String token = UUID.randomUUID().toString();
        BlobJob job = new BlobJob();
        job.name = URLUtil.guessFileName(url, cd, mime);
        job.mime = mime == null ? "" : mime;
        jobs.put(token, job);
        String js = "(function(u,tk,nm){fetch(u).then(function(r){return r.blob()}).then(function(b){"
            + "var n=window.__foxDlName||nm;window.__foxDlName='';if(!FoxBlob.start(tk,n,b.type||''))throw 'start';"
            + "var CH=393216,pos=0;function next(){if(pos>=b.size){FoxBlob.end(tk,true,'');return;}"
            + "var fr=new FileReader();fr.onload=function(){var s=String(fr.result);if(!FoxBlob.chunk(tk,s.substring(s.indexOf(',')+1))){FoxBlob.end(tk,false,'Schreibfehler');return;}pos+=CH;next();};"
            + "fr.onerror=function(){FoxBlob.end(tk,false,'Lesefehler')};fr.readAsDataURL(b.slice(pos,pos+CH));}next();"
            + "}).catch(function(e){FoxBlob.end(tk,false,String(e))})})("
            + JSONObject.quote(url) + "," + JSONObject.quote(token) + "," + JSONObject.quote(job.name) + ")";
        t.wv.evaluateJavascript(js, null);
        JSObject o = new JSObject();
        o.put("name", job.name);
        o.put("blob", true);
        notifyListeners("download", o);
    }

    private static String safeName(String n) {
        n = n == null ? "" : n.replaceAll("[\\\\/:*?\"<>|\\n\\r]", "_").trim();
        return n.isEmpty() ? "download" : n;
    }

    class FoxBlob {
        @JavascriptInterface
        public boolean start(String token, String name, String mime) {
            BlobJob job = jobs.get(token);
            if (job == null || job.out != null) return false;
            try {
                String n = safeName(name == null || name.isEmpty() ? job.name : name);
                String m = mime == null || mime.isEmpty() ? job.mime : mime;
                if (n.indexOf('.') < 0 && m != null && !m.isEmpty()) {
                    String ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(m);
                    if (ext != null) n = n + "." + ext;
                }
                job.name = n;
                job.mime = m == null || m.isEmpty() ? "application/octet-stream" : m;
                if (Build.VERSION.SDK_INT >= 29) {
                    ContentResolver cr = getContext().getContentResolver();
                    ContentValues cv = new ContentValues();
                    cv.put(MediaStore.MediaColumns.DISPLAY_NAME, n);
                    cv.put(MediaStore.MediaColumns.MIME_TYPE, job.mime);
                    cv.put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                    job.uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                    if (job.uri == null) return false;
                    job.out = cr.openOutputStream(job.uri);
                } else {
                    File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    try {
                        dir.mkdirs();
                        job.file = unique(dir, n);
                        job.out = new FileOutputStream(job.file);
                    } catch (Throwable e) {
                        dir = getContext().getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                        dir.mkdirs();
                        job.file = unique(dir, n);
                        job.out = new FileOutputStream(job.file);
                    }
                }
                return job.out != null;
            } catch (Throwable e) {
                return false;
            }
        }

        @JavascriptInterface
        public boolean chunk(String token, String b64) {
            BlobJob job = jobs.get(token);
            if (job == null || job.out == null) return false;
            try {
                byte[] d = Base64.decode(b64, Base64.DEFAULT);
                job.out.write(d);
                job.size += d.length;
                return true;
            } catch (Throwable e) {
                return false;
            }
        }

        @JavascriptInterface
        public void end(String token, boolean ok, String err) {
            BlobJob job = jobs.remove(token);
            if (job == null) return;
            JSObject o = new JSObject();
            try {
                if (job.out != null) job.out.close();
            } catch (Throwable e) {
                ok = false;
            }
            try {
                if (Build.VERSION.SDK_INT >= 29 && job.uri != null) {
                    ContentResolver cr = getContext().getContentResolver();
                    if (ok) {
                        ContentValues cv = new ContentValues();
                        cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                        cr.update(job.uri, cv, null, null);
                    } else {
                        cr.delete(job.uri, null, null);
                    }
                } else if (!ok && job.file != null) {
                    job.file.delete();
                }
            } catch (Throwable e) {
                // egal
            }
            if (ok) {
                o.put("done", job.name);
                o.put("size", job.size);
                o.put("mime", job.mime);
                o.put("uri", job.uri != null ? job.uri.toString() : (job.file != null ? "file:" + job.file.getAbsolutePath() : ""));
            } else {
                o.put("error", "Download fehlgeschlagen: " + (err == null || err.isEmpty() ? "unbekannt" : err));
            }
            notifyListeners("download", o);
        }
    }

    private static File unique(File dir, String n) {
        File f = new File(dir, n);
        int dot = n.lastIndexOf('.');
        String base = dot > 0 ? n.substring(0, dot) : n, ext = dot > 0 ? n.substring(dot) : "";
        for (int i = 1; f.exists() && i < 999; i++) f = new File(dir, base + " (" + i + ")" + ext);
        return f;
    }

    private final FoxBlob foxBlob = new FoxBlob();

    private File stateFile(String key) {
        File d = new File(getContext().getFilesDir(), "tabs");
        d.mkdirs();
        return new File(d, key.replaceAll("[^0-9a-zA-Z_-]", "") + ".bin");
    }

    private boolean restoreFrom(Tab t, String key) {
        try {
            File f = stateFile(key);
            if (!f.exists() || f.length() == 0 || f.length() > 8_000_000) return false;
            byte[] d = new byte[(int) f.length()];
            FileInputStream in = new FileInputStream(f);
            int off = 0, n;
            while (off < d.length && (n = in.read(d, off, d.length - off)) > 0) off += n;
            in.close();
            Parcel p = Parcel.obtain();
            p.unmarshall(d, 0, off);
            p.setDataPosition(0);
            Bundle b = p.readBundle(getClass().getClassLoader());
            p.recycle();
            return b != null && t.wv.restoreState(b) != null;
        } catch (Throwable e) {
            return false;
        }
    }

    // ---------------------------------------------------------------- Passwort-Speicher (verschluesselt)

    private static String pwHost(String url) {
        try {
            String h = Uri.parse(url).getHost();
            if (h == null) return "";
            h = h.toLowerCase();
            if (h.startsWith("www.")) h = h.substring(4);
            else if (h.startsWith("m.")) h = h.substring(2);
            return h;
        } catch (Throwable e) {
            return "";
        }
    }

    private static boolean hostMatch(String a, String b) {
        return a.equals(b) || a.endsWith("." + b) || b.endsWith("." + a);
    }

    private SecretKey pwKey() throws Exception {
        KeyStore ks = KeyStore.getInstance("AndroidKeyStore");
        ks.load(null);
        if (ks.containsAlias("fox_pw")) return ((KeyStore.SecretKeyEntry) ks.getEntry("fox_pw", null)).getSecretKey();
        KeyGenerator kg = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder("fox_pw", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build());
        return kg.generateKey();
    }

    private File pwFile() {
        return new File(getContext().getFilesDir(), "pw.dat");
    }

    private synchronized JSONObject pw() {
        if (pwData != null) return pwData;
        JSONObject d = null;
        try {
            File f = pwFile();
            if (f.exists()) {
                byte[] raw = new byte[(int) f.length()];
                FileInputStream in = new FileInputStream(f);
                int off = 0, n;
                while (off < raw.length && (n = in.read(raw, off, raw.length - off)) > 0) off += n;
                in.close();
                String[] p = new String(raw, 0, off, StandardCharsets.UTF_8).split(":");
                Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
                c.init(Cipher.DECRYPT_MODE, pwKey(), new GCMParameterSpec(128, Base64.decode(p[0], Base64.NO_WRAP)));
                d = new JSONObject(new String(c.doFinal(Base64.decode(p[1], Base64.NO_WRAP)), StandardCharsets.UTF_8));
            }
        } catch (Throwable e) {
            d = null;
        }
        if (d == null) d = new JSONObject();
        try {
            if (!d.has("list")) d.put("list", new JSONArray());
            if (!d.has("never")) d.put("never", new JSONArray());
        } catch (Throwable e) {
            // egal
        }
        pwData = d;
        return d;
    }

    private synchronized void pwSaveAll() throws Exception {
        Cipher c = Cipher.getInstance("AES/GCM/NoPadding");
        c.init(Cipher.ENCRYPT_MODE, pwKey());
        byte[] ct = c.doFinal(pw().toString().getBytes(StandardCharsets.UTF_8));
        String out = Base64.encodeToString(c.getIV(), Base64.NO_WRAP) + ":" + Base64.encodeToString(ct, Base64.NO_WRAP);
        File tmp = new File(getContext().getFilesDir(), "pw.tmp");
        FileOutputStream fo = new FileOutputStream(tmp);
        fo.write(out.getBytes(StandardCharsets.UTF_8));
        fo.close();
        if (!tmp.renameTo(pwFile())) throw new Exception("Speichern fehlgeschlagen");
    }

    private synchronized List<JSONObject> pwFor(String host) {
        List<JSONObject> r = new ArrayList<>();
        JSONArray a = pw().optJSONArray("list");
        for (int i = 0; a != null && i < a.length(); i++) {
            JSONObject o = a.optJSONObject(i);
            if (o != null && hostMatch(o.optString("host"), host)) r.add(o);
        }
        return r;
    }

    private synchronized boolean pwNeverHas(String host) {
        JSONArray a = pw().optJSONArray("never");
        for (int i = 0; a != null && i < a.length(); i++) if (host.equals(a.optString(i))) return true;
        return false;
    }

    private void pwAvail(Tab t) {
        String host = pwHost(t.url);
        if (host.isEmpty()) return;
        List<JSONObject> l = pwFor(host);
        if (l.isEmpty()) return;
        JSONArray users = new JSONArray();
        for (JSONObject o : l) users.put(o.optString("user"));
        JSObject e = new JSObject();
        e.put("id", t.id);
        e.put("host", host);
        e.put("users", users);
        notifyListeners("pwAvail", e);
    }

    class FoxPw {
        private final Tab t;

        FoxPw(Tab t) {
            this.t = t;
        }

        void offer(final String user, final String pass) {
            if (pass == null || pass.isEmpty() || pass.length() > 500 || t.incognito || !pwOffer) return;
            main.post(() -> {
                String host = pwHost(t.wv.getUrl() == null ? t.url : t.wv.getUrl());
                if (host.isEmpty() || pwNeverHas(host)) return;
                String u = user == null ? "" : user.trim();
                boolean update = false;
                for (JSONObject o : pwFor(host)) {
                    if (o.optString("user").equals(u)) {
                        if (o.optString("pass").equals(pass)) return;
                        update = true;
                    }
                }
                String token = UUID.randomUUID().toString();
                JSONObject p = new JSONObject();
                try {
                    p.put("host", host);
                    p.put("user", u);
                    p.put("pass", pass);
                } catch (Throwable e) {
                    return;
                }
                pwPending.clear();
                pwPending.put(token, p);
                JSObject e = new JSObject();
                e.put("token", token);
                e.put("host", host);
                e.put("user", u);
                e.put("update", update);
                notifyListeners("pwOffer", e);
            });
        }

        @JavascriptInterface
        public void focus() {
            main.post(() -> {
                if (t.id == curId) pwAvail(t);
            });
        }
    }

    @PluginMethod
    public void pwSave(PluginCall call) {
        JSONObject p = pwPending.remove(call.getString("token", ""));
        if (p == null) {
            call.reject("Nichts zu speichern");
            return;
        }
        try {
            synchronized (this) {
                JSONArray a = pw().getJSONArray("list");
                JSONArray n = new JSONArray();
                for (int i = 0; i < a.length(); i++) {
                    JSONObject o = a.getJSONObject(i);
                    if (!(o.optString("host").equals(p.optString("host")) && o.optString("user").equals(p.optString("user")))) n.put(o);
                }
                p.put("t", System.currentTimeMillis());
                n.put(p);
                pw().put("list", n);
                pwSaveAll();
            }
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void pwNever(PluginCall call) {
        JSONObject p = pwPending.remove(call.getString("token", ""));
        try {
            synchronized (this) {
                if (p != null && !pwNeverHas(p.optString("host"))) pw().getJSONArray("never").put(p.optString("host"));
                pwSaveAll();
            }
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void pwFill(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String user = call.getString("user", "");
        ui(() -> {
            Tab t = tabs.get(id);
            if (t == null) {
                call.reject("Kein Tab");
                return;
            }
            String host = pwHost(t.wv.getUrl() == null ? t.url : t.wv.getUrl());
            JSONObject hit = null;
            for (JSONObject o : pwFor(host)) if (o.optString("user").equals(user)) hit = o;
            if (hit == null) {
                call.reject("Kein Eintrag für diese Seite");
                return;
            }
            String js = "(function(u,p,H){var lh=location.hostname.toLowerCase().replace(/^www\\./,'');if(lh!==H&&lh.slice(-H.length-1)!=='.'+H&&H.slice(-lh.length-1)!=='.'+lh)return false;"
                + "function vis(e){var r=e.getBoundingClientRect();return r.width>0&&r.height>0}"
                + "function setv(el,v){var d=Object.getOwnPropertyDescriptor(HTMLInputElement.prototype,'value');d.set.call(el,v);"
                + "el.dispatchEvent(new Event('input',{bubbles:true}));el.dispatchEvent(new Event('change',{bubbles:true}))}"
                + "var pw=[].slice.call(document.querySelectorAll('input[type=password]')).filter(vis)[0];"
                + "var cs=[].slice.call(document.querySelectorAll('input[type=email],input[type=text],input[type=tel],input:not([type])')).filter(vis);"
                + "var us=null;if(pw){cs.forEach(function(c){if(c.compareDocumentPosition(pw)&4)us=c})}"
                + "else{us=cs.filter(function(c){return /user|mail|login|name|kunde|konto|account/i.test((c.name||'')+(c.id||'')+(c.autocomplete||'')+c.type)})[0]||null}"
                + "if(us&&u)setv(us,u);if(pw)setv(pw,p);return !!(pw||us)})("
                + JSONObject.quote(hit.optString("user")) + "," + JSONObject.quote(hit.optString("pass")) + "," + JSONObject.quote(host.toLowerCase(Locale.ROOT)) + ")";
            final JSONObject cred = hit;
            t.wv.evaluateJavascript(js, v -> {
                boolean ok = "true".equals(v);
                if (!ok && t.fillProxy != null && !t.fillHost.isEmpty()
                    && (hostMatch(t.fillHost, cred.optString("host")) || (!regDomain(t.fillHost).isEmpty() && regDomain(t.fillHost).equals(regDomain(pwHost(t.url)))))) {
                    try {
                        JSONObject m = new JSONObject();
                        m.put("u", cred.optString("user"));
                        m.put("p", cred.optString("pass"));
                        t.fillProxy.postMessage(m.toString());
                        ok = true;
                    } catch (Throwable e) {
                        ok = false;
                    }
                }
                JSObject o = new JSObject();
                o.put("ok", ok);
                call.resolve(o);
            });
        });
    }

    @PluginMethod
    public void pwList(final PluginCall call) {
        ui(() -> {
            try {
                final int auth = BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
                if (BiometricManager.from(getContext()).canAuthenticate(auth) != BiometricManager.BIOMETRIC_SUCCESS) {
                    call.reject("nolock");
                    return;
                }
                BiometricPrompt bp = new BiometricPrompt(getActivity(), ContextCompat.getMainExecutor(getContext()),
                    new BiometricPrompt.AuthenticationCallback() {
                        @Override
                        public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                            try {
                                JSObject o = new JSObject();
                                synchronized (KiwiPlugin.this) {
                                    o.put("list", new JSONArray(pw().getJSONArray("list").toString()));
                                    o.put("never", new JSONArray(pw().getJSONArray("never").toString()));
                                }
                                call.resolve(o);
                            } catch (Throwable e) {
                                call.reject(String.valueOf(e.getMessage()));
                            }
                        }

                        @Override
                        public void onAuthenticationError(int code, CharSequence msg) {
                            call.reject("auth:" + msg);
                        }
                    });
                bp.authenticate(new BiometricPrompt.PromptInfo.Builder()
                    .setTitle("Passwörter anzeigen")
                    .setSubtitle("Fox Browser")
                    .setAllowedAuthenticators(auth)
                    .build());
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void pwDelete(PluginCall call) {
        String host = call.getString("host", ""), user = call.getString("user", "");
        boolean never = Boolean.TRUE.equals(call.getBoolean("never", false));
        try {
            synchronized (this) {
                String key = never ? "never" : "list";
                JSONArray a = pw().getJSONArray(key), n = new JSONArray();
                for (int i = 0; i < a.length(); i++) {
                    if (never) {
                        if (!a.optString(i).equals(host)) n.put(a.optString(i));
                    } else {
                        JSONObject o = a.getJSONObject(i);
                        if (!(o.optString("host").equals(host) && o.optString("user").equals(user))) n.put(o);
                    }
                }
                pw().put(key, n);
                pwSaveAll();
            }
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void pwCount(PluginCall call) {
        JSObject o = new JSObject();
        synchronized (this) {
            o.put("count", pw().optJSONArray("list") == null ? 0 : pw().optJSONArray("list").length());
        }
        call.resolve(o);
    }

    private static final String P2_PROFILE = "fox_profil2";

    private Tab createTab(boolean incognito, boolean desktop) {
        return createTab(incognito, desktop, 0);
    }

    private Tab createTab(boolean incognito, boolean desktop, int profile) {
        final Tab t = new Tab();
        t.id = nextId++;
        t.incognito = incognito;
        t.desktop = desktop;
        final WebView wv = new WebView(getContext()) {
            @Override
            protected void onWindowVisibilityChanged(int visibility) {
                // Hintergrund-Wiedergabe: Seite merkt nicht, dass die App verlassen wurde
                if (visibility != View.VISIBLE && bgPlay && t.media) super.onWindowVisibilityChanged(View.VISIBLE);
                else super.onWindowVisibilityChanged(visibility);
            }
        };
        t.wv = wv;
        if (!incognito && profile == 2) {
            try {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                    ProfileStore.getInstance().getOrCreateProfile(P2_PROFILE);
                    WebViewCompat.setProfile(wv, P2_PROFILE);
                    t.profile = 2;
                }
            } catch (Throwable e) {
                // ohne zweites Profil weiter
            }
        }
        if (incognito) {
            try {
                if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                    ProfileStore.getInstance().getOrCreateProfile(INC_PROFILE);
                    WebViewCompat.setProfile(wv, INC_PROFILE);
                    t.isolated = true;
                }
            } catch (Throwable e) {
                // Kein eigenes Profil moeglich: Tab laeuft ohne getrennte Cookies
            }
        }
        WebSettings s = wv.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setSupportZoom(true);
        s.setBuiltInZoomControls(true);
        s.setDisplayZoomControls(false);
        s.setSupportMultipleWindows(true);
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(true);
        s.setMixedContentMode(WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(false);
        s.setGeolocationEnabled(true);
        if (incognito) s.setCacheMode(WebSettings.LOAD_NO_CACHE);
        t.origUa = s.getUserAgentString();
        t.mobileUa = chromeUa(t.origUa);
        applyUa(t);
        CookieManager.getInstance().setAcceptCookie(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true);
        wv.setBackgroundColor(0xFFFFFFFF);

        wv.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                String u = r.getUrl().toString();
                if (r.isForMainFrame() && r.hasGesture()) t.userNavAt = System.currentTimeMillis();
                String sc = r.getUrl().getScheme();
                if (sc == null) return false;
                if (sc.equals("foxhttp")) {
                    String rest = u.substring("foxhttp://".length());
                    String h = Uri.parse("http://" + rest).getHost();
                    if (h != null) httpOk.add(h);
                    t.upgrade = null;
                    v.loadUrl("http://" + rest);
                    return true;
                }
                if (clean && r.isForMainFrame() && (sc.equals("http") || sc.equals("https")) && u.indexOf('?') > 0 && !t.compat && !compatFor(u)) {
                    String cu = cleanUrl(u);
                    if (!cu.equals(u)) {
                        long now = System.currentTimeMillis();
                        if (!(cu.equals(t.lastClean) && now - t.lastCleanAt < 6000)) {
                            t.lastClean = cu;
                            t.lastCleanAt = now;
                            v.loadUrl(cu, extraHeaders(cu));
                            return true;
                        }
                    }
                }
                if ((sc.equals("http") || sc.equals("https")) && r.isForMainFrame() && isUserJs(u)) {
                    usInstallEvent(t, u);
                    return true;
                }
                if (sc.equals("http") || sc.equals("https") || sc.equals("about") || sc.equals("blob") || sc.equals("data")) return false;
                if (r.hasGesture() || (r.isForMainFrame() && r.isRedirect() && System.currentTimeMillis() - t.userNavAt < 15000)) externalIntent(u);
                else if (r.isForMainFrame()) {
                    JSObject o = new JSObject();
                    o.put("id", t.id);
                    o.put("url", u);
                    notifyListeners("extAsk", o);
                }
                return true;
            }

            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                FoxExt fx = FoxExt.inst;
                if (fx != null) {
                    WebResourceResponse er = fx.serveTab(r.getUrl());
                    if (er != null) return er;
                }
                if (r.isForMainFrame() || t.compat || !siteFlag(t.url, "ab", adblock)) return null;
                String host = r.getUrl().getHost();
                if (isBlocked(host)) return countBlock(t);
                FoxFilters ff = filters;
                if (ff != null && useFilters && host != null) {
                    String u = r.getUrl().toString();
                    if (u.startsWith("http")) {
                        Map<String, String> hd = r.getRequestHeaders();
                        String acc = hd == null ? null : (hd.containsKey("Accept") ? hd.get("Accept") : hd.get("accept"));
                        String ph = null;
                        try {
                            ph = Uri.parse(t.url).getHost();
                        } catch (Throwable e) {
                            ph = null;
                        }
                        if (ff.block(u, host, ph, FoxFilters.guessType(u, acc))) return countBlock(t);
                    }
                }
                return null;
            }

            @Override
            public void onPageStarted(WebView v, String url, Bitmap fav) {
                if (httpsOnly && url != null && url.startsWith("http://")) {
                    String h = Uri.parse(url).getHost();
                    if (h != null && !httpOk.contains(h) && !isLocalHost(h)) {
                        v.stopLoading();
                        t.upgrade = h;
                        String hu = "https://" + url.substring(7);
                        v.loadUrl(hu, prepLoad(t, hu));
                        return;
                    }
                }
                synchronized (t.gmMenu) {
                    t.gmMenu.clear();
                }
                t.blocked = 0;
                if (url != null && url.startsWith("http") && isUserJs(url)) {
                    v.stopLoading();
                    usInstallEvent(t, url);
                    if (v.canGoBack()) v.goBack();
                    return;
                }
                if (url != null && url.startsWith("http")) {
                    boolean cm = compatFor(url);
                    if (cm != t.compat) {
                        t.compat = cm;
                        applyUa(t);
                        if (!t.desktop) {
                            v.stopLoading();
                            v.loadUrl(url, extraHeaders(url));
                            return;
                        }
                    }
                }
                JSONObject so = siteOf(url);
                if (so.has("desk") && so.optBoolean("desk") != t.desktop && url != null && url.startsWith("http")) {
                    t.desktop = so.optBoolean("desk");
                    applyUa(t);
                    installStartScript(t);
                    v.stopLoading();
                    String du = t.desktop ? desktopHostUrl(url) : url;
                    v.loadUrl(du, extraHeaders(du));
                    return;
                }
                if (url != null && url.startsWith("http")) {
                    WebSettings ws = v.getSettings();
                    boolean js = siteFlag(url, "js", true);
                    if (ws.getJavaScriptEnabled() != js) {
                        ws.setJavaScriptEnabled(js);
                        v.stopLoading();
                        v.loadUrl(url);
                        return;
                    }
                    boolean saveData = dataSaver == 2 || (dataSaver == 1 && metered());
                    ws.setBlockNetworkImage(!siteFlag(url, "img", !saveData));
                    if (ws.getAllowFileAccess()) ws.setAllowFileAccess(false);
                }
                v.getSettings().setTextZoom(so.optInt("zoom", textZoom));
                if (t.media || t.playing) mediaGoneFor(t);
                t.error = false;
                t.url = url;
                t.progress = 5;
                emit(t);
                if (FoxExt.inst != null) FoxExt.inst.tabStarted(t, url);
            }

            @Override
            public void onPageCommitVisible(WebView v, String url) {
                if (FoxExt.inst != null && !t.error) FoxExt.inst.tabCommit(t, url);
                if (t.startScript == null) v.evaluateJavascript(startScript(t), null);
                if (t.compat) return;
                boolean dk = siteFlag(url, "dk", dark);
                if (dk || dark) injectDark(v, dk);
                injectFilterCss(v, url);
            }

            @Override
            public void onPageFinished(WebView v, String url) {
                t.progress = 100;
                if (t.holder != null) t.holder.setRefreshing(false);
                if (!t.error) {
                    t.url = url;
                    t.upgrade = null;
                }
                if (!t.compat) {
                    boolean dk = siteFlag(url, "dk", dark);
                    if (dk || dark) injectDark(v, dk);
                    if (!t.error) injectFilterCss(v, url);
                    if (!t.error && url != null && url.startsWith("http")) runScripts(v, url);
                }
                if (!t.error && t.id == curId && !pwFor(pwHost(url)).isEmpty()) {
                    v.evaluateJavascript("!!document.querySelector('input[type=password]')", r -> {
                        if ("true".equals(r)) pwAvail(t);
                    });
                }
                emit(t);
                if (FoxExt.inst != null && !t.error) FoxExt.inst.tabFinished(t, url);
                if (!t.error && url != null && url.startsWith("http")) {
                    JSObject o = new JSObject();
                    o.put("id", t.id);
                    o.put("url", url);
                    o.put("title", t.title);
                    notifyListeners("visit", o);
                }
            }

            @Override
            public void doUpdateVisitedHistory(WebView v, String url, boolean isReload) {
                if (!t.error) t.url = url;
                emit(t);
                if (FoxExt.inst != null && !t.error) FoxExt.inst.tabUrl(t, url);
            }

            @Override
            public void onReceivedError(WebView v, WebResourceRequest r, WebResourceError e) {
                if (!r.isForMainFrame()) return;
                t.error = true;
                String d = String.valueOf(e.getDescription());
                String u = r.getUrl().toString();
                log("Ladefehler " + e.getErrorCode() + " (" + d + "): " + (t.incognito ? "[Inkognito]" : u));
                t.url = u;
                if (t.upgrade != null && u.startsWith("https://") && t.upgrade.equals(r.getUrl().getHost())) {
                    v.loadDataWithBaseURL(u, httpPage(u), "text/html", "utf-8", u);
                    return;
                }
                v.loadDataWithBaseURL(u, errorPage(u, "Seite nicht erreichbar", "Prüfe deine Verbindung und die Adresse. (" + d + ")"),
                    "text/html", "utf-8", u);
            }

            @Override
            public boolean onRenderProcessGone(WebView v, RenderProcessGoneDetail d) {
                boolean crash = Build.VERSION.SDK_INT >= 26 && d != null && d.didCrash();
                log("Seiten-Prozess " + (crash ? "abgestürzt" : "vom System beendet (Speicher)") + ": " + (t.incognito ? "[Inkognito]" : t.url));
                mediaGoneFor(t);
                if (tabs.get(t.id) == t) tabs.remove(t.id);
                if (FoxExt.inst != null) FoxExt.inst.tabClosed(t.id);
                try {
                    box().removeView(t.holder);
                    v.destroy();
                } catch (Throwable e) {
                    // egal
                }
                JSObject o = new JSObject();
                o.put("id", t.id);
                o.put("crash", crash);
                notifyListeners("gone", o);
                return true;
            }

            @Override
            public void onReceivedHttpAuthRequest(WebView v, HttpAuthHandler h, String host, String realm) {
                if (FoxExt.inst != null && FoxExt.inst.auth(t, h, host, realm)) return;
                super.onReceivedHttpAuthRequest(v, h, host, realm);
            }

            @Override
            public void onReceivedSslError(WebView v, SslErrorHandler h, SslError e) {
                log("Zertifikatsfehler " + e.getPrimaryError() + ": " + (t.incognito ? "[Inkognito]" : e.getUrl()));
                h.cancel();
                t.error = true;
                String u = e.getUrl();
                t.url = u;
                if (t.upgrade != null && u != null && u.startsWith("https://") && t.upgrade.equals(Uri.parse(u).getHost())) {
                    v.loadDataWithBaseURL(u, httpPage(u), "text/html", "utf-8", u);
                    return;
                }
                v.loadDataWithBaseURL(u, errorPage(u, "Verbindung nicht sicher",
                    "Das Zertifikat der Seite ist ungültig. Fox Browser lädt sie zu deinem Schutz nicht."), "text/html", "utf-8", u);
            }
        });

        wv.setWebChromeClient(new WebChromeClient() {
            @Override
            public void onProgressChanged(WebView v, int p) {
                t.progress = p;
                emit(t);
            }

            @Override
            public void onReceivedTitle(WebView v, String title) {
                t.title = title == null ? "" : title;
                emit(t);
                if (FoxExt.inst != null) FoxExt.inst.tabTitle(t, t.title);
            }

            @Override
            public void onReceivedIcon(WebView v, Bitmap icon) {
                try {
                    if (icon == null) return;
                    Bitmap b = Bitmap.createScaledBitmap(icon, 48, 48, true);
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    b.compress(Bitmap.CompressFormat.PNG, 90, bo);
                    JSObject o = new JSObject();
                    o.put("id", t.id);
                    o.put("url", t.url);
                    o.put("data", Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
                    notifyListeners("icon", o);
                } catch (Throwable e) {
                    // Symbol weglassen
                }
            }

            @Override
            public boolean onCreateWindow(WebView v, boolean isDialog, boolean isUserGesture, Message resultMsg) {
                if (!isUserGesture && adblock) return false; // Pop-up ohne Tippen: blocken
                Tab n = createTab(t.incognito, t.desktop, t.profile);
                WebView.WebViewTransport tr = (WebView.WebViewTransport) resultMsg.obj;
                tr.setWebView(n.wv);
                if (FoxExt.inst != null) FoxExt.inst.tabOpened(n.id, t.id);
                resultMsg.sendToTarget();
                JSObject o = new JSObject();
                o.put("id", n.id);
                o.put("from", t.id);
                o.put("incognito", n.incognito);
                notifyListeners("opened", o);
                return true;
            }

            @Override
            public void onCloseWindow(WebView v) {
                JSObject o = new JSObject();
                o.put("id", t.id);
                notifyListeners("closeReq", o);
            }

            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (chooser == null) return false;
                if (fileCb != null) fileCb.onReceiveValue(null);
                fileCb = cb;
                try {
                    chooser.launch(p.createIntent());
                } catch (Throwable e) {
                    fileCb = null;
                    cb.onReceiveValue(null);
                }
                return true;
            }

            @Override
            public void onShowCustomView(View view, CustomViewCallback cb) {
                if (customView != null) {
                    cb.onCustomViewHidden();
                    return;
                }
                customView = view;
                customCb = cb;
                box().addView(view, new FrameLayout.LayoutParams(-1, -1));
                getActivity().getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
                applyVisibility();
                if (landscape) {
                    t.wv.evaluateJavascript(ORIENT_JS, r -> {
                        if (customView == null) return;
                        String s = r == null ? "" : r.replace("\"", "");
                        int x = s.indexOf('x');
                        boolean land = s.equals("frame");
                        if (x > 0) {
                            try {
                                land = Integer.parseInt(s.substring(0, x)) > Integer.parseInt(s.substring(x + 1));
                            } catch (Throwable e) {
                                land = false;
                            }
                        }
                        if (land) {
                            try {
                                getActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
                                orientSet = true;
                            } catch (Throwable e) {
                                // egal
                            }
                        }
                    });
                }
                JSObject o = new JSObject();
                o.put("on", true);
                notifyListeners("fullscreen", o);
            }

            @Override
            public void onHideCustomView() {
                hideCustom();
            }

            @Override
            public void onPermissionRequest(final PermissionRequest r) {
                final List<String> res = new ArrayList<>();
                final List<String> need = new ArrayList<>();
                List<String> names = new ArrayList<>();
                for (String x : r.getResources()) {
                    if (PermissionRequest.RESOURCE_VIDEO_CAPTURE.equals(x)) {
                        res.add(x);
                        need.add(Manifest.permission.CAMERA);
                        names.add("die Kamera");
                    } else if (PermissionRequest.RESOURCE_AUDIO_CAPTURE.equals(x)) {
                        res.add(x);
                        need.add(Manifest.permission.RECORD_AUDIO);
                        names.add("das Mikrofon");
                    }
                }
                if (res.isEmpty() || permLauncher == null) {
                    r.deny();
                    return;
                }
                final String[] resArr = res.toArray(new String[0]);
                askPerm(String.valueOf(r.getOrigin()), TextUtils.join(" und ", names), () -> {
                    List<String> miss = new ArrayList<>();
                    for (String p : need) {
                        if (ContextCompat.checkSelfPermission(getContext(), p) != PackageManager.PERMISSION_GRANTED) miss.add(p);
                    }
                    if (miss.isEmpty()) {
                        r.grant(resArr);
                    } else {
                        pendingReq = r;
                        pendingRes = resArr;
                        permLauncher.launch(miss.toArray(new String[0]));
                    }
                }, () -> r.deny());
            }

            @Override
            public void onPermissionRequestCanceled(PermissionRequest r) {
                if (pendingReq == r) pendingReq = null;
            }

            @Override
            public void onGeolocationPermissionsShowPrompt(final String origin, final GeolocationPermissions.Callback cb) {
                if (permLauncher == null) {
                    cb.invoke(origin, false, false);
                    return;
                }
                askPerm(origin, "deinen Standort", () -> {
                    boolean has = ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                        || ContextCompat.checkSelfPermission(getContext(), Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
                    if (has) {
                        cb.invoke(origin, true, false);
                    } else {
                        pendingGeo = cb;
                        pendingOrigin = origin;
                        permLauncher.launch(new String[] {Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
                    }
                }, () -> cb.invoke(origin, false, false));
            }

            @Override
            public boolean onJsAlert(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(getActivity()).setMessage(msg)
                    .setPositiveButton("OK", (d, w) -> r.confirm())
                    .setOnCancelListener(d -> r.cancel()).show();
                return true;
            }

            @Override
            public boolean onJsConfirm(WebView v, String url, String msg, final JsResult r) {
                new AlertDialog.Builder(getActivity()).setMessage(msg)
                    .setPositiveButton("OK", (d, w) -> r.confirm())
                    .setNegativeButton("Abbrechen", (d, w) -> r.cancel())
                    .setOnCancelListener(d -> r.cancel()).show();
                return true;
            }

            @Override
            public boolean onJsPrompt(WebView v, String url, String msg, String def, final JsPromptResult r) {
                final EditText et = new EditText(getActivity());
                et.setText(def == null ? "" : def);
                new AlertDialog.Builder(getActivity()).setMessage(msg).setView(et)
                    .setPositiveButton("OK", (d, w) -> r.confirm(et.getText().toString()))
                    .setNegativeButton("Abbrechen", (d, w) -> r.cancel())
                    .setOnCancelListener(d -> r.cancel()).show();
                return true;
            }

            @Override
            public boolean onConsoleMessage(ConsoleMessage m) {
                return true;
            }
        });

        wv.setDownloadListener((url, ua, cd, mime, len) -> {
            if (url != null && url.startsWith("http") && isUserJs(url)) usInstallEvent(t, url);
            else if (url != null && (url.startsWith("blob:") || url.startsWith("data:"))) blobDownload(t, url, cd, mime);
            else if (askDl) askDownload(t, url, ua, cd, mime, len);
            else startDownload(url, ua, cd, mime, null, cookiesFor(t));
        });
        wv.addJavascriptInterface(foxBlob, "FoxBlob");
        wv.addJavascriptInterface(new FoxPw(t), "FoxPw");
        wv.addJavascriptInterface(new FoxMedia(t), "FoxMedia");
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.WEB_MESSAGE_LISTENER)) {
                Set<String> all = new HashSet<>();
                all.add("*");
                final FoxPw fpw = new FoxPw(t);
                WebViewCompat.addWebMessageListener(wv, "FoxSave", all, (view, message, sourceOrigin, isMainFrame, replyProxy) -> {
                    try {
                        if (!isMainFrame || sourceOrigin == null || message.getData() == null || message.getData().length() > 3000) return;
                        String oh = sourceOrigin.getHost() == null ? "" : sourceOrigin.getHost().toLowerCase(Locale.ROOT);
                        String ph = Uri.parse(t.wv.getUrl() == null ? t.url : t.wv.getUrl()).getHost();
                        if (ph == null || !oh.equals(ph.toLowerCase(Locale.ROOT))) return;
                        JSONObject m = new JSONObject(message.getData());
                        fpw.offer(m.optString("u"), m.optString("p"));
                    } catch (Throwable e) {
                        // kaputte Nachricht
                    }
                });
                WebViewCompat.addWebMessageListener(wv, "FoxGM", all, (view, message, sourceOrigin, isMainFrame, replyProxy) ->
                    gmMessage(t, message.getData(), isMainFrame, sourceOrigin == null ? null : sourceOrigin.getHost(), replyProxy));
                WebViewCompat.addWebMessageListener(wv, "FoxFill", all, (view, message, sourceOrigin, isMainFrame, replyProxy) -> {
                    if (isMainFrame || !"focus".equals(message.getData())) return;
                    t.fillProxy = replyProxy;
                    t.fillHost = sourceOrigin == null || sourceOrigin.getHost() == null ? "" : sourceOrigin.getHost().toLowerCase();
                    if (t.id == curId) pwAvail(t);
                });
            }
        } catch (Throwable e) {
            // ohne Rahmen-Ausfuellen weiter
        }
        if (FoxExt.inst != null) FoxExt.inst.attachTab(t);

        wv.setOnLongClickListener(v -> {
            WebView.HitTestResult h = wv.getHitTestResult();
            final int ty = h.getType();
            if (ty != WebView.HitTestResult.SRC_ANCHOR_TYPE && ty != WebView.HitTestResult.IMAGE_TYPE
                && ty != WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE) return false;
            final String extra = h.getExtra() == null ? "" : h.getExtra();
            Message m = new Handler(Looper.getMainLooper(), msg -> {
                Bundle b = msg.getData();
                String link = b.getString("url", "");
                String img = b.getString("src", "");
                if (ty == WebView.HitTestResult.SRC_ANCHOR_TYPE && link.isEmpty()) link = extra;
                if (ty == WebView.HitTestResult.IMAGE_TYPE && img.isEmpty()) img = extra;
                JSObject o = new JSObject();
                o.put("id", t.id);
                o.put("link", link);
                o.put("img", img);
                notifyListeners("hit", o);
                return true;
            }).obtainMessage();
            wv.requestFocusNodeHref(m);
            return true;
        });

        final int[] acc = {0};
        wv.setOnScrollChangeListener((v, sx, sy, ox, oy) -> {
            if (t.id != curId) return;
            int d = sy - oy;
            if (d == 0) return;
            if ((acc[0] > 0) != (d > 0)) acc[0] = 0;
            acc[0] += d;
            if (Math.abs(acc[0]) >= 40 || sy <= 4) {
                JSObject o = new JSObject();
                o.put("id", t.id);
                o.put("dy", acc[0]);
                o.put("y", sy);
                notifyListeners("scroll", o);
                acc[0] = 0;
            }
        });

        wv.setFindListener((active, total, done) -> {
            JSObject o = new JSObject();
            o.put("id", t.id);
            o.put("active", active);
            o.put("total", total);
            notifyListeners("found", o);
        });

        installStartScript(t);
        SwipeRefreshLayout sr = new SwipeRefreshLayout(getContext());
        sr.setColorSchemeColors(0xFFE8640C);
        sr.setEnabled(pull);
        sr.setOnRefreshListener(() -> wv.reload());
        sr.setOnChildScrollUpCallback((parent, child) -> wv.getScrollY() > 0);
        sr.addView(wv, new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        t.holder = sr;
        sr.setVisibility(View.GONE);
        box().addView(sr);
        place(t);
        tabs.put(t.id, t);
        return t;
    }

    private void askPerm(String origin, String what, final Runnable allow, final Runnable deny) {
        String host = origin;
        try {
            String h = Uri.parse(origin).getHost();
            if (h != null) host = h;
        } catch (Throwable e) {
            // Adresse unlesbar: ganze Zeichenkette zeigen
        }
        new AlertDialog.Builder(getActivity())
            .setTitle(host)
            .setMessage(host + " möchte " + what + " nutzen.")
            .setPositiveButton("Erlauben", (d, w) -> allow.run())
            .setNegativeButton("Ablehnen", (d, w) -> deny.run())
            .setOnCancelListener(d -> deny.run())
            .show();
    }

    private void hideCustom() {
        if (customView == null) return;
        try {
            box().removeView(customView);
        } catch (Throwable e) {
            // egal
        }
        View v = customView;
        customView = null;
        if (customCb != null) customCb.onCustomViewHidden();
        customCb = null;
        getActivity().getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_VISIBLE);
        if (orientSet) {
            orientSet = false;
            try {
                getActivity().setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
            } catch (Throwable e) {
                // egal
            }
        }
        applyVisibility();
        JSObject o = new JSObject();
        o.put("on", false);
        notifyListeners("fullscreen", o);
    }

    private final Map<String, Object[]> dlPending = new HashMap<>();

    private void askDownload(Tab t, String url, String ua, String cd, String mime, long len) {
        if (!url.startsWith("http")) {
            startDownload(url, ua, cd, mime);
            return;
        }
        String token = UUID.randomUUID().toString();
        synchronized (dlPending) {
            if (dlPending.size() > 20) dlPending.clear();
            dlPending.put(token, new Object[]{url, ua, cd, mime, t});
        }
        JSObject o = new JSObject();
        o.put("token", token);
        o.put("id", t.id);
        o.put("name", URLUtil.guessFileName(url, cd, mime));
        o.put("size", len);
        o.put("mime", mime == null ? "" : mime);
        o.put("host", Uri.parse(url).getHost() == null ? "" : Uri.parse(url).getHost());
        notifyListeners("dlAsk", o);
    }

    @PluginMethod
    public void dlConfirm(final PluginCall call) {
        final String token = call.getString("token", "");
        final String name = call.getString("name", "");
        final Object[] p;
        synchronized (dlPending) {
            p = dlPending.remove(token);
        }
        if (p == null) {
            call.reject("Abgelaufen");
            return;
        }
        ui(() -> {
            startDownload((String) p[0], (String) p[1], (String) p[2], (String) p[3], name, cookiesFor((Tab) p[4]));
            call.resolve();
        });
    }

    private void startDownload(String url, String ua, String cd, String mime) {
        startDownload(url, ua, cd, mime, null, CookieManager.getInstance());
    }

    private void startDownload(String url, String ua, String cd, String mime, String nameOverride, CookieManager cookieMgr) {
        JSObject o = new JSObject();
        try {
            if (!url.startsWith("http")) {
                o.put("error", "Diese Datei lässt sich so nicht laden.");
                notifyListeners("download", o);
                return;
            }
            String fn = URLUtil.guessFileName(url, cd, mime);
            if (nameOverride != null) {
                String nn = nameOverride.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").trim();
                while (nn.startsWith(".")) nn = nn.substring(1);
                if (nn.length() > 150) nn = nn.substring(0, 150);
                if (!nn.isEmpty()) fn = nn;
            }
            DownloadManager.Request r = new DownloadManager.Request(Uri.parse(url));
            if (mime != null && !mime.isEmpty()) r.setMimeType(mime);
            String ck = (cookieMgr == null ? CookieManager.getInstance() : cookieMgr).getCookie(url);
            if (ck != null) r.addRequestHeader("Cookie", ck);
            if (ua != null) r.addRequestHeader("User-Agent", ua);
            r.setTitle(fn);
            r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fn);
            long dl = ((DownloadManager) getContext().getSystemService(Context.DOWNLOAD_SERVICE)).enqueue(r);
            o.put("name", fn);
            o.put("dl", dl);
            o.put("mime", mime == null ? "" : mime);
        } catch (Throwable e) {
            o.put("error", "Download fehlgeschlagen: " + e.getMessage());
            log("Download fehlgeschlagen: " + e);
        }
        notifyListeners("download", o);
    }

    // ---------------------------------------------------------------- Erweiterungen (FoxExt)

    void extEvent(String name, JSObject o) {
        notifyListeners(name, o);
    }

    Tab extTab(int id) {
        return tabs.get(id);
    }

    Tab extCur() {
        return tabs.get(curId);
    }

    int extCurId() {
        return curId;
    }

    List<Tab> extTabs() {
        List<Integer> ids = new ArrayList<>(tabs.keySet());
        java.util.Collections.sort(ids);
        List<Tab> l = new ArrayList<>();
        for (Integer i : ids) l.add(tabs.get(i));
        return l;
    }

    int extIndex(int id) {
        int i = 0;
        for (Tab t : extTabs()) {
            if (t.id == id) return i;
            i++;
        }
        return -1;
    }

    String extUa() {
        Tab t = tabs.get(curId);
        if (t != null && t.mobileUa != null) return t.mobileUa;
        try {
            return chromeUa(WebSettings.getDefaultUserAgent(getContext()));
        } catch (Throwable e) {
            return "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36";
        }
    }

    /** Neuer Tab fuer eine Erweiterung (tabs.create); die Oberflaeche nimmt ihn ueber "opened" auf. */
    Tab extNewTab(String url, boolean active) {
        Tab cur = tabs.get(curId);
        Tab t = createTab(false, cur != null && cur.desktop);
        if (url != null && !url.isEmpty()) {
            t.url = url;
            t.wv.loadUrl(url, prepLoad(t, url));
        }
        if (FoxExt.inst != null && cur != null) FoxExt.inst.tabOpened(t.id, cur.id);
        JSObject o = new JSObject();
        o.put("id", t.id);
        o.put("from", cur == null ? -1 : cur.id);
        o.put("incognito", false);
        o.put("bg", !active);
        o.put("url", url == null ? "" : url);
        notifyListeners("opened", o);
        return t;
    }

    void extLoad(Tab t, String url) {
        t.url = url;
        t.wv.loadUrl(url, prepLoad(t, url));
    }

    void extSelect(int id) {
        JSObject o = new JSObject();
        o.put("id", id);
        notifyListeners("extSelect", o);
    }

    void extClose(int id) {
        JSObject o = new JSObject();
        o.put("id", id);
        notifyListeners("closeReq", o);
    }

    void extExternal(String u) {
        externalIntent(u);
    }

    @PluginMethod
    public void extList(PluginCall call) {
        ui(() -> {
            JSObject o = new JSObject();
            o.put("list", FoxExt.inst == null ? new com.getcapacitor.JSArray() : FoxExt.inst.list(curId));
            call.resolve(o);
        });
    }

    // ---- Chrome Web Store: Erweiterung direkt bei Google holen
    private final Map<String, String> cwsPending = new HashMap<>();

    private static boolean cwsHost(String h) {
        if (h == null) return false;
        h = h.toLowerCase(Locale.ROOT);
        return h.equals("clients2.google.com") || h.equals("clients2.googleusercontent.com")
            || h.endsWith(".gvt1.com") || h.equals("gvt1.com") || h.equals("update.googleapis.com");
    }

    /** CRX2/CRX3-Kopf abschneiden, die ZIP dahinter zurueckgeben. */
    static byte[] crxToZip(byte[] b) throws Exception {
        if (b.length > 16 && b[0] == 'C' && b[1] == 'r' && b[2] == '2' && b[3] == '4') {
            java.nio.ByteBuffer bb = java.nio.ByteBuffer.wrap(b).order(java.nio.ByteOrder.LITTLE_ENDIAN);
            int ver = bb.getInt(4);
            long off;
            if (ver == 3) off = 12L + (bb.getInt(8) & 0xffffffffL);
            else if (ver == 2) off = 16L + (bb.getInt(8) & 0xffffffffL) + (bb.getInt(12) & 0xffffffffL);
            else throw new Exception("Unbekanntes CRX-Format");
            if (off <= 0 || off >= b.length) throw new Exception("Defekte CRX-Datei");
            b = java.util.Arrays.copyOfRange(b, (int) off, b.length);
        }
        if (b.length < 4 || b[0] != 'P' || b[1] != 'K') throw new Exception("Keine Erweiterung erhalten");
        return b;
    }

    private static String cwsMsg(String v, Map<String, byte[]> files, String defLoc) {
        if (v == null || !v.startsWith("__MSG_") || !v.endsWith("__")) return v;
        String key = v.substring(6, v.length() - 2).toLowerCase(Locale.ROOT);
        for (String loc : new String[]{"de", defLoc, "en", "en_US"}) {
            if (loc == null || loc.isEmpty()) continue;
            byte[] m = files.get("_locales/" + loc + "/messages.json");
            if (m == null) continue;
            try {
                JSONObject j = new JSONObject(new String(m, "UTF-8").replaceFirst("^\uFEFF", ""));
                java.util.Iterator<String> it = j.keys();
                while (it.hasNext()) {
                    String k = it.next();
                    if (k.toLowerCase(Locale.ROOT).equals(key)) return j.getJSONObject(k).optString("message", v);
                }
            } catch (Throwable e) {
                // naechste Sprache
            }
        }
        return v;
    }

    @PluginMethod
    public void cwsFetch(final PluginCall call) {
        final String id = call.getString("id", "");
        if (!id.matches("[a-p]{32}")) {
            call.reject("Ungültige Erweiterungs-ID");
            return;
        }
        net.execute(() -> {
            HttpURLConnection c = null;
            try {
                String u = "https://clients2.google.com/service/update2/crx?response=redirect&os=android&arch=arm64&os_arch=arm64"
                    + "&prod=chromecrx&prodchannel=&prodversion=" + chromeMajor() + ".0.0.0&acceptformat=crx2,crx3&x=id%3D" + id + "%26uc";
                byte[] body = null;
                for (int hop = 0; hop < 6; hop++) {
                    URL url = new URL(u);
                    if (!"https".equals(url.getProtocol()) || !cwsHost(url.getHost())) throw new Exception("Unerwartete Download-Adresse");
                    c = (HttpURLConnection) url.openConnection();
                    c.setInstanceFollowRedirects(false);
                    c.setConnectTimeout(20000);
                    c.setReadTimeout(60000);
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/" + chromeMajor() + ".0.0.0 Mobile Safari/537.36");
                    int st = c.getResponseCode();
                    if (st >= 300 && st < 400) {
                        String loc = c.getHeaderField("Location");
                        c.disconnect();
                        if (loc == null) throw new Exception("Weiterleitung ohne Ziel");
                        u = new URL(url, loc).toString();
                        continue;
                    }
                    if (st == 204 || st == 404) throw new Exception("Google liefert diese Erweiterung nicht aus (vielleicht nur für bestimmte Länder oder kostenpflichtig)");
                    if (st != 200) throw new Exception("Fehler " + st + " beim Laden");
                    long len = c.getContentLengthLong();
                    if (len > 60L * 1024 * 1024) throw new Exception("Die Erweiterung ist zu groß");
                    try (InputStream in = c.getInputStream(); ByteArrayOutputStream bo = new ByteArrayOutputStream()) {
                        byte[] buf = new byte[65536];
                        int n;
                        while ((n = in.read(buf)) > 0) {
                            bo.write(buf, 0, n);
                            if (bo.size() > 60 * 1024 * 1024) throw new Exception("Die Erweiterung ist zu groß");
                        }
                        body = bo.toByteArray();
                    }
                    break;
                }
                if (body == null) throw new Exception("Zu viele Weiterleitungen");
                byte[] zip = crxToZip(body);
                // manifest.json und Sprachdateien lesen (nur fuer die Anzeige vor der Installation)
                Map<String, byte[]> files = new HashMap<>();
                try (java.util.zip.ZipInputStream zi = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(zip))) {
                    java.util.zip.ZipEntry e;
                    int cnt = 0;
                    while ((e = zi.getNextEntry()) != null && cnt++ < 4000) {
                        String nm = e.getName();
                        if (!(nm.equals("manifest.json") || (nm.startsWith("_locales/") && nm.endsWith("/messages.json")))) continue;
                        ByteArrayOutputStream bo = new ByteArrayOutputStream();
                        byte[] buf = new byte[16384];
                        int n;
                        while ((n = zi.read(buf)) > 0) {
                            bo.write(buf, 0, n);
                            if (bo.size() > 2_000_000) break;
                        }
                        files.put(nm, bo.toByteArray());
                    }
                }
                byte[] mf = files.get("manifest.json");
                if (mf == null) throw new Exception("Keine manifest.json – das ist keine Erweiterung");
                JSONObject m = new JSONObject(new String(mf, "UTF-8").replaceFirst("^\uFEFF", ""));
                String defLoc = m.optString("default_locale", "");
                String token = UUID.randomUUID().toString();
                synchronized (cwsPending) {
                    cwsPending.clear();
                    cwsPending.put(token, Base64.encodeToString(zip, Base64.NO_WRAP));
                }
                JSObject o = new JSObject();
                o.put("token", token);
                o.put("name", cwsMsg(m.optString("name", id), files, defLoc));
                o.put("desc", cwsMsg(m.optString("description", ""), files, defLoc));
                o.put("version", m.optString("version", ""));
                o.put("mv", m.optInt("manifest_version", 2));
                o.put("size", zip.length);
                JSArray perms = new JSArray();
                JSONArray p1 = m.optJSONArray("permissions");
                JSONArray p2 = m.optJSONArray("host_permissions");
                JSONArray p3 = m.optJSONArray("optional_permissions");
                for (JSONArray pa : new JSONArray[]{p1, p2}) if (pa != null) for (int i = 0; i < pa.length() && i < 80; i++) perms.put(pa.optString(i));
                JSONArray cs = m.optJSONArray("content_scripts");
                if (cs != null) for (int i = 0; i < cs.length() && i < 20; i++) {
                    JSONArray mt = cs.optJSONObject(i) == null ? null : cs.optJSONObject(i).optJSONArray("matches");
                    if (mt != null) for (int j = 0; j < mt.length() && j < 20; j++) perms.put(mt.optString(j));
                }
                o.put("perms", perms);
                o.put("optional", p3 == null ? 0 : p3.length());
                call.resolve(o);
            } catch (Throwable e) {
                if (c != null) c.disconnect();
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void cwsInstall(final PluginCall call) {
        final String token = call.getString("token", "");
        final String b64;
        synchronized (cwsPending) {
            b64 = cwsPending.remove(token);
        }
        if (b64 == null) {
            call.reject("Abgelaufen, bitte noch einmal tippen");
            return;
        }
        ui(() -> {
            try {
                if (FoxExt.inst == null) throw new Exception("Erweiterungen nicht verfügbar");
                JSObject o = new JSObject();
                o.put("id", FoxExt.inst.install(b64));
                call.resolve(o);
            } catch (Throwable e) {
                log("Erweiterung nicht installiert: " + e);
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void extInstall(final PluginCall call) {
        final String data = call.getString("data", "");
        ui(() -> {
            try {
                if (FoxExt.inst == null) throw new Exception("Erweiterungen nicht verfügbar");
                String id = FoxExt.inst.install(data);
                JSObject o = new JSObject();
                o.put("id", id);
                call.resolve(o);
            } catch (Throwable e) {
                log("Erweiterung nicht installiert: " + e);
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void extRemove(PluginCall call) {
        final String id = call.getString("id", "");
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.remove(id);
            call.resolve();
        });
    }

    @PluginMethod
    public void extToggle(PluginCall call) {
        final String id = call.getString("id", "");
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", true));
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.setEnabled(id, on);
            call.resolve();
        });
    }

    @PluginMethod
    public void extPopup(PluginCall call) {
        final String id = call.getString("id", "");
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.openPopup(id);
            call.resolve();
        });
    }

    @PluginMethod
    public void extOptions(PluginCall call) {
        final String id = call.getString("id", "");
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.openOptions(id);
            call.resolve();
        });
    }

    @PluginMethod
    public void extPc(PluginCall call) {
        final String id = call.getString("id", "");
        final String host = call.getString("host", "");
        final int shift = call.getInt("shift", 100);
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.setPc(id, host, shift);
            call.resolve();
        });
    }

    @PluginMethod
    public void extLog(PluginCall call) {
        final String id = call.getString("id", "");
        ui(() -> {
            JSObject o = new JSObject();
            o.put("text", FoxExt.inst == null ? "" : FoxExt.inst.logText(id));
            call.resolve(o);
        });
    }

    @PluginMethod
    public void extMenu(PluginCall call) {
        final String id = call.getString("id", "");
        final String menu = call.getString("menu", "");
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.menuClick(id, menu);
            call.resolve();
        });
    }

    @PluginMethod
    public void extCommand(PluginCall call) {
        final String id = call.getString("id", "");
        final String name = call.getString("name", "");
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.command(id, name);
            call.resolve();
        });
    }

    @PluginMethod
    public void extReload(PluginCall call) {
        final String id = call.getString("id", "");
        ui(() -> {
            if (FoxExt.inst != null && FoxExt.inst.exts.get(id) != null) FoxExt.inst.reload(FoxExt.inst.exts.get(id));
            call.resolve();
        });
    }

    @PluginMethod
    public void extProxyOff(PluginCall call) {
        ui(() -> {
            if (FoxExt.inst != null) FoxExt.inst.clearProxy();
            call.resolve();
        });
    }

    // ---------------------------------------------------------------- Methoden fuer die Oberflaeche

    @PluginMethod
    public void newTab(final PluginCall call) {
        final boolean inc = Boolean.TRUE.equals(call.getBoolean("incognito", false));
        final boolean desk = Boolean.TRUE.equals(call.getBoolean("desktop", false));
        final int prof = call.getInt("profile", 0);
        final String url = call.getString("url", "");
        final String restore = call.getString("restore", "");
        ui(() -> {
            try {
                Tab t = createTab(inc, desk, prof);
                if (url != null && url.startsWith("file:")) {
                    if (!isOffline(url)) {
                        call.reject("Datei nicht erlaubt");
                        return;
                    }
                    t.wv.getSettings().setAllowFileAccess(true);
                }
                boolean restored = !inc && restore != null && !restore.isEmpty() && restoreFrom(t, restore);
                if (!restored && url != null && !url.isEmpty()) {
                    t.url = url;
                    t.wv.loadUrl(url, prepLoad(t, url));
                } else if (restored) {
                    t.url = url == null ? "" : url;
                }
                JSObject o = new JSObject();
                o.put("id", t.id);
                o.put("isolated", t.isolated);
                o.put("profile", t.profile);
                call.resolve(o);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void select(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            boolean changed = curId != id;
            curId = id;
            if (changed && FoxExt.inst != null) FoxExt.inst.tabActivated(id);
            applyVisibility();
            updateAutoPip();
            call.resolve();
        });
    }

    @PluginMethod
    public void show(final PluginCall call) {
        final boolean v = Boolean.TRUE.equals(call.getBoolean("visible", true));
        ui(() -> {
            shown = v;
            applyVisibility();
            call.resolve();
        });
    }

    @PluginMethod
    public void setBounds(final PluginCall call) {
        final float d = getContext().getResources().getDisplayMetrics().density;
        final double x = call.getDouble("x", 0.0), y = call.getDouble("y", 0.0), w = call.getDouble("w", 0.0), h = call.getDouble("h", 0.0);
        ui(() -> {
            bx = Math.round((float) x * d);
            by = Math.round((float) y * d);
            bw = Math.round((float) w * d);
            bh = Math.round((float) h * d);
            for (Tab t : tabs.values()) place(t);
            call.resolve();
        });
    }

    @PluginMethod
    public void loadUrl(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String url = call.getString("url", "");
        ui(() -> {
            Tab t = tabs.get(id);
            if (t != null && url != null && !url.isEmpty()) {
                if (url.startsWith("file:")) {
                    if (!isOffline(url)) {
                        call.reject("Datei nicht erlaubt");
                        return;
                    }
                    t.wv.getSettings().setAllowFileAccess(true);
                }
                t.userNavAt = System.currentTimeMillis();
                t.url = url;
                t.wv.loadUrl(url, prepLoad(t, url));
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void action(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String name = call.getString("name", "");
        ui(() -> {
            Tab t = tabs.get(id);
            if (t != null) {
                switch (name) {
                    case "back":
                        if (t.wv.canGoBack()) t.wv.goBack();
                        break;
                    case "forward":
                        if (t.wv.canGoForward()) t.wv.goForward();
                        break;
                    case "reload":
                        t.wv.reload();
                        break;
                    case "stop":
                        t.wv.stopLoading();
                        t.progress = 100;
                        emit(t);
                        break;
                    default:
                        break;
                }
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void closeTab(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            Tab t = tabs.remove(id);
            if (t != null && FoxExt.inst != null) FoxExt.inst.tabClosed(id);
            if (t != null) {
                if (mediaTab == t) mediaStop();
                try {
                    box().removeView(t.holder);
                    t.wv.stopLoading();
                    t.wv.destroy();
                } catch (Throwable e) {
                    // egal
                }
                boolean inc = false;
                for (Tab o : tabs.values()) if (o.incognito) inc = true;
                if (t.incognito && !inc) {
                    main.postDelayed(() -> {
                        try {
                            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                                ProfileStore.getInstance().deleteProfile(INC_PROFILE);
                            }
                        } catch (Throwable e) {
                            // Profil noch in Benutzung: bleibt bis zum naechsten Mal
                        }
                    }, 600);
                }
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void setDesktop(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final boolean on = Boolean.TRUE.equals(call.getBoolean("on", false));
        ui(() -> {
            Tab t = tabs.get(id);
            if (t != null) {
                t.desktop = on;
                applyUa(t);
                installStartScript(t);
                String cur = t.wv.getUrl();
                String du = on ? desktopHostUrl(cur) : cur;
                if (du != null && !du.equals(cur)) t.wv.loadUrl(du, extraHeaders(du));
                else t.wv.reload();
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void setOptions(final PluginCall call) {
        final boolean ab = Boolean.TRUE.equals(call.getBoolean("adblock", true));
        final boolean dk = Boolean.TRUE.equals(call.getBoolean("dark", false));
        final boolean cs = Boolean.TRUE.equals(call.getBoolean("cosmetic", true));
        final boolean ck = Boolean.TRUE.equals(call.getBoolean("cookies", true));
        final boolean pl = Boolean.TRUE.equals(call.getBoolean("pull", true));
        pwOffer = !Boolean.FALSE.equals(call.getBoolean("pwOffer", true));
        autoPip = !Boolean.FALSE.equals(call.getBoolean("autoPip", true));
        httpsOnly = Boolean.TRUE.equals(call.getBoolean("httpsOnly", false));
        dataSaver = call.getInt("dataSaver", 0);
        askDl = !Boolean.FALSE.equals(call.getBoolean("askDl", true));
        useFilters = Boolean.TRUE.equals(call.getBoolean("filters", false));
        final boolean bg = !Boolean.FALSE.equals(call.getBoolean("bgPlay", true));
        final boolean gp = !Boolean.FALSE.equals(call.getBoolean("gpc", true));
        final boolean fz = Boolean.TRUE.equals(call.getBoolean("forceZoom", false));
        final int tz = Math.max(50, Math.min(250, call.getInt("textZoom", 100)));
        clean = !Boolean.FALSE.equals(call.getBoolean("clean", true));
        landscape = !Boolean.FALSE.equals(call.getBoolean("landscape", true));
        main.post(this::updateAutoPip);
        ui(() -> {
            boolean scr = ab != adblock || cs != cosmetic || ck != cookies || bg != bgPlay || gp != gpc || fz != forceZoom;
            bgPlay = bg;
            gpc = gp;
            forceZoom = fz;
            if (!bgPlay && mediaTab != null) mediaStop();
            if (tz != textZoom) {
                textZoom = tz;
                for (Tab t : tabs.values()) t.wv.getSettings().setTextZoom(siteOf(t.url).optInt("zoom", textZoom));
            }
            adblock = ab;
            cosmetic = cs;
            cookies = ck;
            pull = pl;
            for (Tab t : tabs.values()) {
                t.holder.setEnabled(pull);
                if (scr) installStartScript(t);
            }
            boolean changed = dk != dark;
            dark = dk;
            if (changed) for (Tab t : tabs.values()) injectDark(t.wv, dark);
            call.resolve();
        });
    }

    @PluginMethod
    public void setScripts(final PluginCall call) {
        try {
            scripts = new JSONArray(call.getString("json", "[]"));
        } catch (Throwable e) {
            scripts = new JSONArray();
        }
        ui(() -> {
            for (Tab t : tabs.values()) installStartScript(t);
            call.resolve();
        });
    }

    @PluginMethod
    public void find(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String q = call.getString("q", "");
        ui(() -> {
            Tab t = tabs.get(id);
            if (t != null) {
                if (q == null || q.isEmpty()) t.wv.clearMatches();
                else t.wv.findAllAsync(q);
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void findNext(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final boolean fwd = Boolean.TRUE.equals(call.getBoolean("forward", true));
        ui(() -> {
            Tab t = tabs.get(id);
            if (t != null) t.wv.findNext(fwd);
            call.resolve();
        });
    }

    @PluginMethod
    public void thumb(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            JSObject o = new JSObject();
            try {
                Tab t = tabs.get(id);
                if (t != null && t.wv.getWidth() > 0 && t.wv.getHeight() > 0 && t.holder.getVisibility() == View.VISIBLE) {
                    int w = t.wv.getWidth(), h = t.wv.getHeight();
                    float sc = 240f / w;
                    Bitmap b = Bitmap.createBitmap(240, Math.max(1, (int) (h * sc)), Bitmap.Config.ARGB_8888);
                    Canvas c = new Canvas(b);
                    c.scale(sc, sc);
                    t.wv.draw(c);
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    b.compress(Bitmap.CompressFormat.JPEG, 60, bo);
                    o.put("data", Base64.encodeToString(bo.toByteArray(), Base64.NO_WRAP));
                }
            } catch (Throwable e) {
                // ohne Vorschaubild weiter
            }
            call.resolve(o);
        });
    }

    // JavaScript im aktuellen Tab ausfuehren (Konsole). Liefert den Rueckgabewert als JSON-Text.
    @PluginMethod
    public void evalJs(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String code = call.getString("code", "");
        ui(() -> {
            Tab t = tabs.get(id);
            if (t == null) {
                call.reject("Kein Tab offen");
                return;
            }
            t.wv.evaluateJavascript(code, v -> {
                JSObject o = new JSObject();
                o.put("value", v == null ? "" : v);
                call.resolve(o);
            });
        });
    }

    @PluginMethod
    public void sendTo(PluginCall call) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, call.getString("text", ""));
            i.setPackage(call.getString("pkg", ""));
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (ActivityNotFoundException e) {
            call.reject("not_installed");
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void saveState(final PluginCall call) {
        final int id = call.getInt("id", -1);
        final String key = call.getString("key", "");
        ui(() -> {
            try {
                Tab t = tabs.get(id);
                if (t != null && !t.incognito && key != null && !key.isEmpty()) {
                    Bundle b = new Bundle();
                    if (t.wv.saveState(b) != null) {
                        Parcel p = Parcel.obtain();
                        p.writeBundle(b);
                        byte[] d = p.marshall();
                        p.recycle();
                        FileOutputStream fo = new FileOutputStream(stateFile(key));
                        fo.write(d);
                        fo.close();
                    }
                }
            } catch (Throwable e) {
                // ohne Verlauf weiter
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void dropState(PluginCall call) {
        try {
            stateFile(call.getString("key", "x")).delete();
        } catch (Throwable e) {
            // egal
        }
        call.resolve();
    }

    @PluginMethod
    public void setSites(final PluginCall call) {
        try {
            sites = new JSONObject(call.getString("json", "{}"));
        } catch (Throwable e) {
            sites = new JSONObject();
        }
        ui(() -> {
            for (Tab t : tabs.values()) {
                installStartScript(t);
                t.wv.getSettings().setTextZoom(siteOf(t.url).optInt("zoom", textZoom));
            }
            call.resolve();
        });
    }

    // Gemeinsame Sperre: Fingerabdruck oder Display-Sperre
    @PluginMethod
    public void auth(final PluginCall call) {
        final String title = call.getString("title", "Entsperren");
        ui(() -> {
            try {
                final int a = BiometricManager.Authenticators.BIOMETRIC_WEAK | BiometricManager.Authenticators.DEVICE_CREDENTIAL;
                if (BiometricManager.from(getContext()).canAuthenticate(a) != BiometricManager.BIOMETRIC_SUCCESS) {
                    call.reject("nolock");
                    return;
                }
                new BiometricPrompt(getActivity(), ContextCompat.getMainExecutor(getContext()), new BiometricPrompt.AuthenticationCallback() {
                    @Override
                    public void onAuthenticationSucceeded(BiometricPrompt.AuthenticationResult r) {
                        call.resolve();
                    }

                    @Override
                    public void onAuthenticationError(int code, CharSequence msg) {
                        call.reject("auth:" + msg);
                    }
                }).authenticate(new BiometricPrompt.PromptInfo.Builder().setTitle(title).setSubtitle("Fox Browser").setAllowedAuthenticators(a).build());
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void print(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            try {
                Tab t = tabs.get(id);
                if (t == null) {
                    call.reject("Kein Tab");
                    return;
                }
                String name = (t.title == null || t.title.isEmpty() ? "Fox Browser" : t.title).replaceAll("[\\\\/:*?\"<>|]", "_");
                PrintManager pm = (PrintManager) getActivity().getSystemService(Context.PRINT_SERVICE);
                PrintDocumentAdapter ad = t.wv.createPrintDocumentAdapter(name);
                pm.print(name, ad, new PrintAttributes.Builder().build());
                call.resolve();
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void shortcut(final PluginCall call) {
        final String url = call.getString("url", "");
        final String title = call.getString("title", "Webseite");
        final String icon = call.getString("icon", "");
        ui(() -> {
            try {
                Context c = getContext();
                if (!ShortcutManagerCompat.isRequestPinShortcutSupported(c)) {
                    call.reject("unsupported");
                    return;
                }
                IconCompat ic;
                Bitmap fav = null;
                if (icon != null && !icon.isEmpty()) {
                    byte[] d = Base64.decode(icon, Base64.DEFAULT);
                    fav = android.graphics.BitmapFactory.decodeByteArray(d, 0, d.length);
                }
                if (fav != null) {
                    Bitmap b = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888);
                    Canvas cv = new Canvas(b);
                    Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
                    p.setColor(0xFFFFFFFF);
                    cv.drawRoundRect(new RectF(0, 0, 192, 192), 44, 44, p);
                    p.setFilterBitmap(true);
                    cv.drawBitmap(fav, null, new RectF(40, 40, 152, 152), p);
                    ic = IconCompat.createWithBitmap(b);
                } else {
                    ic = IconCompat.createWithResource(c, c.getApplicationInfo().icon);
                }
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                i.setClass(c, getActivity().getClass());
                String label = title == null || title.isEmpty() ? "Webseite" : title;
                if (label.length() > 24) label = label.substring(0, 24);
                ShortcutInfoCompat info = new ShortcutInfoCompat.Builder(c, "fox_" + Integer.toHexString(url.hashCode()))
                    .setShortLabel(label).setLongLabel(title == null ? label : title).setIcon(ic).setIntent(i).build();
                if (ShortcutManagerCompat.requestPinShortcut(c, info, null)) call.resolve();
                else call.reject("unsupported");
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void scanQr(final PluginCall call) {
        ui(() -> {
            try {
                GmsBarcodeScannerOptions o = new GmsBarcodeScannerOptions.Builder().setBarcodeFormats(Barcode.FORMAT_QR_CODE).build();
                GmsBarcodeScanner sc = GmsBarcodeScanning.getClient(getActivity(), o);
                sc.startScan()
                    .addOnSuccessListener(b -> {
                        JSObject r = new JSObject();
                        r.put("text", b.getRawValue() == null ? "" : b.getRawValue());
                        call.resolve(r);
                    })
                    .addOnCanceledListener(() -> call.reject("cancel"))
                    .addOnFailureListener(e -> call.reject(String.valueOf(e.getMessage())));
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    // ---------------------------------------------------------------- Download-Liste

    private Uri dlUri(PluginCall call) {
        long id = call.getLong("dl", 0L) == null ? 0L : call.getLong("dl", 0L);
        String u = call.getString("uri", "");
        if (id > 0) {
            return ((DownloadManager) getContext().getSystemService(Context.DOWNLOAD_SERVICE)).getUriForDownloadedFile(id);
        }
        if (u != null && u.startsWith("file:")) {
            return FileProvider.getUriForFile(getContext(), getContext().getPackageName() + ".foxupdate", new File(u.substring(5)));
        }
        return u == null || u.isEmpty() ? null : Uri.parse(u);
    }

    private String dlMime(PluginCall call) {
        long id = call.getLong("dl", 0L) == null ? 0L : call.getLong("dl", 0L);
        String m = call.getString("mime", "");
        if (id > 0) {
            String x = ((DownloadManager) getContext().getSystemService(Context.DOWNLOAD_SERVICE)).getMimeTypeForDownloadedFile(id);
            if (x != null) m = x;
        }
        return m == null || m.isEmpty() ? "*/*" : m;
    }

    @PluginMethod
    public void dlQuery(PluginCall call) {
        JSObject res = new JSObject();
        JSONArray out = new JSONArray();
        try {
            JSONArray ids = call.getArray("ids", new com.getcapacitor.JSArray());
            long[] arr = new long[ids.length()];
            for (int i = 0; i < ids.length(); i++) arr[i] = ids.getLong(i);
            if (arr.length > 0) {
                DownloadManager dm = (DownloadManager) getContext().getSystemService(Context.DOWNLOAD_SERVICE);
                Cursor c = dm.query(new DownloadManager.Query().setFilterById(arr));
                while (c != null && c.moveToNext()) {
                    JSONObject o = new JSONObject();
                    o.put("dl", c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_ID)));
                    int st = c.getInt(c.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS));
                    o.put("status", st == DownloadManager.STATUS_SUCCESSFUL ? "done" : st == DownloadManager.STATUS_FAILED ? "failed"
                        : st == DownloadManager.STATUS_PAUSED ? "paused" : "running");
                    o.put("got", c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)));
                    o.put("total", c.getLong(c.getColumnIndexOrThrow(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)));
                    out.put(o);
                }
                if (c != null) c.close();
            }
            res.put("list", out);
            call.resolve(res);
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void dlOpen(PluginCall call) {
        try {
            Uri u = dlUri(call);
            if (u == null) {
                call.reject("gone");
                return;
            }
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(u, dlMime(call));
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(Intent.createChooser(i, "Öffnen mit").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void dlShare(PluginCall call) {
        try {
            Uri u = dlUri(call);
            if (u == null) {
                call.reject("gone");
                return;
            }
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType(dlMime(call));
            i.putExtra(Intent.EXTRA_STREAM, u);
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            Intent c = Intent.createChooser(i, "Teilen");
            c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            getContext().startActivity(c);
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void dlDelete(PluginCall call) {
        try {
            long id = call.getLong("dl", 0L) == null ? 0L : call.getLong("dl", 0L);
            String u = call.getString("uri", "");
            if (id > 0) {
                ((DownloadManager) getContext().getSystemService(Context.DOWNLOAD_SERVICE)).remove(id);
            } else if (u != null && u.startsWith("file:")) {
                new File(u.substring(5)).delete();
            } else if (u != null && !u.isEmpty()) {
                getContext().getContentResolver().delete(Uri.parse(u), null, null);
            }
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    // ---------------------------------------------------------------- Suchvorschlaege

    @PluginMethod
    public void suggest(final PluginCall call) {
        final String q = call.getString("q", "");
        final String eng = call.getString("engine", "ddg");
        net.execute(() -> {
            JSObject res = new JSObject();
            JSONArray out = new JSONArray();
            HttpURLConnection c = null;
            try {
                String e = java.net.URLEncoder.encode(q == null ? "" : q, "UTF-8");
                String u;
                switch (eng == null ? "" : eng) {
                    case "google":
                        u = "https://suggestqueries.google.com/complete/search?client=firefox&hl=de&ie=utf-8&oe=utf-8&q=" + e;
                        break;
                    case "bing":
                        u = "https://api.bing.com/osjson.aspx?market=de-DE&query=" + e;
                        break;
                    case "brave":
                        u = "https://search.brave.com/api/suggest?q=" + e;
                        break;
                    default:
                        u = "https://duckduckgo.com/ac/?type=list&kl=de-de&q=" + e;
                        break;
                }
                c = (HttpURLConnection) new URL(u).openConnection();
                c.setConnectTimeout(4000);
                c.setReadTimeout(4000);
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android) FoxBrowser");
                c.setRequestProperty("Accept", "application/json, */*");
                if (c.getResponseCode() == 200) {
                    String cs = "UTF-8";
                    String ct = c.getContentType();
                    if (ct != null) {
                        java.util.regex.Matcher m = Pattern.compile("charset=([\\w-]+)", Pattern.CASE_INSENSITIVE).matcher(ct);
                        if (m.find()) cs = m.group(1);
                    }
                    InputStream in = c.getInputStream();
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192];
                    int n;
                    while ((n = in.read(buf)) > 0 && bo.size() < 200000) bo.write(buf, 0, n);
                    in.close();
                    String body = new String(bo.toByteArray(), cs).trim();
                    JSONArray list = null;
                    if (body.startsWith("[")) {
                        JSONArray a = new JSONArray(body);
                        list = a.optJSONArray(1);
                        if (list == null) list = a;
                    } else if (body.startsWith("{")) {
                        list = new JSONObject(body).optJSONArray("suggestions");
                    }
                    for (int i = 0; list != null && i < list.length() && out.length() < 6; i++) {
                        Object x = list.get(i);
                        String v = null;
                        if (x instanceof String) v = (String) x;
                        else if (x instanceof JSONObject) {
                            JSONObject o = (JSONObject) x;
                            v = o.optString("phrase", o.optString("value", o.optString("text", "")));
                        }
                        if (v != null && !v.isEmpty()) out.put(v);
                    }
                }
            } catch (Throwable ex) {
                // keine Vorschlaege
            } finally {
                if (c != null) c.disconnect();
            }
            res.put("list", out);
            call.resolve(res);
        });
    }

    // ---------------------------------------------------------------- Sprachsuche

    @PluginMethod
    public void voice(final PluginCall call) {
        ui(() -> {
            if (voiceLauncher == null) {
                call.reject("none");
                return;
            }
            Intent i = new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_WEB_SEARCH);
            i.putExtra(RecognizerIntent.EXTRA_LANGUAGE, "de-DE");
            i.putExtra(RecognizerIntent.EXTRA_PROMPT, "Sprich jetzt");
            i.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1);
            if (voiceCall != null) voiceCall.reject("cancel");
            voiceCall = call;
            try {
                voiceLauncher.launch(i);
            } catch (Throwable e) {
                voiceCall = null;
                call.reject("none");
            }
        });
    }

    // ---------------------------------------------------------------- Vorlesen

    private void ttsEvent(boolean on) {
        JSObject o = new JSObject();
        o.put("on", on);
        notifyListeners("speak", o);
    }

    private void speakNow(String text, String lang) {
        tts.stop();
        Locale loc = lang == null || lang.isEmpty() ? Locale.GERMAN : Locale.forLanguageTag(lang);
        try {
            if (tts.isLanguageAvailable(loc) >= TextToSpeech.LANG_AVAILABLE) tts.setLanguage(loc);
            else tts.setLanguage(Locale.GERMAN);
        } catch (Throwable e) {
            // Standardsprache
        }
        int max = Math.max(500, Math.min(3500, TextToSpeech.getMaxSpeechInputLength() - 20));
        List<String> parts = new ArrayList<>();
        String rest = text.replaceAll("\\s+", " ").trim();
        while (rest.length() > max) {
            int cut = -1;
            for (String sep : new String[] {". ", "! ", "? ", "; ", ", ", " "}) {
                cut = rest.lastIndexOf(sep, max);
                if (cut > max / 3) {
                    cut += sep.length();
                    break;
                }
                cut = -1;
            }
            if (cut <= 0) cut = max;
            parts.add(rest.substring(0, cut));
            rest = rest.substring(cut).trim();
        }
        if (!rest.isEmpty()) parts.add(rest);
        if (parts.isEmpty()) {
            ttsEvent(false);
            return;
        }
        ttsLast = "fox" + (parts.size() - 1) + "_" + System.nanoTime();
        String pre = ttsLast.substring(ttsLast.indexOf('_'));
        for (int i = 0; i < parts.size(); i++) {
            String id = i == parts.size() - 1 ? ttsLast : "fox" + i + pre;
            tts.speak(parts.get(i), i == 0 ? TextToSpeech.QUEUE_FLUSH : TextToSpeech.QUEUE_ADD, null, id);
        }
    }

    @PluginMethod
    public void speak(final PluginCall call) {
        final String text = call.getString("text", "");
        final String lang = call.getString("lang", "");
        ui(() -> {
            try {
                if (text == null || text.trim().isEmpty()) {
                    call.reject("leer");
                    return;
                }
                if (tts != null && ttsReady) {
                    speakNow(text, lang);
                    call.resolve();
                    return;
                }
                if (tts != null) {
                    call.reject("busy");
                    return;
                }
                tts = new TextToSpeech(getContext(), st -> main.post(() -> {
                    ttsReady = st == TextToSpeech.SUCCESS;
                    if (!ttsReady) {
                        try {
                            tts.shutdown();
                        } catch (Throwable e) {
                            // egal
                        }
                        tts = null;
                        call.reject("Keine Sprachausgabe auf dem Handy");
                        return;
                    }
                    tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
                        @Override
                        public void onStart(String id) {
                            if (id != null && id.startsWith("fox0")) ttsEvent(true);
                        }

                        @Override
                        public void onDone(String id) {
                            if (id != null && id.equals(ttsLast)) ttsEvent(false);
                        }

                        @Override
                        public void onError(String id) {
                            ttsEvent(false);
                        }

                        @Override
                        public void onStop(String id, boolean interrupted) {
                            if (id != null && id.equals(ttsLast)) ttsEvent(false);
                        }
                    });
                    speakNow(text, lang);
                    call.resolve();
                }));
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void speakStop(PluginCall call) {
        ui(() -> {
            try {
                if (tts != null) tts.stop();
            } catch (Throwable e) {
                // egal
            }
            ttsEvent(false);
            call.resolve();
        });
    }

    // ---------------------------------------------------------------- Offline-Seiten

    private File offDir() {
        File d = new File(getContext().getFilesDir(), "offline");
        d.mkdirs();
        return d;
    }

    private boolean isOffline(String url) {
        try {
            String path = Uri.parse(url).getPath();
            if (path == null) return false;
            return new File(path).getCanonicalPath().startsWith(offDir().getCanonicalPath() + File.separator);
        } catch (Throwable e) {
            return false;
        }
    }

    @PluginMethod
    public void offlineSave(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            final Tab t = tabs.get(id);
            if (t == null) {
                call.reject("Kein Tab");
                return;
            }
            final File f = new File(offDir(), System.currentTimeMillis() + ".mht");
            try {
                t.wv.saveWebArchive(f.getAbsolutePath(), false, v -> {
                    if (v == null || !f.exists()) {
                        call.reject("Speichern ging nicht");
                        return;
                    }
                    JSObject o = new JSObject();
                    o.put("url", Uri.fromFile(f).toString());
                    o.put("size", f.length());
                    call.resolve(o);
                });
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void offlineDelete(PluginCall call) {
        String url = call.getString("url", "");
        try {
            if (isOffline(url)) new File(Uri.parse(url).getPath()).delete();
        } catch (Throwable e) {
            // egal
        }
        call.resolve();
    }

    // ---------------------------------------------------------------- Dateien speichern (Download, Bilder)

    private String saveBytes(boolean picture, String name, String mime, byte[] data) throws Exception {
        return saveBytes(picture, name, mime, data, false);
    }

    private String saveBytes(boolean picture, String name, String mime, byte[] data, boolean replace) throws Exception {
        String n = safeName(name);
        if (Build.VERSION.SDK_INT >= 29 && replace && !picture) {
            ContentResolver cr = getContext().getContentResolver();
            Cursor cu = null;
            try {
                cu = cr.query(MediaStore.Downloads.EXTERNAL_CONTENT_URI, new String[]{MediaStore.MediaColumns._ID},
                    MediaStore.MediaColumns.DISPLAY_NAME + "=? AND " + MediaStore.MediaColumns.RELATIVE_PATH + "=?",
                    new String[]{n, Environment.DIRECTORY_DOWNLOADS + "/"}, null);
                if (cu != null && cu.moveToFirst()) {
                    Uri u = Uri.withAppendedPath(MediaStore.Downloads.EXTERNAL_CONTENT_URI, String.valueOf(cu.getLong(0)));
                    OutputStream o = cr.openOutputStream(u, "wt");
                    if (o != null) {
                        o.write(data);
                        o.close();
                        return u.toString();
                    }
                }
            } catch (Throwable e) {
                // dann neu anlegen
            } finally {
                if (cu != null) cu.close();
            }
        }
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = getContext().getContentResolver();
            ContentValues cv = new ContentValues();
            cv.put(MediaStore.MediaColumns.DISPLAY_NAME, n);
            cv.put(MediaStore.MediaColumns.MIME_TYPE, mime);
            cv.put(MediaStore.MediaColumns.RELATIVE_PATH, picture ? Environment.DIRECTORY_PICTURES + "/Fox Browser" : Environment.DIRECTORY_DOWNLOADS);
            Uri u = cr.insert(picture ? MediaStore.Images.Media.EXTERNAL_CONTENT_URI : MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
            if (u == null) throw new Exception("Kein Speicherplatz");
            OutputStream o = cr.openOutputStream(u);
            if (o == null) throw new Exception("Datei nicht beschreibbar");
            o.write(data);
            o.close();
            return u.toString();
        }
        File dir = Environment.getExternalStoragePublicDirectory(picture ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_DOWNLOADS);
        if (picture) dir = new File(dir, "Fox Browser");
        File f;
        try {
            dir.mkdirs();
            f = replace ? new File(dir, n) : unique(dir, n);
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(data);
            fo.close();
        } catch (Throwable e) {
            dir = getContext().getExternalFilesDir(picture ? Environment.DIRECTORY_PICTURES : Environment.DIRECTORY_DOWNLOADS);
            dir.mkdirs();
            f = unique(dir, n);
            FileOutputStream fo = new FileOutputStream(f);
            fo.write(data);
            fo.close();
        }
        return "file:" + f.getAbsolutePath();
    }

    @PluginMethod
    public void saveFile(final PluginCall call) {
        final String name = call.getString("name", "fox.txt");
        final String mime = call.getString("mime", "text/plain");
        final String text = call.getString("text", "");
        final boolean replace = Boolean.TRUE.equals(call.getBoolean("replace", false));
        new Thread(() -> {
            try {
                String u = saveBytes(false, name, mime, text.getBytes(StandardCharsets.UTF_8), replace);
                JSObject o = new JSObject();
                o.put("uri", u);
                o.put("name", safeName(name));
                o.put("mime", mime);
                o.put("size", text.getBytes(StandardCharsets.UTF_8).length);
                call.resolve(o);
            } catch (Throwable e) {
                log("Datei speichern: " + e);
                call.reject(String.valueOf(e.getMessage()));
            }
        }).start();
    }

    // ---------------------------------------------------------------- Ganze Seite als Bild

    private static final String FIX_HIDE =
        "(function(){var a=[];try{var all=document.body?document.body.getElementsByTagName('*'):[];for(var i=0;i<all.length&&i<20000;i++){var e=all[i];"
        + "var p=getComputedStyle(e).position;if(p==='fixed'||p==='sticky'){a.push([e,e.style.getPropertyValue('visibility'),e.style.getPropertyPriority('visibility')]);"
        + "e.style.setProperty('visibility','hidden','important')}}}catch(x){}window.__foxFix=a})()";
    private static final String FIX_SHOW =
        "(function(){(window.__foxFix||[]).forEach(function(x){try{if(x[1])x[0].style.setProperty('visibility',x[1],x[2]);else x[0].style.removeProperty('visibility')}catch(e){}});window.__foxFix=null})()";

    class Shot {
        final Tab t;
        final PluginCall call;
        WebView wv;
        int w, vh, y0, lastSy = -1, bottom;
        float scale;
        Bitmap out;
        Canvas cv;
        boolean hid, cut;

        Shot(Tab t, PluginCall call) {
            this.t = t;
            this.call = call;
        }

        @SuppressWarnings("deprecation")
        int total() {
            return Math.max(vh, (int) (wv.getContentHeight() * wv.getScale()));
        }

        void start() {
            wv = t.wv;
            w = wv.getWidth();
            vh = wv.getHeight();
            y0 = wv.getScrollY();
            scale = Math.min(1f, 1080f / w);
            int maxH = 14000;
            int outH = (int) (total() * scale);
            if (outH > maxH) {
                outH = maxH;
                cut = true;
            }
            try {
                out = Bitmap.createBitmap(Math.max(1, Math.round(w * scale)), Math.max(1, outH), Bitmap.Config.RGB_565);
            } catch (Throwable e) {
                call.reject("Zu wenig Speicher für das Bild");
                return;
            }
            cv = new Canvas(out);
            cv.drawColor(0xFFFFFFFF);
            wv.scrollTo(0, 0);
            main.postDelayed(this::grab, 450);
        }

        void capture(final ValueCallback<Bitmap> cb) {
            final Bitmap b = Bitmap.createBitmap(w, vh, Bitmap.Config.ARGB_8888);
            if (Build.VERSION.SDK_INT >= 26) {
                int[] loc = new int[2];
                wv.getLocationInWindow(loc);
                try {
                    PixelCopy.request(getActivity().getWindow(), new Rect(loc[0], loc[1], loc[0] + w, loc[1] + vh), b,
                        r -> cb.onReceiveValue(r == PixelCopy.SUCCESS ? b : null), main);
                    return;
                } catch (Throwable e) {
                    // weiter mit Zeichnen
                }
            }
            try {
                Canvas c = new Canvas(b);
                c.translate(-wv.getScrollX(), -wv.getScrollY());
                wv.draw(c);
                cb.onReceiveValue(b);
            } catch (Throwable e) {
                cb.onReceiveValue(null);
            }
        }

        void grab() {
            if (!tabs.containsKey(t.id)) {
                call.reject("Tab geschlossen");
                return;
            }
            final int sy = wv.getScrollY();
            capture(b -> {
                if (b == null) {
                    finish(false);
                    return;
                }
                cv.save();
                cv.scale(scale, scale);
                cv.drawBitmap(b, 0, sy, null);
                cv.restore();
                b.recycle();
                bottom = Math.max(bottom, sy + vh);
                if (!hid) {
                    hid = true;
                    wv.evaluateJavascript(FIX_HIDE, null);
                }
                int tot = total();
                if (sy == lastSy || sy + vh >= tot || (sy + vh) * scale >= out.getHeight()) {
                    if ((sy + vh) * scale >= out.getHeight() && sy + vh < tot) cut = true;
                    finish(true);
                    return;
                }
                lastSy = sy;
                wv.scrollTo(0, sy + vh);
                main.postDelayed(this::grab, 380);
            });
        }

        void finish(final boolean ok) {
            wv.evaluateJavascript(FIX_SHOW, null);
            wv.scrollTo(0, y0);
            if (!ok) {
                out.recycle();
                call.reject("Bildschirmfoto ging nicht");
                return;
            }
            final int h = Math.max(1, Math.min(out.getHeight(), (int) (bottom * scale)));
            final String title = t.title;
            new Thread(() -> {
                try {
                    Bitmap fin = h < out.getHeight() ? Bitmap.createBitmap(out, 0, 0, out.getWidth(), h) : out;
                    ByteArrayOutputStream bo = new ByteArrayOutputStream();
                    fin.compress(Bitmap.CompressFormat.JPEG, 88, bo);
                    if (fin != out) fin.recycle();
                    out.recycle();
                    String nm = "Fox " + new SimpleDateFormat("yyyy-MM-dd HH-mm-ss", Locale.GERMANY).format(new Date()) + ".jpg";
                    byte[] data = bo.toByteArray();
                    String u = saveBytes(true, nm, "image/jpeg", data);
                    JSObject o = new JSObject();
                    o.put("uri", u);
                    o.put("name", nm);
                    o.put("mime", "image/jpeg");
                    o.put("size", data.length);
                    o.put("cut", cut);
                    call.resolve(o);
                } catch (Throwable e) {
                    log("Bildschirmfoto: " + e);
                    call.reject(String.valueOf(e.getMessage()));
                }
            }).start();
        }
    }

    @PluginMethod
    public void shot(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            Tab t = tabs.get(id);
            if (t == null || t.holder.getVisibility() != View.VISIBLE || t.wv.getWidth() == 0 || t.wv.getHeight() == 0) {
                call.reject("Seite nicht sichtbar");
                return;
            }
            new Shot(t, call).start();
        });
    }

    // ---------------------------------------------------------------- Passwoerter einlesen

    @PluginMethod
    public void pwImport(PluginCall call) {
        try {
            JSONArray in = new JSONArray(call.getString("json", "[]"));
            int add = 0, upd = 0, skip = 0;
            synchronized (this) {
                JSONArray a = pw().getJSONArray("list");
                for (int i = 0; i < in.length(); i++) {
                    JSONObject x = in.optJSONObject(i);
                    if (x == null) continue;
                    String h = x.optString("url", x.optString("host", ""));
                    h = h.contains("://") ? pwHost(h) : h.toLowerCase().replaceFirst("^(www|m)\\.", "");
                    String u = x.optString("user", "").trim(), p = x.optString("pass", "");
                    if (h.isEmpty() || p.isEmpty() || p.length() > 500) {
                        skip++;
                        continue;
                    }
                    JSONObject hit = null;
                    for (int k = 0; k < a.length(); k++) {
                        JSONObject o = a.optJSONObject(k);
                        if (o != null && o.optString("host").equals(h) && o.optString("user").equals(u)) hit = o;
                    }
                    if (hit != null) {
                        if (hit.optString("pass").equals(p)) {
                            skip++;
                        } else {
                            hit.put("pass", p);
                            hit.put("t", System.currentTimeMillis());
                            upd++;
                        }
                    } else {
                        JSONObject o = new JSONObject();
                        o.put("host", h);
                        o.put("user", u);
                        o.put("pass", p);
                        o.put("t", System.currentTimeMillis());
                        a.put(o);
                        add++;
                    }
                }
                pwSaveAll();
            }
            JSObject o = new JSObject();
            o.put("added", add);
            o.put("updated", upd);
            o.put("skipped", skip);
            call.resolve(o);
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void share(PluginCall call) {
        try {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, call.getString("url", ""));
            if (call.getString("title") != null) i.putExtra(Intent.EXTRA_SUBJECT, call.getString("title"));
            Intent c = Intent.createChooser(i, "Teilen");
            c.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(c);
            call.resolve();
        } catch (Throwable e) {
            call.reject(String.valueOf(e.getMessage()));
        }
    }

    @PluginMethod
    public void copy(final PluginCall call) {
        final String text = call.getString("text", "");
        final boolean secret = Boolean.TRUE.equals(call.getBoolean("secret", false));
        ui(() -> {
            try {
                final ClipboardManager cm = (ClipboardManager) getContext().getSystemService(Context.CLIPBOARD_SERVICE);
                ClipData cd = ClipData.newPlainText(secret ? "Passwort" : "Fox Browser", text);
                if (secret) {
                    android.os.PersistableBundle ex = new android.os.PersistableBundle();
                    ex.putBoolean("android.content.extra.IS_SENSITIVE", true);
                    cd.getDescription().setExtras(ex);
                }
                cm.setPrimaryClip(cd);
                if (secret) {
                    main.postDelayed(() -> {
                        try {
                            ClipData c = cm.getPrimaryClip();
                            if (c != null && c.getItemCount() > 0 && c.getItemAt(0).getText() != null && text.contentEquals(c.getItemAt(0).getText())) {
                                if (Build.VERSION.SDK_INT >= 28) cm.clearPrimaryClip();
                                else cm.setPrimaryClip(ClipData.newPlainText("", ""));
                            }
                        } catch (Throwable e) {
                            // Zwischenablage nicht lesbar (App im Hintergrund): dann bleibt es
                        }
                    }, 60000);
                }
                call.resolve();
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void saveImage(PluginCall call) {
        String url = call.getString("url", "");
        startDownload(url, chromeUa(WebSettings.getDefaultUserAgent(getContext())), null, null);
        call.resolve();
    }

    @PluginMethod
    public void clearData(final PluginCall call) {
        final boolean cookies = Boolean.TRUE.equals(call.getBoolean("cookies", true));
        final boolean cache = !Boolean.FALSE.equals(call.getBoolean("cache", true));
        ui(() -> {
            try {
                if (cache) {
                    WebView any = tabs.isEmpty() ? getBridge().getWebView() : tabs.values().iterator().next().wv;
                    any.clearCache(true);
                    for (Tab t : tabs.values()) t.wv.clearFormData();
                }
                if (cookies) {
                    CookieManager.getInstance().removeAllCookies(null);
                    CookieManager.getInstance().flush();
                    WebStorage.getInstance().deleteAllData();
                }
            } catch (Throwable e) {
                // egal
            }
            call.resolve();
        });
    }

    @PluginMethod
    public void openDownloads(PluginCall call) {
        try {
            Intent i = new Intent(DownloadManager.ACTION_VIEW_DOWNLOADS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Throwable e) {
            call.reject("Keine Download-App");
        }
    }

    @PluginMethod
    public void defaultBrowserSettings(PluginCall call) {
        try {
            Intent i = new Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Throwable e) {
            call.reject("Einstellung nicht gefunden");
        }
    }

    @PluginMethod
    public void quit(final PluginCall call) {
        ui(() -> {
            mediaStop();
            call.resolve();
            try {
                CookieManager.getInstance().flush();
            } catch (Throwable e) {
                // egal
            }
            main.postDelayed(() -> {
                try {
                    getActivity().finishAndRemoveTask();
                } catch (Throwable e) {
                    getActivity().finish();
                }
            }, 150);
        });
    }

    // ---------------------------------------------------------------- Cookies und Daten einer Seite

    private CookieManager cookiesFor(Tab t) {
        try {
            if (t != null && t.isolated && WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                return ProfileStore.getInstance().getOrCreateProfile(INC_PROFILE).getCookieManager();
            }
            if (t != null && t.profile == 2 && WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                return ProfileStore.getInstance().getOrCreateProfile(P2_PROFILE).getCookieManager();
            }
        } catch (Throwable e) {
            // Standard
        }
        return CookieManager.getInstance();
    }

    private static List<String> cookieNames(String raw) {
        List<String> l = new ArrayList<>();
        if (raw == null) return l;
        for (String p : raw.split(";")) {
            String x = p.trim();
            int e = x.indexOf('=');
            String n = e < 0 ? x : x.substring(0, e).trim();
            if (!n.isEmpty() && !l.contains(n)) l.add(n);
        }
        return l;
    }

    @PluginMethod
    public void siteData(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            Tab t = tabs.get(id);
            JSObject o = new JSObject();
            try {
                String u = t == null ? call.getString("url", "") : t.url;
                Uri uri = Uri.parse(u);
                String h = uri.getHost();
                if (h == null) {
                    o.put("list", new JSONArray());
                    call.resolve(o);
                    return;
                }
                CookieManager cm = cookiesFor(t);
                List<String> l = cookieNames(cm.getCookie("https://" + h + "/"));
                for (String n : cookieNames(cm.getCookie("http://" + h + "/"))) if (!l.contains(n)) l.add(n);
                o.put("list", new JSONArray(l));
                o.put("host", h);
                call.resolve(o);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void siteClear(final PluginCall call) {
        final int id = call.getInt("id", -1);
        ui(() -> {
            Tab t = tabs.get(id);
            if (t == null) {
                call.reject("Kein Tab");
                return;
            }
            try {
                String h = Uri.parse(t.url).getHost();
                if (h == null) {
                    call.reject("Keine Seite");
                    return;
                }
                String base = baseDomain(h);
                CookieManager cm = cookiesFor(t);
                List<String> names = cookieNames(cm.getCookie("https://" + h + "/"));
                for (String n : cookieNames(cm.getCookie("http://" + h + "/"))) if (!names.contains(n)) names.add(n);
                String path = Uri.parse(t.url).getPath();
                List<String> paths = new ArrayList<>();
                paths.add("/");
                if (path != null && path.length() > 1) {
                    String[] seg = path.split("/");
                    String acc = "";
                    for (int i = 1; i < seg.length && i < 4; i++) {
                        acc += "/" + seg[i];
                        paths.add(acc);
                    }
                }
                String[] hosts = h.equals(base) ? new String[]{h} : new String[]{h, base};
                for (String n : names) {
                    for (String hh : hosts) {
                        for (String pp : paths) {
                            String exp = n + "=; Max-Age=0; Expires=Thu, 01 Jan 1970 00:00:00 GMT; Path=" + pp;
                            cm.setCookie("https://" + hh + "/", exp + "; Secure");
                            cm.setCookie("https://" + hh + "/", exp + "; Secure; Domain=" + hh);
                            cm.setCookie("http://" + hh + "/", exp);
                            cm.setCookie("http://" + hh + "/", exp + "; Domain=" + hh);
                        }
                    }
                }
                cm.flush();
                if (!t.isolated) {
                    WebStorage ws = WebStorage.getInstance();
                    for (String hh : hosts) {
                        ws.deleteOrigin("https://" + hh);
                        ws.deleteOrigin("http://" + hh);
                    }
                    if (!h.startsWith("www.")) ws.deleteOrigin("https://www." + base);
                }
                t.wv.evaluateJavascript("(function(){try{localStorage.clear()}catch(e){}try{sessionStorage.clear()}catch(e){}"
                    + "try{indexedDB.databases().then(function(l){l.forEach(function(d){try{indexedDB.deleteDatabase(d.name)}catch(e){}})})}catch(e){}"
                    + "try{caches.keys().then(function(k){k.forEach(function(x){caches.delete(x)})})}catch(e){}"
                    + "try{navigator.serviceWorker.getRegistrations().then(function(r){r.forEach(function(x){x.unregister()})})}catch(e){}})()", null);
                final List<String> before = names;
                main.postDelayed(() -> {
                    JSObject o = new JSObject();
                    List<String> left = cookieNames(cm.getCookie("https://" + h + "/"));
                    o.put("removed", Math.max(0, before.size() - left.size()));
                    o.put("left", left.size());
                    call.resolve(o);
                    if (tabs.get(t.id) == t) t.wv.reload();
                }, 500);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    // ---------------------------------------------------------------- Passwort-Check (Datenlecks)

    private static String sha1(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-1");
        byte[] d = md.digest(s.getBytes(StandardCharsets.UTF_8));
        StringBuilder sb = new StringBuilder();
        for (byte b : d) sb.append(String.format(Locale.ROOT, "%02X", b));
        return sb.toString();
    }

    private static final Set<String> WEAK = new HashSet<>(Arrays.asList(
        "123456", "12345678", "123456789", "1234567890", "password", "passwort", "qwertz", "qwerty", "hallo", "hallo123",
        "111111", "000000", "abc123", "123123", "geheim", "schatz", "iloveyou", "admin", "letmein", "passwort1", "password1"));

    @PluginMethod
    public void pwCheck(final PluginCall call) {
        final JSONArray list;
        synchronized (this) {
            JSONArray a = pw().optJSONArray("list");
            try {
                list = new JSONArray(a == null ? "[]" : a.toString());
            } catch (Throwable e) {
                call.reject("Speicher nicht lesbar");
                return;
            }
        }
        net.execute(() -> {
            try {
                Map<String, Integer> uses = new HashMap<>();
                for (int i = 0; i < list.length(); i++) {
                    String pw = list.getJSONObject(i).optString("pass");
                    uses.put(pw, uses.containsKey(pw) ? uses.get(pw) + 1 : 1);
                }
                Map<String, Map<String, Integer>> ranges = new HashMap<>();
                boolean netOk = true;
                JSONArray out = new JSONArray();
                for (int i = 0; i < list.length(); i++) {
                    JSONObject e = list.getJSONObject(i);
                    String pw = e.optString("pass");
                    if (pw.isEmpty()) continue;
                    String h = sha1(pw), pre = h.substring(0, 5), suf = h.substring(5);
                    if (!ranges.containsKey(pre) && netOk) {
                        Map<String, Integer> m = new HashMap<>();
                        try {
                            HttpURLConnection c = (HttpURLConnection) new URL("https://api.pwnedpasswords.com/range/" + pre).openConnection();
                            c.setConnectTimeout(8000);
                            c.setReadTimeout(10000);
                            c.setRequestProperty("Add-Padding", "true");
                            c.setRequestProperty("User-Agent", "FoxBrowser-Passwort-Check");
                            BufferedReader br = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8));
                            String line;
                            while ((line = br.readLine()) != null) {
                                int k = line.indexOf(':');
                                if (k <= 0) continue;
                                int cnt;
                                try {
                                    cnt = Integer.parseInt(line.substring(k + 1).trim());
                                } catch (Throwable x) {
                                    cnt = 0;
                                }
                                if (cnt > 0) m.put(line.substring(0, k).trim(), cnt);
                            }
                            br.close();
                        } catch (Throwable x) {
                            netOk = false;
                        }
                        ranges.put(pre, m);
                    }
                    Map<String, Integer> m = ranges.get(pre);
                    int leaks = m != null && m.containsKey(suf) ? m.get(suf) : 0;
                    boolean weak = pw.length() < 8 || pw.matches("\\d+") || WEAK.contains(pw.toLowerCase(Locale.ROOT));
                    int reused = uses.containsKey(pw) ? uses.get(pw) : 1;
                    JSONObject r = new JSONObject();
                    r.put("host", e.optString("host"));
                    r.put("user", e.optString("user"));
                    r.put("leaks", leaks);
                    r.put("weak", weak);
                    r.put("reused", reused);
                    out.put(r);
                }
                if (!netOk && out.length() > 0) {
                    call.reject("net");
                    return;
                }
                JSObject o = new JSObject();
                o.put("list", out);
                call.resolve(o);
            } catch (Throwable e) {
                call.reject(String.valueOf(e.getMessage()));
            }
        });
    }

    @PluginMethod
    public void exit(final PluginCall call) {
        ui(() -> {
            getActivity().moveTaskToBack(true);
            call.resolve();
        });
    }
}
