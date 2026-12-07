package de.foxbrowser.app;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Filterlisten im Adblock-Plus-Format (EasyList, EasyList Germany).
// Unterstuetzt: ||host^, Muster mit * ^ | und Ausnahmen @@, Optionen third-party, Typen, domain=,
// $document/$generichide/$elemhide bei Ausnahmen, Element-Ausblenden ## und #@#.
// Nicht unterstuetzt (Regel wird uebersprungen): Regex-Regeln, Scriptlets, erweiterte CSS-Syntax, csp, redirect usw.
public final class FoxFilters {

    static final int T_IMAGE = 1, T_CSS = 2, T_FRAME = 4, T_SCRIPT = 8, T_XHR = 16, T_FONT = 32, T_MEDIA = 64, T_OBJECT = 128,
        T_PING = 256, T_OTHER = 512, T_WS = 1024;
    // Typen, die bei einer Anfrage ohne erkennbaren Typ in Frage kommen
    static final int T_UNKNOWN = T_SCRIPT | T_XHR | T_FONT | T_MEDIA | T_OBJECT | T_PING | T_OTHER;
    static final int T_ALL = 2047;

    static final class Rule {
        String pat;
        boolean host, start, end;
        int types = T_ALL;
        int party; // 0 egal, 1 nur Drittanbieter, 2 nur eigene Seite
        String[] incDom, excDom;
    }

