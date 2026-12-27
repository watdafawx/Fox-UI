# Fox UI

Shared Minecraft 1.21.1 client widgets for NeoForge and Fabric. Requires Java 21.
Fox UI is bundled by each consuming mod. Players install their usual mods without a separate UI download.

## Credits

Applied Energistics 2 by Team AppliedEnergistics inspired the controls and layout. The AE2 Darkmode 1.4 resource pack inspired the dark theme. Fox UI reads active AE2 assets through the resource manager when present. Neither project is required or distributed here.

Adapted from Fox’s Tweaks (MIT) and Shapewright (LGPLv3). See LICENSE and the notices in src/main/resources.

## Build and update

Run `./gradlew bundle` with JDK 21. The local Maven repository under `build/repo` contains the NeoForge JAR in Mojang mappings, the Fabric JAR in intermediary mappings, their POMs and a source ZIP.
Use `./gradlew publishToMavenLocal` for local Maven development.

Bump `version` in gradle.properties for each update. After building, run
`pwsh -NoProfile -File scripts/Sync-FoxUI.ps1 ../foxs-tweaks ../botany-gardens ../shapewright`.
Review the pinned files under each mod’s gradle/fox-ui and build each mod. Keep published versions immutable.
The source archive beside each pin lets a fresh checkout rebuild Fox UI independently.

## Tests

Run `./gradlew check` with JDK 21. It needs no running client.

- `test` runs the headless JUnit tests under `src/test` (contrast maths and theme text contrast).
- `checkApiCompatibility` compares the NeoForge JAR with the latest published release and fails when public or protected API
  was removed or changed, because mods built against an older release run against the newest JAR. It downloads that release,
  writes `build/reports/japicmp/api.txt`, and takes `-PcompatBaseline=1.0.0` to compare with another version.

## Add a mod

Releases publish to a public Maven repository. Add this to your Gradle build and set `fox_ui_version=1.4.0` in gradle.properties.
Older mods run against the newest Fox UI installed, so public API only grows.
Since 1.3.0, `PlainEditBox.setShadowless(true)` draws a plain field without text shadow and without a mixin.
It is off by default because a field that draws itself skips mixins into `EditBox.renderWidget`.

```groovy
repositories {
    maven {
        url = uri("https://raw.githubusercontent.com/watdafawx/Fox-UI/maven/")
        content { includeGroup "io.github.watdafawx" }
    }
}
```

For offline builds, point a Maven repository at `rootProject.file('gradle/fox-ui')` and set `fox_ui_version` in gradle.properties.
Use `jarJar(implementation("io.github.watdafawx:fox-ui-neoforge:${fox_ui_version}"))` on NeoForge and
`include(modImplementation("io.github.watdafawx:fox-ui-fabric:${fox_ui_version}"))` on Fabric.
A separate Mojang-mapped common module uses compileOnly with the NeoForge artifact.
Use `io.github.watdafawx.foxui` from client code only.

