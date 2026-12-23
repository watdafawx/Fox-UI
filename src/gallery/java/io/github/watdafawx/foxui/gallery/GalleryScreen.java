package io.github.watdafawx.foxui.gallery;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

import io.github.watdafawx.foxui.GuiKitTheme;
import io.github.watdafawx.foxui.KitBackdrop;
import io.github.watdafawx.foxui.KitButton;
import io.github.watdafawx.foxui.KitCheckbox;
import io.github.watdafawx.foxui.KitCollapsibleHeader;
import io.github.watdafawx.foxui.KitDisplayMenu;
import io.github.watdafawx.foxui.KitEditBox;
import io.github.watdafawx.foxui.KitIconButton;
import io.github.watdafawx.foxui.KitNumericStepper;
import io.github.watdafawx.foxui.KitPopover;
import io.github.watdafawx.foxui.KitRail;
import io.github.watdafawx.foxui.KitRailButton;
import io.github.watdafawx.foxui.KitScaleBinding;
import io.github.watdafawx.foxui.KitScaled;
import io.github.watdafawx.foxui.KitScrollbar;
import io.github.watdafawx.foxui.KitSegmentedControl;
import io.github.watdafawx.foxui.KitSlider;
import io.github.watdafawx.foxui.KitSprites;
import io.github.watdafawx.foxui.KitSwitch;
import io.github.watdafawx.foxui.KitToggleButton;
import io.github.watdafawx.foxui.KitTrackSlider;
import io.github.watdafawx.foxui.KitValueButton;
import io.github.watdafawx.foxui.PlainEditBox;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Every Fox UI widget in its states, on three pages, and a fourth that composes them into a whole screen. Dev only. */
final class GalleryScreen extends Screen implements KitScaled {
    private static final int PW = 460;
    private static final int PH = 264;
    private static final int LIST_ROWS = 5;
    private static final int LIST_ITEMS = 30;
    private static final String LONG = "The quick brown fox jumps over the lazy dog and keeps running past the edge 0123456789";

    private static final KitScaleBinding SCALE = KitScaleBinding.forScreen(Gallery.PREFS, "gallery", PW + 12, PH + 12);

    /** For {@link GalleryShots}: no world blur, and a fixed place for the mouse (null: the real one). */
    static boolean sharpWorld;
    static int[] fixedMouse;

    private GuiKitTheme theme = Gallery.PREFS.loadTheme();
    private int page = Integer.getInteger("fox_ui.gallery.page", 0);
    private int px;
    private int py;

    private final List<KitRail> rails = new ArrayList<>();
    private KitEditBox longBox;
    private PlainEditBox bare;
    private KitScrollbar bigBar;
    private KitScrollbar smallBar;
    private int listScroll;
    private int clicks;

    GalleryScreen() {
        super(Component.literal("Fox UI gallery"));
    }

    @Override
    public KitScaleBinding scaleBinding() {
        return SCALE;
    }

    private static Component text(String s) {
        return Component.literal(s);
    }

    private void setThemeMode(GuiKitTheme.Mode mode) {
        Gallery.PREFS.saveThemeMode(mode);
        theme = Gallery.PREFS.loadTheme();
    }

    @Override
    protected void init() {
        Gallery.POPOVERS.forget(this);
        theme = Gallery.PREFS.loadTheme();
        rails.clear();
        longBox = null;
        bare = null;
        bigBar = null;
        px = (width - PW) / 2;
        py = (height - PH) / 2;

        addRenderableWidget(new KitSegmentedControl(() -> theme, px + 104, py + 6, 300, 18,
                List.of(text("Buttons"), text("Inputs"), text("Rails & text"), text("Terminal")), page, i -> {
                    page = i;
                    rebuildWidgets();
                }));

        KitDisplayMenu display = new KitDisplayMenu(Gallery.POPOVERS, Gallery.PREFS, this, () -> theme, this::setThemeMode, SCALE);
        display.addButton(text("A screen setting with a long label"), () -> clicks++);
        addRenderableWidget(display.trigger(px + PW - 24, py + 6, 18));

        int x = px + 8;
        int y = py + 32;
        switch (page) {
            case 1 -> inputs(x, y);
            case 2 -> railsAndText(x, y);
            case 3 -> terminal(px + TX, py + TY);
            default -> buttons(x, y);
        }
    }

