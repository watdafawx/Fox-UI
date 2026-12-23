package io.github.watdafawx.foxui.layout;

import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import io.github.watdafawx.foxui.GuiKitTheme;
import io.github.watdafawx.foxui.KitScalePrefs;

/**
 * A column the player resizes on screen by dragging its edges or corners: a window of its own size, apart from the GUI scale.
 * Right-clicking an edge goes back to the default size. It keeps itself inside its parent and above its minimum, and must sit
 * <em>centred</em> in that parent (both edges move together while one is dragged).
 *
 * <p>Its children usually depend on its size, so give it a {@link #content} filler: it is run whenever the inner size changes,
 * on a box emptied for it. {@link LayoutView} does the mouse handling.
 */
public class ResizableBox extends Box {
    /** Default width or height meaning "all the room there is". */
    public static final int MAX = Integer.MAX_VALUE;
    /** How far to either side of an edge it can be grabbed. */
    private static final int GRAB = 3;
    /** The corner grip's square, inside the bottom right corner. */
    private static final int GRIP = 7;

    static final int LEFT = 1, RIGHT = 2, TOP = 4, BOTTOM = 8;

    /** Where the chosen size is kept. A value of 0 means the default on that axis. */
    public interface Memory {
        int width();

        int height();

        void save(int width, int height);

        /** A size stored as {@code window.<key>} in {@code prefs}. */
        static Memory of(KitScalePrefs prefs, String key) {
            String name = "window." + key;
            return new Memory() {
                private int part(int i) {
                    String[] parts = prefs.getString(name, "0,0").split(",");
                    try {
                        return parts.length == 2 ? Math.max(0, Integer.parseInt(parts[i].trim())) : 0;
                    } catch (NumberFormatException ex) {
                        return 0;
                    }
                }

                @Override
                public int width() {
                    return part(0);
                }

                @Override
                public int height() {
                    return part(1);
                }

                @Override
                public void save(int width, int height) {
                    prefs.setString(name, width + "," + height);
                }
            };
        }
    }

    /** Puts the children into the emptied box, which has {@code width} by {@code height} pixels inside its padding. */
    @FunctionalInterface
    public interface Filler {
        void fill(Box box, int width, int height);
    }

    private final Supplier<GuiKitTheme> theme;
    private final Memory memory;
    private final int defaultWidth, defaultHeight, minWidth, minHeight;
    private int keep = 8;
    private @Nullable Filler filler;
    private @Nullable Component hint;
    /** The chosen size, 0 for the default; may be more than what currently fits. */
    private int wantedWidth, wantedHeight;
    private int availableWidth, availableHeight;
    private int builtWidth = -1, builtHeight = -1;
    private int dragging;
    private double startX, startY;
    private int startWidth, startHeight;

    public ResizableBox(Supplier<GuiKitTheme> theme, Memory memory, int defaultWidth, int defaultHeight, int minWidth, int minHeight) {
        super(Flow.COLUMN, Size.content(), Size.content());
        this.theme = theme;
        this.memory = memory;
        this.defaultWidth = defaultWidth;
        this.defaultHeight = defaultHeight;
        this.minWidth = minWidth;
        this.minHeight = minHeight;
        this.wantedWidth = memory.width();
        this.wantedHeight = memory.height();
    }

    /** Pixels always left free around the box (8 unless set). */
    public ResizableBox keepClear(int pixels) {
        this.keep = pixels;
        invalidate();
        return this;
    }

    /** A tooltip shown on the edges, to say they can be dragged. */
    public ResizableBox hint(@Nullable Component hint) {
        this.hint = hint;
        return this;
    }

    @Nullable Component hint() {
        return hint;
    }

    public ResizableBox content(Filler filler) {
        this.filler = filler;
        builtWidth = -1;
        invalidate();
        return this;
    }

    /** Runs the filler again, for when what it shows changed. */
    public void rebuild() {
        if (filler == null || builtWidth < 0)
            return; // the first layout fills it
        clear();
        filler.fill(this, builtWidth, builtHeight);
    }

    private static int fit(int wanted, int fallback, int min, int max) {
        return Math.max(Math.min(min, max), Math.min(wanted > 0 ? wanted : fallback, max));
    }

    private int maxWidth() {
        return Math.max(0, availableWidth - 2 * keep);
    }

