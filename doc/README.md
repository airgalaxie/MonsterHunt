# MonsterHuntReloaded server guide

This guide covers **2.4.0-SNAPSHOT** for Paper 26.4.1 and Java 25.

| I want to… | Read |
|---|---|
| Join a hunt, check scores or run an event | [Commands and permissions](commands.md) |
| Set the schedule, scoring, rewards, announcements or backups | [Configuration reference](configuration.md) |
| Customize chat, bossbars and final standings | [Message templates](messages.md) |
| Use the Geistnet settings | [Geistnet example](../src/main/resources/config-geistnet-example.yml) |

## First hunt

1. Install the plugin JAR in the server's `plugins/` directory and start Paper once.
2. Open `plugins/MonsterHuntReloaded/config.yml`. Check that `enabled-worlds` contains your loaded world name. The default is `world`.
3. With the defaults, two players must use `/hunt` during signup. Signup starts about one real minute before 19:00 in the Minecraft world. The hunt ends at 05:00 in that world.
4. Use `/huntstatus` for the current score and `/huntscore top` for stored personal bests.

For a solo test, follow the [manual hunt procedure](commands.md#run-a-manual-hunt). To show the winners after a hunt, set `results.enabled` to `true`.

## Applying changes

Edit the existing YAML sections, keep indentation consistent and avoid duplicate keys. Finish any active hunts before restarting the server. There is no plugin reload command. The [bundled defaults](../src/main/resources/config.yml) and the Geistnet example are references. Copy only the settings you want to change. The plugin does not automatically apply the example.

The guide is in English. The bundled player messages are in German and can be customized as described in the message reference.