    // ---- page 0 ----

    private void buttons(int x, int y) {
        addRenderableWidget(new KitButton(() -> theme, x, y, 64, 20, text("Button"), b -> clicks++));
        addRenderableWidget(new KitButton(() -> theme, x + 68, y, 64, 20, text("Primary"), b -> clicks++).setPrimary(true));
        addRenderableWidget(new KitButton(() -> theme, x + 136, y, 64, 20, text("Selected"), b -> clicks++).setSelected(true));
        addRenderableWidget(new KitButton(() -> theme, x + 204, y, 64, 20, text("Disabled"), b -> clicks++)).active = false;
        addRenderableWidget(new KitButton(() -> theme, x + 272, y, 66, 20, text("Aim"), true, b -> clicks++)
                .setOnScroll(d -> clicks += d));
        addRenderableWidget(new KitButton(() -> theme, x + 342, y, 102, 20, text(LONG), b -> clicks++));

        boolean[] toggle = {true};
        addRenderableWidget(new KitToggleButton(() -> theme, x, y + 24, 108, 20, text("Toggle"), () -> toggle[0],
                b -> toggle[0] = !toggle[0]));
        addRenderableWidget(new KitToggleButton(() -> theme, x + 112, y + 24, 108, 20, text("Warn off"), () -> false,
                b -> clicks++).setWarnWhenOff(true));
        addRenderableWidget(new KitToggleButton(() -> theme, x + 224, y + 24, 108, 20, text("Disabled"), () -> true,
                b -> clicks++)).active = false;
        addRenderableWidget(new KitToggleButton(() -> theme, x + 336, y + 24, 108, 20, text(LONG), () -> true, b -> clicks++));

        addRenderableWidget(new KitValueButton(() -> theme, x, y + 48, 130, 20, text("Value"), () -> text("Green"),
                () -> GuiKitTheme.PillColors.of(0xFF1E4D2B, 0xFF4ADE80, 0xFFFFFFFF, 4.5), b -> clicks++));
        addRenderableWidget(new KitValueButton(() -> theme, x + 136, y + 48, 130, 20, text("Disabled"), () -> text("Off"),
                () -> GuiKitTheme.PILL_DIS_NEUTRAL, b -> clicks++)).active = false;
        addRenderableWidget(new KitValueButton(() -> theme, x + 272, y + 48, 172, 20, text("A long value button label"),
                () -> text(LONG), () -> GuiKitTheme.PillColors.of(0xFF4D3B1E, 0xFFE0B040, 0xFFFFFFFF, 4.5), b -> clicks++));

        KitSprites.Icon[] icons = KitSprites.Icon.values();
        for (int i = 0; i < icons.length; i++)
            addRenderableWidget(new KitIconButton(() -> theme, x + i * 18, y + 74, 17, icons[i], text(icons[i].name()), b -> clicks++));
        for (int i = 0; i < 8; i++)
            addRenderableWidget(new KitIconButton(() -> theme, x + i * 18, y + 94, 17, icons[i + 9], text("Disabled"),
                    b -> clicks++)).active = false;
        addRenderableWidget(new KitIconButton(() -> theme, x + 160, y + 94, 17, KitSprites.Icon.STAR, text("Selected"),
                b -> clicks++).setSelected(true));

        checkbox(x, y + 118, "Checked", true, true);
        checkbox(x + 80, y + 118, "Unchecked", false, true);
        checkbox(x + 164, y + 118, "Disabled on", true, false);
        checkbox(x + 252, y + 118, "Off", false, false);
        checkbox(x + 300, y + 118, LONG, true, true).setWidth(144);

        toggleSwitch(x, y + 138, "On", true, true);
        toggleSwitch(x + 80, y + 138, "Off", false, true);
        toggleSwitch(x + 164, y + 138, "Disabled on", true, false);
        toggleSwitch(x + 252, y + 138, "Off", false, false);
        toggleSwitch(x + 300, y + 138, LONG, true, true).setWidth(144);

        addRenderableWidget(new KitCollapsibleHeader(() -> theme, x, y + 158, 216, 18, text("Expanded section"), true, v -> {
        }));
        addRenderableWidget(new KitCollapsibleHeader(() -> theme, x + 228, y + 158, 216, 18, text("Folded section"), false, v -> {
        }));
        addRenderableWidget(new KitCollapsibleHeader(() -> theme, x, y + 180, 216, 18, text("Disabled section"), true, v -> {
        })).active = false;
        addRenderableWidget(new KitCollapsibleHeader(() -> theme, x + 228, y + 180, 216, 18, text(LONG), false, v -> {
        }));
    }