Load `GuiKitTheme.load(GuiKitTheme.Mode.AUTO)` once when opening a screen, and refresh after a theme or resource change.
`GuiKitTheme.load(mode, true)` gives the Frosted Glass look (Light Glass or Dark Glass): the same AE2 shapes as the solid theme (outlined
keys with a lit rim and a darker bottom band, sunken fields and slots, the light-blue selection with dark ink) with tinted
see-through surfaces, whose text stays readable over any world. With AE2 installed and its pack light or dark like the glass, the
colours are sampled from that pack's textures; the sprites are not drawn, since a whole sprite takes only one opacity. Fill surfaces with the theme's `*Fill` fields (or `fillFor`) so they frost,
and draw menus that open over other widgets with `drawPopover`.
Since 1.2.0 `KitBackdrop` blurs the world behind a glass screen once per frame: call `beginFrame()` from a mixin at the head of
`GameRenderer.render` and `blur(...)` with the game's `blurEffect` before the screen is drawn, then `dim(...)` as its background.
Since 1.7.0 the blur has a strength: implement `glassBlur()` and `saveGlassBlur(int)` in your `KitPreferences`, which adds a Blur slider (0 = off) to the cog menu,
and pass `KitBackdrop.strength(PREFS)` as the last argument of `blur(...)`. Without them there is no slider.
Since 1.7.0 buttons no longer hover in the selection blue: rest is grey, hover is lighter grey, selected is light blue, `setPrimary(true)` is a darker blue with white
text, disabled is flat and close to the panel. Use `btnSelectedText` / `btnSelectedBg` for a selected button drawn by hand; `btnHover*` is hover only.
Since 1.2.1 the kit has icon-only rails: `KitRail` lays out `KitRailButton` plates (vertical or horizontal) and draws the recessed gutter behind them; every plate is an ordinary kit button (raised key), so each entry reads as a button while idle. Hover presses the plate, the selected one stands as the lit key with a bar on the edge that faces the content, a disabled one is flat, and keyboard focus draws the kit focus ring. `KitRailButton.item(...)` and `.icon(...)` take an item stack or kit icon (any painter works), and `setShowLabel(true)` adds the name beside the icon for a wide rail. Build it with `rail.add(button, along)`, add each button as a widget, and call `rail.render(gg)` from the screen background.
Since 1.1.0 the kit also has `KitSegmentedControl`, `KitNumericStepper`, `KitCollapsibleHeader` and the icons
`UNDO`, `REDO`, `LOCK`, `UNLOCK`, `CHEVRON_DOWN`, `CHEVRON_RIGHT` and `DICE`.
Pass a theme supplier to widgets. The display cog menu (`KitDisplayMenu`), popovers, per-screen GUI scale and their translations come
from the library. The mod only says where its choices are stored and routes its loader's events or mixins into them; see
[docs/popovers.md](docs/popovers.md).

## Widget gallery

`./gradlew runGallery` (JDK 21) starts a dev client that opens every widget, state and popover from the title screen, on three pages, and a
fourth page that composes them into a whole screen. The cog switches Light / Dark, Frosted Glass and this screen's GUI scale. `-PgalleryPage=1` to `3`
picks the first page. `-PgalleryShots` instead photographs every page in Frosted Glass, by day and in a dark cave, with and
without blur, into `run/gallery/screenshots`, and exits. It lives in `src/gallery` as its own source set and dev mod, with Fabric API as a gallery-only dependency, and is in
no published jar or source bundle. It starts muted, with its own run directory `run/gallery`.

It needs a desktop, so on FOX run it on rig:
`pwsh X:\Dev\tools\run-on-rig.ps1 -Project <this checkout> -Command 'gradlew.bat runGallery'`, then the same command with `-Stop`.

AE2 theme checks run through Fox’s Tweaks with `build.bat runKitAe2Shot` on rig; the gallery has no AE2, so it shows the procedural skins (`-PgalleryShots` can use its textures as resource packs, see `GalleryShots`).

## Artwork

The toolbar uses `scripts/icons/kit_controls.svg`. Export it at 480 by 48 pixels to
`src/main/resources/assets/fox_ui/textures/gui/kit_controls.png`. Keep the original monochrome sheet for the other icons.

## Layouts

Since 1.5.0, `io.github.watdafawx.foxui.layout` lays out a screen: add `new LayoutView(this, root)` with
`addRenderableWidget` on an ordinary `Screen`.

- `Box.row` / `Box.column` / `Box.wrap`, with `gap`, `padding`, `align` and child `margins`.
- `Size.fixed`, `Size.fill(percent)`, `Size.content()` and `Size.expand(weight)` per axis.
- `Scroll` over one child. It keeps its position when the child is refilled.
- `Text` wraps and takes its colour from a supplier; `Widget` hosts any vanilla or kit widget.
- Subclass `Node`, or use `surface`, `onClick`, `onHover` and `tooltip`, for hand-drawn elements.

Override `Screen.renderBackground` to do nothing when the root surface draws the backdrop.

`ResizableBox` is a centred column the player resizes by dragging its edges or corner (right-click an edge to go back). Give it a
`content((box, width, height) -> ...)` filler, which runs again whenever the size changes, and a `Memory` such as
`ResizableBox.Memory.of(scalePrefs, "my-screen")` to keep the size.
