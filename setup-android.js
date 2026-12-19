// Wird vom GitHub-Workflow nach "npx cap add android" ausgefuehrt.
// Kopiert die Java-Dateien ins Android-Projekt, traegt Berechtigungen und "Standard-Browser" ein,
// setzt Signierschluessel, Version und Fuchs-Icon.
const fs = require('fs');
const path = require('path');

function findFile(dir, name) {
  if (!fs.existsSync(dir)) return null;
  for (const e of fs.readdirSync(dir, { withFileTypes: true })) {
    const p = path.join(dir, e.name);
    if (e.isDirectory()) { const r = findFile(p, name); if (r) return r; }
    else if (e.name === name) return p;
  }
  return null;
}
function fail(m) { console.error('FEHLER: ' + m); process.exit(1); }

const javaRoot = path.join('android', 'app', 'src', 'main', 'java');
const generated = findFile(javaRoot, 'MainActivity.java');
if (!generated) fail('MainActivity.java im Android-Projekt nicht gefunden');
const dir = path.dirname(generated);
const pkg = (fs.readFileSync(generated, 'utf8').match(/^\s*package\s+([\w.]+)\s*;/m) || [])[1];
if (!pkg) fail('Paketname nicht lesbar');
console.log('Android-Paket: ' + pkg);

for (const f of ['MainActivity.java', 'KiwiPlugin.java', 'UpdatePlugin.java', 'FoxFilters.java', 'FoxMediaService.java', 'FoxExt.java', 'FoxWidget.java']) {
  const src = fs.readFileSync(f, 'utf8').replace(/^\s*package\s+[\w.]+\s*;/m, 'package ' + pkg + ';');
  fs.writeFileSync(path.join(dir, f), src);
  console.log('kopiert: ' + f);
}

