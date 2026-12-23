# Message templates

[Server guide](README.md) · [Configuration](configuration.md) · [Bundled templates](../src/main/resources/config.yml)

All keys below belong under `messages` in `config.yml`. Use MiniMessage formatting and quote strings in YAML. The examples below translate a few common messages. Merge them into the existing section.

```yaml
messages:
  prefix: '<gold>[MonsterHunt]</gold> '
  signup-open: '<green>Registration is open in <world>. Use /hunt to join.</green>'
  score: '<gray><mob>: <green>+<points></green> points. Total: <total></gray>'
  results-entry: '<yellow><place>.</yellow> <player><status> — <points> points'
  results-offline-status: ' <gray>(offline)</gray>'
  offline-reward: '<green>Your reward for place <place> has been processed.</green>'
```

## Delivery and hunt events

| Key | Purpose | Placeholders |
|---|---|---|
| `send-to-console` | Also send signup opening, start, insufficient registration and stop broadcasts to the console. Default `false`. Standings use `results.send-to-console`. | Boolean |
| `prefix` | Prepended to standard chat messages, including personal notices. Bossbars and standings use their own formatting. | Same as the message |
| `signup-open` | Registration opens | `<world>` |
| `signed-up` | Registration succeeds | `<world>` |
| `already-signed-up` | Duplicate registration | None |
| `too-late` | Registration unavailable in the current state | None |
| `not-enough-players` | Automatic start fails the minimum registration check | None |
| `started` | Hunt begins | `<world>` |
| `stopped` | Hunt or signup ends | `<world>` |
| `score` | Personal kill message with entity key, points earned and new total | `<mob>`, `<points>`, `<total>` |
| `death` | Death penalty applied | `<percent>` |
| `sleep-disqualified` | Player disqualified for sleeping | None |
| `lead` | Chat announcement of a leading score | `<player>`, `<points>` |
| `lead-bossbar` | Native or CMI title. CMI receives plain text. | `<player>`, `<points>` |
| `no-permission` | Command permission denied | None |
| `no-hunt` | No available session or teleport requirements unmet | None |
| `offline-reward` | Private notice after a queued prize is processed | `<place>` |

## Final standings

| Key | Purpose | Placeholders |
|---|---|---|
| `results-header` | Heading | `<world>` |
| `results-world` | World line | `<world>` |
| `results-entry` | Default row | `<place>`, `<player>`, `<status>`, `<points>`, `<world>` |
| `results-first`, `results-second`, `results-third` | Optional overrides for each podium rank. Omit to use `results-entry`. | Same as the default row |
| `results-offline-status` | Inserted at `<status>` in `NAME_WITH_STATUS` mode. Include a leading space if needed. | None |
| `results-offline-placeholder` | Replaces `<player>` in `PLACEHOLDER` mode | None |
| `results-unknown-player` | Replaces a missing name when no stored name is available | None |
| `results-empty` | Nobody qualified | `<world>` |
| `results-footer` | Closing line | `<world>` |

Keep `<player><status>` together when using name alignment. Status is empty for online players. Some command replies, zone selection prompts and reconnect messages are hardcoded in German in this version. Editing these templates changes only the listed messages.