    private KitCheckbox checkbox(int x, int y, String label, boolean checked, boolean active) {
        KitCheckbox box = addRenderableWidget(new KitCheckbox(() -> theme, x, y, text(label), checked, v -> {
        }));
        box.active = active;
        return box;
    }

    private KitSwitch toggleSwitch(int x, int y, String label, boolean on, boolean active) {
        KitSwitch s = addRenderableWidget(new KitSwitch(() -> theme, x, y, text(label), on, v -> {
        }));
        s.active = active;
        return s;
    }

    // ---- page 1 ----

    private void inputs(int x, int y) {
        longBox = editBox(x, y, 220, LONG);
        editBox(x, y + 30, 108, "").setPlaceholder(text("Placeholder " + LONG));
        editBox(x + 112, y + 30, 108, "Read only: " + LONG).setEditable(false);
        KitEditBox off = editBox(x, y + 50, 108, "Inactive: " + LONG);
        off.active = false;
        off.setEditable(false);
        PlainEditBox plain = new PlainEditBox(font, x + 112, y + 50, 108, 16, text("Plain"));
        plain.setShadowless(true);
        plain.setMaxLength(200);
        plain.setHint(text("PlainEditBox"));
        addRenderableWidget(plain);

        addRenderableWidget(new KitSlider(() -> theme, x, y + 72, 220, 16, "Progress", 0, 64, 20, " m", 0xFF4ADE80, v -> {
        }));
        addRenderableWidget(new KitSlider(() -> theme, x, y + 92, 220, 16, "Disabled " + LONG, 0, 64, 40, " m", 0xFF60A5FA, v -> {
        })).active = false;
        addRenderableWidget(new KitTrackSlider(() -> theme, x, y + 112, 220, 14, text("Track"), 44, 0, 100, 40, " %", v -> {
        }));
        addRenderableWidget(new KitTrackSlider(() -> theme, x, y + 130, 220, 14, text(LONG), 60, 0, 3, 1, "", v -> {
        }).formatter(v -> List.of("Game", "Auto", "Medium", "Very large").get(v)));
        addRenderableWidget(new KitTrackSlider(() -> theme, x, y + 148, 220, 14, text("Off"), 44, 0, 100, 70, " %", v -> {
        })).active = false;

        addRenderableWidget(new KitNumericStepper(() -> theme, x, y + 168, 70, 18, 5, 0, 10, 1, 5, v -> {
        }));
        addRenderableWidget(new KitNumericStepper(() -> theme, x + 74, y + 168, 70, 18, 10, 0, 10, 1, 5, v -> {
        }));
        addRenderableWidget(new KitNumericStepper(() -> theme, x + 148, y + 168, 72, 18, 3, 0, 10, 1, 5, v -> {
        })).active = false;
        addRenderableWidget(new KitNumericStepper(() -> theme, x, y + 190, 144, 18, 2, 0, 10, 1, 5, v -> {
        }).formatter(v -> text(v + " very long units")));

        // PlainEditBox: bordered and overflowing, unbordered on a mod's own background (suggestion, formatter), uneditable.
        plainBox(x, y + 212, 148, LONG);
        bare = plainBox(x + 156, y + 216, 136, "game");
        bare.setBordered(false);
        bare.setSuggestion("mode creative");
        bare.setFormatter((s, start) -> FormattedCharSequence.forward(s, Style.EMPTY.withUnderlined(true)));
        plainBox(x + 300, y + 212, 144, "Uneditable: " + LONG).setEditable(false);

        int rx = x + 232;
        List<Component> three = List.of(text("One"), text("Two"), text("Three"));
        addRenderableWidget(new KitSegmentedControl(() -> theme, rx, y, 212, 18, three, 1, i -> {
        }));
        addRenderableWidget(new KitSegmentedControl(() -> theme, rx, y + 22, 80, 18,
                List.of(Component.empty(), Component.empty(), Component.empty()), 0, i -> {
                }).icons(List.of(KitSprites.Icon.SUN, KitSprites.Icon.MOON, KitSprites.Icon.STAR)));
        addRenderableWidget(new KitSegmentedControl(() -> theme, rx + 86, y + 22, 126, 18, three, 2, i -> {
        })).active = false;
        addRenderableWidget(new KitSegmentedControl(() -> theme, rx, y + 44, 212, 18,
                List.of(text("A very long first choice"), text("Another long choice"), text("Ok")), 0, i -> {
                }).icons(java.util.Arrays.asList(KitSprites.Icon.SLIDERS, null, null)));

        int ly = y + 76;
        int lh = LIST_ROWS * 14 + 4;
        bigBar = addRenderableWidget(new KitScrollbar(() -> theme, rx + 164, ly, lh, false, v -> {
            listScroll = v;
            smallBar.setValue(v);
        }));
        smallBar = addRenderableWidget(new KitScrollbar(() -> theme, rx + 180, ly, lh, true, v -> {
            listScroll = v;
            bigBar.setValue(v);
        }));
        addRenderableWidget(new KitScrollbar(() -> theme, rx + 192, ly, lh, false, v -> {
        }));
        bigBar.setRange(0, LIST_ITEMS - LIST_ROWS, 1);
        smallBar.setRange(0, LIST_ITEMS - LIST_ROWS, 1);
        bigBar.setValue(listScroll);
        smallBar.setValue(listScroll);
    }

