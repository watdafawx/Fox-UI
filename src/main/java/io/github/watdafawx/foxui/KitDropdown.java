package io.github.watdafawx.foxui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * A button showing the current choice with a down chevron; pressing it opens a {@link KitPopover} listing every option, the
 * current one marked. A long list scrolls, opening at the current choice.
 *
 * @param <T> what is chosen between
 */
public class KitDropdown<T> extends KitButton {
    /** The tallest the list gets before it scrolls: about ten options. */
    private static final int MAX_LIST_H = 198;
    private final Supplier<GuiKitTheme> themeSupplier;
    private final KitPopovers popovers;
    private final List<T> options;
    private final Function<T, Component> name;
    private final Consumer<T> onPick;
    private T value;
    private @Nullable KitPopover popover;

    public KitDropdown(Supplier<GuiKitTheme> themeSupplier, KitPopovers popovers, int w, int h, List<T> options, T value,
            Function<T, Component> name, Consumer<T> onPick) {
        super(themeSupplier, 0, 0, w, h, name.apply(value), b -> {});
        this.themeSupplier = themeSupplier;
        this.popovers = popovers;
        this.options = List.copyOf(options);
        this.value = value;
        this.name = name;
        this.onPick = onPick;
    }

    public T value() {
        return value;
    }

    /** The open list, or null. */
    public @Nullable KitPopover popover() {
        return popover != null && popover.isOpen() ? popover : null;
    }

    @Override
    public void onPress() {
        Screen screen = Minecraft.getInstance().screen;
        if (screen == null)
            return;

        if (popover == null) {
            Font font = Minecraft.getInstance().font;
            int wide = width - KitPopover.PAD * 2;
            for (T option : options)
                wide = Math.max(wide, font.width(name.apply(option)) + 14);
            wide = Math.min(wide, Math.max(width, screen.width / 2));
            popover = new KitPopover(themeSupplier, wide, 0).maxContentHeight(MAX_LIST_H).attach(popovers, screen);
            for (T option : options)
                popover.addMenuItem(name.apply(option), () -> pick(option)).setSelected(option.equals(value));
        }
        popover.toggle(this, KitPopover.Side.BELOW, screen.width, screen.height);
        int at = options.indexOf(value);
        if (popover.isOpen() && at >= 0)
            popover.reveal(popover.childWidgets().get(at));
    }

    private void pick(T option) {
        value = option;
        setMessage(name.apply(option));
        if (popover != null) {
            List<net.minecraft.client.gui.components.AbstractWidget> items = popover.childWidgets();
            for (int i = 0; i < items.size(); i++)
                ((KitButton) items.get(i)).setSelected(options.get(i).equals(option));
        }
        onPick.accept(option);
    }

    @Override
    protected void renderLabel(GuiGraphics gg, int color, int yOff) {
        Font font = Minecraft.getInstance().font;
        int right = getX() + width - 14;
        int startX = getX() + Math.max(4, (right - getX() - font.width(getMessage())) / 2);
        GuiKitTheme.drawClippedText(gg, font, getMessage(), startX, right, getY() + (height - 7) / 2 + yOff, color, false);
        KitSprites.drawIcon(gg, themeSupplier.get(), KitSprites.Icon.CHEVRON_DOWN, getX() + width - 16,
                getY() + (height - 16) / 2 + yOff, color);
    }
}
