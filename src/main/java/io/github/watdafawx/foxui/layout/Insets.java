package io.github.watdafawx.foxui.layout;

/** Space around or inside a {@link Node}, in pixels. */
public record Insets(int top, int bottom, int left, int right) {
    public static final Insets NONE = new Insets(0, 0, 0, 0);

    public static Insets of(int top, int bottom, int left, int right) {
        return new Insets(top, bottom, left, right);
    }

    public static Insets of(int all) {
        return new Insets(all, all, all, all);
    }

    public static Insets horizontal(int each) {
        return new Insets(0, 0, each, each);
    }

    public static Insets vertical(int each) {
        return new Insets(each, each, 0, 0);
    }

    public static Insets top(int pixels) {
        return new Insets(pixels, 0, 0, 0);
    }

    public static Insets bottom(int pixels) {
        return new Insets(0, pixels, 0, 0);
    }

    public static Insets left(int pixels) {
        return new Insets(0, 0, pixels, 0);
    }

    public static Insets right(int pixels) {
        return new Insets(0, 0, 0, pixels);
    }

    public int width() {
        return left + right;
    }

    public int height() {
        return top + bottom;
    }
}