    private KitEditBox editBox(int x, int y, int w, String value) {
        KitEditBox box = new KitEditBox(() -> theme, font, x, y, w, 16, text("Field"));
        box.setMaxLength(200);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    private PlainEditBox plainBox(int x, int y, int w, String value) {
        PlainEditBox box = new PlainEditBox(font, x, y, w, 16, text("Plain")).setShadowless(true);
        box.setMaxLength(200);
        box.setValue(value);
        return addRenderableWidget(box);
    }

    // ---- page 2 ----

    private void railsAndText(int x, int y) {
        KitRail icons = rail(KitRail.Orientation.VERTICAL, x, y, 24, KitRail.Edge.RIGHT);
        Item[] items = {Items.COMPASS, Items.CHEST, Items.EMERALD, Items.DIAMOND_SWORD, Items.DIAMOND_SWORD, Items.GRASS_BLOCK,
                Items.GRASS_BLOCK, Items.BARRIER};
        for (int i = 0; i < items.length; i++) {
            // 4 and 6 are disabled copies of the plate above them, to compare the dimming.
            KitRailButton b = plate(icons, KitRailButton.item(() -> theme, 0, 0, 0, 0, new ItemStack(items[i]), text("Item " + i),
                    text(i == 4 || i == 6 ? "Disabled item" : "Item " + i), p -> clicks++), 20);
            b.setSelected(i == 1);
            b.active = i != 4 && i != 6;
        }

        KitRail wide = rail(KitRail.Orientation.VERTICAL, x + 30, y, 96, KitRail.Edge.LEFT);
        String[] names = {"Search", "Recipes and everything else", "Selected", "Disabled item", "Kit icon"};
        for (int i = 0; i < names.length; i++) {
            KitRailButton b = i == 4
                    ? KitRailButton.icon(() -> theme, 0, 0, 0, 0, KitSprites.Icon.SETTINGS, text(names[i]), text(names[i]), p -> clicks++)
                    : KitRailButton.item(() -> theme, 0, 0, 0, 0, new ItemStack(items[i]), text(names[i]), text(names[i]), p -> clicks++);
            plate(wide, b.setShowLabel(true), 20).setSelected(i == 2).active = i != 3;
        }

        KitRail row = rail(KitRail.Orientation.HORIZONTAL, x, y + 194, 26, KitRail.Edge.TOP);
        KitSprites.Icon[] kit = {KitSprites.Icon.UNDO, KitSprites.Icon.REDO, KitSprites.Icon.LOCK, KitSprites.Icon.DICE};
        for (int i = 0; i < kit.length; i++) {
            KitRailButton b = plate(row, KitRailButton.icon(() -> theme, 0, 0, 0, 0, kit[i], text(kit[i].name()), text(kit[i].name()),
                    p -> clicks++), 22);
            b.setSelected(i == 0);
            b.active = i != 3;
        }

        popoverButton(x + 134, y, 60, "Below", KitPopover.Side.BELOW);
        popoverButton(x + 198, y, 60, "Above", KitPopover.Side.ABOVE);
        popoverButton(x + 134, y + 24, 60, "Right", KitPopover.Side.RIGHT);
        popoverButton(x + 198, y + 24, 60, "Left", KitPopover.Side.LEFT);
    }

    private KitRail rail(KitRail.Orientation o, int x, int y, int across, KitRail.Edge edge) {
        KitRail rail = new KitRail(() -> theme, o, x, y, across, edge);
        rails.add(rail);
        return rail;
    }

    private KitRailButton plate(KitRail rail, KitRailButton button, int along) {
        return addRenderableWidget(rail.add(button, along));
    }

    private void popoverButton(int x, int y, int w, String label, KitPopover.Side side) {
        KitPopover pop = new KitPopover(() -> theme, 120, 0).title(text("Popover with a long title " + label))
                .attach(Gallery.POPOVERS, this);
        pop.addMenuItem(text("Rename"), () -> clicks++);
        pop.addMenuItem(text(LONG), () -> clicks++);
        pop.addMenuItem(text("Disabled"), () -> clicks++).active = false;
        KitEditBox field = new KitEditBox(() -> theme, font, 0, 0, 120, 16, text("Name"));
        field.setMaxLength(200);
        field.setPlaceholder(text("Type here"));
        pop.add(field, 0, 62);
        KitSwitch labels = new KitSwitch(() -> theme, 0, 0, text("Labels"), true, v -> {
        });
        labels.setTooltip(net.minecraft.client.gui.components.Tooltip.create(text("A child tooltip above the popover")));
        pop.add(labels, 0, 82);
        addRenderableWidget(new KitButton(() -> theme, x, y, w, 20, text(label), b -> pop.toggle(b, side, width, height)));
    }

    // ---- page 3: a storage terminal, laid out like the design mock of the glass theme ----

    private static final int TX = 62, TY = 40, TW = 336, TH = 198;

    private void terminal(int x, int y) {
        addRenderableWidget(new KitIconButton(() -> theme, x + TW - 24, y + 4, 18, KitSprites.Icon.SETTINGS, text("Settings"), b -> clicks++));
        addRenderableWidget(new KitSegmentedControl(() -> theme, x + 8, y + 22, 160, 18,
                List.of(text("Items"), text("Fluids"), text("Craft")), 0, i -> {
                }));
        editBox(x + 8, y + 45, 162, "iron").setHeight(14);
        KitScrollbar bar = addRenderableWidget(new KitScrollbar(() -> theme, x + 174, y + 67, 88, false, v -> {
        }));
        bar.setRange(0, 20, 1);
        toggleSwitch(x + 196, y + 99, "Auto restock", true, true);
        addRenderableWidget(new KitTrackSlider(() -> theme, x + 196, y + 120, 132, 13, text("Rows"), 28, 1, 8, 5, "", v -> {
        }));
        addRenderableWidget(new KitButton(() -> theme, x + 196, y + 152, 64, 20, text("Deposit"), b -> clicks++));
        addRenderableWidget(new KitButton(() -> theme, x + 264, y + 152, 64, 20, text("Sort"), b -> clicks++));
        addRenderableWidget(new KitButton(() -> theme, x + 196, y + 176, 132, 16, text("Close"), b -> clicks++));
    }

    private void terminalBackground(GuiGraphics gg, int x, int y) {
        theme.drawPanel(gg, x, y, TW, TH);
        gg.drawString(font, "Storage Terminal", x + 8, y + 7, theme.text, false);
        Item[] items = {Items.COBBLESTONE, Items.DIRT, Items.IRON_INGOT, Items.IRON_PICKAXE, Items.TORCH, Items.REDSTONE, Items.GOLD_INGOT, Items.BOOK};
        int[] counts = {36, 12, 20, 1, 64, 48, 7, 1};
        for (int i = 0; i < 45; i++) {
            int cx = x + 8 + (i % 9) * 18, cy = y + 66 + (i / 9) * 18;
            KitSprites.drawSlot(gg, theme, cx, cy);
            if (i < 14) {
                ItemStack stack = new ItemStack(items[i % 8], counts[i % 8]);
                gg.renderItem(stack, cx + 1, cy + 1);
                gg.renderItemDecorations(font, stack, cx + 1, cy + 1);
            }
        }
        theme.drawInsetFrame(gg, x + 197, y + 23, 130, 68, theme.wellBg);
        String[] rows = {"All items", "Ores & ingots", "Building", "Tools"};
        for (int i = 0; i < rows.length; i++) {
            theme.drawRow(gg, x + 198, y + 24 + i * 16, 128, 15, false, i == 1);
            gg.drawString(font, rows[i], x + 203, y + 28 + i * 16, i == 1 ? theme.rowSelText : theme.rowText, false);
        }
        gg.drawString(font, "45 / 512 slots used", x + 8, y + 170, theme.muted, false);
        gg.drawString(font, "Network offline", x + 8, y + 182, theme.error, false);
        gg.drawString(font, "Ready", x + 100, y + 182, theme.accentGreen, false);
        gg.drawString(font, "Gold", x + 134, y + 182, theme.accentGold, false);
        gg.drawString(font, "Info", x + 162, y + 182, theme.accentBlue, false);
    }

    /** Opens the page's first popover, or the display menu when it has none. */
    void openPopover() {
        double x = page == 2 ? px + 8 + 134 + 20 : px + PW - 15, y = page == 2 ? py + 32 + 10 : py + 15;
        mouseClicked(x, y, 0);
        mouseReleased(x, y, 0);
    }

    /** A place in the panel, in screen coordinates. */
    int[] at(int x, int y) {
        return new int[]{px + x, py + y};
    }

    // ---- drawing ----

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (fixedMouse != null) {
            mouseX = fixedMouse[0];
            mouseY = fixedMouse[1];
        }
        super.render(gg, mouseX, mouseY, partialTick);
    }

