# Kapitelix

[English](README.md) · **Deutsch**

Behalte den Überblick, welche Teile deiner Hörspielserien du schon gehört hast: **Die drei ???**, **TKKG** und
**Die drei !!!**. Hake Teile von Hand ab oder lass Kapitelix das automatisch erledigen, während du in Spotify oder
einer anderen Player-App hörst.

<p>
<img src="docs/screenshots/series.png" width="230">
<img src="docs/screenshots/episodes.png" width="230">
<img src="docs/screenshots/episode.png" width="230">
</p>

- Jede Folge mit allen Teilen (rund 580 Folgen, 13.000 Teile), funktioniert offline.
- Suche, Filter (nicht begonnen / angefangen / abgeschlossen), neueste zuerst, Knopf für eine zufällige Folge.
- **Automatisches Abhaken** (optional): liest über Androids Mediensitzungen mit, was gerade läuft, und hakt einen Teil
  ab, sobald du 70 % davon gehört hast (einstellbar). Nichts verlässt dein Handy.
- Fortschritt als Datei exportieren und importieren. Helles und dunkles Design. Die App ist auf Deutsch.

## Installation
Kapitelix ist nicht im Play Store, du installierst die APK-Datei selbst. Das dauert etwa fünf Minuten.
Voraussetzung: Android 8.0 oder neuer.

### 1. APK herunterladen
1. Öffne auf deinem Handy die [neueste Version](../../releases/latest).
2. Tippe unter **Assets** auf `kapitelix-1.0.2.apk`. Warnt dein Browser, dass dieser Dateityp schädlich sein könnte,
   tippe auf **Trotzdem herunterladen**. Diese Warnung erscheint bei jeder APK.

### 2. Installation erlauben
1. Öffne die heruntergeladene Datei (in der Download-Liste des Browsers oder in der App **Dateien / Downloads**).
2. Android meldet, dass Installationen aus dieser Quelle blockiert sind. Tippe auf **Einstellungen**, aktiviere
   **Aus dieser Quelle zulassen** für deinen Browser (oder Dateimanager) und gehe zurück.
3. Tippe auf **Installieren**. Zeigt Google Play Protect „Unbekannte App“ oder „Blockiert“, tippe auf
   **Weitere Details** und dann auf **Trotzdem installieren**. Gibt es diesen Knopf nicht, siehe Fehlerbehebung unten. Das passiert, weil die App nicht aus dem Play Store
   stammt.
4. Tippe auf **Öffnen**.

Optional: Um zu prüfen, ob die Datei echt ist, hat ihr Signaturzertifikat diesen SHA-256-Fingerabdruck
(`apksigner verify --print-certs kapitelix-1.0.2.apk`):

    a4a143b1f03c71c1df25008ab9edce20ae07849cb6dd3e3bed99be01af1aa1d3

### 3. Automatisches Abhaken einschalten (optional)
Ohne diesen Schritt kannst du Teile weiterhin von Hand abhaken. Mit ihm hakt Kapitelix Teile ab, während du hörst.
1. Folge in der App dem Einrichtungsbildschirm und tippe auf **Benachrichtigungszugriff öffnen**. (Du findest ihn
   später auch in den **Einstellungen** der App.)
2. Schalte **Kapitelix** in der Liste ein und bestätige.
3. Ist der Schalter ausgegraut oder meldet Android „Eingeschränkte Einstellung“ (Android 13 und neuer): Verlasse den
   Bildschirm, öffne **Einstellungen → Apps → Kapitelix**, tippe oben rechts auf die drei Punkte (⋮), wähle
   **Eingeschränkte Einstellungen zulassen**, bestätige mit PIN oder Fingerabdruck und wiederhole dann Schritt 2.
4. Zurück in der App sollte der Status jetzt **AN** zeigen.

Kapitelix liest nur Titel, Interpret, Album und Länge des laufenden Titels und vergleicht sie mit dem eigenen Katalog
auf deinem Handy. Es liest nie deine Benachrichtigungen und sendet nichts irgendwohin.

### 4. Im Hintergrund aktiv lassen
Manche Handys beenden Hintergrund-Apps, um Akku zu sparen, wodurch Haken ausbleiben.
1. Tippe in der App auf **Akku-Einstellungen öffnen** und stelle Kapitelix auf **Nicht eingeschränkt**
   (oder **Einstellungen → Apps → Kapitelix → Akku → Nicht eingeschränkt**).
