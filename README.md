# Fox Browser

Schneller Android-Browser im Fox-Stil, inspiriert von Kiwi Browser. Design by Mr.Fox.

- Echte Tabs (Android-WebView), Inkognito-Tabs mit eigenem Profil, Tab-Übersicht mit Vorschaubildern
- Adressleiste mit Suche und Vorschlägen, Lesezeichen, Verlauf, Startseite mit Schnellzugriff
- Werbeblocker (eingebaute Liste + StevenBlack-Hosts), Pop-up-Blocker
- Dunkle Webseiten, Desktop-Seite, Suche auf der Seite, Downloads, Teilen, Standard-Browser
- Userscripts (Greasy Fork / Tampermonkey-Art)
- Chrome-Erweiterungen (Manifest V3) als ZIP laden: Hintergrundseite, Popup, Content-Scripts, Speicher, Tabs, Cookies, Proxy mit Anmeldung, Verbindung zu einer App auf dem PC
- In-App-Update über GitHub Releases

Gebaut wird die APK automatisch mit GitHub Actions (Capacitor 6).
Erweiterungen laufen über eine eigene Laufzeit (`foxext-shim.js` + `FoxExt.java`), nicht jede Chrome-Schnittstelle ist nachgebaut.