    @Override
    public void renderBackground(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (minecraft.level == null)
            renderPanorama(gg, partialTick);
        if (theme.glass) {
            // A mod does these from a mixin; the gallery's one screen is enough to own the frame.
            KitBackdrop.beginFrame();
            if (!sharpWorld)
                KitBackdrop.blur(gg, blurEffect(), partialTick);
            KitBackdrop.dim(gg, theme, 0, 0, width, height);
        } else {
            renderTransparentBackground(gg);
        }

        if (page == 3) {
            terminalBackground(gg, px + TX, py + TY);
            return;
        }
        theme.drawPanel(gg, px, py, PW, PH);
        gg.drawString(font, title, px + 8, py + 11, theme.text, false);
        for (KitRail rail : rails)
            rail.render(gg);

        int x = px + 8;
        int y = py + 32;
        if (page == 1)
            inputsBackground(gg, x, y);
        else if (page == 2)
            textBackground(gg, x, y);
    }

    private void inputsBackground(GuiGraphics gg, int x, int y) {
        gg.drawString(font, "cursor " + longBox.getCursorPosition() + " of " + longBox.getValue().length()
                + ", view starts at " + displayPos(longBox), x, y + 19, theme.muted, false);

        theme.drawFieldBg(gg, x + 152, y + 212, 144, 16, true, bare.isFocused());
        bare.setTextColor(theme.fieldText);

        int rx = x + 232;
        int ly = y + 76;
        theme.drawInsetFrame(gg, rx, ly, 160, LIST_ROWS * 14 + 4, theme.wellBg);
        for (int i = 0; i < LIST_ROWS; i++) {
            int n = listScroll + i;
            theme.drawRow(gg, rx + 2, ly + 2 + i * 14, 156, 13, i == 1, i == 2);
            gg.drawString(font, "Entry " + (n + 1), rx + 6, ly + 5 + i * 14, i == 2 ? theme.rowSelText : theme.rowText, false);
        }

        int hy = ly + LIST_ROWS * 14 + 12;
        theme.drawPill(gg, font, rx, hy, 60, 12, text("Pill"), GuiKitTheme.PILL_DIS_NEUTRAL);
        theme.drawPill(gg, font, rx + 64, hy, 60, 12, text(LONG), GuiKitTheme.PILL_DIS_NEUTRAL);
        theme.drawScrollbar(gg, rx + 130, hy, 7, 50, 3, 10, 5, 15);
        theme.drawOverlayBox(gg, rx, hy + 18, 124, 24);
        gg.drawString(font, "Overlay box", rx + 6, hy + 26, theme.overlayText, false);
        theme.drawDivider(gg, rx, hy + 50, 212);
    }

