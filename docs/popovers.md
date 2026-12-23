# Popovers, the display cog and per-screen GUI scale

These classes replace the copies in Fox's Tweaks, Shapewright and Botany Gardens. A mod supplies two things: where its choices are
stored, and the calls from its loader's events or mixins. Fox UI has no mixins, no loader code and no Fabric API dependency.

| Class | What it is |
|---|---|
| `KitPopover` | Floating panel with a caret, anchored to a widget. Holds child widgets, menu items or free drawing |
| `KitPopovers` | One instance per mod. Draws the open popover of a screen and feeds it input |
| `KitDisplayMenu` | The cog button and its popover: Light / Dark, Frosted Glass, GUI scale of this screen |
| `KitPreferences` | Interface over the mod's storage: theme mode, glass, scale per screen. `inFile` is a ready-made one |
| `KitScalePrefs` | A properties file with one scale per screen and other small text values. One instance per file |
| `KitScaled` | Implemented by a screen with its own GUI scale |
| `KitScaleBinding` | Where one screen keeps that scale, what Auto fits, and the largest fixed scale |
| `KitScale` | Swaps the window's scale while a `KitScaled` screen is open |

Text is in `assets/fox_ui/lang/en_us.json` under `fox_ui.display.*`. There are no new textures. On Fabric, translations load the same
way Fox UI's textures do, through the resource loader module of Fabric API that the consuming mod ships with.

## Several mods, one copy of Fox UI

The newest bundled Fox UI serves every mod, so its static fields are shared.

- `KitPopovers`, `KitPreferences` and `KitScalePrefs` are instances owned by the mod. They have no static state. Every mod may hook
  every screen: a mod's instance ignores popovers another mod attached.
- `KitScale` is static because there is one window. Every mod finds the same scale for a screen through the shared `KitScaled`, so
  calling the hooks from several mods, in any order, gives the same result as calling them once. It never touches a scale that no
  kit screen set.

Do not implement your own `target scale` listener beside `KitScale`: the two would fight over the window.

## Setup in a mod

The two objects can live in one small class. This is the complete NeoForge version, with the choices in a file:

```java
package mymod.client.kit;

import io.github.watdafawx.foxui.*;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

public final class MyKit {
    public static final KitPopovers POPOVERS = new KitPopovers();
    public static final KitPreferences PREFS = KitPreferences.inFile(new KitScalePrefs(
            FMLPaths.CONFIGDIR.get().resolve("mymod-client-gui.properties"), "My Mod: GUI choices"));

    private MyKit() {}

    /** Once, from client setup. */
    public static void init() {
        var bus = NeoForge.EVENT_BUS;
        bus.addListener((ScreenEvent.Opening e) -> KitScale.onOpening(e.getNewScreen()));
        bus.addListener((ClientTickEvent.Post e) -> KitScale.onTick());

        bus.addListener((ScreenEvent.Init.Pre e) -> POPOVERS.forget(e.getScreen()));
        bus.addListener((ScreenEvent.Closing e) -> POPOVERS.forget(e.getScreen()));
        bus.addListener((ScreenEvent.Render.Post e) ->
                POPOVERS.render(e.getScreen(), e.getGuiGraphics(), e.getMouseX(), e.getMouseY(), e.getPartialTick()));
        bus.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> {
            if (POPOVERS.mouseClicked(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getButton())) e.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseButtonReleased.Pre e) -> {
            if (POPOVERS.mouseReleased(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getButton())) e.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseDragged.Pre e) -> {
            if (POPOVERS.mouseDragged(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getMouseButton(), e.getDragX(), e.getDragY())) e.setCanceled(true);
        });
        bus.addListener((ScreenEvent.MouseScrolled.Pre e) -> {
            if (POPOVERS.mouseScrolled(e.getScreen(), e.getMouseX(), e.getMouseY(), e.getScrollDeltaX(), e.getScrollDeltaY())) e.setCanceled(true);
        });
        bus.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            if (POPOVERS.keyPressed(e.getScreen(), e.getKeyCode(), e.getScanCode(), e.getModifiers())) e.setCanceled(true);
        });
        bus.addListener((ScreenEvent.CharacterTyped.Pre e) -> {
            if (POPOVERS.charTyped(e.getScreen(), e.getCodePoint(), e.getModifiers())) e.setCanceled(true);
        });
    }
}
```

