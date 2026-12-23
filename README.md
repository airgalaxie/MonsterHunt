# MonsterHuntReloaded

[English server guide](doc/README.md) · [Commands](doc/commands.md) · [Configuration](doc/configuration.md)

English | [Deutsch](#deutsch)

MonsterHuntReloaded is a modernized Paper version of the classic
MonsterHunt plugin. It requires Java 25 and can be built with `./gradlew build`.
The finished plugin JAR is placed directly in `target/`.

## Data storage

SQLite is the primary store for players, hunt history, results, pending reconnect
actions, and high scores. The database defaults to
`plugins/MonsterHuntReloaded/data/monsterhunt.db`. Configuration remains YAML.
Existing `highscores.yml` and `reconnect.yml` files are imported once and renamed
to `.imported`; they are never used as a fallback store.

The plugin first accepts an SQLite JDBC driver already registered at runtime.
Paper loads and caches the pinned Xerial driver declared in `plugin.yml` as the
fallback. Startup fails explicitly when no compatible driver is available.

Consistent SQLite backups are enabled by default every 24 hours, verified with
`PRAGMA quick_check`, and retained according to `storage.sqlite.backup` in
`config.yml`. Per-kill history can grow considerably and is therefore disabled
by default under `storage.history.kill-events.enabled`. Hunt summaries and final
player results are always retained.

## Schedule

`schedule.start-time` and `schedule.end-time` use the quoted Minecraft in-game
clock format `HH:mm`, not raw world ticks or real-world time. The defaults
`'19:00'` and `'05:00'` run the hunt through the Minecraft night. By contrast,
`schedule.signup-minutes` is a real-world duration; the default one-minute signup
period begins about 72 Minecraft minutes before the hunt starts. Existing
configurations with numeric tick values must be changed to quoted `HH:mm` values;
invalid schedule values prevent the plugin from starting.

## Lead announcements

Existing configurations keep server-wide chat announcements on each new high
score of the current hunt. Set `hunt.announce-lead` to `false` to disable them.
Merge these keys into your existing `hunt` section and restart the server.

```yaml
hunt:
  announce-lead: true
  lead-announcement:
    type: CMI
    fallback: BOSSBAR
    only-on-leader-change: false
    bossbar:
      duration-seconds: 5
      color: YELLOW
      overlay: PROGRESS
      countdown: true
    cmi:
      duration-seconds: 5
      color: yellow
```

Choose `CHAT` (default), `BOSSBAR` for native Adventure bars, or `CMI`.
Set `only-on-leader-change` to `true` to announce the first lead, overtakes
and broken ties only. Chat uses `messages.lead` with the prefix. Bars use
`messages.lead-bossbar` with `<player>` and `<points>` and no prefix.
Native bars accept 1–300 whole seconds. CMI accepts a configured value
of 0.05–300 seconds in this plugin. The plugin passes fractions such as
`0.2` directly to CMI. Use `1` if your CMI version requires whole seconds.
Native bars update per hunt,
count down in server ticks and disappear when the hunt ends.

CMI receives plain text via `cmi bossbarmsg` and manages each named bar
until its timeout. If CMI is missing or command dispatch fails, the plugin
uses `fallback` (`BOSSBAR` or `CHAT`). A command accepted by CMI may still
fail internally without triggering the fallback.

## Sleeping during a hunt

With the default `hunt.sleep-penalty: DISQUALIFY`, a player who sleeps long
enough to count towards passing the night or storm during a running hunt is
disqualified from that hunt. Their score is immediately set to zero, subsequent
kills award no points, and they receive neither a placement nor a reward. This
also applies when automatic participation is enabled and the player sleeps
before their first scored kill. The final hunt result records the
disqualification.

Set `hunt.sleep-penalty` to `NONE` to disable this rule. The plugin only observes
successful sleeping; it does not cancel or otherwise change Minecraft's sleep
mechanics.

## Scoring monsters

There is exactly one monster list under `points.entities` in `config.yml`.
A kill only awards points if the killed entity implements Paper's `Enemy`
interface, can damage the player through its normal combat behavior, and its
Minecraft key is explicitly included in this list. Entities not listed award no
points; there is no default value. Harmless slimes of the smallest size do not
count despite their entity type.

The default list for Paper 26.4 includes the Frostbite, a new zombie variant
worth 12 base points.

`blaze`, `bogged`, `breeze`, `cave_spider`, `creaking`, `creeper`, `drowned`,
`elder_guardian`, `ender_dragon`, `enderman`, `endermite`, `evoker`, `frostbite`,
`ghast`, `guardian`, `hoglin`, `husk`, `illusioner`, `magma_cube`, `parched`,
`phantom`, `piglin`, `piglin_brute`, `pillager`, `ravager`, `shulker`,
`silverfish`, `skeleton`, `slime`, `spider`, `stray`, `vex`, `vindicator`,
`warden`, `witch`, `wither`, `wither_skeleton`, `zoglin`, `zombie`,
`zombie_villager`, and `zombified_piglin`.

Although `sulfur_cube`, `camel_husk`, and `zombie_nautilus` are entity types in
the targeted Minecraft version, they do not implement Paper's `Enemy` classification and are
therefore deliberately not counted as actual monsters.

Although `giant` implements Paper's `Enemy` interface, it has no active attack
AI in regular vanilla gameplay and therefore does not count either.

## Disconnecting and reconnecting

Disconnecting is neither penalized nor treated as giving up. Participation and
score are paused unchanged based on the player's UUID. If the player reconnects
during the same hunt, they resume from exactly that state. No additional points
or deductions are applied while they are disconnected.

If the hunt ends while the player is offline, their frozen score is included in
the final results once. The return teleport and, where applicable, a winner's
reward are recorded as pending actions in SQLite and processed on the player's
next login. The final results are not recalculated when the player reconnects.

## Final standings and offline rewards

Both standings and login notices are off by default. Merge the following keys
into your config, keeping the existing reward definitions under `rewards`.

```yaml
results:
  enabled: true
  audience: PARTICIPANTS
  send-to-console: true
  show-header: true
  show-world: true
  align-names: false
  show-footer: true
  show-empty: true
  max-places: 0
  offline:
    display: NAME_WITH_STATUS

rewards:
  offline:
    notify-on-login: true
```

Results follow the end message after a scored hunt (including `/huntstop`).
Choose `ALL` (default), `PARTICIPANTS` or `WORLD` for the online audience.
Console output is independent of `messages.send-to-console`. When omitted,
`results.show-world` follows `results.show-header`. A limit of 0 shows every rewarded place. Ties share a place and
are ordered by name. Minimum scores and disqualifications apply as usual.

Offline display supports `NAME`, `NAME_WITH_STATUS`, `PLACEHOLDER` and `HIDE`.
Hidden entries never change the ranks or the pending rewards. If all winners
are hidden, the list stays silent. The empty message is for hunts without
qualifying winners. Missing names fall back to SQLite and then a neutral label.
Customize `messages.results-entry` with `<place>`, `<player>`, `<points>`,
`<status>` and `<world>`. Optional `results-first`, `results-second` and
`results-third` keys under `messages` override individual lines.
Login notices are independent of public results and follow processing of
each queued reward using the current reward configuration.

## Geistnet example

Merge the keys from [config-geistnet-example.yml](src/main/resources/config-geistnet-example.yml)
into the existing sections in `config.yml` and restart the server. The example
is included at the root of the JAR and is never applied automatically.
It keeps the header, hides the world line and uses the offline placeholder.
`results.align-names: true` pads the combined `<player><status>` field to at
least 16 characters. Wider names stay intact. Proportional Minecraft fonts
can still produce uneven columns.

## Versioning

Java, Paper, and test versions are managed centrally in
`gradle/libs.versions.toml`. The build derives the `plugin.yml` `api-version`
from the Paper dependency version, so the version catalog is the single source
of truth for the targeted Paper release.

## Acknowledgements

Special thanks to [matejdro](https://github.com/matejdro), the original creator
of MonsterHunt, and [erlendir](https://github.com/erlendir), who maintained and
updated it for Bukkit/Spigot 1.9–1.12.x.

## License

MonsterHuntReloaded is an adaptation of MonsterHunt by matejdro, later
maintained for Bukkit/Spigot 1.9–1.12.x by erlendir.

This adapted version is licensed under the
[Creative Commons Attribution-NonCommercial-ShareAlike 4.0 International
License](https://creativecommons.org/licenses/by-nc-sa/4.0/). The original
MonsterHunt code was published under
[CC BY-NC-SA 3.0 Unported](https://creativecommons.org/licenses/by-nc-sa/3.0/).
See [LICENSE.md](LICENSE.md) for details.

---

## Deutsch

[English](#monsterhuntreloaded) | Deutsch

MonsterHuntReloaded ist eine modernisierte Paper-Version des klassischen
MonsterHunt-Plugins. Es benötigt Java 25 und wird mit `./gradlew build` gebaut.
Das fertige Plugin-JAR liegt anschließend direkt unter `target/`.

### Datenhaltung

SQLite ist der Primärspeicher für Spieler, Hunt-Historie, Ergebnisse,
ausstehende Reconnect-Aktionen und Highscores. Die Datenbank liegt standardmäßig
unter `plugins/MonsterHuntReloaded/data/monsterhunt.db`; die Konfiguration bleibt
in YAML. Vorhandene `highscores.yml` und `reconnect.yml` werden einmal importiert,
anschließend in `.imported` umbenannt und nie als stiller Fallback verwendet.

Zuerst wird ein zur Laufzeit bereits registrierter SQLite-JDBC-Treiber geprüft.
Als Fallback lädt und zwischenspeichert Paper die festgelegte Xerial-Version aus
der `plugin.yml`. Ist kein kompatibler Treiber verfügbar, schlägt der Start mit
einer eindeutigen Fehlermeldung fehl.

Konsistente SQLite-Sicherungen sind standardmäßig alle 24 Stunden aktiv, werden
mit `PRAGMA quick_check` geprüft und gemäß `storage.sqlite.backup` in der
`config.yml` aufbewahrt. Die potentiell umfangreiche Historie einzelner Kills ist
unter `storage.history.kill-events.enabled` standardmäßig deaktiviert. Hunt- und
Ergebnis-Historie wird immer gespeichert.

### Zeitplan

`schedule.start-time` und `schedule.end-time` verwenden die in Anführungszeichen
gesetzte Minecraft-Uhrzeit im Format `HH:mm`, keine Welt-Ticks und keine reale
Uhrzeit. Mit den Standardwerten `'19:00'` und `'05:00'` läuft die Jagd während
der Minecraft-Nacht. `schedule.signup-minutes` ist dagegen eine reale Dauer: Die
standardmäßige Anmeldezeit von einer Minute beginnt ungefähr 72 Minecraft-Minuten
vor dem Start der Jagd. In vorhandenen Konfigurationen müssen numerische
Tickwerte durch `HH:mm`-Werte in Anführungszeichen ersetzt werden; bei ungültigen
Zeitangaben startet das Plugin nicht.

### Führungsmeldungen

Bestehende Konfigurationen melden jeden neuen Höchststand der laufenden Jagd
serverweit im Chat. Mit `hunt.announce-lead: false` schaltest du die Meldungen
aus. Ergänze die gewünschten Schlüssel im vorhandenen Abschnitt `hunt` und
starte den Server neu.

```yaml
hunt:
  announce-lead: true
  lead-announcement:
    type: CMI
    fallback: BOSSBAR
    only-on-leader-change: false
    bossbar:
      duration-seconds: 5
      color: YELLOW
      overlay: PROGRESS
      countdown: true
    cmi:
      duration-seconds: 5
      color: yellow
```

Wähle `CHAT` (Standard), `BOSSBAR` für die native Adventure-Anzeige oder `CMI`.
Mit `only-on-leader-change: true` meldet das Plugin nur die erste Führung,
Überholmanöver und die Auflösung eines Gleichstands an der Spitze. Der Chat
nutzt `messages.lead` mit Präfix. Beide Balken nutzen `messages.lead-bossbar`
mit `<player>` und `<points>` ohne Präfix. Native Balken erlauben 1 bis 300 ganze
Sekunden. Für CMI akzeptiert das Plugin 0,05 bis 300 Sekunden und übergibt
Dezimalwerte wie `0.2` direkt. Verwende `1`, falls deine CMI-Version ganze
Sekunden benötigt. Native Balken werden je Jagd aktualisiert, zählen in Server-Ticks
herunter und verschwinden bei Jagdende.

CMI erhält Klartext über `cmi bossbarmsg` und verwaltet den benannten Balken
bis zum Ablauf der eingestellten Dauer. Fehlt CMI oder scheitert der Aufruf,
greift `fallback` (`BOSSBAR` oder `CHAT`). Interne Fehler nach Annahme des
Befehls durch CMI kann das Plugin nicht erkennen.

### Schlafen während einer Hunt

Mit der Standardeinstellung `hunt.sleep-penalty: DISQUALIFY` wird ein Spieler für
die laufende Hunt disqualifiziert, sobald er lange genug schläft, um beim
Überspringen der Nacht oder eines Gewitters mitzuzählen. Sein Punktestand wird
sofort auf null gesetzt, weitere Kills geben keine Punkte und der Spieler erhält
weder eine Platzierung noch eine Belohnung. Das gilt bei automatischer Teilnahme
auch dann, wenn der Spieler vor seinem ersten gewerteten Kill schläft. Die
Disqualifikation wird im abschließenden Hunt-Ergebnis gespeichert.

Mit `hunt.sleep-penalty: NONE` lässt sich die Regel deaktivieren. Das Plugin
beobachtet ausschließlich erfolgreiches Schlafen; die Schlafmechanik von
Minecraft wird weder abgebrochen noch anderweitig verändert.

### Gewertete Monster

Es gibt genau eine Monsterliste unter `points.entities` in der `config.yml`.
Ein Kill gibt nur dann Punkte, wenn die getötete Entity in Paper das Interface
`Enemy` implementiert, dem Spieler durch ihr normales Kampfverhalten Schaden
zufügen kann und ihr Minecraft-Key ausdrücklich in dieser Liste steht. Nicht
gelistete Entities geben keine Punkte; es existiert kein Defaultwert. Harmlose
Slimes der kleinsten Größe werden trotz ihres Entity-Typs nicht gewertet.

Die Standardliste für Paper 26.4 enthält den Frostbite, eine neue Zombievariante
mit 12 Basispunkten.

`blaze`, `bogged`, `breeze`, `cave_spider`, `creaking`, `creeper`, `drowned`,
`elder_guardian`, `ender_dragon`, `enderman`, `endermite`, `evoker`, `frostbite`,
`ghast`, `guardian`, `hoglin`, `husk`, `illusioner`, `magma_cube`, `parched`,
`phantom`, `piglin`, `piglin_brute`, `pillager`, `ravager`, `shulker`,
`silverfish`, `skeleton`, `slime`, `spider`, `stray`, `vex`, `vindicator`,
`warden`, `witch`, `wither`, `wither_skeleton`, `zoglin`, `zombie`,
`zombie_villager` und `zombified_piglin`.

`sulfur_cube`, `camel_husk` und `zombie_nautilus` sind zwar Entity-Typen der
Minecraft-Zielversion, implementieren aber nicht Papers `Enemy`-Klassifikation und
werden deshalb bewusst nicht als echte Monster gewertet.

`giant` implementiert zwar Papers `Enemy`-Interface, besitzt im regulären
Vanilla-Spiel aber keine aktive Angriffs-KI und wird deshalb ebenfalls nicht
gewertet.

### Disconnect und Reconnect

Ein Disconnect wird weder bestraft noch als Aufgabe gewertet. Teilnahme und
Punktestand werden anhand der UUID unverändert pausiert. Verbindet sich der
Spieler während derselben Jagd erneut, wird genau dieser Stand fortgeführt.
Während der Pause entstehen keine zusätzlichen Punkte oder Abzüge.

Endet die Jagd während der Spieler offline ist, wird sein eingefrorener Stand
einmalig in die Endwertung einbezogen. Rückteleport und gegebenenfalls eine
Gewinnerbelohnung werden als ausstehende Aktionen in SQLite vorgemerkt und erst
beim nächsten Login ausgeführt. Die Endwertung wird beim Reconnect nicht neu
berechnet.

### Endergebnisse und Offline-Belohnungen

Ergebnisliste und Login-Hinweise sind standardmäßig deaktiviert. Ergänze die
Schlüssel in deiner Konfiguration und behalte die vorhandenen Belohnungen
unter `rewards` bei.

```yaml
results:
  enabled: true
  audience: PARTICIPANTS
  send-to-console: true
  show-header: true
  show-world: true
  align-names: false
  show-footer: true
  show-empty: true
  max-places: 0
  offline:
    display: NAME_WITH_STATUS

rewards:
  offline:
    notify-on-login: true
```

Nach einer gewerteten Jagd (auch bei `/huntstop`) folgt die Liste auf die
Endmeldung. Online-Empfänger sind alle Spieler (`ALL`, Standard), Teilnehmer
(`PARTICIPANTS`) oder Spieler in der Jagdwelt (`WORLD`). Die Konsolenausgabe
ist unabhängig von `messages.send-to-console`. Ohne eigenen Wert folgt
`results.show-world` der Einstellung `results.show-header`.
Bei 0 werden alle prämierten Plätze angezeigt. Punktgleiche Spieler teilen
sich einen Platz und erscheinen alphabetisch. Mindestpunkte und
Disqualifikationen gelten unverändert.

Offline-Spieler erscheinen mit Namen (`NAME`), zusätzlich mit Status
(`NAME_WITH_STATUS`), mit Ersatztext (`PLACEHOLDER`) oder gar nicht (`HIDE`).
Ausblenden ändert weder Platzierungen noch ausstehende Belohnungen. Sind alle
Gewinner ausgeblendet, entfällt die Ausgabe. Die Leermeldung gilt nur, wenn
sich niemand qualifiziert hat. Bei unbekanntem Namen verwendet das Plugin den
letzten SQLite-Namen oder einen neutralen Ersatztext.
Für `messages.results-entry` stehen `<place>`, `<player>`, `<points>`, `<status>`
und `<world>` zur Verfügung. Unter `messages` können `results-first`,
`results-second` und `results-third` einzelne Zeilen ersetzen. Der optionale
Login-Hinweis folgt unabhängig von der Liste auf die Verarbeitung jeder
vorgemerkten Belohnung mit den aktuell eingestellten Preisen.

### Geistnet-Beispiel

Übernimm die Schlüssel aus [config-geistnet-example.yml](src/main/resources/config-geistnet-example.yml)
in die vorhandenen Abschnitte deiner `config.yml` und starte den Server neu.
Die Beispieldatei liegt auch im Stammverzeichnis der JAR und wird nie automatisch
aktiviert. Das Beispiel zeigt die Überschrift ohne Weltzeile und verwendet den
Offline-Ersatztext. Mit `results.align-names: true` wird das gemeinsame Feld
`<player><status>` auf mindestens 16 Zeichen aufgefüllt. Längere Namen bleiben
vollständig sichtbar. Bei proportionaler Minecraft-Schrift können die Spalten
trotzdem leicht versetzt sein.

### Versionierung

Java-, Paper- und Testversionen werden zentral in
`gradle/libs.versions.toml` verwaltet. Der Build leitet die `api-version` der
`plugin.yml` aus der Paper-Abhängigkeitsversion ab. Damit ist der Versionskatalog
die einzige Quelle für die verwendete Paper-Version.

### Danksagung

Besonderer Dank gilt [matejdro](https://github.com/matejdro), dem ursprünglichen
Entwickler von MonsterHunt, sowie [erlendir](https://github.com/erlendir), der
das Plugin für Bukkit/Spigot 1.9–1.12.x gepflegt und aktualisiert hat.

### Lizenz

MonsterHuntReloaded ist eine Bearbeitung von MonsterHunt, das ursprünglich von
matejdro entwickelt und später von erlendir für Bukkit/Spigot 1.9–1.12.x
gepflegt wurde.

Diese bearbeitete Version steht unter der
[Creative Commons Namensnennung – Nicht kommerziell – Weitergabe unter gleichen
Bedingungen 4.0 International](https://creativecommons.org/licenses/by-nc-sa/4.0/deed.de).
Der ursprüngliche MonsterHunt-Code wurde unter
[CC BY-NC-SA 3.0 Unported](https://creativecommons.org/licenses/by-nc-sa/3.0/deed.de)
veröffentlicht. Einzelheiten stehen in der [LICENSE.md](LICENSE.md).
