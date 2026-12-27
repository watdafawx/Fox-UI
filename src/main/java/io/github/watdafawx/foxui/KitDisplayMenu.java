package io.github.watdafawx.foxui;

import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * One cog button that opens a {@link KitPopover} with the "how does this screen look" settings: the theme (Light / Dark), Frosted
 * Glass on top of it with the blur behind it, and the screen's GUI scale (Game, Auto, 1x ... Nx).
 *
 * <p>Build it in {@code init()} and add the trigger as a widget. The mod's {@link KitPopovers} draws the popover and feeds it input.
 * The screen implements {@link KitScaled} with the same binding, or the scale is saved but not applied.
 * <pre>{@code
 * display = new KitDisplayMenu(MyKit.POPOVERS, MyKit.PREFS, this, this::currentTheme, this::setThemeMode, SCALE);
 * addRenderableWidget(display.trigger(x, y));
 * }</pre>
 * Plain click opens the popover, Ctrl+click flips light/dark at once, Shift+click steps to the next GUI scale; the hover tooltip
 * says so. The scale is applied when the slider is released, not while it moves: a new scale lays the screen out again, which would
 * drop the drag. The popover is reopened on the new layout.
 */
public final class KitDisplayMenu {
    private static final int CONTENT_W = 150;
    private static final int ROW_H = 18;
    /** Percent per step of the blur slider. */
    private static final int BLUR_STEP = 5;
    /** Under this the cog's icon would crowd the button edge. */
    private static final int MIN_TRIGGER = 15;

    public final KitPopover popover;
    private final KitPopovers popovers;
    private final Screen screen;
    private final Supplier<GuiKitTheme> theme;
    private final Consumer<GuiKitTheme.Mode> onTheme;
    private final KitScaleBinding binding;
    private final KitButton light;
    private final KitButton dark;
    private final KitSwitch glass;
    private final KitTrackSlider scale;
    private final KitTrackSlider blur;
    private final int scaleY;
    private int extraY;
    private KitIconButton trigger;

    /**
     * @param popovers the mod's popover routing
     * @param prefs    where the mod keeps Frosted Glass
     * @param theme    the theme the screen is drawn with now
     * @param onTheme  called with the mode to show: the screen saves it, reloads its theme and restyles. Also called, with the saved
     *                 mode, after Frosted Glass was switched and saved
     * @param binding  where this screen keeps its GUI scale
     */
    public KitDisplayMenu(KitPopovers popovers, KitPreferences prefs, Screen screen, Supplier<GuiKitTheme> theme,
                          Consumer<GuiKitTheme.Mode> onTheme, KitScaleBinding binding) {
        this.popovers = popovers;
        this.screen = screen;
        this.theme = theme;
        this.onTheme = onTheme;
        this.binding = binding;

        popover = new KitPopover(theme, CONTENT_W, 0).title(text("title"));

        int gap = 3;
        int half = (CONTENT_W - gap) / 2;
        light = popover.add(new ThemeChoice(theme, half, text("theme.light"), KitSprites.Icon.SUN,
                b -> onTheme.accept(GuiKitTheme.Mode.LIGHT)), 0, 12);
        dark = popover.add(new ThemeChoice(theme, CONTENT_W - half - gap, text("theme.dark"), KitSprites.Icon.MOON,
                b -> onTheme.accept(GuiKitTheme.Mode.DARK)), half + gap, 12);

        // Right under Light / Dark, since it is a look on top of either.
        glass = popover.add(new KitSwitch(theme, 0, 0, text("glass"), theme.get().glass, on -> {
            prefs.saveGlass(on);
            onTheme.accept(prefs.themeMode());
        }), 0, 35);
        glass.setTooltip(Tooltip.create(text("glass.tip")));

        // Only for a mod that blurs. The world behind the menu shows the strength while the slider moves.
        if (prefs.glassBlur() >= 0) {
            blur = popover.add(new KitTrackSlider(theme, 0, 0, CONTENT_W, 14, text("blur"), Minecraft.getInstance().font.width(text("blur")),
                    0, 100 / BLUR_STEP, Math.round(prefs.glassBlur() / (float) BLUR_STEP), "", v -> KitBackdrop.preview = v * BLUR_STEP)
                    .formatter(v -> v == 0 ? text("blur.off").getString() : v * BLUR_STEP + "%").onCommit(v -> {
                        KitBackdrop.preview = -1;
                        prefs.saveGlassBlur(v * BLUR_STEP);
                    }), 0, 53);
            blur.setTooltip(Tooltip.create(text("blur.tip")));
            // Closing the menu in the middle of a drag never commits it.
            popover.onClosed(() -> KitBackdrop.preview = -1);
            scaleY = 70;
        } else {
            blur = null;
            scaleY = 52;
        }
        extraY = scaleY + 34;

        int steps = steps();
        scale = popover.add(new KitTrackSlider(theme, 0, 0, CONTENT_W, 14, Component.empty(), 0, 0, steps, indexOf(binding.get(), steps - 1),
                "", v -> {
                }).formatter(KitDisplayMenu::stepLabel).onCommit(this::commitScale), 0, scaleY + 12);

        popover.content((gg, t, font, x, y, w, h, mx, my) -> {
            // Refreshed on every draw, so the controls follow the theme however it changed. Auto is not a choice here: while the mode
            // is Auto, the look it currently follows is the lit one.
            light.setSelected(!t.dark);
            dark.setSelected(t.dark);
            glass.setOn(t.glass);
            if (blur != null)
                blur.active = t.glass;

            gg.drawString(font, text("theme"), x, y + 1, t.muted, false);
            gg.drawString(font, text("scale"), x, y + scaleY, t.muted, false);
        });

        popovers.register(screen, this);
    }