// ---- Manifest ----
const manifest = path.join('android', 'app', 'src', 'main', 'AndroidManifest.xml');
let xml = fs.readFileSync(manifest, 'utf8');
const perms = [
  '<uses-permission android:name="android.permission.INTERNET" />',
  '<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />',
  '<uses-permission android:name="android.permission.CAMERA" />',
  '<uses-permission android:name="android.permission.RECORD_AUDIO" />',
  '<uses-permission android:name="android.permission.MODIFY_AUDIO_SETTINGS" />',
  '<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />',
  '<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />',
  '<uses-feature android:name="android.hardware.camera" android:required="false" />',
  '<uses-feature android:name="android.hardware.location.gps" android:required="false" />',
  '<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />',
  '<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" android:maxSdkVersion="28" />',
  '<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />',
  '<uses-permission android:name="android.permission.FOREGROUND_SERVICE_MEDIA_PLAYBACK" />',
  '<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />',
  '<uses-permission android:name="android.permission.WAKE_LOCK" />'
];
const missing = perms.filter(p => !xml.includes(p.match(/android:name="([^"]+)"/)[1]));
if (missing.length) xml = xml.replace('</manifest>', missing.map(p => '    ' + p + '\n').join('') + '</manifest>');
if (!xml.includes('<queries>')) {
  xml = xml.replace('</manifest>',
    '    <queries>\n' +
    '        <intent><action android:name="android.intent.action.VIEW" /><data android:scheme="https" /></intent>\n' +
    '        <intent><action android:name="android.intent.action.VIEW" /><data android:scheme="mailto" /></intent>\n' +
    '        <intent><action android:name="android.intent.action.VIEW" /><data android:scheme="tel" /></intent>\n' +
    '        <package android:name="de.foxloader.app" />\n' +
    '        <intent><action android:name="android.intent.action.TTS_SERVICE" /></intent>\n' +
    '        <intent><action android:name="android.speech.action.RECOGNIZE_SPEECH" /></intent>\n' +
    '        <intent><action android:name="android.intent.action.PROCESS_TEXT" /><data android:mimeType="text/plain" /></intent>\n' +
    '    </queries>\n</manifest>');
}
// Nur eine Fenster-Instanz, Links von anderen Apps kommen in dieselbe App; Tastatur schiebt die Oberflaeche hoch
xml = xml.replace(/(<activity[^>]*?android:name="\.MainActivity"[^>]*?)android:launchMode="[^"]*"/, '$1android:launchMode="singleTask"');
if (!/android:launchMode="singleTask"/.test(xml)) xml = xml.replace(/(<activity[^>]*?android:name="\.MainActivity")/, '$1\n            android:launchMode="singleTask"');
if (!/supportsPictureInPicture/.test(xml)) xml = xml.replace(/(<activity[^>]*?android:name="\.MainActivity")/, '$1\n            android:supportsPictureInPicture="true"\n            android:resizeableActivity="true"');
{
  // configChanges kann vor oder nach android:name stehen: das ganze Activity-Tag bearbeiten
  const tag = (xml.match(/<activity\b[^>]*android:name="\.MainActivity"[^>]*>/) || [])[0];
  if (!tag) fail('MainActivity-Tag nicht gefunden');
  const need = ['orientation', 'keyboardHidden', 'keyboard', 'screenSize', 'smallestScreenSize', 'screenLayout', 'uiMode', 'navigation'];
  let t2;
  const cm = tag.match(/android:configChanges="([^"]*)"/);
  if (cm) {
    const have = cm[1].split('|');
    need.forEach(n => { if (!have.includes(n)) have.push(n); });
    t2 = tag.replace(cm[0], 'android:configChanges="' + have.join('|') + '"');
  } else {
    t2 = tag.replace('<activity', '<activity\n            android:configChanges="' + need.join('|') + '"');
  }
  xml = xml.replace(tag, t2);
}
if (!/windowSoftInputMode/.test(xml)) xml = xml.replace(/(<activity[^>]*?android:name="\.MainActivity")/, '$1\n            android:windowSoftInputMode="adjustResize"');
// Als Standard-Browser waehlbar (http/https) + "Teilen an Fox Browser"
if (!xml.includes('android.intent.category.APP_BROWSER')) {
  const xml2 = xml.replace(/(<activity[^>]*?android:name="\.MainActivity"[\s\S]*?)(<\/activity>)/,
    '$1    <intent-filter>\n' +
    '                <action android:name="android.intent.action.VIEW" />\n' +
    '                <category android:name="android.intent.category.DEFAULT" />\n' +
    '                <category android:name="android.intent.category.BROWSABLE" />\n' +
    '                <data android:scheme="http" />\n' +
    '                <data android:scheme="https" />\n' +
    '            </intent-filter>\n' +
    '            <intent-filter>\n' +
    '                <action android:name="android.intent.action.MAIN" />\n' +
    '                <category android:name="android.intent.category.APP_BROWSER" />\n' +
    '            </intent-filter>\n' +
    '            <intent-filter>\n' +
    '                <action android:name="android.intent.action.SEND" />\n' +
    '                <category android:name="android.intent.category.DEFAULT" />\n' +
    '                <data android:mimeType="text/plain" />\n' +
    '            </intent-filter>\n        $2');
  if (xml2 === xml) fail('MainActivity im Manifest nicht gefunden');
  xml = xml2;
  console.log('Standard-Browser-Eintraege gesetzt');
}
// Markierter Text: "Mit Fox suchen" / "Mit Fox übersetzen" im Auswahlmenue (auch in anderen Apps)
if (!xml.includes('FoxSearchText')) {
  const alias = (cls, label) =>
    '        <activity-alias android:name=".' + cls + '" android:targetActivity=".MainActivity" android:label="' + label + '" android:exported="true">\n' +
    '            <intent-filter>\n' +
    '                <action android:name="android.intent.action.PROCESS_TEXT" />\n' +
    '                <category android:name="android.intent.category.DEFAULT" />\n' +
    '                <data android:mimeType="text/plain" />\n' +
    '            </intent-filter>\n' +
    '        </activity-alias>\n';
  const xml2 = xml.replace(/(<activity[^>]*?android:name="\.MainActivity"[\s\S]*?<\/activity>)/,
    '$1\n' + alias('FoxSearchText', 'Mit Fox suchen') + alias('FoxTranslateText', 'Mit Fox übersetzen'));
  if (xml2 === xml) fail('Auswahlmenue-Eintraege nicht gesetzt');
  xml = xml2;
}
if (!xml.includes('foxupdate')) {
  xml = xml.replace('</application>',
    '    <provider android:name="androidx.core.content.FileProvider" android:authorities="${applicationId}.foxupdate" android:exported="false" android:grantUriPermissions="true">\n' +
    '        <meta-data android:name="android.support.FILE_PROVIDER_PATHS" android:resource="@xml/fox_paths" />\n' +
    '    </provider>\n    </application>');
  console.log('Dateifreigabe eingetragen');
}
// Hintergrund-Wiedergabe (Musik/Video laeuft weiter, Steuerung in der Benachrichtigung)
if (!xml.includes('FoxMediaService')) {
  xml = xml.replace('</application>',
    '    <service android:name=".FoxMediaService" android:exported="false" android:foregroundServiceType="mediaPlayback" />\n    </application>');
  console.log('Wiedergabe-Dienst eingetragen');
}
// Such-Widget fuer den Startbildschirm
if (!xml.includes('FoxWidget')) {
  xml = xml.replace('</application>',
    '    <receiver android:name=".FoxWidget" android:label="Fox Suche" android:exported="false">\n' +
    '        <intent-filter><action android:name="android.appwidget.action.APPWIDGET_UPDATE" /></intent-filter>\n' +
    '        <meta-data android:name="android.appwidget.provider" android:resource="@xml/fox_widget_info" />\n' +
    '    </receiver>\n    </application>');
  console.log('Such-Widget eingetragen');
}
if (!xml.includes('usesCleartextTraffic')) xml = xml.replace('<application', '<application\n        android:usesCleartextTraffic="true"');
if (!xml.includes('requestLegacyExternalStorage')) xml = xml.replace('<application', '<application\n        android:requestLegacyExternalStorage="true"');
fs.writeFileSync(manifest, xml);

