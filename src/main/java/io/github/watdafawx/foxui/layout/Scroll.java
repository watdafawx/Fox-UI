package io.github.watdafawx.foxui.layout;

import java.util.List;
import java.util.function.Supplier;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import io.github.watdafawx.foxui.GuiKitTheme;
import io.github.watdafawx.foxui.KitScrollbar;

/**
 * A vertical scroll over one child. The position stays when the child is cleared and filled again, and is only brought back in
 * range at the next layout. Its sizes must not be {@link Size#content()} vertically, or there is nothing to scroll.
 */
public class Scroll extends Node {
    /** The part of the screen the scroll being drawn shows; render thread only. */
    static int viewTop = Integer.MIN_VALUE, viewBottom = Integer.MAX_VALUE;

    private final Supplier<GuiKitTheme> theme;
    private final Node child;
    private double offset;
    private int max;
    private int step = 15;
    private boolean dragging;
    private double grab;

    public Scroll(Supplier<GuiKitTheme> theme, Size horizontal, Size vertical, Node child) {
        super(horizontal, vertical);
        this.theme = theme;
        this.child = child;
        child.parent = this;
    }

    /** Pixels per wheel notch. */
    public Scroll step(int pixels) {
        this.step = pixels;
        return this;
    }

    public double offset() {
        return offset;
    }

    public int maxOffset() {
        return max;
    }

    public void scrollTo(double pixels) {
        if (height() == 0) { // not laid out yet, so there is no range: the first layout brings it in
            offset = Math.max(0, pixels);
            return;
        }
        double next = Mth.clamp(pixels, 0, max);
        if (next != offset) {
            offset = next;
            invalidate();
        }
    }

    /** Scrolls just far enough to show that rectangle. */
    public void reveal(int top, int height) {
        if (top < y())
            scrollTo(offset - (y() - top));
        else if (top + height > y() + height())
            scrollTo(offset + Math.min(top - y(), top + height - y() - height()));
    }

    @Override
    public List<Node> children() {
        return List.of(child);
    }

    @Override
    protected int contentWidth(int available) {
        return child.measureWidth(available);
    }

    @Override
    protected void arrangeContent(int x, int y, int width, int height) {
        int w = child.measureWidth(width);
        int h = child.measureHeight(w, height);
        if (h > height) { // make room for the bar
            w = child.measureWidth(width - KitScrollbar.SMALL_W - 1);
            h = child.measureHeight(w, height);
        }
        max = Math.max(0, h - height);
        offset = Mth.clamp(offset, 0, max);
        child.arrange(x, y - (int) offset, w, h);
    }

    @Override
    boolean clips(double px, double py) {
        return !contains(px, py);
    }

    private int barX() {
        return x() + width() - KitScrollbar.SMALL_W;
    }

    private int thumbY() {
        return max == 0 ? y() : y() + (int) Math.round((height() - KitScrollbar.THUMB_H) * offset / max);
    }

    private void dragTo(double mouseY) {
        double span = Math.max(1, height() - KitScrollbar.THUMB_H);
        scrollTo((mouseY - grab - y()) / span * max);
    }

    @Override
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        gg.enableScissor(x(), y(), x() + width(), y() + height());
        boolean inside = contains(mouseX, mouseY);
        int top = viewTop, bottom = viewBottom;
        viewTop = Math.max(top, y());
        viewBottom = Math.min(bottom, y() + height());
        try {
            child.render(gg, inside ? mouseX : -1, inside ? mouseY : -1, partialTick);
        } finally {
            viewTop = top;
            viewBottom = bottom;
        }
        gg.disableScissor();
        if (max > 0)
            KitScrollbar.paint(gg, theme.get(), barX(), y(), KitScrollbar.SMALL_W, height(), thumbY(), true,
                    dragging || (mouseX >= barX() && inside));
    }

    /** The bar comes before the child: a press on it never reaches a row underneath. */
    boolean pressBar(double mouseX, double mouseY, int button) {
        if (button != 0 || max == 0 || mouseX < barX() || !contains(mouseX, mouseY))
            return false;
        dragging = true;
        boolean onThumb = mouseY >= thumbY() && mouseY < thumbY() + KitScrollbar.THUMB_H;
        grab = onThumb ? mouseY - thumbY() : KitScrollbar.THUMB_H / 2.0;
        dragTo(mouseY);
        return true;
    }

    @Override
    public void mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (dragging)
            dragTo(mouseY);
    }

    @Override
    public void mouseReleased(double mouseX, double mouseY, int button) {
        dragging = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (max == 0 || scrollY == 0)
            return false;
        scrollTo(offset - scrollY * step);
        return true;
    }
}
