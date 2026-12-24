# WarpCompass

A Paper plugin that turns a compass into a teleport menu. Right-click the compass and pick a destination from a chest menu. Every point can have its own price in items, so teleporting stays part of the game instead of a free shortcut.

> **Paper 26.1 or newer.** The plugin is built for the 26.x versions of Paper.

## Features

- **Compass menu**: right-click the teleport compass to see all points with their description, creator and cost
- **Costs in items**: each point can cost any items, e.g. 2 diamonds. They are taken when you teleport, and given back if another plugin blocks the teleport
- **Earn from your points**: the cost goes to the point's creator, who collects it with `/warpmenu collect`. Build a farm or a trading hall and let others pay to visit. Creators travel to their own points for free
- **Players make their own points**: at their position or at coordinates, with a limit per player
- **Compass for new players**: everyone gets a compass on their first join; anyone can get a new one with a command
- **Bound to its player**: the compass can't be dropped, stored, used for crafting or lost on death, so nobody can farm free compasses. `/warpmenu dismiss` puts it away when you need the slot
- **English and German** texts, chosen by each player's game language and editable in the config

## Requirements

- Paper (or a fork) **26.1 or newer**
- Java **25** (already required by Paper 26.x)

## Installation

1. Download `WarpCompass-<version>.jar` from the [latest release](https://github.com/newtox/warpcompass/releases/latest)
2. Put it into the `plugins` folder of your server
3. Restart the server. This creates `plugins/WarpCompass/config.yml`

Players who were on the server before get their compass with `/warpmenu compass`.

## Creating a point

Stand where players should arrive and run:

```
/warpmenu set Mobfarm diamond 2
/warpmenu describe Mobfarm Cosmic's mob farm
/warpmenu icon Mobfarm creeper_head
```

Names are one word; write spaces as underscores, e.g. `Villager_Trade`. The menu shows them as spaces.

The cost comes after the name, as pairs of item and amount, e.g. `diamond 2 iron_ingot 5`. Leave it out or write `free` for a free point. `icon` takes any item name; without one it uses the item in your main hand. You don't need to own the item.

Instead of your position you can give coordinates before the cost: `/warpmenu set Mobfarm -2300 64 -1700 diamond 2`. The point is then placed in the world you are in.

## Configuration

`plugins/WarpCompass/config.yml`

| Option | Default | Description |
|---|---|---|
| `give-on-first-join` | `true` | Give new players a teleport compass on their first join |
| `command-opens-menu` | `false` | Let `/warpmenu` without arguments open the menu. If `false`, only the compass opens it; players with `warpcompass.admin` can always use the command |
| `disabled-worlds` | `[]` | Worlds where the compass and the menu don't work and no points can be created, e.g. `[world_nether, world_the_end]` |
| `pay-creator` | `true` | Give the cost of a teleport to the point's creator. If `false`, the cost just disappears. Single points can be switched off with `/warpmenu payout <name> off` |
| `max-points-per-player` | `3` | How many points one player may create. A permission like `warpcompass.limit.10` raises it; players with `warpcompass.admin` have no limit |

### Texts

All texts come in English and German and are picked by the player's game language. Players with another language, and the console, get English. They use the [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format.

The plugin writes its texts to `plugins/WarpCompass/messages-default.yml` on every start. Don't edit that file. To change a text, copy just that line, with its language, into `plugins/WarpCompass/messages.yml`:

```yaml
de:
  no-points: "<gray>Hier gibt's noch nichts."
```

Then run `/warpmenu reload`. Texts you didn't copy keep updating with the plugin. To add a language, copy the whole `en` block into `messages.yml` and rename it, e.g. to `fr`.

The points are saved in `plugins/WarpCompass/warps.yml`, the uncollected payments in `tills.yml`. After changing the config, run `/warpmenu reload`; no restart is needed.

## Commands and permissions

| Command | Permission | Description |
|---|---|---|
| `/warpmenu` | `warpcompass.use` (everyone) | Opens the menu, if `command-opens-menu` is on or you have `warpcompass.admin` |
| `/warpmenu compass` | `warpcompass.use` (everyone) | Gives you a teleport compass, if you have none |
| `/warpmenu dismiss` | `warpcompass.use` (everyone) | Removes your teleport compass to free the slot. Get it back with `/warpmenu compass` |
| `/warpmenu collect` | `warpcompass.use` (everyone) | Gives you what other players paid for your points. What doesn't fit into your inventory stays in your till |
| `/warpmenu set <name> [x y z] [free \| <item> <amount> ...]` | `warpcompass.create` (everyone) | Creates a point, or moves one of your own. Without a cost a new point is free and a moved one keeps its cost |
| `/warpmenu rename <name> <new name>` | creator or `warpcompass.admin` | Renames a point. Creator, place, cost, icon and description stay the same |
| `/warpmenu cost <name> <item> <amount>` | creator or `warpcompass.admin` | Sets how many of one item a point costs. `0` removes that item from the cost |
| `/warpmenu cost <name> free` | creator or `warpcompass.admin` | Makes a point free |
| `/warpmenu icon <name> [item]` | creator or `warpcompass.admin` | Sets the icon to any item, e.g. `creeper_head`. Without an item it uses the one in your main hand |
| `/warpmenu describe <name> <text>` | creator or `warpcompass.admin` | Sets the description shown in the menu |
| `/warpmenu payout <name> on\|off` | creator or `warpcompass.admin` | Whether the cost of a point goes to its creator (`on`) or just disappears (`off`), e.g. for server points |
| `/warpmenu delete <name>` | creator or `warpcompass.admin` | Deletes a point. Payments in the creator's till are kept |
| `/warpmenu reload` | `warpcompass.admin` | Reloads the config and texts |
| `/warpmenu help [points\|commands\|admin]` | everyone (`admin`: `warpcompass.admin`) | In-game guide with clickable links: how to use the compass, how to create points, all commands, and for admins the config and setup tips |

`/wm` is a short alias. `warpcompass.admin` is given to operators by default and allows changing every point.

| Permission | Default | Description |
|---|---|---|
| `warpcompass.use` | everyone | Use the compass and the menu, get and put away the compass |
| `warpcompass.create` | everyone | Create points and change your own |
| `warpcompass.limit.<number>` | nobody | Allows that many points instead of `max-points-per-player`. The highest one counts |
| `warpcompass.admin` | op | Change and delete every point, no point limit, open the menu with the command, `/warpmenu reload` |

Only plain items count as payment, so a renamed or enchanted item is never used up by accident.

## Setup tips

**Teleporting out of the Nether or the End.** If players should walk back from there, add the worlds to `disabled-worlds`. They then get a message instead of the menu, and can't create points there either. With LuckPerms you can do the same per world (`/lp group default permission set warpcompass.use false world=world_nether`), but players get no message then.

**WorldEdit.** WorldEdit uses the compass as its navigation wand: left-click jumps, right-click goes through walls. This only affects players with WorldEdit permissions, but for them the teleport compass does both. Set `navigation-wand.item` in `plugins/WorldEdit/config.yml` to an item nobody uses, e.g. `minecraft:structure_void`, and run `/worldedit reload`. Players who already used WorldEdit keep the old binding in their session: they hold the compass once and run `/tool none`.

**EssentialsX warps.** Essentials has its own warps (`/warp`, `/warps`). If you use WarpCompass instead, take away `essentials.warp` and `essentials.warp.list` so players don't see two warp systems.

**More points for some players.** Give a group a permission like `warpcompass.limit.10`, e.g. `/lp group vip permission set warpcompass.limit.10 true`.

## Development

```bash
./gradlew build
```

The plugin lands in `build/libs/WarpCompass-<version>.jar`. You need a JDK 25; Gradle downloads everything else.

### Releasing a new version

1. Bump `version` in `build.gradle.kts` and commit
2. Tag and push:

```bash
git tag v1.1.1
git push origin v1.1.1
```

GitHub Actions builds the plugin and publishes the release with generated notes.

To try a build without releasing, start the *Release* workflow manually under *Actions → Release → Run workflow*. The jar is then attached to the workflow run as an artifact.

### Project structure

```
src/main/
├── java/de/newtox/warpcompass/
│   ├── WarpCompass.java   plugin entry, compass, commands, teleporting
│   ├── CompassGuard.java  keeps the compass bound to its player
│   ├── WarpMenu.java      the chest menu
│   ├── WarpStore.java     loads and saves the points
│   ├── TillStore.java     keeps the payments until creators collect them
│   ├── Warp.java          one teleport point
│   └── Messages.java      texts per game language
└── resources/
    ├── plugin.yml
    ├── config.yml
    └── messages.yml
```

## Contributing

Bug reports and ideas are welcome as issues. If you want to change something yourself:

1. Fork the repository
2. Create a branch: `git checkout -b feature/your-feature`
3. Commit your changes: `git commit -m 'Add your feature'`
4. Push the branch: `git push origin feature/your-feature`
5. Open a pull request

How to build it locally is described under [Development](#development). For bigger changes, please open an issue first so we can talk about it.

## License

This project is licensed under the **Creative Commons Attribution-NonCommercial-ShareAlike (CC BY-NC-SA)** License.

- **License**: [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/)

By contributing, you agree that your contributions will be licensed under the same license.

## Contact

Have questions or found a bug?
- Open an issue on GitHub
- Or reach out to me at [justin.lys26@gmail.com](mailto:justin.lys26@gmail.com)
