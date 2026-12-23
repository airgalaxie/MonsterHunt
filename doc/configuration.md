# Configuration reference

[Server guide](README.md) · [Commands](commands.md) · [Messages](messages.md) · [Default YAML](../src/main/resources/config.yml)

Edit `plugins/MonsterHuntReloaded/config.yml` and restart the server after finishing active hunts. A dot in a path means a level of YAML indentation. For example, `schedule.start-time` is the `start-time` key inside `schedule`. Use spaces and preserve the value types shown in the default file.

[Schedule](#worlds-and-schedule) · [Participation](#participation) · [Lead announcements](#lead-announcements) · [Zone](#zone) · [Points](#points) · [Rewards](#rewards) · [Results](#results) · [Storage](#storage-and-backups)

## Worlds and schedule

| Path | Default | Effect |
|---|---|---|
| `enabled-worlds` | `[world]` | Loaded world names with independent sessions. An empty list selects all loaded worlds. Unknown names are skipped. |
| `schedule.start-time` | `'19:00'` | Inclusive start on each world's Minecraft clock. |
| `schedule.end-time` | `'05:00'` | Exclusive end. An earlier time than the start crosses midnight. |
| `schedule.signup-minutes` | `1` | Each minute moves signup 1,200 ticks earlier. At normal speed this is one real minute or 72 Minecraft minutes. Use a positive window shorter than the gap between hunts. |
| `schedule.start-chance-percent` | `100` | Chance for an automatic start check to succeed. Clamped to 0–100. |
| `schedule.skip-days` | `0` | Number of automatic start checks skipped before rolling the chance. See the signup caveat below. |

Use quoted 24-hour times from `'00:00'` through `'23:59'`. Invalid or identical start and end times prevent normal startup. With the defaults, signup opens around 17:48 in the game. The scheduler checks every 40 server ticks.

**Signup caveat:** With an open signup, a skipped day or a failed chance check can leave the session in `SIGNUP`. The scheduler can retry during the same night. Do not rely on these two options to enforce a strict gap between nights in this version. Manual starts bypass both.

## Participation

| Path | Default | Effect |
|---|---|---|
| `hunt.signup-enabled` | `true` | Require registration. Set to `false` for automatic enrollment on the first otherwise eligible kill of a running hunt. |
| `hunt.allow-signup-after-start` | `false` | Allow `/hunt` while a hunt is running. |
| `hunt.minimum-players` | `2` | Minimum registrations for an automatic start with signup enabled. Manual starts and automatic enrollment bypass this check. |
| `hunt.death-penalty-percent` | `30` | Remove this fraction of the current score on death. Clamped to 0–100. The remaining score is rounded to a whole number. |
| `hunt.sleep-penalty` | `DISQUALIFY` | Deep sleep in the hunt world clears the player's score, blocks further scoring and excludes them from placement and rewards. Use `NONE` to allow sleeping. |
| `hunt.only-count-surface-spawns` | `false` | Check the monster's **death location** against the highest block in its column. The original spawn point is not recorded. |
| `hunt.surface-tolerance-blocks` | `4` | With the surface filter enabled, count kills at or above the highest block Y minus this tolerance. Negative values become zero. |

Leaving pauses participation. Reconnecting to the same active session resumes the existing score. Disqualification also applies before automatic enrollment.

## Lead announcements

All modes address online players server-wide. For a native bar, change `type` to `BOSSBAR`. For CMI, see the [Geistnet example](../src/main/resources/config-geistnet-example.yml).

| Path | Default | Effect |
|---|---|---|
| `hunt.announce-lead` | `true` | Master switch for all lead announcements. Personal score messages remain separate. |
| `hunt.lead-announcement.type` | `CHAT` | `CHAT` sends a prefixed message, `BOSSBAR` uses Adventure and `CMI` dispatches a named CMI bar for this world. |
| `hunt.lead-announcement.fallback` | `BOSSBAR` | Use `CHAT` or `BOSSBAR` if CMI is missing, disabled or its command fails to dispatch. Internal failures after CMI accepts a command may go undetected. |
| `hunt.lead-announcement.only-on-leader-change` | `false` | Normally announce each increase in the leading score. Set to `true` to announce only the first lead, overtakes and broken ties. |
| `hunt.lead-announcement.bossbar.duration-seconds` | `5` | Native lifetime in whole seconds, 1–300, measured at 20 ticks per second. New announcements refresh the bar. |
| `hunt.lead-announcement.bossbar.color` | `YELLOW` | Bar color. Choose `PINK`, `BLUE`, `RED`, `GREEN`, `YELLOW`, `PURPLE` or `WHITE`. |
| `hunt.lead-announcement.bossbar.overlay` | `PROGRESS` | Continuous fill or `NOTCHED_6`, `NOTCHED_10`, `NOTCHED_12`, `NOTCHED_20`. |
| `hunt.lead-announcement.bossbar.countdown` | `true` | Drain the native bar until expiry. Set to `false` to keep it full until it disappears. |
| `hunt.lead-announcement.cmi.duration-seconds` | `5` | Pass 0.05–300 seconds to CMI. The example uses `0.2`. Try `1` if your CMI version requires integers. |
| `hunt.lead-announcement.cmi.color` | `yellow` | Same color choices as the native bar. CMI receives a lowercase color and a plain-text title. |

## Zone

| Path | Default | Effect |
|---|---|---|
| `zone.enabled` | `false` | Activate a single hunting area. A loaded world and all three valid locations are required. Invalid data leaves the zone inactive. |
| `zone.selection-tool` | `minecraft:wooden_sword` | Material to hold in the main hand during `/huntzone`. Use a valid item key. |
| `zone.world` | Empty | Loaded world containing the zone. It receives a session even if absent from `enabled-worlds`. |
| `zone.corner-1` | Empty | First corner of the inclusive three-dimensional box. |
| `zone.corner-2` | Empty | Opposite corner. The monster must die inside the box. |
| `zone.teleport` | Empty | Arrival location and optional facing for `/hunttele`. Choose a safe position. |

Coordinates use `'x,y,z,yaw,pitch'`, for example `'100.5,65,-20.5,90,0'`. Yaw and pitch default to zero. Prefer [interactive selection](commands.md#select-a-zone). With a zone enabled, session lookup routes to its world while scheduling still iterates enabled worlds. For one arena, list only its world in `enabled-worlds`.

## Points

`points.entities` maps Minecraft entity keys without the namespace to integer base scores. Only qualifying enemies with a configured score count. The smallest slimes and magma cubes are excluded. Use `0` to disable a default entry. Only positive rounded scores are credited.

| Path | Default | Effect |
|---|---|---|
| `points.causes.projectile-multiplier` | `0.5` | Multiply the base score when the final damage came from a projectile. |
| `points.causes.wolf-multiplier` | `0.7` | Multiply the base score when the final damage came from a wolf. A player owner can receive credit. |

Other causes use the full score. A 15-point blaze killed with an arrow earns 8 points after rounding.

| Base points | Keys under `points.entities` |
|---:|---|
| 8 | `endermite`, `silverfish`, `slime` |
| 10 | `creeper`, `magma_cube`, `piglin`, `skeleton`, `spider`, `zombie`, `zombified_piglin` |
| 12 | `bogged`, `cave_spider`, `drowned`, `frostbite`, `hoglin`, `husk`, `parched`, `pillager`, `stray`, `zombie_villager` |
| 15 | `blaze`, `breeze`, `creaking`, `enderman`, `guardian`, `phantom`, `vex`, `vindicator`, `wither_skeleton`, `zoglin` |
| 20 | `ghast`, `piglin_brute`, `shulker`, `witch` |
| 25 | `evoker`, `illusioner` |
| 30 | `ravager` |
| 50 | `elder_guardian` |
| 100 | `ender_dragon`, `warden`, `wither` |

## Rewards

| Path | Default | Effect |
|---|---|---|
| `rewards.winners` | `3` | Number of distinct score ranks eligible for rewards. Scores of 50, 50 and 40 place first, first and second. |
| `rewards.places.<rank>.minimum-points` | `1` | Minimum score for that rank. A player below the threshold is skipped. Lower ranks do not move up. |
| `rewards.places.<rank>.items` | See below | List of material keys with optional positive quantities. Missing quantities mean one. Inventory overflow drops at the player. |
| `rewards.places.<rank>.money` | `0` | Optional positive payment through Vault and a registered economy provider. Item rewards work independently. |
| `rewards.offline.notify-on-login` | `false` | Send a private notice after processing each queued reward, even if public results are disabled. |

Replace `<rank>` with a quoted number in YAML. The bundled prizes are three diamonds for first place, two for second and one for third. To change only the first prize, edit the existing first-place block and keep the other ranks.

```yaml
rewards:
  places:
    '1':
      minimum-points: 20
      items: ['minecraft:diamond 3', 'minecraft:emerald 2']
      money: 50
```

Offline winners keep their rank. The plugin queues the place and uses the reward settings in effect at login. Changing the prizes can therefore affect pending rewards.

## Results

The plugin publishes standings after a scored hunt ends, including a manual stop of a running hunt. It excludes disqualified players and uses the reward calculation above. Display filters never change prizes.

| Path | Default | Effect |
|---|---|---|
| `results.enabled` | `false` | Publish final standings. |
| `results.audience` | `ALL` | Online recipients. Choose everyone (`ALL`), registered players (`PARTICIPANTS`) or players in the hunt world (`WORLD`). |
| `results.send-to-console` | `true` | Also send enabled standings to the console, independently of `messages.send-to-console`. |
| `results.show-header` | `true` | Print the heading. |
| `results.show-world` | Follows header | Set explicitly to show or hide the world line independently of the heading. |
| `results.align-names` | `false` | Pad the combined `<player><status>` field to at least 16 characters. Proportional fonts can still cause uneven columns. |
| `results.show-footer` | `true` | Print the closing line. |
| `results.show-empty` | `true` | Show a message if nobody qualified. Hiding every winner suppresses the list instead. |
| `results.max-places` | `0` | Zero shows all eligible places. A positive limit includes everyone tied at the last displayed rank. |
| `results.offline.display` | `NAME_WITH_STATUS` | Show the name with an offline marker, just the name (`NAME`), a generic label (`PLACEHOLDER`) or omit the row (`HIDE`). |

Missing names fall back to the last stored SQLite name, then the unknown-player label. Invalid audience or offline modes disable standings with a warning. See [message templates](messages.md) for per-rank formatting.

## Storage and backups

Paths resolve under `plugins/MonsterHuntReloaded/` and must stay inside it. Backup settings are validated at startup even when backups are disabled. Keep the database separate from the backup directory.

| Path | Default | Effect |
|---|---|---|
| `storage.type` | `sqlite` | Only supported backend. Stores scores, hunt history and pending actions. |
| `storage.sqlite.file` | `data/monsterhunt.db` | Live database file. Changing the path selects another database without moving existing data. |
| `storage.sqlite.driver-class` | `org.sqlite.JDBC` | JDBC driver loaded if no compatible driver is already registered. Startup requires a working driver. |
| `storage.sqlite.pragmas.journal-mode` | `WAL` | SQLite journal strategy. Accepts `WAL`, `DELETE`, `TRUNCATE`, `PERSIST`, `MEMORY`, `'OFF'`. |
| `storage.sqlite.pragmas.synchronous` | `FULL` | Controls disk synchronization. Accepts `'OFF'`, `NORMAL`, `FULL`, `EXTRA`. Keep the default for normal operation. |
| `storage.sqlite.pragmas.busy-timeout-millis` | `5000` | Wait for a database lock for up to this many milliseconds, 0–600000. |
| `storage.sqlite.backup.enabled` | `true` | Schedule SQLite snapshots and verify them with `PRAGMA quick_check`. |
| `storage.sqlite.backup.interval-hours` | `24` | Hours between snapshots, 1–8760. |
| `storage.sqlite.backup.initial-delay-minutes` | `10` | Minutes after startup before the first snapshot, 0–1440. |
| `storage.sqlite.backup.directory` | `backups` | Destination for files named `monsterhunt-*.db`. |
| `storage.sqlite.backup.retention.max-files` | `14` | Keep at most this many newest matching files, 1–10000. |
| `storage.sqlite.backup.retention.max-age-days` | `30` | Delete matching backups older than this many days, 1–36500. Either retention limit can remove a file after a successful backup. |
| `storage.history.kill-events.enabled` | `false` | Store individual scored kills. This increases database size. Hunt summaries and final scores are stored either way. |

For a consistent backup, use a verified snapshot or stop the server before copying database files. On migration, existing `highscores.yml` and `reconnect.yml` are imported once and renamed with the `.imported` suffix.