    private static Component text(String key) {
        return Component.translatable("fox_ui.display." + key);
    }

    /**
     * An extra full-width button under the scale slider for a setting only this screen has. It does not close the popover; call
     * {@link #keepOpenOnRebuild()} first if pressing it rebuilds the screen.
     */
    public KitButton addButton(Component label, Runnable action) {
        KitButton b = popover.add(new KitButton(theme, 0, 0, CONTENT_W, ROW_H, label, x -> action.run()), 0, extraY);
        extraY += ROW_H + 4;
        return b;
    }

    /** The next display menu built for this kind of screen opens at once (for a button that rebuilds the screen). */
    public void keepOpenOnRebuild() {
        popovers.reopenNext(screen);
    }

    /** The cog button. Reopens the popover if a scale change just rebuilt the screen. */
    public KitIconButton trigger(int x, int y) {
        return trigger(x, y, 16);
    }

    public KitIconButton trigger(int x, int y, int size) {
        trigger = new KitIconButton(theme, x, y, Math.max(size, MIN_TRIGGER), KitSprites.Icon.SETTINGS, text("tip"),
                b -> press(Screen.hasControlDown(), Screen.hasShiftDown())) {
            private Tooltip held;

            @Override
            protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
                // The cog's own tooltip would be drawn across the open popover: the cursor and the focus are still on the cog.
                if (popover.isOpen() && getTooltip() != null) {
                    held = getTooltip();
                    setTooltip(null);
                } else if (!popover.isOpen() && held != null) {
                    setTooltip(held);
                    held = null;
                }
                // A screen that keeps its widgets (owo) loses the registration when it is initialised again after a sub-screen.
                popovers.register(screen, KitDisplayMenu.this);
                super.renderWidget(gg, mouseX, mouseY, partialTick);
            }
        };
        // The shortcuts go in the hover tooltip; the button's own message stays the short title (narration, screen readers).
        trigger.setTooltip(Tooltip.create(Component.empty().append(text("tip")).append("\n").append(text("tip.ctrl"))
                .append("\n").append(text("tip.shift"))));
        if (popovers.takeReopen(screen))
            popover.open(trigger, KitPopover.Side.BELOW, screen.width, screen.height);
        return trigger;
    }

    /** A theme choice: the sun or moon icon, then the word. */
    private static final class ThemeChoice extends KitButton {
        private final KitSprites.Icon icon;

        ThemeChoice(Supplier<GuiKitTheme> theme, int w, Component label, KitSprites.Icon icon, OnPress onPress) {
            super(theme, 0, 0, w, ROW_H, label, false, onPress);
            this.icon = icon;
        }

        @Override
        protected void renderLabel(GuiGraphics gg, int color, int yOff) {
            GuiKitTheme t = theme();
            Font font = Minecraft.getInstance().font;
            Component msg = getMessage();
            int iconW = 16;
            int gap = 2;
            int startX = getX() + Math.max(3, (width - iconW - gap - font.width(msg)) / 2);
            int textY = getY() + (height - 7) / 2 + yOff;
            KitSprites.drawIcon(gg, t, icon, startX, getY() + (height - 16) / 2 + yOff, color);
            GuiKitTheme.drawClippedText(gg, font, msg, startX + iconW + gap, getX() + width - 3, textY, color, false);
        }
    }

    /**
     * What a press of the cog does: plain opens the popover, Ctrl flips light/dark at once, Shift steps to the next GUI scale.
     * Public for a screen that draws its own cog, and for dev checks.
     */
    public void press(boolean ctrl, boolean shift) {
        if (ctrl) {
            onTheme.accept(theme.get().dark ? GuiKitTheme.Mode.LIGHT : GuiKitTheme.Mode.DARK);
        } else if (shift) {
            int steps = steps();
            int at = indexOf(binding.get(), steps - 1);
            setScaleStep(at >= steps ? 0 : at + 1);
        } else {
            popover.toggle(trigger, KitPopover.Side.BELOW, screen.width, screen.height);
        }
    }

    // ---- scale steps: 0 = Game, 1 = Auto, n >= 2 = fixed (n - 1)x ----

    /** The last step the slider offers on this window. */
    private int steps() {
        return 1 + Math.min(binding.maxScale(), KitScale.windowMax());
    }

    private static int indexOf(int saved, int maxScale) {
        if (saved == KitScale.GAME)
            return 0;
        if (saved == KitScale.AUTO)
            return 1;
        return Math.min(saved, maxScale) + 1;
    }

    /** The slider step for a saved scale. */
    public static int stepOf(int saved) {
        return indexOf(saved, Integer.MAX_VALUE - 1);
    }

    private static int savedOf(int index) {
        return index == 0 ? KitScale.GAME : index == 1 ? KitScale.AUTO : index - 1;
    }

    private static String stepLabel(int index) {
        return switch (index) {
            case 0 -> text("scale.game").getString();
            case 1 -> text("scale.auto").getString();
            default -> (index - 1) + "x";
        };
    }

    private void setScaleStep(int index) {
        scale.setValue(index);
        commitScale(index);
    }

    private void commitScale(int index) {
        binding.set(savedOf(index));
        popovers.reopenNext(popover.isOpen() ? screen : null);
        KitScale.apply();
        // A rebuilt screen has asked by now. If the scale did not change, nobody has, and the menu must not open by itself later.
        popovers.reopenNext(null);
    }

    // ---- hooks for dev checks ----

    public String devScaleLabel() {
        return stepLabel(scale.value());
    }

    /** Whether the slider offers this saved scale on this window. */
    public boolean devOffers(int saved) {
        return stepOf(saved) <= steps();
    }

    public KitIconButton devTrigger() {
        return trigger;
    }

    public List<KitButton> devThemeButtons() {
        return List.of(light, dark);
    }

    public KitSwitch devGlass() {
        return glass;
    }

    /** The blur slider; null when the mod does not blur. */
    public KitTrackSlider devBlurSlider() {
        return blur;
    }

    public KitTrackSlider devScaleSlider() {
        return scale;
    }

    /** Moves the scale slider to a step and runs the same commit a mouse release does. */
    public void devSetScaleStep(int index) {
        setScaleStep(index);
    }
}
