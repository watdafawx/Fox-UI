package io.github.watdafawx.foxui;

/**
 * Lets the player drag a panel around its screen. The panel keeps its own default place; this remembers how far it was
 * moved from there, keeps it on screen, and saves that in {@code drag.<key>}.
 *
 * <p>In the screen: take the position from {@link #x} and {@link #y}, call {@link #press} after the widgets had their
 * click, {@link #drag} from {@code mouseDragged} (rebuild the widgets when it returns true) and {@link #release}.
 * A right click on the panel puts it back.
 */
public final class KitWindowDrag {
    private final KitScalePrefs prefs;
    private final String name;
    private int dx, dy;
    private boolean held;
    private double grabX, grabY;

    public KitWindowDrag(KitScalePrefs prefs, String key) {
        this.prefs = prefs;
        name = "drag." + key;

        String[] parts = prefs.getString(name, "0,0").split(",");
        try {
            if (parts.length == 2) {
                dx = Integer.parseInt(parts[0].trim());
                dy = Integer.parseInt(parts[1].trim());
            }
        } catch (NumberFormatException ex) {
            dx = dy = 0;
        }
    }

    /** The panel's left edge for a default of {@code home}, held inside the screen. */
    public int x(int home, int panelWidth, int screenWidth) {
        return clamp(home + dx, screenWidth - panelWidth);
    }

    public int y(int home, int panelHeight, int screenHeight) {
        return clamp(home + dy, screenHeight - panelHeight);
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(value, max));
    }

    /**
     * A click that no widget took. Returns true if it was on the panel: the left button starts a drag, the right one puts
     * the panel back (the screen should then rebuild).
     */
    public boolean press(double mouseX, double mouseY, int button, int left, int top, int width, int height) {
        if (mouseX < left || mouseX >= left + width || mouseY < top || mouseY >= top + height)
            return false;

        if (button == 1) {
            dx = dy = 0;
            save();
            return true;
        }

        if (button != 0)
            return false;

        held = true;
        grabX = mouseX - left;
        grabY = mouseY - top;
        return true;
    }

    /** Moves a held panel. {@code homeX}/{@code homeY} are its default place. Returns true if it moved. */
    public boolean drag(double mouseX, double mouseY, int homeX, int homeY, int width, int height, int screenWidth, int screenHeight) {
        if (!held)
            return false;

        int nextX = clamp((int) Math.round(mouseX - grabX), screenWidth - width) - homeX;
        int nextY = clamp((int) Math.round(mouseY - grabY), screenHeight - height) - homeY;

        if (nextX == dx && nextY == dy)
            return false;

        dx = nextX;
        dy = nextY;
        return true;
    }

    public boolean held() {
        return held;
    }

    public void release() {
        if (held) {
            held = false;
            save();
        }
    }

    private void save() {
        prefs.setString(name, dx + "," + dy);
    }
}