    private final Set<String> blockHosts = new HashSet<>();
    private final Set<String> allowHosts = new HashSet<>();
    private final Set<String> docAllow = new HashSet<>();
    private final Set<String> noGeneric = new HashSet<>();
    private final Set<String> noCosmetic = new HashSet<>();
    private final Map<String, List<Rule>> block = new HashMap<>();
    private final Map<String, List<Rule>> allow = new HashMap<>();
    private final List<Rule> blockAny = new ArrayList<>();
    private final List<Rule> allowAny = new ArrayList<>();
    private final List<String> generic = new ArrayList<>();
    private final Set<String> genericSet = new HashSet<>();
    private final Set<String> genericOff = new HashSet<>();
    private final Map<String, List<String>> specific = new HashMap<>();
    private final Map<String, Set<String>> except = new HashMap<>();
    private String genericCss = "";
    private final Map<String, String> cssCache = Collections.synchronizedMap(new LinkedHashMap<String, String>(40, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, String> e) {
            return size() > 32;
        }
    });
    public int netRules, hostRules, cssRules;

    private static final Set<String> STOP = new HashSet<>();

    static {
        for (String s : new String[] {"http", "https", "www", "com", "net", "org", "de", "js", "html", "php", "jpg", "png", "gif"}) STOP.add(s);
    }

    public static FoxFilters parse(List<Reader> lists) throws IOException {
        FoxFilters f = new FoxFilters();
        for (Reader r : lists) {
            BufferedReader br = new BufferedReader(r);
            String line;
            while ((line = br.readLine()) != null) {
                try {
                    f.addLine(line.trim());
                } catch (RuntimeException e) {
                    // kaputte Zeile: weglassen
                }
            }
            br.close();
        }
        f.finish();
        return f;
    }

    // ------------------------------------------------------------------ Einlesen

    private void addLine(String l) {
        if (l.isEmpty() || l.charAt(0) == '!' || l.charAt(0) == '[') return;
        if (l.contains("#?#") || l.contains("#@?#") || l.contains("#$#") || l.contains("#@$#") || l.contains("#%#") || l.contains("#@%#")) return;
        int ex = l.indexOf("#@#");
        int hi = l.indexOf("##");
        if (ex >= 0 && (hi < 0 || ex < hi)) {
            addCosmetic(l.substring(0, ex), l.substring(ex + 3).trim(), true);
            return;
        }
        if (hi >= 0) {
            addCosmetic(l.substring(0, hi), l.substring(hi + 2).trim(), false);
            return;
        }
        addNet(l);
    }

    private static boolean badSelector(String s) {
        if (s.isEmpty() || s.length() > 1000) return true;
        String x = s.toLowerCase();
        return x.contains(":-abp-") || x.contains(":has-text(") || x.contains(":contains(") || x.contains(":xpath(") || x.contains(":upward(")
            || x.contains(":remove(") || x.contains(":style(") || x.contains(":matches-") || x.contains(":min-text-length(")
            || x.contains(":watch-attr(") || x.contains(":others(") || x.contains(":if(") || x.contains(":if-not(") || x.contains(":nth-ancestor(")
            || x.contains(":remove-attr(") || x.contains(":remove-class(") || x.contains("{") || x.contains("}");
    }

    private void addCosmetic(String doms, String sel, boolean exc) {
        if (badSelector(sel)) return;
        List<String> inc = new ArrayList<>(), exl = new ArrayList<>();
        for (String d : doms.split(",")) {
            d = d.trim().toLowerCase();
            if (d.isEmpty()) continue;
            if (d.startsWith("~")) exl.add(d.substring(1));
            else inc.add(d);
        }
        if (exc) {
            if (inc.isEmpty()) {
                genericOff.add(sel);
            } else {
                for (String d : inc) putSet(except, d, sel);
            }
            return;
        }
        if (inc.isEmpty()) {
            // :has() ist neueres CSS; in einer Sammelregel wuerde ein Fehler alle Nachbarn kippen
            if (sel.toLowerCase().contains(":has(") || sel.toLowerCase().contains(":is(")) return;
            if (genericSet.add(sel)) generic.add(sel);
            for (String d : exl) putSet(except, d, sel);
        } else {
            for (String d : inc) putList(specific, d, sel);
            for (String d : exl) putSet(except, d, sel);
        }
        cssRules++;
    }

    private static void putSet(Map<String, Set<String>> m, String k, String v) {
        Set<String> s = m.get(k);
        if (s == null) m.put(k, s = new HashSet<>());
        s.add(v);
    }

    private static void putList(Map<String, List<String>> m, String k, String v) {
        List<String> s = m.get(k);
        if (s == null) m.put(k, s = new ArrayList<>(2));
        s.add(v);
    }

    private static boolean isOptChar(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == '~' || c == ',' || c == '='
            || c == '.' || c == '|' || c == '-' || c == ':' || c == '*' || c == '/' || c == '$';
    }

    private void addNet(String l) {
        boolean exc = l.startsWith("@@");
        if (exc) l = l.substring(2);
        if (l.length() > 2 && l.startsWith("/") && (l.endsWith("/") || l.contains("/$"))) return; // Regex-Regel
        String opts = null;
        int d = l.lastIndexOf('$');
        if (d >= 0 && d < l.length() - 1) {
            String o = l.substring(d + 1);
            boolean ok = true;
            for (int i = 0; i < o.length() && ok; i++) ok = isOptChar(o.charAt(i));
            if (ok && o.matches("^~?[a-zA-Z0-9_-]+(=.*)?(,.*)?$")) {
                opts = o;
                l = l.substring(0, d);
            }
        }
        Rule r = new Rule();
        boolean docOpt = false, genHide = false, elemHide = false;
        if (opts != null) {
            int pos = 0, neg = 0;
            for (String o : opts.split(",")) {
                o = o.trim();
                String ol = o.toLowerCase();
                if (ol.isEmpty()) continue;
                if (ol.startsWith("domain=") || ol.startsWith("from=")) {
                    List<String> inc = new ArrayList<>(), exl = new ArrayList<>();
                    for (String x : ol.substring(ol.indexOf('=') + 1).split("\\|")) {
                        if (x.startsWith("~")) exl.add(x.substring(1));
                        else if (!x.isEmpty()) inc.add(x);
                    }
                    if (!inc.isEmpty()) r.incDom = inc.toArray(new String[0]);
                    if (!exl.isEmpty()) r.excDom = exl.toArray(new String[0]);
                    continue;
                }
                boolean not = ol.startsWith("~");
                String n = not ? ol.substring(1) : ol;
                switch (n) {
                    case "third-party":
                    case "3p":
                        r.party = not ? 2 : 1;
                        continue;
                    case "first-party":
                    case "1p":
                        r.party = not ? 1 : 2;
                        continue;
                    case "match-case":
                    case "important":
                        continue;
                    case "document":
                    case "doc":
                        if (not) continue;
                        docOpt = true;
                        continue;
                    case "generichide":
                    case "ghide":
                        genHide = true;
                        continue;
                    case "elemhide":
                    case "ehide":
                        elemHide = true;
                        continue;
                    default:
                        break;
                }
                int t = typeOf(n);
                if (t == 0) return; // unbekannte oder nicht unterstuetzte Option
                if (not) neg |= t;
                else pos |= t;
            }
            if (pos != 0) r.types = pos;
            else if (neg != 0) r.types = T_ALL & ~neg;
            if (r.types == T_WS) return;
        }
        if (docOpt || genHide || elemHide) {
            if (!exc) return; // Blocken ganzer Seiten machen wir nicht
            String h = pureHost(l);
            if (h == null) return;
            if (docOpt) docAllow.add(h);
            if (genHide) noGeneric.add(h);
            if (elemHide) noCosmetic.add(h);
            return;
        }
        String p = l.toLowerCase();
        if (p.startsWith("||")) {
            r.host = true;
            p = p.substring(2);
        } else if (p.startsWith("|")) {
            r.start = true;
            p = p.substring(1);
        }
        if (p.endsWith("|") && p.length() > 1) {
            r.end = true;
            p = p.substring(0, p.length() - 1);
        }
        while (p.contains("**")) p = p.replace("**", "*");
        if (!r.host && !r.start) while (p.startsWith("*")) p = p.substring(1);
        if (!r.end) while (p.endsWith("*")) p = p.substring(0, p.length() - 1);
        if (p.isEmpty()) return;
        r.pat = p;
        if (r.host && !r.end && r.types == T_ALL && r.party == 0 && r.incDom == null && r.excDom == null) {
            String h = p.endsWith("^") ? p.substring(0, p.length() - 1) : null;
            if (h != null && h.matches("^[a-z0-9.-]+$") && h.indexOf('.') > 0) {
                (exc ? allowHosts : blockHosts).add(h);
                hostRules++;
                return;
            }
        }
        String tok = token(r);
        Map<String, List<Rule>> m = exc ? allow : block;
        if (tok == null) (exc ? allowAny : blockAny).add(r);
        else {
            List<Rule> lst = m.get(tok);
            if (lst == null) m.put(tok, lst = new ArrayList<>(2));
            lst.add(r);
        }
        netRules++;
    }

    private static String pureHost(String l) {
        String p = l.toLowerCase();
        if (!p.startsWith("||")) return null;
        p = p.substring(2);
        if (p.endsWith("^")) p = p.substring(0, p.length() - 1);
        else if (p.endsWith("^|")) p = p.substring(0, p.length() - 2);
        if (p.endsWith("/")) p = p.substring(0, p.length() - 1);
        return p.matches("^[a-z0-9.-]+$") && p.indexOf('.') > 0 ? p : null;
    }

    private static int typeOf(String n) {
        switch (n) {
            case "image":
                return T_IMAGE;
            case "stylesheet":
            case "css":
                return T_CSS;
            case "subdocument":
            case "frame":
                return T_FRAME;
            case "script":
                return T_SCRIPT;
            case "xmlhttprequest":
            case "xhr":
                return T_XHR;
            case "font":
                return T_FONT;
            case "media":
                return T_MEDIA;
            case "object":
            case "object-subrequest":
                return T_OBJECT;
            case "ping":
            case "beacon":
                return T_PING;
            case "other":
                return T_OTHER;
            case "websocket":
                return T_WS;
            default:
                return 0;
        }
    }

    private static boolean alnum(char c) {
        return (c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '%';
    }

    // Laengstes Wortstueck des Musters, das in der Adresse sicher als ganzes Wort vorkommt
    private static String token(Rule r) {
        String p = r.pat, best = null;
        int n = p.length(), i = 0;
        while (i < n) {
            if (!alnum(p.charAt(i))) {
                i++;
                continue;
            }
            int s = i;
            while (i < n && alnum(p.charAt(i))) i++;
            boolean left = s == 0 ? (r.host || r.start) : p.charAt(s - 1) != '*';
            boolean right = i == n ? r.end : p.charAt(i) != '*';
            if (!left || !right) continue;
            String t = p.substring(s, i);
            if (best == null || score(t) > score(best)) best = t;
        }
        return best;
    }

    private static int score(String t) {
        return STOP.contains(t) ? t.length() - 100 : t.length();
    }

    private void finish() {
        for (String s : genericOff) {
            genericSet.remove(s);
        }
        if (!genericOff.isEmpty()) {
            List<String> keep = new ArrayList<>(generic.size());
            for (String s : generic) if (genericSet.contains(s)) keep.add(s);
            generic.clear();
            generic.addAll(keep);
        }
        genericCss = buildGeneric(null);
    }

    private String buildGeneric(Set<String> skip) {
        StringBuilder sb = new StringBuilder(generic.size() * 24);
        int k = 0;
        for (String s : generic) {
            if (skip != null && skip.contains(s)) continue;
            if (k > 0) sb.append(',');
            sb.append(s);
            if (++k == 25) {
                sb.append("{display:none!important}");
                k = 0;
            }
        }
        if (k > 0) sb.append("{display:none!important}");
        return sb.toString();
    }

    // ------------------------------------------------------------------ Abfragen

    // Domain-Kette: a.b.example.de -> a.b.example.de, b.example.de, example.de, dazu example.* fuer Eintraege wie google.*
    private static List<String> chain(String h) {
        List<String> out = new ArrayList<>(6);
        if (h == null || h.isEmpty()) return out;
        String x = h.toLowerCase();
        while (true) {
            out.add(x);
            int i = x.indexOf('.');
            if (i < 0) break;
            int dot = x.lastIndexOf('.');
            if (dot > 0) out.add(x.substring(0, dot) + ".*");
            if (x.indexOf('.', i + 1) < 0) break;
            x = x.substring(i + 1);
        }
        return out;
    }

    private static boolean hostIn(Set<String> s, String h) {
        if (h == null || s.isEmpty()) return false;
        String x = h;
        while (true) {
            if (s.contains(x)) return true;
            int i = x.indexOf('.');
            if (i < 0) return false;
            x = x.substring(i + 1);
        }
    }

    static String base(String h) {
        if (h == null) return "";
        String[] p = h.split("\\.");
        if (p.length <= 2) return h;
        String sl = p[p.length - 2];
        boolean two = p[p.length - 1].length() == 2 && (sl.equals("co") || sl.equals("com") || sl.equals("org") || sl.equals("net") || sl.equals("gov")
            || sl.equals("ac") || sl.equals("or") || sl.equals("ne") || sl.equals("edu"));
        int k = two ? 3 : 2;
        StringBuilder sb = new StringBuilder();
        for (int i = p.length - k; i < p.length; i++) {
            if (sb.length() > 0) sb.append('.');
            sb.append(p[i]);
        }
        return sb.toString();
    }

    public boolean pageAllowed(String pageHost) {
        return hostIn(docAllow, pageHost);
    }

    // Typ aus Accept-Kopf und Dateiendung raten; 0 = unbekannt
    public static int guessType(String url, String accept) {
        String a = accept == null ? "" : accept.toLowerCase();
        if (a.startsWith("image/")) return T_IMAGE;
        if (a.startsWith("text/css")) return T_CSS;
        if (a.startsWith("text/html")) return T_FRAME;
        String u = url.toLowerCase();
        int q = u.indexOf('?');
        if (q >= 0) u = u.substring(0, q);
        if (u.endsWith(".js") || u.endsWith(".mjs")) return T_SCRIPT;
        if (u.endsWith(".woff2") || u.endsWith(".woff") || u.endsWith(".ttf") || u.endsWith(".otf")) return T_FONT;
        if (u.endsWith(".mp4") || u.endsWith(".webm") || u.endsWith(".m3u8") || u.endsWith(".mp3") || u.endsWith(".ts")) return T_MEDIA;
        if (u.endsWith(".png") || u.endsWith(".jpg") || u.endsWith(".jpeg") || u.endsWith(".gif") || u.endsWith(".webp") || u.endsWith(".svg")) return T_IMAGE;
        if (u.endsWith(".css")) return T_CSS;
        return 0;
    }

    public boolean block(String url, String host, String pageHost, int type) {
        if (url == null || host == null) return false;
        String u = url.toLowerCase(), h = host.toLowerCase(), ph = pageHost == null ? "" : pageHost.toLowerCase();
        if (!ph.isEmpty() && hostIn(docAllow, ph)) return false;
        boolean third = ph.isEmpty() || !base(h).equals(base(ph));
        List<String> pc = chain(ph);
        boolean hit = hostIn(blockHosts, h) || any(block, blockAny, u, h, pc, third, type);
        if (!hit) return false;
        return !(hostIn(allowHosts, h) || any(allow, allowAny, u, h, pc, third, type));
    }

    private boolean any(Map<String, List<Rule>> idx, List<Rule> rest, String u, String h, List<String> pc, boolean third, int type) {
        for (Rule r : rest) if (match(r, u, h, pc, third, type)) return true;
        if (idx.isEmpty()) return false;
        int n = u.length(), i = 0;
        while (i < n) {
            if (!alnum(u.charAt(i))) {
                i++;
                continue;
            }
            int s = i;
            while (i < n && alnum(u.charAt(i))) i++;
            List<Rule> l = idx.get(u.substring(s, i));
            if (l == null) continue;
            for (Rule r : l) if (match(r, u, h, pc, third, type)) return true;
        }
        return false;
    }

    private static boolean match(Rule r, String u, String h, List<String> pc, boolean third, int type) {
        if (r.party == 1 && !third) return false;
        if (r.party == 2 && third) return false;
        if (type != 0) {
            if ((r.types & type) == 0) return false;
        } else if ((r.types & T_UNKNOWN) == 0) {
            return false;
        }
        if (r.incDom != null) {
            boolean ok = false;
            for (String d : r.incDom) if (pc.contains(d)) {
                ok = true;
                break;
            }
            if (!ok) return false;
        }
        if (r.excDom != null) for (String d : r.excDom) if (pc.contains(d)) return false;
        if (r.host) {
            int hs = u.indexOf("://");
            if (hs < 0) return false;
            hs += 3;
            int he = hs;
            while (he < u.length() && "/?#:".indexOf(u.charAt(he)) < 0) he++;
            int at = u.lastIndexOf('@', he);
            if (at >= hs) hs = at + 1;
            for (int s = hs; s < he; s++) {
                if ((s == hs || u.charAt(s - 1) == '.') && glob(r.pat, 0, u, s, r.end)) return true;
            }
            return false;
        }
        if (r.start) return glob(r.pat, 0, u, 0, r.end);
        for (int s = 0; s < u.length(); s++) if (glob(r.pat, 0, u, s, r.end)) return true;
        return false;
    }

    private static boolean sep(char c) {
        return !((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9') || c == '_' || c == '-' || c == '.' || c == '%');
    }

    // Muster ab p gegen Text ab s; * = beliebig viel, ^ = Trennzeichen oder Ende
    private static boolean glob(String p, int pi, String t, int ti, boolean anchoredEnd) {
        int np = p.length(), nt = t.length();
        int starP = -1, starT = -1;
        while (true) {
            if (pi == np) {
                if (!anchoredEnd || ti == nt) return true;
            } else {
                char c = p.charAt(pi);
                if (c == '*') {
                    starP = ++pi;
                    starT = ti;
                    continue;
                }
                if (c == '^') {
                    if (ti == nt) {
                        // ^ am Ende passt auf das Ende der Adresse
                        pi++;
                        continue;
                    }
                    if (sep(t.charAt(ti))) {
                        pi++;
                        ti++;
                        continue;
                    }
                } else if (ti < nt && t.charAt(ti) == c) {
                    pi++;
                    ti++;
                    continue;
                }
            }
            if (starP < 0 || starT >= nt) return false;
            pi = starP;
            ti = ++starT;
        }
    }

    // CSS zum Ausblenden auf dieser Seite (leer, wenn nichts)
    public String css(String pageHost) {
        String ph = pageHost == null ? "" : pageHost.toLowerCase();
        String c = cssCache.get(ph);
        if (c != null) return c;
        if (hostIn(noCosmetic, ph)) {
            cssCache.put(ph, "");
            return "";
        }
        List<String> pc = chain(ph);
        Set<String> ex = new HashSet<>();
        for (String d : pc) {
            Set<String> e = except.get(d);
            if (e != null) ex.addAll(e);
        }
        StringBuilder sb = new StringBuilder();
        if (!hostIn(noGeneric, ph)) {
            boolean touch = false;
            for (String s : ex) if (genericSet.contains(s)) {
                touch = true;
                break;
            }
            sb.append(touch ? buildGeneric(ex) : genericCss);
        }
        for (String d : pc) {
            List<String> l = specific.get(d);
            if (l == null) continue;
            for (String s : l) if (!ex.contains(s)) sb.append(s).append("{display:none!important}");
        }
        c = sb.toString();
        cssCache.put(ph, c);
        return c;
    }

    public int genericCount() {
        return generic.size();
    }
}
