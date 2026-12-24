# Configuring ScienceTools 3.5.0

[Back to the README](../README.md) · [Full sample configuration](../src/main/resources/config.yml)

Edit `plugins/WHIMC-ScienceTools/config.yml` on the server. Merge each example into the corresponding section so each top-level key appears only once. Save the file, run `/sciencetools reload` and check the console for warnings. Test a reading in the world where participants will use it.

## Permissions

| Permission | Default | Access |
| --- | --- | --- |
| `sciencetools.user` | Everyone | Open the Tricorder, measure by icon or command, and view personal history |
| `sciencetools.admin` | Operators | Give or remove Tricorders, hide or show icons, reload settings, validate answers and run JavaScript |

An explicit denial of `sciencetools.user` also blocks direct tool commands and aliases. Reserve the admin permission for trusted staff who can run expressions on the server.

## Tricorder

All keys below belong under `gui`. The values shown are from the bundled configuration.

| Key | Sample value | Effect |
| --- | --- | --- |
| `enabled` | `true` | Opens the tools menu on right-click. Setting this to `false` leaves `/sciencetools history` available. |
| `trigger-item` | `OBSERVER` | Material of the handheld item. An invalid material falls back to an Observer. |
| `item-name` | `Tricorder` | Required display name of the handheld item. A plain Observer does nothing. |
| `tricorder-mode` | `locked` | `locked` reserves hotbar slot 9. `unlocked` gives a movable item. `"off"` removes the item. |
| `locked-item` | `false` | Legacy fallback when the mode is missing. `true` selects locked mode and `false` selects off. |
| `measure-cooldown-seconds` | `5` | Wait per player and tool, shared by icons and commands. Set to `0` to remove the wait. |
| `show-on-screen` | `true` | Shows the tool name above the reading and unit. |
| `show-in-chat` | `false` | Prints successful readings and available conversions in chat. Errors still appear in chat. |
| `title` | `Science Tools` | Name of the tools menu. |
| `items` | `ALTITUDE: LADDER` | Maps tool keys to item materials. Invalid choices fall back to the built-in icon or stone for an unknown tool. |
| `lore` | `ALTITUDE: How high up you are` | Sets the first line of the icon’s hover text. |
| `hidden` | [Example below](#tool-visibility) | Lists tool keys to omit globally or in individual worlds. |

The menu places three tools per row in alphabetical order by tool key. When more than 18 tools are visible, arrows let participants change pages. The history book stays in the top-left corner on every page, even in worlds where all tools are hidden.

Use `/tricorder on`, `/tricorder unlock` or `/tricorder off` to save the global mode and apply it to online players. Add an online player’s name to set a temporary override. It expires when the player leaves or an operator sets a global mode.

## Tool visibility

To simplify a menu, hide icons. To prevent measurements in a world, use the tool’s `disabled-worlds` list. A hidden tool remains available by command. A disabled tool can still have an icon, but attempts to use it return the disabled message.

```yaml
gui:
  hidden:
    all: [SCALE, COSMICRAYS]
    Hub: [ALTITUDE]
```

In this example, the Hub hides three icons. The other worlds hide two. Run `/sciencetools show ALTITUDE Hub` to restore Altitude in the Hub or `/sciencetools hide YEAR all` to hide Year everywhere. Both commands save the change. A tool hidden in two lists must be removed from both to appear in that world.

In older configurations, the plugin also reads `gui.lore.hidden` if `gui.hidden` is absent. When migrating, move the lists together and align `hidden` with `lore` under `gui`.

## Tools and regions

Each entry under `tools` needs a unique key and a `default-measurement`. Use keys and aliases without spaces. The key provides the command name and serves as the label when `display-name` is absent. Aim for a label of about 24 characters so the title fits.

ScienceTools evaluates the default to choose a tool type. An expression that returns a number makes a numeric tool. Other defaults produce text readings. Use the same type for the tool’s world and region values.

```yaml
tools:
  ATMOSPHERE:
    display-name: atmospheric composition
    aliases: [oxygen, o2]
    default-measurement: "78% nitrogen, 21% oxygen, 0.9% argon, 0.04% carbon dioxide"
    worlds:
      LunarCrater:
        global-measurement: "No detectable atmosphere"
        regions:
          biodome: "78% nitrogen, 21% oxygen, 0.9% argon, 0.04% carbon dioxide"
  ALTITUDE:
    display-name: altitude
    aliases: [height]
    default-measurement: "{Y} - 62"
    unit: meters
    precision: 0
    conversions: [feet]
    disabled-worlds: [Hub]
    worlds:
      Mars:
        global-measurement: "{Y} - 120"
```

For a normal measurement, the plugin first checks `disabled-worlds`. If allowed, it uses the highest-priority matching WorldGuard region with a configured value, then the world’s `global-measurement`, then the tool’s default. Match the world name and region ID exactly.

With this example, `/o2` reports the gas mixture inside the LunarCrater biodome and no detectable atmosphere outside. Leave LunarCrater out of `disabled-worlds` so both readings work. Without WorldGuard and a compatible WorldEdit installation, the plugin skips region lookup.

## Expressions and units

The numeric example above uses this conversion. At Y = 130 on Mars, the main reading is 10 meters. Shift-clicking Altitude to select feet gives 32.8 feet at the same location.

```yaml
conversions:
  feet:
    expression: "{VAL} * 3.28084"
    unit: " feet"
    precision: 1
```

Match the conversion name in the tool’s `conversions` list. Each conversion starts from the unrounded main value. A tool defaults to two decimal places and a conversion defaults to three. Set `precision` independently for each. Changing units leaves previous readings intact.

| Expression | Meaning |
| --- | --- |
| `{X}`, `{Y}`, `{Z}` | Coordinates of the measurement |
| `{TIME_TICKS}` | Current world time in ticks |
| `{NIGHT}` | 1 at or after tick 13000 in the world’s day, otherwise 0 |
| `{WEATHER}` | 1 during a storm or thunder, otherwise 0 |
| `{ALTITUDE}` | Another numeric tool’s main value at this location. Substitute its exact tool key and avoid circular references. |
| `{VAL}` | Main value passed to a conversion |
| `rand(a, b)` | Random decimal from a up to, but excluding, b |
| `randInt(a, b)` | Random integer including both endpoints |
| `min(a, b)`, `max(a, b)` | Smaller or larger value |

Operators can try `/sciencetools js max(0, {Y} - 62)` in game. Running `/sciencetools js` without an expression lists available functions and placeholders.

## Messages

Define the global templates under `messages`. Individual tools can override any of them under `tools.<key>.messages`. The other templates continue to use the global settings.

```yaml
messages:
  measure-format: "{MEASUREMENT}"
  numeric-measure-format: "The measured {TOOL} is {MEASUREMENT}{UNIT}"
  disabled-in-world: "We don't know how to measure that here"
tools:
  ALTITUDE:
    messages:
      numeric-measure-format: "The measured {TOOL} is {MEASUREMENT} {UNIT}"
      disabled-in-world: "There is no reference surface here."
```

In measurement chat, `{TOOL}` is the display name, `{MEASUREMENT}` is the text or formatted numeric result and `{UNIT}` is the selected unit. Successful messages require `gui.show-in-chat: true`. Both display settings can be off and history will still record successful readings.

## Validation and Quests

Use `/sciencetools validate ALTITUDE Alex` to prompt an online player at their location. Use `/sciencetools validate ALTITUDE Alex Mars 40 130 37` to check a specific location in a loaded world.

**Validation calculates a fresh numeric value in the main unit.** It does not read history. In the Mars example, Alex should enter `10` for meters even if the Tricorder showed `32.8` feet. Allow for rounding and any random variation in the formula. The absolute difference must be strictly less than `tolerance`. With a tolerance of 1 and an expected value of 10, 9.5 passes and 9 fails.

```yaml
validation:
  tolerance: 1
  timeout: 30
  messages:
    prompt:
      all: ["Enter the {TOOL} reading in {UNIT}."]
    timeout:
      all: ["Time is up. Try again."]
    no-number:
      all: ["Please try again with a number."]
    found-number:
      all: []
    success:
      all: ["Accepted {VAL} {UNIT}."]
    failure:
      all: ["Check your location and units, then try again."]
  commands:
    success:
      PRESSURE:
        - "questadmin nextstage {PLAYER} Feeling the Pressure"
```

The prompt consumes the player’s next chat message and checks the first number it finds. A response ends the attempt, even if it contains no number. `timeout` is in seconds. Under both `messages` and `commands`, each event runs the `all` list first and the tool’s list second. Use `{TOOL}` for the display name, `{VAL}` for the submitted number and `{UNIT}` for the main unit. Console commands also accept `{PLAYER}`. Omit the leading slash.

The sample success command requires Quests and a matching quest name. Replace it with your own command or set the list to `[]`. To count successful measurements directly, install the matching ScienceTools JAR in `plugins/Quests/modules/` as well as `plugins/`. Choose **Science Tool Objective** in Quests and enter a tool key such as `PRESSURE` and the required count. Opening history never increments the count.

## MySQL

Personal history works with `mysql.enabled: false`, the default. Each participant keeps up to five readings in memory across reconnects and configuration reloads. Restarting the server or unloading the plugin clears that list. Enabling MySQL keeps a separate server log and does not repopulate the menu after restart.

```yaml
mysql:
  enabled: true
  host: localhost
  port: 3306
  database: minecraft
  username: science_logger
  password: "replace-on-the-server"
```

Use an existing database and enter the connection details in the server’s local file. Keep credentials out of source control. The plugin creates `whimc_sciencetools` on first setup. Each successful reading records a row ID, timestamp in milliseconds, player UUID and username, world, X/Y/Z coordinates, tool key and displayed reading. Opening history adds no rows. Check the console for `MySQL connection established!` before collecting data.