    private int maxHeight() {
        return Math.max(0, availableHeight - 2 * keep);
    }

    @Override
    int measureWidth(int available) {
        availableWidth = available;
        return fit(wantedWidth, defaultWidth, minWidth, maxWidth());
    }

    @Override
    int measureHeight(int width, int available) {
        availableHeight = available;
        return fit(wantedHeight, defaultHeight, minHeight, maxHeight());
    }

    @Override
    protected void arrangeContent(int x, int y, int width, int height) {
        if (filler != null && (width != builtWidth || height != builtHeight)) {
            builtWidth = width;
            builtHeight = height;
            clear();
            filler.fill(this, width, height);
        }
        super.arrangeContent(x, y, width, height);
    }

    // ---- dragging ----

    /** Which edges the point grabs, as bits; 0 for none. */
    int edgesAt(double px, double py) {
        int l = x(), t = y(), r = l + width(), b = t + height();
        if (px >= r - GRIP && px < r + GRAB && py >= b - GRIP && py < b + GRAB)
            return RIGHT | BOTTOM;
        if (px < l - GRAB || px >= r + GRAB || py < t - GRAB || py >= b + GRAB)
            return 0;
        int edges = px < l + GRAB ? LEFT : px >= r - GRAB ? RIGHT : 0;
        return edges | (py < t + GRAB ? TOP : py >= b - GRAB ? BOTTOM : 0);
    }

    /** A press on an edge: the left button starts a drag, the right one restores the default size. */
    boolean pressEdge(double px, double py, int button) {
        int edges = edgesAt(px, py);
        if (edges == 0 || button > 1)
            return false;
        if (button == 1) {
            wantedWidth = (edges & (LEFT | RIGHT)) != 0 ? 0 : wantedWidth;
            wantedHeight = (edges & (TOP | BOTTOM)) != 0 ? 0 : wantedHeight;
            memory.save(wantedWidth, wantedHeight);
            invalidate();
            return true;
        }
        dragging = edges;
        startX = px;
        startY = py;
        startWidth = width();
        startHeight = height();
        return true;
    }

    @Override
    public void mouseDragged(double px, double py, int button, double dragX, double dragY) {
        if (dragging == 0)
            return;
        // Centred: the far edge moves the other way, so the size changes by twice the distance
        if ((dragging & (LEFT | RIGHT)) != 0) {
            int by = (int) Math.round((px - startX) * 2) * ((dragging & LEFT) != 0 ? -1 : 1);
            wantedWidth = dragged(startWidth + by, minWidth, maxWidth());
        }
        if ((dragging & (TOP | BOTTOM)) != 0) {
            int by = (int) Math.round((py - startY) * 2) * ((dragging & TOP) != 0 ? -1 : 1);
            wantedHeight = dragged(startHeight + by, minHeight, maxHeight());
        }
        invalidate();
    }

    /** Dragged all the way out is remembered as "all the room", so it still fills a bigger screen. */
    private static int dragged(int size, int min, int max) {
        return size >= max ? MAX : Math.max(1, Math.max(size, Math.min(min, max)));
    }

    @Override
    public void mouseReleased(double px, double py, int button) {
        if (dragging == 0)
            return;
        dragging = 0;
        memory.save(wantedWidth, wantedHeight);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        super.render(gg, mouseX, mouseY, partialTick);
        int edges = dragging != 0 ? dragging : edgesAt(mouseX, mouseY);
        int l = x(), t = y(), r = l + width(), b = t + height();
        int lit = theme.get().rowSelBorder;
        if ((edges & LEFT) != 0)
            gg.fill(l, t, l + 1, b, lit);
        if ((edges & RIGHT) != 0)
            gg.fill(r - 1, t, r, b, lit);
        if ((edges & TOP) != 0)
            gg.fill(l, t, r, t + 1, lit);
        if ((edges & BOTTOM) != 0)
            gg.fill(l, b - 1, r, b, lit);
        // The grip: three dots stepping into the corner
        int dot = edges == (RIGHT | BOTTOM) ? lit : 0xA0808080;
        for (int i = 0; i < 3; i++) {
            gg.fill(r - 3 - i * 2, b - 3, r - 2 - i * 2, b - 2, dot);
            gg.fill(r - 3, b - 3 - i * 2, r - 2, b - 2 - i * 2, dot);
        }
    }
}
