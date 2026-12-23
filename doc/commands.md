# Commands and permissions

[Server guide](README.md) · [Configuration](configuration.md)

Use the leading slash in chat. Omit it in the server console. Square brackets mark optional arguments. Replace names such as `world` and `Alex` with actual names.

## Player commands

| Command | Permission | Effect |
|---|---|---|
| `/hunt` | `monsterhunt.usercmd.hunt` | Join during signup. During a running hunt, late registration requires `hunt.allow-signup-after-start`. Repeating the command does not withdraw you. |
| `/huntstatus` | `monsterhunt.usercmd.huntstatus` | Show the session state (`IDLE`, `SIGNUP` or `RUNNING`) and your current points. |
| `/huntscore` | `monsterhunt.usercmd.huntscore` | Show your stored personal best. |
| `/huntscore Alex` | `monsterhunt.usercmd.huntscore` | Look up an online player by exact name. The console must supply a name or use `top`. |
| `/huntscore top [count]` | `monsterhunt.usercmd.huntscore` | List stored personal bests, including offline players. The default is 5. Integer limits are clamped to 1–100. Example: `/huntscore top 10`. |
| `/hunttele` | `monsterhunt.usercmd.hunttele` | Teleport to the configured zone destination. Normally requires a running hunt and a registered score entry. The first use saves the return location for this hunt. Repeated uses keep that first location. |

All four player permission nodes default to everyone. Only the score lookup commands support the console in this group.

**Remaining time:** During automatic hunts, `/huntstatus` also prints a percentage. In this version the command reads integer tick values while the scheduler reads quoted clock strings. The percentage can therefore be inaccurate. Keep the quoted times in your configuration.

## Administrator commands

| Command | Permission | Effect |
|---|---|---|
| `/huntstart [world]` | `monsterhunt.admincmd.huntstart` | Start immediately, bypassing schedule, chance and minimum player checks. Does not restart a running hunt or open signup. |
| `/huntstop [world]` | `monsterhunt.admincmd.huntstop` | End a running hunt with scoring, rewards, optional standings and return teleports. During signup, close registration without awarding prizes. An idle session stays idle. |
| `/huntzone` | `monsterhunt.admincmd.huntzone` | Begin or restart the three-click zone selection. Players only. |

These permissions default to operators. For start and stop, players can omit the world to use their current world. The console must name a loaded world. Without a zone, the world must have an enabled session. With an active zone, session lookup uses the zone world. Specify that world explicitly.

## Run a manual hunt

1. For a solo test, set `hunt.allow-signup-after-start: true` in the existing `hunt` section and restart. Alternatively, set `hunt.signup-enabled: false` for automatic enrollment on the first eligible kill.
2. Run `/huntstart world`. With late signup enabled, use `/hunt` as a player. With automatic enrollment, kill an eligible monster.
3. Check `/huntstatus`. A default melee zombie kill earns 10 points.
4. Run `/huntstop world`. **Manual hunts do not stop at the scheduled end time.** Check `/huntscore` and restore your usual signup policy after testing.

With both default signup settings unchanged, start manually during signup only after players have joined. Otherwise the session can start without anyone able to join.

## Select a zone

**Finish all active hunts first.** Saving a zone rebuilds the in-memory sessions for all worlds without completing those hunts normally.

1. Run `/huntzone`. The plugin supplies the selection tool if missing. The default is a wooden sword.
2. Hold it in your main hand and right-click blocks at two opposite corners. Include the full vertical range of the hunting area.
3. Stand at the desired safe arrival point, face the intended direction and right-click a block again. This saves **your location and facing** as the destination.
4. All three positions must be in the same world. On success the plugin enables the zone, writes the settings to disk and reloads the sessions. On a world mismatch, start over with `/huntzone`.

## Permission groups and bypass

| Node | Grants |
|---|---|
| `monsterhunt.usercmd.*` | The four player command permissions |
| `monsterhunt.admincmd.*` | Start, stop and zone selection |
| `monsterhunt.noteleportrestrictions` | Bypass the running-hunt and registration checks for `/hunttele`. Defaults to operators. A valid zone, session and command permission are still required. |
| `monsterhunt.*` | Both command groups and the teleport bypass |
