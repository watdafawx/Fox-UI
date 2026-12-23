package io.github.watdafawx.foxui;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import org.jetbrains.annotations.Nullable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * Draws and feeds input to the open {@link KitPopover} of a screen. Each mod keeps one instance of its own (a {@code static final}
 * field) and routes its loader's screen events or mixins into it. Several mods share one copy of Fox UI at runtime; since an
 * instance knows only the popovers its own mod attached, no mod draws, feeds or drops another's.
 *
 * <p>The mod calls, for every screen:
 * <ul>
 *   <li>{@link #forget} before a screen is built or rebuilt, and when it closes (a closed screen would otherwise stay in memory)</li>
 *   <li>{@link #render} after the screen and its tooltips are drawn</li>
 *   <li>the input methods before the screen gets the event, which it must not get when they return true</li>
 * </ul>
 * Call the input methods even while no popover is open: the release of a click that closed one is taken here too.
 * Render thread only.
 */
public final class KitPopovers {
    private static final class Entry {
        final List<KitPopover> popovers = new ArrayList<>();
        @Nullable KitDisplayMenu menu;
    }

    private final Map<Screen, Entry> byScreen = new WeakHashMap<>();
    /** The kind of screen whose display menu reopens when it is next built. */
    private @Nullable Class<?> reopen;
    /** Mouse buttons (one bit each) whose press a popover took, and the screen it happened on. */
    private int pressed;
    private WeakReference<Screen> pressedOn = new WeakReference<>(null);

    // ---- registration ----

    void register(Screen screen, KitPopover popover) {
        List<KitPopover> list = byScreen.computeIfAbsent(screen, s -> new Entry()).popovers;
        if (!list.contains(popover))
            list.add(popover);
    }

    /** Registers a screen's display menu, in place of the one it had. */
    void register(Screen screen, KitDisplayMenu menu) {
        Entry entry = byScreen.computeIfAbsent(screen, s -> new Entry());
        if (entry.menu != null && entry.menu != menu)
            entry.popovers.remove(entry.menu.popover);
        entry.menu = menu;
        register(screen, menu.popover);
    }

    /** Drops a screen's popovers: it is about to be (re)built, and {@code init()} attaches fresh ones, or it has closed. */
    public void forget(Screen screen) {
        byScreen.remove(screen);
    }

    void reopenNext(@Nullable Screen screen) {
        reopen = screen == null ? null : screen.getClass();
    }

    /** Whether the display menu being built for this screen has to open again; asks once. */
    boolean takeReopen(Screen screen) {
        if (reopen != screen.getClass())
            return false;
        reopen = null;
        return true;
    }

    // ---- queries ----

    /** The open popover of a screen, or null. */
    public @Nullable KitPopover open(@Nullable Screen screen) {
        Entry entry = screen == null ? null : byScreen.get(screen);
        if (entry == null)
            return null;

        for (KitPopover p : entry.popovers)
            if (p.isOpen())
                return p;
        return null;
    }

    /** Whether the current screen has an open popover. */
    public boolean anyOpen() {
        return open(Minecraft.getInstance().screen) != null;
    }

    /** The display menu of a screen, or null. */
    public @Nullable KitDisplayMenu menu(@Nullable Screen screen) {
        Entry entry = screen == null ? null : byScreen.get(screen);
        return entry == null ? null : entry.menu;
    }

    // ---- hooks ----

    public void render(Screen screen, GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        Entry entry = byScreen.get(screen);
        if (entry == null)
            return;

        for (KitPopover p : entry.popovers)
            p.render(gg, mouseX, mouseY, partialTick);

        if (screen instanceof AbstractContainerScreen<?> container && open(screen) != null)
            drawCarried(gg, container.getMenu().getCarried(), mouseX, mouseY);
    }

    /** The screen drew the held stack before the popover, which would cover its icon but not its count: draw it again on top. */
    private static void drawCarried(GuiGraphics gg, ItemStack carried, int mouseX, int mouseY) {
        if (carried.isEmpty())
            return;

        gg.pose().pushPose();
        gg.pose().translate(0.0F, 0.0F, 600.0F);
        gg.renderItem(carried, mouseX - 8, mouseY - 8);
        gg.renderItemDecorations(Minecraft.getInstance().font, carried, mouseX - 8, mouseY - 8);
        gg.pose().popPose();
    }

    public boolean mouseClicked(Screen screen, double x, double y, int button) {
        pressed &= ~(1 << button);
        KitPopover p = open(screen);
        if (p == null || !p.mouseClicked(x, y, button))
            return false;

        if (pressedOn.get() != screen) {
            pressed = 0;
            pressedOn = new WeakReference<>(screen);
        }
        pressed |= 1 << button;
        return true;
    }

    /** Also true for the release of a press that closed the popover: a container would drop the carried item on it. */
    public boolean mouseReleased(Screen screen, double x, double y, int button) {
        boolean ours = tookPress(screen, button);
        pressed &= ~(1 << button);
        KitPopover p = open(screen);
        return p != null && p.mouseReleased(x, y, button) || ours;
    }

    public boolean mouseDragged(Screen screen, double x, double y, int button, double dx, double dy) {
        KitPopover p = open(screen);
        return p != null && p.mouseDragged(x, y, button, dx, dy) || tookPress(screen, button);
    }

    public boolean mouseScrolled(Screen screen, double x, double y, double sx, double sy) {
        KitPopover p = open(screen);
        return p != null && p.mouseScrolled(x, y, sx, sy);
    }

    public boolean keyPressed(Screen screen, int key, int scan, int mods) {
        KitPopover p = open(screen);
        return p != null && p.keyPressed(key, scan, mods);
    }

    public boolean charTyped(Screen screen, char c, int mods) {
        KitPopover p = open(screen);
        return p != null && p.charTyped(c, mods);
    }

    private boolean tookPress(Screen screen, int button) {
        return (pressed & 1 << button) != 0 && pressedOn.get() == screen;
    }

    /** For dev checks: a left press and release at a point, delivered the way the hooks deliver them. */
    public void click(Screen screen, double x, double y) {
        if (!mouseClicked(screen, x, y, 0))
            screen.mouseClicked(x, y, 0);
        if (!mouseReleased(screen, x, y, 0))
            screen.mouseReleased(x, y, 0);
    }
}
