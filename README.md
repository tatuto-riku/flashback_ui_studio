<p align="center"><img src="./images/icon.png" alt="Flashback UI Studio logo" width="200"></p>

<h1 align="center">Flashback UI Studio for Fabric and NeoForge</h1>

Flashback UI Studio is a client-side add-on for
[Flashback](https://modrinth.com/mod/flashback) on Fabric or on NeoForge through
[Sinytra Connector](https://github.com/Sinytra/Connector). It lets you redesign
the Flashback editor with a live theme editor, reusable templates, and immediate
in-game previews. Edit colors, spacing, timeline elements, transport controls,
side icons, and more without restarting Minecraft.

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

Open Flashback's replay list and press **UI Studio**. The same screen can also
be opened from Flashback UI Studio's configuration button in Mod Menu on Fabric
or the mod list on NeoForge.

The workspace is split into three areas:

- **Theme code** on the left.
- **Live preview** on the upper right.
- **Templates** on the lower right.

Drag either splitter to resize the panels. The layout is saved and restored the
next time the studio is opened.

<h1>Requirements</h1>

Choose the JAR matching your loader. Both builds target Minecraft 1.21.1 and Java 21.

### Fabric

Install Fabric Loader 0.16.0 or newer, Fabric API, [Flashback 0.39.10](https://modrinth.com/mod/flashback/version/nPzvTtsX)
and the `flashback-ui-studio-fabric` JAR. Mod Menu is optional.

### NeoForge

- Minecraft **1.21.1**
- Java **21**
- NeoForge **21.1.169 or newer**
- [Sinytra Connector **2.0.0-beta.17**](https://github.com/Sinytra/Connector/releases)
- [Forgified Fabric API **0.116.15 or newer**](https://github.com/Sinytra/ForgifiedFabricAPI)
- [Flashback **0.39.10**](https://modrinth.com/mod/flashback/version/0.39.10)
- [Flashback NeoForge Fixed **1.0.24 or newer**](https://github.com/tatuto-riku/flashback-neoforge-fixed/releases)

Install Connector and Forgified Fabric API as NeoForge mods, then install the
original Fabric build of Flashback 0.39.10, Flashback NeoForge Fixed, and the
native `flashback-ui-studio-neoforge` JAR alongside them. Connector
transforms Flashback; Flashback NeoForge Fixed and Flashback UI Studio are
loaded directly by NeoForge.

This is an add-on for a Connector installation, not a standalone NeoForge port
of Flashback. It is intentionally pinned to Flashback 0.39.10 because its
mixins target Flashback's internal ImGui editor implementation. Other Flashback
versions are not considered compatible until tested explicitly.

The release build is tested on NeoForge 21.1.262 with Connector
2.0.0-beta.17, Forgified Fabric API 0.116.15+2.3.6, Flashback 0.39.10, and
Flashback NeoForge Fixed 1.0.24.

<h1>Themes and Templates</h1>

User data is stored under:

```text
config/flashback-ui-studio/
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

<h1>Development</h1>

Use the `1.21.1` branch for both loaders. Edit the UI, themes, mixins, assets
and tests in `common/src`. Each loader compiles those files directly.
Fabric initialization, Mod Menu integration and the development harness live
in `fabric/src`. NeoForge initialization and metadata live in `neoforge/src`.
Set `mod_version` once in the root `gradle.properties`.

Install JDK 21. For NeoForge, follow the [mapped Flashback JAR instructions](libs/README.md)
before building. The Fabric build works independently.

From the repository root, run these commands on Windows. On macOS or Linux,
replace `.\gradlew.bat` with `./gradlew`.

```powershell
.\gradlew.bat build             # Both loaders and their tests
.\gradlew.bat :fabric:build     # Fabric only
.\gradlew.bat :neoforge:build   # NeoForge only
.\gradlew.bat test              # Shared tests on both loaders
```

The distributable JARs land in `build/libs/`, with the loader and version in
their filenames. Each loader keeps its own test reports in
`<loader>/build/reports/tests/test/`.

The root wrapper runs NeoGradle with Gradle 8.14.2 and dispatches Fabric Loom
to the Fabric wrapper with Gradle 9.5.0. For IDE indexing, import the two
loader directories as separate Gradle builds using those versions.
Run the Fabric development harness with `.\gradlew.bat :fabric:runHarness`.

<h1>License</h1>

Flashback UI Studio is available under the [MIT License](./LICENSE).