A mod with its own config implements `KitPreferences` instead of using `inFile`.

### What each hook needs

| Call | When |
|---|---|
| `POPOVERS.forget(screen)` | Before a screen is built or rebuilt, and when it closes. Skipping the close leaks the screen |
| `POPOVERS.render(...)` | After the screen and its tooltips are drawn |
| `POPOVERS.mouseClicked` / `mouseReleased` / `mouseDragged` / `mouseScrolled` / `keyPressed` / `charTyped` | Before the screen gets the event. When it returns true, the screen must not get it |
| `KitScale.onOpening(next)` | Before a screen opens, so it is laid out at the right size. `null` when closing, if the loader tells |
| `KitScale.onTick()` | Every client tick |

Call `mouseReleased` and `mouseDragged` even when no popover is open. The release of the click that closed a popover is taken too.

On Fabric use mixins, since Fabric API has no drag event for screens in 1.21.1. Shapewright's `MixinKitScreen`, `MixinMouseHandler`,
`MixinKeyboardHandler` and `MixinMinecraft` are the reference.

A press a popover takes is cancelled at the head of `onPress`, so vanilla never sets `activeButton` and no drag follows. The mixin
has to remember the pressed button itself and send drags for it (Shapewright: `shapewright$popoverButton`), or sliders inside a
popover only take clicks.

## In a screen

```java
public class MyScreen extends Screen implements KitScaled {
    private static final KitScaleBinding SCALE = KitScaleBinding.forScreen(MyKit.PREFS, "my_screen", 400, 270);
    private GuiKitTheme theme = MyKit.PREFS.loadTheme();

    @Override
    public KitScaleBinding scaleBinding() {
        return SCALE;
    }

    @Override
    protected void init() {
        KitDisplayMenu display = new KitDisplayMenu(MyKit.POPOVERS, MyKit.PREFS, this, () -> theme, this::setThemeMode, SCALE);
        addRenderableWidget(display.trigger(width - 22, 6));
    }

    private void setThemeMode(GuiKitTheme.Mode mode) {
        MyKit.PREFS.saveThemeMode(mode);
        theme = MyKit.PREFS.loadTheme();
    }
}
```

- `setThemeMode` also runs after Frosted Glass was switched, with the saved mode. It must reload the theme from the preferences.
- `display.addButton(label, action)` adds a setting only this screen has. If the action rebuilds the screen, call
  `display.keepOpenOnRebuild()` first.
- A screen that draws its own cog calls `display.press(ctrl, shift)`. It still has to call `trigger(...)` and keep that widget's
  position up to date, since the popover is anchored to it.
- `KitScaleBinding.of(get, set, autoFit, max)` binds a scale that is kept elsewhere.
- For any other popover: `new KitPopover(theme, w, h).attach(MyKit.POPOVERS, this)`, then `toggle(button, side, width, height)`.

Screens that keep their widgets when shown again (owo) work without extra calls: the cog registers its popover again when it is drawn,
and an open popover follows its anchor once the layout has placed it. The cog has to be drawn as a widget for the first part.

## Decisions where the copies differed

| Topic | Chosen | Changes for |
|---|---|---|
| Popover frame | Shapewright: `drawPopover`, no drop shadow, no extra dark rim, caret in the theme's edge colour | Fox's Tweaks, Botany Gardens |
| Frosted Glass control | Shapewright: a switch under Light / Dark, with a tooltip. The scale row sits below it | Fox's Tweaks (was a button under the scale), Botany Gardens (had none) |
| After switching glass | Fox's Tweaks: save, then call the screen's theme callback with the saved mode | Shapewright (its config is saved a second time, unchanged) |
| Text colour | `theme.text` and `theme.muted` | Shapewright (its `KitText` is brighter in Dark) |
| Event routing | Shapewright: plain methods and an explicit `forget` | Fox's Tweaks, Botany Gardens |
| Reopening after a scale change | At once, as in Fox's Tweaks and Botany Gardens, and then following the anchor, which covers the owo layouts | Shapewright (waited for the first draw) |
| Scale file | Botany Gardens' text values, and Shapewright's creation of a missing config folder | |

