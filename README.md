# WHIMC ScienceTools

ScienceTools is a Minecraft server plugin that lets participants explore simulated worlds with a **Tricorder**. Measure the air inside a lunar habitat, check gravity on another planet, or compare your last five readings without scrolling through chat.

*ScienceTools is an unofficial WHIMC project. Mojang and Microsoft do not endorse it and have no affiliation with it.*

[Tools and commands](#tools-and-commands) · [Install or upgrade](#install-or-upgrade) · [Staff commands](#staff-commands) · [Configuration guide](docs/configuration.md) · [Sample config](src/main/resources/config.yml)

## Use the Tricorder

### 1. Choose a tool

Select the **Tricorder** in hotbar slot 9 and **right-click**. By default it looks like a glowing Observer. Hover over an icon to see what it measures. Look for the ladder in the top row to check your altitude.

![Science Tools menu with a history book at the top left and 15 tool icons. Hovering over the ladder shows Altitude in meters and the click controls.](docs/tricorder-menu.png)

### 2. Take a reading

**Left-click** the icon to measure at your location. To change units first, **Shift-click** a tool that offers conversions. For example, select feet on the ladder, then left-click. On the sample Mars world at Y = 130, the result is **32.8 feet** (10 meters).

![An altitude reading of 32.8 feet above a Martian landscape, with the glowing Tricorder selected in hotbar slot 9.](docs/altitude-reading.png)

By default, the result appears on screen and errors appear in chat. Wait five seconds before using the same tool again. You can use a different tool right away.

### 3. Compare your last five readings

Hover over the **book in the top-left corner** for a quick list. Left-click the book or run `/sciencetools history` to open your private history. The newest reading is on the left. Hover over an icon for the full result, original unit, world, coordinates and server time. Click the arrow to return to the tools.

![Five readings in order from newest to oldest. The piston shows air pressure at 100% of Earth's pressure, with the world, coordinates and time below.](docs/reading-history.png)

**Try it on Mars.** Set Altitude to meters and take a reading. Climb five blocks, wait for the tool to be ready and measure again. Open the book and compare the two ladders. How does the change in altitude compare with the change in your Y coordinate?

- Icons, commands and aliases all save to the same list. Repeated measurements count separately. The sixth reading replaces the oldest.
- Changing units, viewing history and unsuccessful attempts leave the list unchanged. Opening history never advances a quest or logs another measurement.
- Readings survive world changes, reconnects and `/sciencetools reload`. Restarting the server or unloading the plugin clears them. [MySQL logging](docs/configuration.md#mysql) keeps a separate server record.

*These rendered previews use the tested ScienceTools 3.5.0 layouts and illustrative scenery and locations. The textures and font come from Mojang’s Minecraft Java Edition 26.3 client and remain subject to the [Minecraft EULA](https://www.minecraft.net/en-us/eula) and [Usage Guidelines](https://www.minecraft.net/en-us/usage-guidelines). Your server’s settings and resource pack can change what you see.*

## Tools and commands

Type `/sciencetools` for help. Use a command below or `/sciencetools measure <tool>` to measure directly. For example, `/atmosphere`, `/oxygen` and `/o2` all check the gases around you. ScienceTools recognizes close spellings and offers clickable suggestions when several tools match.

| Icon | Command | What it measures |
| --- | --- | --- |
| Wind charge | `/airflow` | Wind speed |
| Ladder | `/altitude` | Height above the world’s reference level |
| Glass | `/atmosphere` | Gases in the air |
| Anvil | `/gravity` | Gravitational pull |
| Sponge | `/humidity` | Moisture in the air |
| Compass | `/magnetic_field` | Magnetic field |
| Piston | `/pressure` | Air pressure |
| Glowstone | `/radiation` | Yearly radiation exposure |
| Ender pearl | `/radius` | Mean planetary radius |
| Clock | `/rotational_period` | Time for one rotation |
| Magma block | `/tectonic` | Tectonic activity |
| Blaze powder | `/temperature` | Local temperature |
| Prismarine | `/tides` | Tidal variation |
| Lever | `/tilt` | Axial tilt |
| Sunflower | `/year` | Time to orbit the star |
| Nether star | `/cosmicrays` | Cosmic ray exposure |
| Cartography table | `/scale` | Distance represented by one block |

The [sample configuration](src/main/resources/config.yml) hides Cosmic Rays and Scale everywhere. LunarCrater shows six tools. On RocketLaunch, all tool icons are hidden and the history book remains available. Hidden tools still work by command unless [disabled in that world](docs/configuration.md#tool-visibility). The history command also works when the Tricorder is off.

For more classroom examples, see the [WHIMC science tools reference](https://docs.google.com/document/d/1oX_dHe5SZlKkCxq8a6GdmYuBZfBZeIqgQFrVwMwR3E8/edit?usp=sharing).

## Install or upgrade

ScienceTools **3.5.0** was tested on Paper 26.3 with Java 25. To build from the repository root, use JDK 25 and Maven 3.9 or newer.

```sh
mvn clean verify checkstyle:check
```

1. Stop the server. Back up any existing `plugins/WHIMC-ScienceTools/config.yml`.
2. Copy `target/WHIMC-ScienceTools-3.5.0.jar` into `plugins/`. Keep only one ScienceTools version there. If you use the [Science Tool Objective](docs/configuration.md#validation-and-quests), also replace the copy in `plugins/Quests/modules/` with the same JAR.
3. Start the server. ScienceTools creates the config file on first run and keeps existing settings on upgrade. Edit the file to match your world names, then run `/sciencetools reload`.
4. Join as a participant, take a reading and open the book. Check the tooltips at the GUI scale participants will use. History shows the full text of readings too long to fit on screen.

### Upgrading from 3.4.3

History works with your existing config. Review these two settings if you customized your worlds.

- Move older `gui.lore.hidden` lists to `gui.hidden` when editing visibility. The plugin reads the old location only when the new one is absent.
- To use the updated LunarCrater atmosphere example, remove `LunarCrater` from `tools.ATMOSPHERE.disabled-worlds`. Set `tools.ATMOSPHERE.worlds.LunarCrater.global-measurement` to `No detectable atmosphere` and keep your indoor region values.

### Optional integrations

- [WorldGuard](https://worldguard.enginehub.org/) with WorldEdit or compatible FastAsyncWorldEdit enables [region-specific readings](docs/configuration.md#tools-and-regions). Without it, tools use world and default values.
- [Quests](https://github.com/PikaMug/Quests) can count measurements for objectives. [Validation](docs/configuration.md#validation-and-quests) can also run commands when participants submit answers.
- Multiverse-Core can load additional worlds before ScienceTools starts.
- [MySQL](docs/configuration.md#mysql) can record successful readings across restarts. Logging is off by default.

See [pom.xml](pom.xml) for dependency versions. The JAR bundles Nashorn and ASM to evaluate expressions. It targets Java 11 bytecode. The Minecraft server and installed plugins determine the required Java runtime.

## Staff commands

Participants have `sciencetools.user` by default. An explicit denial blocks the Tricorder menu, history, measurement commands and aliases. The commands below require `sciencetools.admin`, which defaults to operators. Give it only to trusted staff because it includes JavaScript execution.

| Command | Effect |
| --- | --- |
| `/tricorder on` | Give everyone a Tricorder locked in slot 9. It cannot be moved or dropped and returns after respawn. |
| `/tricorder unlock` | Give everyone a Tricorder they can move or drop. |
| `/tricorder off` | Remove Tricorders and stop giving them on join. |
| `/sciencetools hide <tool> [world\|all]` | Hide an icon in one world or everywhere. Omit the world to use your current one. |
| `/sciencetools show <tool> [world\|all]` | Remove a tool from the specified hidden list. |
| `/sciencetools validate <tool> <player> [world x y z]` | Ask for a numeric reading at the player’s location or specified coordinates. The check uses a fresh value in the main unit. |
| `/sciencetools reload` | Apply edits to the config file. |
| `/sciencetools js <expression>` | Evaluate an expression. Omit the expression to list functions and placeholders. |

The three `/tricorder` commands save the global mode. Add an online player’s name, as in `/tricorder unlock Alex`, for a temporary override. The hide and show commands also save their changes.

See the [configuration guide](docs/configuration.md) for menu settings, custom tools, formulas, unit conversions, validation and logging.
