package io.github.watdafawx.foxui.layout;

/** How one axis of a {@link Node} is sized. */
public record Size(Kind kind, int value) {
    public enum Kind { FIXED, FILL, CONTENT, EXPAND }

    private static final Size CONTENT = new Size(Kind.CONTENT, 0);

    /** Exactly this many pixels. */
    public static Size fixed(int pixels) {
        return new Size(Kind.FIXED, pixels);
    }

    /** This percentage of the space the parent offers. */
    public static Size fill(int percent) {
        return new Size(Kind.FILL, percent);
    }

    /** The whole space the parent offers. */
    public static Size fill() {
        return fill(100);
    }

    /** As big as what is inside. */
    public static Size content() {
        return CONTENT;
    }

    /** A share of what the siblings leave over, along the parent's direction; across it, the same as {@link #fill()}. */
    public static Size expand(int weight) {
        return new Size(Kind.EXPAND, Math.max(1, weight));
    }

    public static Size expand() {
        return expand(1);
    }
}
