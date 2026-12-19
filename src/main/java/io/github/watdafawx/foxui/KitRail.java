package io.github.watdafawx.foxui;

import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;

/**
 * Lays out a rail of {@link KitRailButton}s, vertical or horizontal, and draws the recessed gutter that groups them. Each button
 * added takes the next slot and the next zebra index, so neighbours alternate tone. Plates are separated by 1 px of gutter, and
 * the gutter is 2 px thicker than the plates on each side (1 px rim, 1 px of room).
 *
 * <p>Typical use, in {@code init()} and the screen's background:
 * <pre>
 * rail = new KitRail(() -> theme, KitRail.Orientation.VERTICAL, x, y, 24, KitRail.Edge.RIGHT);
 * rail.add(KitRailButton.item(...), 18);   // the second argument is the plate's length along the rail
 * rail.gap(4);                             // a visible break between groups
 * ...
 * // renderBackground: rail.render(gg);   (the buttons draw themselves as widgets)
 * </pre>
 * {@code width} is the rail's outer size across it (gutter included). Since 1.2.1.
 */
public final class KitRail {
    /** Rim plus room between the gutter's outer edge and the plates. */
    public static final int INSET = 2;
    /** Gutter showing between two neighbouring plates. */
    public static final int GAP = 1;

    public enum Orientation { VERTICAL, HORIZONTAL }

    /** The side of the rail that faces the content: where a selected plate puts its bar. */
    public enum Edge { LEFT, RIGHT, TOP, BOTTOM }

    private final Supplier<GuiKitTheme> themeSupplier;
    private final Orientation orientation;
    private final Edge edge;
    private final int x;
    private final int y;
    private final int across;
    private int cursor = INSET;
    private int count;
    private int zebra;
    private boolean first = true;

    /**
     * @param across the rail's outer size across it: width when vertical, height when horizontal
     * @param edge   the side facing the content (RIGHT for a rail at the left edge of a panel)
     */
    public KitRail(Supplier<GuiKitTheme> themeSupplier, Orientation orientation, int x, int y, int across, Edge edge) {
        this.themeSupplier = themeSupplier;
        this.orientation = orientation;
        this.x = x;
        this.y = y;
        this.across = across;
        this.edge = edge;
    }

    /** Places {@code button} in the next slot, {@code along} px long, with the next zebra index. Returns it for adding as a widget. */
    public <T extends KitRailButton> T add(T button, int along) {
        if (!first)
            cursor += GAP;
        first = false;
        int plate = across - 2 * INSET;
        if (orientation == Orientation.VERTICAL) {
            button.setX(x + INSET);
            button.setY(y + cursor);
            button.setWidth(plate);
            button.setHeight(along);
        } else {
            button.setX(x + cursor);
            button.setY(y + INSET);
            button.setWidth(along);
            button.setHeight(plate);
        }
        button.place(zebra++, edge);
        cursor += along;
        count++;
        return button;
    }

    /** Extra room before the next plate, to separate groups. */
    public KitRail gap(int px) {
        cursor += px;
        return this;
    }

    /** The rail's outer length along it, gutter included, for the plates added so far. */
    public int length() {
        return cursor + INSET;
    }

    public int width() {
        return orientation == Orientation.VERTICAL ? across : length();
    }

    public int height() {
        return orientation == Orientation.VERTICAL ? length() : across;
    }

    public int count() {
        return count;
    }

    /** Draws the gutter; call it from the screen's background, before the widgets. */
    public void render(GuiGraphics gg) {
        if (count == 0)
            return;
        themeSupplier.get().drawRailGutter(gg, x, y, width(), height());
    }
}