const res = path.join('android', 'app', 'src', 'main', 'res');
fs.mkdirSync(path.join(res, 'xml'), { recursive: true });
fs.writeFileSync(path.join(res, 'xml', 'fox_paths.xml'),
  '<?xml version="1.0" encoding="utf-8"?>\n<paths>\n    <cache-path name="update" path="." />\n    <external-path name="ext" path="." />\n</paths>\n');

// ---- Fester Signierschluessel (sonst lehnt Android jedes Update ab) ----
const gradle = path.join('android', 'app', 'build.gradle');
let g = fs.readFileSync(gradle, 'utf8');
fs.writeFileSync(path.join('android', 'app', 'fox-debug.keystore'),
  Buffer.from(fs.readFileSync('fox-debug.keystore.b64', 'utf8').replace(/\s+/g, ''), 'base64'));
if (!g.includes('fox-debug.keystore')) {
  const block =
    'android {\n' +
    '    signingConfigs {\n' +
    '        debug {\n' +
    "            storeFile file('fox-debug.keystore')\n" +
    "            storePassword 'android'\n" +
    "            keyAlias 'androiddebugkey'\n" +
    "            keyPassword 'android'\n" +
    '        }\n' +
    '    }\n';
  const g2 = g.replace(/^android\s*\{\s*\n/m, block);
  if (g2 === g) fail('android { } in build.gradle nicht gefunden');
  g = g2;
  console.log('Signierschluessel fest eingetragen');
}
// QR-Codes erzeugen (Seite als QR-Code)
if (!g.includes('com.google.zxing:core')) {
  const g2 = g.replace(/^dependencies\s*\{\s*\n/m, "dependencies {\n    implementation 'com.google.zxing:core:3.5.3'\n");
  if (g2 === g) fail('dependencies { } in build.gradle nicht gefunden');
  g = g2;
}
// Release-Build: Lint-Pruefung soll den Bau nicht abbrechen
if (!g.includes('checkReleaseBuilds')) {
  const g2 = g.replace(/^android\s*\{\s*\n/m, 'android {\n    lint {\n        checkReleaseBuilds false\n        abortOnError false\n    }\n');
  if (g2 === g) fail('android { } in build.gradle nicht gefunden');
  g = g2;
}
const bn = process.env.BUILD_NUMBER;
if (bn) {
  const g2 = g.replace(/versionCode\s+\d+/, 'versionCode ' + bn).replace(/versionName\s+"[^"]*"/, 'versionName "1.' + bn + '"');
  if (g2 === g) fail('versionCode in build.gradle nicht gefunden');
  g = g2;
  console.log('Version: ' + bn);
}
if (!g.includes('androidx.webkit')) {
  const g2 = g.replace(/^dependencies\s*\{\s*\n/m,
    'dependencies {\n' +
    "    implementation 'androidx.webkit:webkit:1.12.1'\n" +
    "    implementation 'androidx.swiperefreshlayout:swiperefreshlayout:1.1.0'\n" +
    "    implementation 'androidx.biometric:biometric:1.1.0'\n" +
    "    implementation 'com.google.android.gms:play-services-code-scanner:16.1.0'\n");
  if (g2 === g) fail('dependencies { } in build.gradle nicht gefunden');
  g = g2;
  console.log('androidx.webkit eingetragen');
}
fs.writeFileSync(gradle, g);

// ---- Fuchs-Icon ----
if (!fs.existsSync('icons')) fail('Ordner "icons" fehlt (make-icons.py)');
for (const d of fs.readdirSync('icons', { withFileTypes: true })) {
  if (!d.isDirectory()) continue;
  const to = path.join(res, d.name);
  fs.mkdirSync(to, { recursive: true });
  for (const f of fs.readdirSync(path.join('icons', d.name))) fs.copyFileSync(path.join('icons', d.name, f), path.join(to, f));
}
fs.mkdirSync(path.join(res, 'values'), { recursive: true });
fs.writeFileSync(path.join(res, 'values', 'fox_colors.xml'),
  '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n    <color name="fox_icon_bg">#111114</color>\n</resources>\n');
const adaptive =
  '<?xml version="1.0" encoding="utf-8"?>\n' +
  '<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">\n' +
  '    <background android:drawable="@color/fox_icon_bg"/>\n' +
  '    <foreground android:drawable="@mipmap/ic_launcher_foreground"/>\n' +
  '</adaptive-icon>\n';
fs.mkdirSync(path.join(res, 'mipmap-anydpi-v26'), { recursive: true });
fs.writeFileSync(path.join(res, 'mipmap-anydpi-v26', 'ic_launcher.xml'), adaptive);
fs.writeFileSync(path.join(res, 'mipmap-anydpi-v26', 'ic_launcher_round.xml'), adaptive);
// ---- Such-Widget: Layout, Hintergrund, Symbole ----
const wr = (d, f, c) => { fs.mkdirSync(path.join(res, d), { recursive: true }); fs.writeFileSync(path.join(res, d, f), c); };
const AX = 'xmlns:android="http://schemas.android.com/apk/res/android"';
wr('xml', 'fox_widget_info.xml', '<?xml version="1.0" encoding="utf-8"?>\n<appwidget-provider ' + AX +
  ' android:minWidth="250dp" android:minHeight="40dp" android:targetCellWidth="4" android:targetCellHeight="1"' +
  ' android:resizeMode="horizontal" android:widgetCategory="home_screen" android:initialLayout="@layout/fox_widget"' +
  ' android:previewLayout="@layout/fox_widget" android:updatePeriodMillis="0" />\n');
wr('drawable', 'fox_widget_bg.xml', '<?xml version="1.0" encoding="utf-8"?>\n<shape ' + AX + ' android:shape="rectangle">' +
  '<solid android:color="#F21C1C22"/><corners android:radius="28dp"/><stroke android:width="1dp" android:color="#33FF8A1F"/></shape>\n');
const vec = (p) => '<?xml version="1.0" encoding="utf-8"?>\n<vector ' + AX + ' android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24">' +
  '<path android:fillColor="#FFDDDDDD" android:pathData="' + p + '"/></vector>\n';
wr('drawable', 'fox_w_search.xml', vec('M15.5,14h-0.79l-0.28,-0.27A6.47,6.47 0,0 0,16 9.5,6.5 6.5,0 1,0 9.5,16c1.61,0 3.09,-0.59 4.23,-1.57l0.27,0.28v0.79l5,4.99L20.49,19l-4.99,-5zM9.5,14C7.01,14 5,11.99 5,9.5S7.01,5 9.5,5 14,7.01 14,9.5 11.99,14 9.5,14z'));
wr('drawable', 'fox_w_mic.xml', vec('M12,14c1.66,0 3,-1.34 3,-3V5c0,-1.66 -1.34,-3 -3,-3S9,3.34 9,5v6c0,1.66 1.34,3 3,3zM17.3,11c0,3 -2.54,5.1 -5.3,5.1S6.7,14 6.7,11H5c0,3.41 2.72,6.23 6,6.72V21h2v-3.28c3.28,-0.48 6,-3.3 6,-6.72h-1.7z'));
wr('drawable', 'fox_w_qr.xml', vec('M3,11h8V3H3v8zm2,-6h4v4H5V5zM3,21h8v-8H3v8zm2,-6h4v4H5v-4zM13,3v8h8V3h-8zm6,6h-4V5h4v4zM19,19h2v2h-2zM13,13h2v2h-2zM15,15h2v2h-2zM13,17h2v2h-2zM15,19h2v2h-2zM17,17h2v2h-2zM17,13h2v2h-2zM19,15h2v2h-2z'));
wr('layout', 'fox_widget.xml', '<?xml version="1.0" encoding="utf-8"?>\n' +
  '<LinearLayout ' + AX + ' android:layout_width="match_parent" android:layout_height="match_parent" android:orientation="horizontal"' +
  ' android:gravity="center_vertical" android:background="@drawable/fox_widget_bg" android:paddingStart="10dp" android:paddingEnd="6dp">\n' +
  '  <LinearLayout android:id="@+id/fox_w_bar" android:layout_width="0dp" android:layout_height="match_parent" android:layout_weight="1" android:orientation="horizontal" android:gravity="center_vertical">\n' +
  '    <ImageView android:layout_width="28dp" android:layout_height="28dp" android:src="@mipmap/ic_launcher" android:contentDescription="Fox" />\n' +
  '    <TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:layout_marginStart="10dp" android:text="Suchen oder Adresse eingeben" android:textColor="#FFAAAAAA" android:textSize="15sp" android:singleLine="true" />\n' +
  '  </LinearLayout>\n' +
  '  <ImageView android:id="@+id/fox_w_mic" android:layout_width="44dp" android:layout_height="44dp" android:padding="10dp" android:src="@drawable/fox_w_mic" android:contentDescription="Sprachsuche" />\n' +
  '  <ImageView android:id="@+id/fox_w_qr" android:layout_width="44dp" android:layout_height="44dp" android:padding="10dp" android:src="@drawable/fox_w_qr" android:contentDescription="QR-Code scannen" />\n' +
  '</LinearLayout>\n');
console.log('OK: Fox Browser eingerichtet');