Behaviour that is new in the shared version:

- The release and drag of a click that a popover took no longer reach the screen, even when that click closed the popover. In a
  container the release could otherwise drop the carried item.
- While a text field in a popover has focus, unused keys no longer reach the screen, so typing E does not close a container.
- A child's tooltip is drawn above the popover. It used to be drawn a frame later, underneath. Vanilla widget tooltips of the screen
  below are hidden while a popover is open.
- The game's scale is restored only after a kit screen changed it. A scale set by another mod stays. If another mod cancels the opening of a
  kit screen, the scale is put back on the next tick.
- The reopen flag belongs to one mod and one kind of screen, so an unrelated screen no longer opens its menu.
- Building a second display menu for a screen replaces the first one's popover.

Kept as it was: keys the focused child does not use reach the screen, except as above.

## Migration

For every mod: bump `fox_ui_version` to the release that contains these classes, change imports from the mod's `client.kit` package
to `io.github.watdafawx.foxui`, and replace the mod's own theme mode enum with `GuiKitTheme.Mode` in the `onTheme` callbacks.
The constants have the same names, so saved values stay valid. `KitDisplayMenu.keepOpenOnRebuild()` is now called on the menu,
`devPress` is `press`, and `KitDisplayMenu.of(screen)` is `POPOVERS.menu(screen)`. Static `KitPopovers.x(...)` calls go to the mod's
instance. Name the adapter class differently from the Fox UI classes to keep the imports readable; `FoxKit`, `ShapeKit` and
`GardenKit` below are suggestions.

All three should migrate. A mod that has not keeps working beside a migrated one, with one flaw it already has today: its own scale code
does not know the other mod's screens and can set the game's scale as they open. The next tick corrects it.

### Fox's Tweaks

Delete from `src/main/java/dev/watdafawx/foxstweaks/client/kit/`:

- `KitPopover`, `KitPopovers`, `KitDisplayMenu`, `KitScaleBinding`, `KitScaled`, `KitScalePrefs`, `KitPreferences`
- `KitScaleButton`, `KitThemeToggle`: nothing outside the package uses them

Then:

1. Add `client/kit/FoxKit` with the hooks from "Setup in a mod" and this storage. The file name keeps the saved scales:

   ```java
   private static final KitScalePrefs SCALES = new KitScalePrefs(
           FMLPaths.CONFIGDIR.get().resolve("foxstweaks-screen-scale.properties"),
           "Fox's Tweaks: GUI scale per screen (0 = game, -1 = auto, n = fixed)");

   public static final KitPreferences PREFS = new KitPreferences() {
       @Override public GuiKitTheme.Mode themeMode() {
           return ClientConfig.SPEC.isLoaded() ? GuiKitTheme.Mode.valueOf(ClientConfig.SPAWN_WARD_THEME.get().name()) : GuiKitTheme.Mode.AUTO;
       }
       @Override public void saveThemeMode(GuiKitTheme.Mode mode) {
           if (!ClientConfig.SPEC.isLoaded()) return;
           ClientConfig.SPAWN_WARD_THEME.set(ClientConfig.SpawnWardThemeMode.valueOf(mode.name()));
           ClientConfig.SPAWN_WARD_THEME.save();
       }
       @Override public boolean glass() {
           return ClientConfig.SPEC.isLoaded() && ClientConfig.GUI_GLASS.get();
       }
       @Override public void saveGlass(boolean glass) {
           if (!ClientConfig.SPEC.isLoaded()) return;
           ClientConfig.GUI_GLASS.set(glass);
           ClientConfig.GUI_GLASS.save();
       }
       @Override public int scale(String key) { return SCALES.get(key); }
       @Override public void saveScale(String key, int saved) { SCALES.set(key, saved); }
   };
   ```