    private void textBackground(GuiGraphics gg, int x, int y) {
        for (int i = 0; i < 8; i++) {
            int cx = x + 134 + (i % 4) * 18;
            int cy = y + 52 + (i / 4) * 18;
            KitSprites.drawSlot(gg, theme, cx, cy);
            if (i < 5)
                gg.renderItem(new ItemStack(i % 2 == 0 ? Items.DIAMOND : Items.IRON_INGOT), cx + 1, cy + 1);
        }

        // Clipped text and clipping widgets under a translated, scaled pose. The red frame is where each must stop.
        int tx = x + 268;
        gg.drawString(font, "Clip at 1x, 1.5x, 0.75x", tx, y, theme.muted, false);
        clipped(gg, tx, y + 14, 1F, 100);
        clipped(gg, tx, y + 34, 1.5F, 100);
        clipped(gg, tx, y + 62, 0.75F, 100);

        gg.drawString(font, "KitEditBox, KitButton at 1.25x", tx - 8, y + 82, theme.muted, false);
        gg.pose().pushPose();
        gg.pose().translate(tx, y + 96, 0);
        gg.pose().scale(1.25F, 1.25F, 1);
        KitEditBox box = new KitEditBox(() -> theme, font, 0, 0, 120, 16);
        box.setMaxLength(200);
        box.setValue(LONG);
        box.render(gg, -1, -1, 0);
        new KitButton(() -> theme, 0, 20, 120, 20, text(LONG), b -> {
        }).render(gg, -1, -1, 0);
        gg.pose().popPose();
    }