2. Samsung: Öffne zusätzlich **Einstellungen → Akku → Hintergrundnutzungsgrenzen** und stelle sicher, dass Kapitelix
   nicht unter **Schlafende Apps** oder **Tief schlafende Apps** steht. Xiaomi, Oppo, OnePlus, Huawei: Erlaube
   **Autostart** / **Hintergrundaktivität** für Kapitelix in den Systemeinstellungen.
   Honor / Huawei (MagicOS): Die Akku-Einstellungen allein reichen nicht. Öffne **Einstellungen → Apps → App-Start**,
   stelle Kapitelix **und deinen Player (z. B. Spotify)** auf **Manuell verwalten** und schalte **Autostart**,
   **Sekundärstart** und **Im Hintergrund ausführen** ein. Die Bezeichnungen unterscheiden sich je nach Version leicht.

### 5. Ausprobieren
Spiele einen Teil einer unterstützten Serie in Spotify (oder einem anderen Player) ab und höre weiter. Nach 70 %
des Teils (in den Einstellungen änderbar) wird er in der Folge abgehakt. Unsichere Treffer landen unter dem
Glockensymbol (**Zu prüfen**), statt stillschweigend abgehakt zu werden.

### Aktualisieren und deinstallieren
- **Aktualisieren:** Es gibt keine automatischen Updates. Lade die neue APK von der Release-Seite herunter und
  installiere sie über die alte; dein Fortschritt bleibt erhalten. Wenn du eine Sicherung willst, nutze vorher
  **Einstellungen → Exportieren**.
- **Deinstallieren:** Icon lange drücken, dann **Deinstallieren**. Dabei wird dein Fortschritt gelöscht, exportiere ihn
  also vorher.

### Fehlerbehebung
- *Es wird nichts abgehakt:* Prüfe, ob der Benachrichtigungszugriff an ist, die Akku-Einstellung nicht eingeschränkt ist
  und dein Player beim Abspielen eine Medien-Benachrichtigung zeigt.
- *„App nicht installiert“:* Es ist eine anders signierte ältere Version installiert. Deinstalliere sie zuerst (das
  löscht ihren Fortschritt).
- *Play Protect meldet „App wurde blockiert, um dein Gerät zu schützen“ und bietet kein „Trotzdem installieren“ an:*
  Google blockiert Apps von außerhalb des Play Stores, die Benachrichtigungszugriff verlangen, und Kapitelix braucht
  ihn fürs automatische Abhaken. Wenn du das Risiko akzeptierst, kannst du **Apps mit Play Protect prüfen** ausschalten
  (Play Store → Profilbild → Play Protect → Zahnrad), installieren und es danach wieder einschalten. Nicht jedes Handy
  erlaubt das. Alternative: Installation vom PC mit `adb install kapitelix-1.0.2.apk` (USB-Debugging an). Die App
  enthält kein Audio, keine Werbung und kein Tracking; der Code ist offen.

## Bekannte Einschränkungen
- Das automatische Abhaken vergleicht Serie, Folge, Teiltitel und Länge, weil der Katalog keine Spotify-Track-IDs
  enthält. In Tests werden etwa 90 % der Teile automatisch abgehakt, wenige Prozent landen unter **Zu prüfen**, und
  etwa 7 % (zum Beispiel einige neuere Folgen von Die drei !!!) sind in deinem Player anders aufgeteilt als im Katalog;
  diese hakst du von Hand ab.
- Erkannt werden nur Apps, die eine Mediensitzung bereitstellen. Manche Handyhersteller beenden Hintergrund-Apps.
- Bisher nur auf einem Samsung-Handy getestet.

## Feedback
Problem gefunden oder du willst beim Testen helfen? [Eröffne ein Issue](../../issues/new/choose) (Deutsch oder
Englisch). Bitte gib dein Handy und die Android-Version, die Player-App sowie Serie, Folge und Teil an. Ist ein Teil
unter **Zu prüfen** gelandet, kopiere die Zeilen „Gespielt“ und „Vermutlich“: Sie zeigen genau, was die App gesehen
und was sie vermutet hat.

## Hinweis
Kapitelix ist ein inoffizielles Fanprojekt. Es steht in keiner Verbindung zu den Verlagen oder Rechteinhabern von
*Die drei ???*, *TKKG* oder *Die drei !!!* oder zu Spotify und wird von ihnen nicht unterstützt. Alle Namen sind
Marken ihrer Inhaber. Die App enthält weder Audio noch Cover noch Logos. Der Katalog (Folgen- und Teiltitel,
Längen) stammt von [MusicBrainz](https://musicbrainz.org), dessen Kerndaten gemeinfrei sind.

## Datenschutz
Dein Fortschritt wird nur auf deinem Handy gespeichert. Die App erhebt und sendet keine Daten. Netzwerk wird nur für
ein optionales Katalog-Update genutzt, das in dieser Version ausgeschaltet ist.

## Selbst bauen
Benötigt JDK 17 und das Android SDK (Plattform 35). Details auf Englisch in der [README](README.md#build).

## Lizenz
MIT, siehe `LICENSE`. Das gilt für den Code; Namen und Marken der Hörspielserien gehören ihren Inhabern.