2. Move `savedGuiScale` and `saveGuiScale` (the `SPAWN_WARD_GUI_SCALE` config value) to `HologramEditorScale` or `FoxKit`.
   `spawnWardBinding()` and `SpawnWardScreen.savedGuiScale()` use them.
3. Make every screen that `HologramEditorScale` handles by class implement `KitScaled` and return the binding it already has:
   - `editorBinding()`: `HologramChatScreen`, `HologramPickerScreen`, `HologramAssetScreen`, `HologramTrimScreen`,
     `HologramCreatorScreen`, `HologramNearbyScreen`, `HologramAudioScreen`, `HologramAudioSettingsScreen`
   - `workbenchBinding()`: `DataWorkbenchScreen`, `StudioScreen` (the base class of the `WorkbenchSubScreen` screens)
   - `monitorBinding()`: `EntityMonitorScreen`
   - `tagBusBinding()`: `TagBusEditorScreen`
   - `spawnWardBinding()`: `SpawnWardScreen`
4. In `HologramEditorScale` remove `init`, `ownScale`, `target`, `onScreenOpening`, `onClientTick` and the four-argument `autoScale`.
   Point `apply`, `windowMax` and the `autoScale` calls to `KitScale`. Keep `isEditor` (the camera and a mixin use it), the fit sizes,
   the two-argument `autoScale`, the bindings, `cycle` and `label`. `HologramClient` calls `FoxKit.init()` instead of
   `HologramEditorScale.init()`.
5. In screens: `KitPreferences.saveMode(mode)` becomes `FoxKit.PREFS.saveThemeMode(mode)`, `KitPreferences.load()` and `load(mode)`
   become `FoxKit.PREFS.loadTheme()`. Save the mode before loading. `KitScaleBinding.forScreen` takes `FoxKit.PREFS` first.
   `HologramUi` and `WorkbenchLook` cache by mode: use `GuiKitTheme.Mode` there.
6. `KitShowcaseScreen` attaches with `attach(FoxKit.POPOVERS, this)`. `HologramCreatorScreen.displayCog` can drop its own reopening
   at the new position, the popover follows the cog.
7. Dev checks: `devGlass()` returns a `KitSwitch` instead of a `KitToggleButton`. `KitScalePrefs.get(key)` is `FoxKit.PREFS.scale(key)`.
8. Remove the `foxstweaks.display.*` translations.

What players notice: the popover loses its shadow, and the glass control moves above the scale slider.

### Shapewright

Delete from `common/src/main/java/io/github/watdafawx/shapewright/client/kit/`: `KitPopover`, `KitPopovers`, `KitDisplayMenu`,
`KitScaleBinding`, `KitScaled`, `KitScalePrefs`, `KitScale`, `KitPreferences`. Keep `KitTheme`, `KitText`, `KitUi` and `KitWorld`.
`KitThemeMode` can stay as the config type or give way to `GuiKitTheme.Mode`; if it goes, keep its `parse` for the config file.

1. Add `client/kit/ShapeKit` with `POPOVERS` and this storage (this form assumes `KitThemeMode` stays):

   ```java
   private static final KitScalePrefs SCALES = new KitScalePrefs(Path.of("config", "shapewright-screen-scale.properties"),
           "Shapewright: GUI scale per screen (0 = game, -1 = auto, n = fixed)");

   public static final KitPreferences PREFS = new KitPreferences() {
       @Override public GuiKitTheme.Mode themeMode() { return GuiKitTheme.Mode.valueOf(ClientConfig.INSTANCE.getGuiTheme().name()); }
       @Override public void saveThemeMode(GuiKitTheme.Mode mode) {
           ClientConfig.INSTANCE.setGuiTheme(KitThemeMode.valueOf(mode.name()));
           ClientConfig.INSTANCE.save();
       }
       @Override public boolean glass() { return ClientConfig.INSTANCE.getGuiGlass(); }
       @Override public void saveGlass(boolean glass) {
           ClientConfig.INSTANCE.setGuiGlass(glass);
           ClientConfig.INSTANCE.save();
       }
       @Override public int scale(String key) { return SCALES.get(key); }
       @Override public void saveScale(String key, int saved) { SCALES.set(key, saved); }
   };
   ```

