/* Fox Browser: Laufzeit fuer Chrome-Erweiterungen (Manifest V3).
 * Baut das chrome.*-Objekt nach und redet ueber die Bruecke "FoxExt" mit FoxExt.java.
 * Wird in drei Arten geladen: Hintergrund (bg), Popup (popup) und Seite (content).
 * Design by Mr.Fox */
function __foxExtApi(CFG) {
  'use strict';
  var G = (typeof globalThis !== 'undefined') ? globalThis : window;
  // Content-Scripts reden ueber den beim Seitenstart versteckten Kanal; der Schluessel geht nie durch Seitenfunktionen
  var CH = (CFG.ctx === 'content' && CFG.ch) ? G[CFG.ch] : null;
  var B = CH ? null : G.FoxExt;
  var CTX = CFG.ctx;
  var ORIGIN = 'http://' + CFG.id + '.localhost/';
  var seq = 0;
  var waits = {};
  var api = {};

  // ------------------------------------------------------------ Bruecke
  function post(o) {
    if (CH) {
      try { CH.send(CFG.k, CFG.id, JSON.stringify(o)); } catch (e) { if (G.console) console.error('[FoxExt] Bruecke', e); }
      return;
    }
    o.k = CFG.k;
    o.x = CFG.id;
    try {
      B.postMessage(JSON.stringify(o));
    } catch (e) {
      if (G.console) console.error('[FoxExt] Bruecke fehlt', e);
    }
  }
  function call(op, data) {
    return new Promise(function (ok, bad) {
      var id = ++seq;
      waits[id] = { ok: ok, bad: bad };
      var o = data || {};
      o.op = op;
      o.cb = id;
      post(o);
    });
  }

  function Ev() {
    var l = [];
    return {
      addListener: function (f) { if (typeof f === 'function' && l.indexOf(f) < 0) l.push(f); },
      removeListener: function (f) { var i = l.indexOf(f); if (i >= 0) l.splice(i, 1); },
      hasListener: function (f) { return l.indexOf(f) >= 0; },
      hasListeners: function () { return l.length > 0; },
      _fire: function () {
        var a = arguments, out = [];
        l.slice().forEach(function (f) {
          try { out.push(f.apply(null, a)); } catch (e) { console.error(e); }
        });
        return out;
      },
      _list: l
    };
  }

  // Promise oder Rueckruf, wie in Chrome; Fehler landen in runtime.lastError
  function wrap(fn) {
    return function () {
      var a = Array.prototype.slice.call(arguments);
      var cb = (a.length && typeof a[a.length - 1] === 'function') ? a.pop() : null;
      var p;
      try { p = Promise.resolve(fn.apply(null, a)); } catch (e) { p = Promise.reject(e); }
      if (!cb) return p;
      p.then(function (r) { cb(r); }, function (e) {
        api.runtime.lastError = { message: String((e && e.message) || e) };
        try { cb(); } finally { api.runtime.lastError = undefined; }
      });
      return undefined;
    };
  }

  // ------------------------------------------------------------ runtime
  var onMessage = Ev();
  api.runtime = {
    id: CFG.id,
    lastError: undefined,
    getURL: function (p) { return ORIGIN + String(p || '').replace(/^\/+/, ''); },
    getManifest: function () { return JSON.parse(JSON.stringify(CFG.manifest || {})); },
    getPlatformInfo: wrap(function () { return { os: 'android', arch: 'arm', nacl_arch: 'arm' }; }),
    sendMessage: wrap(function (a, b) {
      var msg = (typeof a === 'string' && b !== undefined) ? b : a;
      return call('send', { msg: msg });
    }),
    onMessage: onMessage,
    onMessageExternal: Ev(),
    onConnect: Ev(),
    onInstalled: Ev(),
    onStartup: Ev(),
    onSuspend: Ev(),
    onUpdateAvailable: Ev(),
    connect: function () {
      var d = Ev();
      return { postMessage: function () {}, disconnect: function () {}, onMessage: Ev(), onDisconnect: d };
    },
    reload: function () { post({ op: 'reload' }); },
    openOptionsPage: wrap(function () {
      var o = (CFG.manifest && (CFG.manifest.options_page || (CFG.manifest.options_ui && CFG.manifest.options_ui.page)));
      if (o) return call('tabs', { act: 'create', arg: { url: ORIGIN + o } });
    }),
    setUninstallURL: wrap(function () {})
  };

  // Eingehende Nachricht -> Listener; sendResponse wie in Chrome
  function deliver(m) {
    var done = false;
    function reply(res, none) {
      if (done) return;
      done = true;
      post({ op: 'resp', rid: m.rid, res: res === undefined ? null : res, none: !!none });
    }
    var keep = false;
    var outs = onMessage._fire(m.msg, m.sender || {}, function (r) { reply(r); });
    outs.forEach(function (r) {
      if (r === true) keep = true;
      else if (r && typeof r.then === 'function') {
        keep = true;
        r.then(function (v) { reply(v); }, function (e) { reply({ __err: String((e && e.message) || e) }); });
      }
    });
    if (!keep) setTimeout(function () { reply(undefined, true); }, 0);
  }

  // ------------------------------------------------------------ storage
  function area(name) {
    return {
      get: wrap(function (keys) { return call('storage', { area: name, act: 'get', arg: keys === undefined ? null : keys }); }),
      set: wrap(function (items) { return call('storage', { area: name, act: 'set', arg: items || {} }); }),
      remove: wrap(function (keys) { return call('storage', { area: name, act: 'remove', arg: keys }); }),
      clear: wrap(function () { return call('storage', { area: name, act: 'clear' }); }),
      getBytesInUse: wrap(function () { return 0; }),
      setAccessLevel: wrap(function () {}),
      onChanged: Ev(),
      QUOTA_BYTES: 10485760
    };
  }
  var onStorage = Ev();
  api.storage = { local: area('local'), session: area('session'), sync: area('sync'), managed: area('managed'), onChanged: onStorage };

  // ------------------------------------------------------------ tabs
  var onUpdated = Ev(), onRemoved = Ev(), onActivated = Ev(), onCreated = Ev();
  function tabsCall(act) { return wrap(function (a, b) { return call('tabs', { act: act, arg: a === undefined ? null : a, arg2: b === undefined ? null : b }); }); }
  api.tabs = {
    query: tabsCall('query'),
    get: tabsCall('get'),
    getCurrent: wrap(function () { return CTX === 'content' ? undefined : undefined; }),
    create: tabsCall('create'),
    update: wrap(function (a, b) {
      if (typeof a === 'object' && a !== null) { b = a; a = null; }
      return call('tabs', { act: 'update', arg: a, arg2: b || {} });
    }),
    remove: wrap(function (ids) { return call('tabs', { act: 'remove', arg: Array.isArray(ids) ? ids : [ids] }); }),
    reload: wrap(function (id) { return call('tabs', { act: 'reload', arg: id === undefined ? null : id }); }),
    sendMessage: wrap(function (tabId, msg) { return call('tabsSend', { tabId: tabId, msg: msg }); }),
    onUpdated: onUpdated,
    onRemoved: onRemoved,
    onActivated: onActivated,
    onCreated: onCreated,
    onReplaced: Ev(),
    TAB_ID_NONE: -1
  };
  api.windows = {
    WINDOW_ID_CURRENT: -2,
    getCurrent: wrap(function () { return { id: 1, focused: true, incognito: false, type: 'normal', state: 'normal' }; }),
    getLastFocused: wrap(function () { return { id: 1, focused: true, incognito: false, type: 'normal', state: 'normal' }; }),
    getAll: wrap(function () { return [{ id: 1, focused: true, incognito: false, type: 'normal', state: 'normal' }]; }),
    create: wrap(function (o) { return call('tabs', { act: 'create', arg: { url: o && (Array.isArray(o.url) ? o.url[0] : o.url) } }).then(function (t) { return { id: 1, tabs: [t] }; }); }),
    update: wrap(function () { return { id: 1 }; }),
    onFocusChanged: Ev(),
    onRemoved: Ev(),
    onCreated: Ev()
  };

  // ------------------------------------------------------------ cookies
  api.cookies = {
    get: wrap(function (d) { return call('cookies', { act: 'get', arg: d }); }),
    getAll: wrap(function (d) { return call('cookies', { act: 'getAll', arg: d || {} }); }),
    set: wrap(function (d) { return call('cookies', { act: 'set', arg: d }); }),
    remove: wrap(function (d) { return call('cookies', { act: 'remove', arg: d }); }),
    getAllCookieStores: wrap(function () { return call('cookies', { act: 'stores' }); }),
    onChanged: Ev()
  };

  // ------------------------------------------------------------ proxy
  api.proxy = {
    settings: {
      get: wrap(function (d) { return call('proxy', { act: 'get', arg: d || {} }); }),
      set: wrap(function (d) { return call('proxy', { act: 'set', arg: d || {} }); }),
      clear: wrap(function (d) { return call('proxy', { act: 'clear', arg: d || {} }); }),
      onChange: Ev()
    },
    onProxyError: Ev()
  };

  // ------------------------------------------------------------ webRequest (nur Anmeldung am Proxy)
  var onAuth = Ev();
  function evStub() { return Ev(); }
  api.webRequest = {
    onAuthRequired: onAuth,
    onBeforeRequest: evStub(), onBeforeSendHeaders: evStub(), onSendHeaders: evStub(), onHeadersReceived: evStub(),
    onResponseStarted: evStub(), onCompleted: evStub(), onErrorOccurred: evStub(), onBeforeRedirect: evStub(),
    handlerBehaviorChanged: wrap(function () {})
  };
  function authAsk(m) {
    var answered = false;
    function answer(r) {
      if (answered) return;
      answered = true;
      post({ op: 'authResp', rid: m.rid, res: r || {} });
    }
    var any = false;
    onAuth._list.slice().forEach(function (f) {
      any = true;
      try {
        var r = f(m.details, answer);
        if (r && typeof r.then === 'function') r.then(answer, function () { answer({}); });
        else if (r && typeof r === 'object') answer(r);
      } catch (e) { answer({}); }
    });
    if (!any) answer({});
    setTimeout(function () { answer({}); }, 15000);
  }

  // ------------------------------------------------------------ action (Symbol mit Zaehler)
  function act(kind) { return wrap(function (d) { return call('action', { act: kind, arg: d || {} }); }); }
  var onClicked = Ev();
  api.action = {
    setBadgeText: act('setBadgeText'), getBadgeText: act('getBadgeText'),
    setBadgeBackgroundColor: act('setBadgeBackgroundColor'), getBadgeBackgroundColor: act('getBadgeBackgroundColor'),
    setBadgeTextColor: act('setBadgeTextColor'),
    setTitle: act('setTitle'), getTitle: act('getTitle'),
    setIcon: wrap(function () {}), setPopup: act('setPopup'), getPopup: act('getPopup'),
    enable: wrap(function () {}), disable: wrap(function () {}),
    openPopup: wrap(function () { return call('action', { act: 'openPopup', arg: {} }); }),
    onClicked: onClicked
  };
  api.browserAction = api.action;
  api.pageAction = api.action;

  // ------------------------------------------------------------ alarms (laufen in der Hintergrundseite)
  var onAlarm = Ev();
  var alarms = {};
  function clearAlarm(n) {
    var a = alarms[n];
    if (!a) return false;
    clearTimeout(a.t);
    clearInterval(a.i);
    delete alarms[n];
    return true;
  }
  api.alarms = {
    create: wrap(function (name, info) {
      if (typeof name === 'object') { info = name; name = ''; }
      name = name || '';
      info = info || {};
      clearAlarm(name);
      var period = info.periodInMinutes ? Math.max(0.5, info.periodInMinutes) * 60000 : 0;
      var delay = info.when ? Math.max(0, info.when - Date.now()) : (info.delayInMinutes ? info.delayInMinutes * 60000 : period);
      var a = { name: name, scheduledTime: Date.now() + delay, periodInMinutes: info.periodInMinutes };
      alarms[name] = a;
      a.t = setTimeout(function () {
        onAlarm._fire({ name: name, scheduledTime: a.scheduledTime, periodInMinutes: a.periodInMinutes });
        if (period) {
          a.i = setInterval(function () {
            a.scheduledTime = Date.now();
            onAlarm._fire({ name: name, scheduledTime: a.scheduledTime, periodInMinutes: a.periodInMinutes });
          }, period);
        } else delete alarms[name];
      }, delay);
    }),
    get: wrap(function (n) { var a = alarms[n || '']; return a ? { name: a.name, scheduledTime: a.scheduledTime, periodInMinutes: a.periodInMinutes } : undefined; }),
    getAll: wrap(function () { return Object.keys(alarms).map(function (n) { var a = alarms[n]; return { name: a.name, scheduledTime: a.scheduledTime, periodInMinutes: a.periodInMinutes }; }); }),
    clear: wrap(function (n) { return clearAlarm(n || ''); }),
    clearAll: wrap(function () { Object.keys(alarms).forEach(clearAlarm); return true; }),
    onAlarm: onAlarm
  };

  // ------------------------------------------------------------ contextMenus (im Erweiterungs-Blatt)
  var menus = {};
  var onMenu = Ev();
  function syncMenus() { post({ op: 'menus', list: Object.keys(menus).map(function (k) { return menus[k]; }) }); }
  function cbLast(a) { var f = a[a.length - 1]; if (typeof f === 'function') setTimeout(f, 0); }
  api.contextMenus = {
    create: function (p) {
      var id = String(p && p.id != null ? p.id : ++seq);
      menus[id] = { id: id, title: (p && p.title) || '', contexts: (p && p.contexts) || ['page'], visible: !(p && p.visible === false), enabled: !(p && p.enabled === false) };
      syncMenus();
      cbLast(arguments);
      return id;
    },
    update: function (id, p) {
      var m = menus[String(id)];
      if (m && p) {
        if (p.title != null) m.title = p.title;
        if (p.visible != null) m.visible = !!p.visible;
        if (p.enabled != null) m.enabled = !!p.enabled;
        syncMenus();
      }
      cbLast(arguments);
      return Promise.resolve();
    },
    remove: function (id) { delete menus[String(id)]; syncMenus(); cbLast(arguments); return Promise.resolve(); },
    removeAll: function () { menus = {}; syncMenus(); cbLast(arguments); return Promise.resolve(); },
    onClicked: onMenu
  };
  api.menus = api.contextMenus;

  // ------------------------------------------------------------ commands (Tastenkuerzel -> Knopf im Blatt)
  var onCommand = Ev();
  api.commands = {
    getAll: wrap(function () {
      var c = (CFG.manifest && CFG.manifest.commands) || {};
      return Object.keys(c).map(function (k) {
        var s = c[k].suggested_key || {};
        return { name: k, description: c[k].description || '', shortcut: s.default || '' };
      });
    }),
    onCommand: onCommand
  };

  // ------------------------------------------------------------ Kleinkram
  api.i18n = {
    getMessage: function (k) { return ''; },
    getUILanguage: function () { return 'de'; },
    detectLanguage: wrap(function () { return { languages: [] }; })
  };
  api.permissions = {
    contains: wrap(function () { return true; }),
    request: wrap(function () { return true; }),
    remove: wrap(function () { return false; }),
    getAll: wrap(function () { return { permissions: (CFG.manifest && CFG.manifest.permissions) || [], origins: (CFG.manifest && CFG.manifest.host_permissions) || [] }; }),
    onAdded: Ev(), onRemoved: Ev()
  };
  api.extension = { getURL: api.runtime.getURL, inIncognitoContext: false, isAllowedIncognitoAccess: wrap(function () { return true; }) };
  api.notifications = {
    create: wrap(function (id, o) {
      if (typeof id === 'object') { o = id; id = String(++seq); }
      post({ op: 'note', text: ((o && o.title) ? o.title + ': ' : '') + ((o && o.message) || '') });
      return id;
    }),
    clear: wrap(function () { return true; }),
    onClicked: Ev(), onClosed: Ev(), onButtonClicked: Ev()
  };
  api.scripting = {
    executeScript: wrap(function (d) {
      if (d && d.func) return call('exec', { tabId: d.target && d.target.tabId, code: '(' + d.func.toString() + ').apply(null,' + JSON.stringify(d.args || []) + ')' });
      return [];
    })
  };

  // ------------------------------------------------------------ Netz fuer Hintergrund und Popup
  if (CTX !== 'content') {
    // Erweiterungen duerfen in Chrome an CORS vorbei; das macht hier Java
    var nativeFetch = G.fetch ? G.fetch.bind(G) : null;
    G.fetch = function (input, init) {
      var url = (typeof input === 'string') ? input : (input && input.url) || String(input);
      try { url = new URL(url, location.href).href; } catch (e) { /* so lassen */ }
      if (!/^https?:/i.test(url) || url.indexOf(ORIGIN) === 0) return nativeFetch(input, init);
      init = init || {};
      var headers = {};
      var h = init.headers || (input && input.headers);
      if (h) {
        if (typeof h.forEach === 'function') h.forEach(function (v, k) { headers[k] = v; });
        else if (Array.isArray(h)) h.forEach(function (p) { headers[p[0]] = p[1]; });
        else Object.keys(h).forEach(function (k) { headers[k] = h[k]; });
      }
      var bodyP;
      var b = init.body;
      if (b == null) bodyP = Promise.resolve(null);
      else if (typeof b === 'string') bodyP = Promise.resolve(b);
      else if (b instanceof URLSearchParams) {
        if (!headers['content-type'] && !headers['Content-Type']) headers['Content-Type'] = 'application/x-www-form-urlencoded;charset=UTF-8';
        bodyP = Promise.resolve(b.toString());
      } else bodyP = new Response(b).text();
      return bodyP.then(function (body) {
        return call('fetch', { url: url, method: (init.method || (input && input.method) || 'GET').toUpperCase(), headers: headers, body: body, cred: init.credentials || 'same-origin' });
      }).then(function (r) {
        var bin = atob(r.body || '');
        var bytes = new Uint8Array(bin.length);
        for (var i = 0; i < bin.length; i++) bytes[i] = bin.charCodeAt(i);
        var res = new Response((r.status === 204 || r.status === 304) ? null : bytes, { status: r.status, statusText: r.statusText || '', headers: r.headers || {} });
        try { Object.defineProperty(res, 'url', { value: r.url || url }); } catch (e) { /* egal */ }
        return res;
      }, function (e) { throw new TypeError('Failed to fetch (' + ((e && e.message) || e) + ')'); });
    };

    // Verbindung zur App auf dem PC: ws://127.0.0.1:PORT -> ws://PC:PORT+Versatz
    var WS = G.WebSocket;
    if (WS) {
      var FoxWS = function (u, p) {
        var url = String(u);
        var pc = CFG.pc || {};
        var m = url.match(/^ws:\/\/(127\.0\.0\.1|localhost|\[::1\]):(\d+)(\/.*)?$/i);
        if (m && pc.host) url = 'ws://' + pc.host + ':' + (Number(m[2]) + Number(pc.shift || 0)) + (m[3] || '/');
        return p === undefined ? new WS(url) : new WS(url, p);
      };
      FoxWS.prototype = WS.prototype;
      FoxWS.CONNECTING = 0; FoxWS.OPEN = 1; FoxWS.CLOSING = 2; FoxWS.CLOSED = 3;
      G.WebSocket = FoxWS;
    }
    if (CTX === 'popup') {
      G.close = function () { post({ op: 'closePopup' }); };
    }
  }

  // ------------------------------------------------------------ Nachrichten von Java
  function onJava(m) {
    if (!m || m.x !== CFG.id) return;
    if (m.cb) {
      var w = waits[m.cb];
      if (!w) return;
      delete waits[m.cb];
      if (m.err != null) w.bad(new Error(m.err));
      else if (m.res && m.res.__err) w.bad(new Error(m.res.__err));
      else w.ok(m.res === null ? undefined : m.res);
      return;
    }
    switch (m.ev) {
      case 'msg': deliver(m); break;
      case 'storage':
        onStorage._fire(m.changes, m.area);
        if (api.storage[m.area]) api.storage[m.area].onChanged._fire(m.changes);
        break;
      case 'tabUpdated': onUpdated._fire(m.tabId, m.change, m.tab); break;
      case 'tabRemoved': onRemoved._fire(m.tabId, { windowId: 1, isWindowClosing: false }); break;
      case 'tabActivated': onActivated._fire({ tabId: m.tabId, windowId: 1 }); break;
      case 'tabCreated': onCreated._fire(m.tab); break;
      case 'installed': api.runtime.onInstalled._fire({ reason: m.reason || 'install', previousVersion: m.prev || undefined }); break;
      case 'startup': api.runtime.onStartup._fire(); break;
      case 'auth': authAsk(m); break;
      case 'menuClick': onMenu._fire({ menuItemId: m.id, editable: false }, m.tab || undefined); break;
      case 'command': onCommand._fire(m.name, m.tab || undefined); break;
      case 'actionClick': onClicked._fire(m.tab || {}); break;
      case 'pc': CFG.pc = m.pc || {}; break;
    }
  }
  if (CH) CH.reg(CFG.k, onJava);
  else if (B) B.addEventListener('message', function (ev) {
    var m;
    try { m = JSON.parse(ev.data); } catch (e) { return; }
    if (CTX === 'content') { if (!m || m.k !== CFG.k) return; m = m.d; }
    onJava(m);
  });

  post({ op: 'hello', ctx: CTX });
  return api;
}
