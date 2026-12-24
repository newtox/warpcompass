# WarpCompass

A Paper plugin that turns a compass into a teleport menu. Right-click the compass and pick a destination from a chest menu. Every point can have its own price in items, so teleporting stays part of the game instead of a free shortcut.

> **Paper 26.1 or newer.** The plugin is built for the 26.x versions of Paper.

## Features

- **Compass menu**: right-click the teleport compass to see all points with their description, creator and cost
- **Costs in items**: each point can cost any items, e.g. 2 diamonds. They are taken when you teleport, and given back if another plugin blocks the teleport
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
/warpmenu icon Mobfarm
```

The cost comes after the name, as pairs of item and amount, e.g. `diamond 2 iron_ingot 5`. Leave it out or write `free` for a free point. `icon` uses the item in your main hand.

Instead of your position you can give coordinates before the cost: `/warpmenu set Mobfarm -2300 64 -1700 diamond 2`. The point is then placed in the world you are in.

## Configuration

`plugins/WarpCompass/config.yml`

| Option | Default | Description |
|---|---|---|
| `give-on-first-join` | `true` | Give new players a teleport compass on their first join |
| `max-points-per-player` | `3` | How many points one player may create. Players with `warpcompass.admin` have no limit |
| `messages.<language>.<key>` | see config | All texts, in [MiniMessage](https://docs.advntr.dev/minimessage/format.html) format |

Texts are picked by the player's game language (`en`, `de`, …). Players with a language that isn't listed, and the console, get `en`. To add a language, copy the `en` block, name it after the language code (e.g. `fr`) and translate it.

The points are saved in `plugins/WarpCompass/warps.yml`.

## Commands and permissions

| Command | Permission | Description |
|---|---|---|
| `/warpmenu` | `warpcompass.use` (everyone) | Opens the menu |
| `/warpmenu compass` | `warpcompass.use` (everyone) | Gives you a teleport compass, if you have none |
| `/warpmenu dismiss` | `warpcompass.use` (everyone) | Removes your teleport compass to free the slot. Get it back with `/warpmenu compass` |
| `/warpmenu set <name> [x y z] [free \| <item> <amount> ...]` | `warpcompass.create` (everyone) | Creates a point, or moves one of your own. Without a cost a new point is free and a moved one keeps its cost |
| `/warpmenu cost <name> <item> <amount>` | creator or `warpcompass.admin` | Sets how many of one item a point costs. `0` removes that item from the cost |
| `/warpmenu cost <name> free` | creator or `warpcompass.admin` | Makes a point free |
| `/warpmenu icon <name>` | creator or `warpcompass.admin` | Uses the item in your main hand as the icon |
| `/warpmenu describe <name> <text>` | creator or `warpcompass.admin` | Sets the description shown in the menu |
| `/warpmenu delete <name>` | creator or `warpcompass.admin` | Deletes a point |

`/wm` is a short alias. `warpcompass.admin` is given to operators by default and allows changing every point.

Only plain items count as payment, so a renamed or enchanted item is never used up by accident.

## Development

```bash
./gradlew build
```

The plugin lands in `build/libs/WarpCompass-<version>.jar`. You need a JDK 25; Gradle downloads everything else.

### Releasing a new version

1. Bump `version` in `build.gradle.kts` and commit
2. Tag and push:

```bash
git tag v1.0.1
git push origin v1.0.1
```

GitHub Actions builds the plugin and publishes the release with generated notes.

To try a build without releasing, start the *Release* workflow manually under *Actions → Release → Run workflow*. The jar is then attached to the workflow run as an artifact.

### Project structure

```
src/main/
├── java/de/newtox/warpcompass/
│   ├── WarpCompass.java   plugin entry, compass, commands, teleporting
│   ├── WarpMenu.java      the chest menu
│   ├── WarpStore.java     loads and saves the points
│   ├── Warp.java          one teleport point
│   └── Messages.java      texts per game language
└── resources/
    ├── plugin.yml
    └── config.yml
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