    private void clipped(GuiGraphics gg, int x, int y, float scale, int w) {
        gg.pose().pushPose();
        gg.pose().translate(x, y, 0);
        gg.pose().scale(scale, scale, 1);
        gg.renderOutline(-1, -2, w + 2, 12, 0xFFFF3030);
        GuiKitTheme.drawClippedText(gg, font, text(LONG), 0, w, 0, theme.text, false);
        gg.pose().popPose();
    }

    private static int displayPos(EditBox box) {
        try {
            Field f = EditBox.class.getDeclaredField("displayPos");
            f.setAccessible(true);
            return f.getInt(box);
        } catch (ReflectiveOperationException ex) {
            return -1;
        }
    }

    private static PostChain blurEffect() {
        try {
            Field f = GameRenderer.class.getDeclaredField("blurEffect");
            f.setAccessible(true);
            return (PostChain) f.get(net.minecraft.client.Minecraft.getInstance().gameRenderer);
        } catch (ReflectiveOperationException ex) {
            return null;
        }
    }

    // ---- input: popovers first ----

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        return Gallery.POPOVERS.mouseClicked(this, x, y, button) || super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        return Gallery.POPOVERS.mouseReleased(this, x, y, button) || super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        return Gallery.POPOVERS.mouseDragged(this, x, y, button, dx, dy) || super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double sx, double sy) {
        if (Gallery.POPOVERS.mouseScrolled(this, x, y, sx, sy) || super.mouseScrolled(x, y, sx, sy))
            return true;
        if (bigBar != null && bigBar.scroll(sy)) {
            smallBar.setValue(bigBar.value());
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        return Gallery.POPOVERS.keyPressed(this, key, scan, mods) || super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean charTyped(char c, int mods) {
        return Gallery.POPOVERS.charTyped(this, c, mods) || super.charTyped(c, mods);
    }

    @Override
    public void removed() {
        Gallery.POPOVERS.forget(this);
    }
}
