<p align="center"><img src="./images/icon.png" alt="Flashback UI Studio logo" width="200"></p>

<h1 align="center">Flashback UI Studio</h1>

Flashback UI Studio is a client-side Fabric mod that lets you redesign the
[Flashback](https://modrinth.com/mod/flashback) editor with a live theme editor,
reusable templates, and immediate in-game previews. Edit colors, spacing,
timeline elements, transport controls, side icons, and more without restarting
Minecraft.

<p align="center">
  <img src="./images/themed-editor.png" alt="A customized Flashback editor made with Flashback UI Studio">
  <br><sub>A customized Flashback editing workspace</sub>
</p>

<table>
  <tr>
    <td width="50%"><img src="./images/comparison.png" alt="Comparison between the default Flashback interface and a customized interface made with Flashback UI Studio"></td>
    <td width="50%"><img src="./images/ui-studio.png" alt="The Flashback UI Studio live theme editor"></td>
  </tr>
  <tr>
    <td align="center"><sub>Default Flashback UI and a customized UI made with Flashback UI Studio</sub></td>
    <td align="center"><sub>Code editor, live preview, and template library</sub></td>
  </tr>
</table>

<h1>Features</h1>

- Live theme-code editing with an instant preview of the real Flashback UI.
- Built-in templates, with **Pro Editor** selected on the first launch.
- Customizable editor chrome, panels, timeline, viewport, toolbar, status bar,
  side icons, and transport controls.
- Resizable workspace panels and a fullscreen preview.
- Japanese and English text input without corrupting saved template names.
- Atomic theme and template saves, with recovery backups for the last valid
  theme.
- `Ctrl+S` to save and `Esc` to close the studio.

<h1>Opening the Studio</h1>

Open Flashback's replay list and press **UI Studio**. If
[Mod Menu](https://modrinth.com/mod/modmenu) is installed, the same screen can
also be opened from this mod's configuration button.

The workspace is split into three areas:

- **Theme code** on the left.
- **Live preview** on the upper right.
- **Templates** on the lower right.

Drag either splitter to resize the panels. The layout is saved and restored the
next time the studio is opened.

<h1>Requirements</h1>

- Minecraft **1.21.1**
- Java **21**
- Fabric Loader **0.16.0 or newer**
- [Fabric API](https://modrinth.com/mod/fabric-api)
- [Flashback **0.39.10**](https://modrinth.com/mod/flashback/version/0.39.10)
- [Mod Menu](https://modrinth.com/mod/modmenu) (optional)

Flashback UI Studio is a client-side mod. It is intentionally pinned to
Flashback 0.39.10 because its mixins target Flashback's internal ImGui editor
implementation; other Flashback versions are not considered compatible until
they have been tested explicitly.

<h1>Themes and Templates</h1>

User data is stored under:

```text
config/flashback_ui_studio/
├── theme.fuis
├── templates/
└── backups/
```

On a fresh installation, **Pro Editor** is the default theme. Existing user
themes and templates are not replaced. Saving writes through a temporary file
and then replaces the destination, helping prevent a partial file from breaking
the next launch.

The theme language is organized into named blocks:

| Block | Controls |
| --- | --- |
| `palette` | Shared color variables |
| `style` | ImGui rounding, spacing, borders, padding, and opacity |
| `colors` | ImGui color slots |
| `layout` | Studio window size and panel dimensions |
| `timeline` | Timeline canvas, keyframes, selection, scrollbar, and playhead |
| `viewport` | Viewport background, border, and overlays |
| `toolbar` | Toolbar background, borders, and separators |
| `statusbar` | Status bar background, border, and text |
| `side_icons` | Icon colors and selected/accent states |
| `transport` | Playback controls and button states |

Example:

```text
palette {
  bg = #11131AFF;
  panel = #181B24FF;
  accent = #7C6CFFFF;
  text = #F2F4FFFF;
}

style {
  window_rounding = 7;
  frame_rounding = 5;
  window_padding = 10, 10;
  frame_padding = 8, 5;
}

colors {
  WindowBg = $bg;
  ChildBg = $panel;
  Text = $text;
  ButtonActive = $accent;
}
```

Unknown keys are ignored, malformed values fall back to the previous valid
value, and color values use `#RRGGBB` or `#RRGGBBAA`.

<h1>Building</h1>

Clone the repository, install Java 21, and run:

```bash
./gradlew build
```

On Windows:

```powershell
.\gradlew.bat build
```

The built JAR will be available in `build/libs/`.

<h1>License</h1>

Flashback UI Studio is available under the [MIT License](./LICENSE).
