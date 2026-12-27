## 1.7.0

- Buttons show each state in its own colour: hovering lightens the key, selected stays light blue, disabled is flat and faint. Hover no longer looks like selected.
- `setPrimary(true)` works again: a darker blue with white text for a screen's main action.
- Checkboxes show a tick instead of a dash.
- Frosted Glass has a Blur slider in the cog menu, for mods that blur the world. Off keeps the world sharp.

## 1.6.0

- `KitWindowDrag`: lets the player drag a panel around its screen and remembers where it was put.

## 1.5.0

- `io.github.watdafawx.foxui.layout`: rows, columns and scrolling lists that place and size a screen's widgets, with labels, dropdowns, cell buttons and hover help (see the README).
- A popover whose content is too tall scrolls, and a long dropdown opens at the current choice.

1.5.0 and 1.6.0 were not published on their own; 1.7.0 is their first release.

## 1.4.0

- Frosted Glass is redrawn to match AE2: the same raised keys, sunken fields, slots and light-blue selection as the solid theme, with see-through surfaces. Menus stay nearly solid.
- With an AE2 resource pack active, glass takes its colours.
- Text on glass is checked for contrast over bright and dark worlds.

## 1.3.1

- Fixed: in container screens, a held stack now draws above an open popover instead of leaving only its count visible.

## 1.3.0

- Popovers, the display menu and per-screen GUI scale now come from the library (see docs/popovers.md).
- Includes the unpublished 1.2.x work: smoked glass surfaces, world blur and icon rails.
- Fixed: cursor placement in long text fields, clipped text under moved or scaled screens, dimming of disabled item rail buttons, and slow sliders with large ranges.
- Keyboard control and narration for sliders and scrollbars.
- Disabled sliders and segmented controls show their state; glass popovers are easier to read.
- `PlainEditBox.setShadowless(true)` draws text without a shadow.

Shared widgets, theme-aware icons and light and dark themes for Minecraft 1.21.1. The consuming mods include Fox UI automatically. Players do not need a separate download.

Developers can use the [Maven setup instructions](https://github.com/watdafawx/Fox-UI#add-a-mod) or download the source and loader-specific JARs below.

Inspired by Applied Energistics 2 by Team AppliedEnergistics and the AE2 Darkmode 1.4 resource pack.
