# Atlas Menu

**English** · [Türkçe](README.tr.md)

A client-side UI mod for Minecraft **26.3** (Fabric): it redesigns the title screen, menus, inventory and HUD.

![Main menu](docs/ekran/main-menu.jpg)

## Features

- New title screen, pause menu, settings, world list and server list
- Redesigned inventory, chests, recipe book and creative inventory
- Themes and colour profiles, HUD settings, zoom, compass and saved places
- Chest search and sorting, faster item moving with the mouse
- English and Turkish

## Screenshots

### HUD settings
![HUD settings](docs/ekran/hud-settings.jpg)

### Theme and colours
![Theme and colours](docs/ekran/theme.jpg)

### Colour profiles

| | |
|---|---|
| **Ocean**<br>![Ocean](docs/ekran/color-ocean.jpg) | **Forest**<br>![Forest](docs/ekran/color-forest.jpg) |
| **Crimson**<br>![Crimson](docs/ekran/color-crimson.jpg) | **Sunset**<br>![Sunset](docs/ekran/color-sunset.jpg) |
| **Rose**<br>![Rose](docs/ekran/color-rose.jpg) | **Rainbow**<br>![Rainbow](docs/ekran/color-rainbow.jpg) |

### Chest: search, sort, dump
![Chest: search, sort, dump](docs/ekran/chest.jpg)

### Language screen
![Language screen](docs/ekran/language.jpg)

### Saved places
![Saved places](docs/ekran/places.jpg)

### Settings
![Settings](docs/ekran/settings.jpg)

### Sound options
![Sound options](docs/ekran/sound.jpg)

### Worlds
![Worlds](docs/ekran/worlds.jpg)

### Servers
![Servers](docs/ekran/servers.jpg)

### HUD
![HUD](docs/ekran/hud.jpg)

### Pause menu
![Pause menu](docs/ekran/pause.jpg)

### Inventory
![Inventory](docs/ekran/inventory.jpg)

### Creative inventory
![Creative inventory](docs/ekran/creative.jpg)

## Installation

Needs Fabric Loader 0.20 or newer and Java 25. Download `atlas-menu-1.0.3.jar` from the
[releases](https://github.com/ardatz/atlas-menu/releases/latest) and put it into your `mods/` folder.

## Building

```sh
./gradlew build
```

The jar is written to `build/libs/`.

## Licence

[GPL-3.0-only](LICENSE). The Adwaita Sans font is distributed under its own licence:
[licence text](src/main/resources/assets/atlasmenu/font/adwaita_sans_license.txt).

On start the mod asks GitHub for the newest release and offers it on the main menu; nothing is downloaded unless you press Update. `-Datlas.update=false` turns this off.
