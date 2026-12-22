package io.github.watdafawx.foxui;

import com.mojang.blaze3d.platform.Window;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

/**
 * A GUI scale per screen that is separate from the game's. Minecraft keeps one scale on the window, so this swaps it while a
 * {@link KitScaled} screen is open. The mod calls {@link #onOpening} before a new screen lays itself out, so it starts at the right
 * size, and {@link #onTick} every client tick, which covers a window resize, an options change, a cancelled opening and a close to
 * the world.
 *
 * <p>Saved values: {@link #GAME} follows the game, {@link #AUTO} picks the largest scale that leaves the screen its
 * {@link KitScaleBinding#autoScale fit size}, {@code n} is a fixed scale (the window still caps it, like the vanilla option).
 *
 * <p>There is one window, so this state is shared by every mod on purpose. All of them find the same scale for a screen, so any
 * number of mods may call the hooks, in any order. A scale that no kit screen set is never touched.
 */
public final class KitScale {
    public static final int GAME = 0;
    public static final int AUTO = -1;
    private static final int MAX_AUTO = 8;

    /** The window may be at a kit screen's scale, so the game's has to be put back. */
    private static boolean swapped;

    private KitScale() {
    }

    /** Call before a screen opens, or closes (with {@code null}, where the loader can tell). */
    public static void onOpening(@Nullable Screen next) {
        settle(next, false);
    }

    /** Call every client tick. */
    public static void onTick() {
        settle(Minecraft.getInstance().screen, true);
    }

    /** Applies the open screen's scale at once, after the player changed it. The screen is laid out again if the scale differs. */
    public static void apply() {
        settle(Minecraft.getInstance().screen, true);
    }

    /** @param shown the screen is the current one, so it has to be laid out again when the scale changes */
    private static void settle(@Nullable Screen screen, boolean shown) {
        Minecraft mc = Minecraft.getInstance();
        Window w = mc.getWindow();
        KitScaleBinding binding = screen instanceof KitScaled scaled ? scaled.scaleBinding() : null;
        int saved = binding == null ? GAME : binding.get();

        double want;
        if (saved != GAME) {
            want = saved == AUTO ? binding.autoScale(w.getWidth(), w.getHeight()) : w.calculateScale(saved, mc.isEnforceUnicode());
            swapped = true;
        } else if (swapped) {
            want = w.calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode());
            swapped = false;
        } else {
            return;
        }

        if (w.getGuiScale() == want)
            return;
        if (shown && screen == null) {
            mc.resizeDisplay();
            return;
        }
        w.setGuiScale(want);
        if (shown)
            screen.resize(mc, w.getGuiScaledWidth(), w.getGuiScaledHeight());
    }

    /** Largest whole scale with at least {@code fitW} x {@code fitH} GUI pixels; never below 1. */
    public static int autoScale(int framebufferW, int framebufferH, int fitW, int fitH) {
        int s = 1;
        while (s < MAX_AUTO && framebufferW / (s + 1) >= fitW && framebufferH / (s + 1) >= fitH)
            s++;
        return s;
    }

    /** The scale Auto would pick for this window and fit size. */
    public static int autoFor(int fitW, int fitH) {
        Window w = Minecraft.getInstance().getWindow();
        return autoScale(w.getWidth(), w.getHeight(), fitW, fitH);
    }

    /** The largest scale the window allows (what the vanilla option calls Auto). */
    public static int windowMax() {
        Minecraft mc = Minecraft.getInstance();
        return mc.getWindow().calculateScale(0, mc.isEnforceUnicode());
    }
}
