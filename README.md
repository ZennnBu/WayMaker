# WayMaker

A Paper plugin for creating customizable paths with a selection wand, particle preview, GUI controls and undo.

## Requirements
- Paper 1.21.11
- Java 25

## Commands
| Command | Description | Permission |
|---|---|---|
| `/waymaker` | Open the path editor | `waymaker.use` |
| `/waymaker wand` | Get the selection wand | `waymaker.use` |
| `/waymaker undo` | Undo your last path | `waymaker.undo` |
| `/waymaker reload` | Reload configuration | `waymaker.reload` |
| `/waymaker help` | Show commands | — |

## Wand controls
- Left-click a block to select Position 1.
- Right-click a block to select Position 2.
- Open `/waymaker`, preview the route, choose a material and build.

## Permissions
- `waymaker.use`
- `waymaker.build`
- `waymaker.undo`
- `waymaker.reload`
- `waymaker.admin` (grants all WayMaker permissions)

Player permissions are disabled by default. `waymaker.admin` defaults to operators.

## Build
Run `gradle clean build`. The plugin JAR is created in `build/libs/`.
GitHub Actions builds the plugin on every push and pull request to `main`.