2. `KitTheme` keeps its cache: read the choices from `ShapeKit.PREFS`, build with `PREFS.loadTheme()`, and take a `GuiKitTheme.Mode`
   in `setMode`.
3. `KitUi.display` becomes
   `new KitDisplayMenu(ShapeKit.POPOVERS, ShapeKit.PREFS, screen, KitTheme::get, KitTheme::setMode, binding)`. This covers every screen.
4. The mixins stay, with calls to `ShapeKit.POPOVERS` and Fox UI's `KitScale`, and three changes:
   - `MixinMouseHandler.shapewright$kitPress` and `shapewright$kitDrag`: remove the `KitPopovers.open(s) == null` guard. The instance
     answers false when it has nothing to do, and needs the release of a click that closed the popover. The scroll and key
     guards may stay.
   - `shapewright$kitDrag`: it cannot cancel, because the rest of `handleAccumulatedMovement` has to run. Send drags for the button
     the popover took (see above), since `activeButton` stays -1 for it.
   - `MixinMinecraft.shapewright$kitScale` (head of `setScreen`): also call `ShapeKit.POPOVERS.forget(mc.screen)` when a screen is open.
5. owo screens: `ShapeGeneratorScreen` and `EquationStudioScreen` replace `display.popover.attach(this)` with
   `display.popover.attach(ShapeKit.POPOVERS, this)`, or drop it, since the cog registers itself when drawn. Their
   `KitPopovers.forget(this)` before a new menu is no longer needed. `RadialMenu` asks `ShapeKit.POPOVERS.open(this)`.
6. `KitWorld` uses Fox UI's `KitScaled`, whose `blursWorld()` is the same.
7. `KitScreensTest`: `KitDisplayMenu.of(s)` is `ShapeKit.POPOVERS.menu(s)`, `devGlassSwitch()` is `devGlass()`. The menu is known once the screen
   is built, or after its first frame when an owo screen is shown again.
8. Remove the `shapewright.display.*` translations.

What players notice: in Dark the popover's title and captions use the theme's text colours instead of `KitText`'s brighter ones.

`KitText`'s fixed Dark tones are too dim on the see-through glass of 1.4.0; under glass use the theme's colours.

### Botany Gardens

It is on Fox UI 1.0.0, so this update also brings the changes to the widgets made since then.

Delete from `src/main/java/dev/mikey/botanygardens/client/kit/`: all nine files (`KitPopover`, `KitPopovers`, `KitDisplayMenu`,
`KitScale`, `KitScaleBinding`, `KitScalePrefs`, `KitScaled`, `KitPreferences`, `ThemeMode`).

1. Add `client/kit/GardenKit`: the class from "Setup in a mod" with the file `botanygardens-client-gui.properties` and the comment
   `Botany Gardens client GUI: theme (AUTO/LIGHT/DARK), glass and GUI scale per screen (0 = game, -1 = auto, n = fixed)`. `inFile` reads
   the existing `theme` and `garden_pot` keys.
2. `ClientSetup` calls `GardenKit.init()` instead of `KitScale.init()`.
3. `GardenScreen`: `KitScaleBinding.forScreen(GardenKit.PREFS, "garden_pot", FIT_W, FIT_H)`, the new `KitDisplayMenu` arguments, and
   `setThemeMode(GuiKitTheme.Mode)` with `GardenKit.PREFS.saveThemeMode(mode)` and `loadTheme()`.
4. `SelfTest`: `GardenKit.POPOVERS`, `GardenKit.PREFS.scale("garden_pot")`, `press` for `devPress`.
5. Remove the `botanygardens.display.*` translations.

What players notice: Frosted Glass becomes available. The panels are translucent, but the world behind them stays sharp until the
mod also calls `KitBackdrop` from a mixin (see the README). The popover loses its shadow.
