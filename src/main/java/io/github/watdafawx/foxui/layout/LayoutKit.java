package io.github.watdafawx.foxui.layout;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

import io.github.watdafawx.foxui.GuiKitTheme;
import io.github.watdafawx.foxui.KitButton;
import io.github.watdafawx.foxui.KitDropdown;
import io.github.watdafawx.foxui.KitIconButton;
import io.github.watdafawx.foxui.KitPopover;
import io.github.watdafawx.foxui.KitPopovers;
import io.github.watdafawx.foxui.KitSegmentedControl;
import io.github.watdafawx.foxui.KitSprites;

/**
 * The pieces a mod's screens are made of, bound to that mod's theme and popovers: buttons, menus, dropdowns, setting rows,
 * panels and clickable list rows. Keep one in a {@code static final} field and build node trees with it.
 */
public final class LayoutKit {
    /** How tall an opened menu gets before it scrolls. */
    private static final int MENU_H = 198;

    private final Supplier<GuiKitTheme> theme;
    private final KitPopovers popovers;

    public LayoutKit(Supplier<GuiKitTheme> theme, KitPopovers popovers) {
        this.theme = theme;
        this.popovers = popovers;
    }

    /** The layout on a screen; it keeps its tooltips to itself while a popover (display menu, dropdown) is open. */
    public LayoutView view(Screen screen, Node root) {
        return new LayoutView(screen, root).quietWhile(() -> popovers.open(screen) != null);
    }

    public static Text text(Component text, IntSupplier color) {
        return new Text(text, color);
    }

    /** Takes the room left over along a row or column. */
    public static Node space() {
        return new Node(Size.expand(), Size.fixed(0));
    }

    /** A widget as wide as the room it is in. */
    public static Widget<?> wide(AbstractWidget widget) {
        return new Widget<>(widget, Size.fill(), Size.fixed(widget.getHeight()));
    }

    /** The vanilla button click, for drawn things that are pressed like one. */
    public static void click() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    public KitButton button(Component label, int w, int h, Runnable action) {
        return new KitButton(theme, 0, 0, w, h, label, b -> action.run());
    }

    /** A button as wide as its label asks. */
    public KitButton button(Component label, int h, Runnable action) {
        return button(label, Minecraft.getInstance().font.width(label) + 12, h, action);
    }

    public Node place(Component label, int w, int h, Runnable action) {
        return new Widget<>(button(label, w, h, action));
    }

    /** A square icon button; the tooltip also narrates it. */
    public KitIconButton icon(KitSprites.Icon icon, Component tooltip, int size, Runnable action) {
        KitIconButton button = new KitIconButton(theme, 0, 0, size, icon, tooltip, b -> action.run());
        button.setTooltip(Tooltip.create(tooltip));
        return button;
    }

    /** A button that opens something: its label, then a down chevron at its right edge. */
    public KitButton menuButton(Component label, int w, int h, Runnable action) {
        return new KitButton(theme, 0, 0, w, h, label, b -> action.run()) {
            @Override
            protected void renderLabel(GuiGraphics gg, int color, int yOff) {
                var font = Minecraft.getInstance().font;
                int right = getX() + width - 14;
                int start = getX() + Math.max(4, (right - getX() - font.width(getMessage())) / 2);
                GuiKitTheme.drawClippedText(gg, font, getMessage(), start, right, getY() + (height - 7) / 2 + yOff, color, false);
                KitSprites.drawIcon(gg, theme.get(), KitSprites.Icon.CHEVRON_DOWN, getX() + width - 16, getY() + (height - 16) / 2 + yOff, color);
            }
        };
    }

    /**
     * A {@link #menuButton} whose press lists {@code labels} under it, {@code current} marked; {@code pick} gets the index chosen.
     * The labels are asked for on every press.
     */
    public KitButton dropMenu(Screen screen, Component label, int w, int h, Supplier<List<String>> labels, String current,
            IntConsumer pick) {
        KitButton[] button = new KitButton[1];
        button[0] = menuButton(label, w, h, () -> openMenu(screen, button[0], labels.get(), current, pick));
        return button[0];
    }

    /** Lists {@code labels} in a popover under {@code anchor} (above it when there is no room below), scrolling when long. */
    public void openMenu(Screen screen, AbstractWidget anchor, List<String> labels, String current, IntConsumer pick) {
        var font = Minecraft.getInstance().font;
        int room = Math.max(160, screen.width / 2);
        int width = anchor.getWidth();
        for (String label : labels) width = Math.max(width, Math.min(room, font.width(label) + 14));
        KitPopover menu = new KitPopover(theme, width, 0).maxContentHeight(MENU_H).attach(popovers, screen);
        KitButton picked = null;
        for (int i = 0; i < labels.size(); i++) {
            int index = i;
            String text = labels.get(i);
            // Too long: keep the end, which is what tells paths apart
            boolean cut = font.width(text) > width - 10;
            String shown = cut ? "…" + font.plainSubstrByWidth(text, width - 10 - font.width("…"), true) : text;
            KitButton item = menu.addMenuItem(Component.literal(shown), () -> pick.accept(index));
            if (cut) item.setTooltip(Tooltip.create(Component.literal(text)));
            if (picked == null && text.equals(current)) picked = item.setSelected(true);
        }
        menu.open(anchor, KitPopover.Side.BELOW, screen.width, screen.height);
        if (picked != null) menu.reveal(picked);
    }

    /** A strip of choices, one picked, as wide as its labels ask. */
    public Node segmented(List<Component> labels, int height, int selected, IntConsumer onSelect) {
        int width = KitSegmentedControl.preferredWidth(Minecraft.getInstance().font, labels, null);
        return new Widget<>(new KitSegmentedControl(theme, 0, 0, width, height, labels, selected, onSelect));
    }

    /** A dropdown of {@code options}; {@code pick} runs when one is chosen. */
    public <T> KitDropdown<T> dropdown(int w, int h, T[] options, T value, Function<T, String> name, Consumer<T> pick) {
        return new KitDropdown<>(theme, popovers, w, h, List.of(options), value, o -> Component.literal(name.apply(o)), pick);
    }

    /** A label at the left, the control at the right; a long label wraps instead of being cut. */
    public static Box setting(Component label, IntSupplier color, Node control) {
        Box row = Box.row(Size.fill(), Size.content()).align(Box.Align.START, Box.Align.CENTER);
        Text text = text(label, color);
        text.sizing(Size.expand(), Size.content()).margins(Insets.right(4));
        return row.child(text).child(control);
    }

    public Scroll scroll(Size horizontal, Size vertical, Node content) {
        return new Scroll(theme, horizontal, vertical, content);
    }

    /** Makes {@code box} a list row that is clicked with the left button. */
    public <T extends Node> T row(T box, boolean selected, Runnable action) {
        box.surface((g, x, y, w, h) -> theme.get().drawRow(g, x, y, w, h, box.hovered(), selected));
        box.onClick((mouseX, mouseY, button) -> {
            if (button != 0) return false;
            action.run();
            return true;
        });
        return box;
    }
}
