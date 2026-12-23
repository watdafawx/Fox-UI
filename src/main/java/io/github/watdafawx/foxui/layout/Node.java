package io.github.watdafawx.foxui.layout;

import java.util.List;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;

/**
 * One rectangle of a layout: a container, a text, a hosted widget, or anything drawn by hand (subclass and override
 * {@link #contentWidth}, {@link #contentHeight} and {@link #draw}). Put a tree of them on a screen with {@link LayoutView}.
 */
public class Node {
    /** A press on this node; return true to use it up. */
    @FunctionalInterface
    public interface Click {
        boolean click(double mouseX, double mouseY, int button);
    }

    /** A wheel turn over this node; return true to use it up. {@code amount} is positive for up. */
    @FunctionalInterface
    public interface Wheel {
        boolean turn(double amount);
    }

    Size horizontal = Size.content();
    Size vertical = Size.content();
    Insets margins = Insets.NONE;
    Insets padding = Insets.NONE;
    private @Nullable Surface surface;
    private @Nullable Component tooltip;
    private @Nullable Click click;
    private @Nullable Wheel wheel;
    private int tooltipWidth = 170;
    private @Nullable List<ClientTooltipComponent> help;
    private @Nullable String id;
    private @Nullable Runnable onEnter;
    private @Nullable Runnable onLeave;

    @Nullable Node parent;
    private boolean dirty = true;
    boolean hovered;
    private int x, y, w, h;

    public Node() {
    }

    public Node(Size horizontal, Size vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
    }

    public Node sizing(Size horizontal, Size vertical) {
        this.horizontal = horizontal;
        this.vertical = vertical;
        invalidate();
        return this;
    }

    public Node margins(Insets margins) {
        this.margins = margins;
        invalidate();
        return this;
    }

    public Node padding(Insets padding) {
        this.padding = padding;
        invalidate();
        return this;
    }

    /** A name to find this node by, for tests and tools. */
    public Node id(String id) {
        this.id = id;
        return this;
    }

    public @Nullable String id() {
        return id;
    }

    public Node surface(@Nullable Surface surface) {
        this.surface = surface;
        return this;
    }

    public Node tooltip(@Nullable Component tooltip) {
        this.tooltip = tooltip;
        return this;
    }

    /** A tooltip wrapped at {@code width} pixels instead of vanilla's 170. */
    public Node tooltip(@Nullable Component tooltip, int width) {
        this.tooltipWidth = width;
        return tooltip(tooltip);
    }

    int tooltipWidth() {
        return tooltipWidth;
    }

    /** Hover help made of text and pictures, shown instead of a {@link #tooltip}. */
    public Node help(@Nullable List<ClientTooltipComponent> lines) {
        this.help = lines;
        return this;
    }

    public @Nullable List<ClientTooltipComponent> help() {
        return help;
    }

    public Node onScroll(Wheel wheel) {
        this.wheel = wheel;
        return this;
    }

    public @Nullable Component tooltip() {
        return tooltip;
    }

    public Node onClick(Click click) {
        this.click = click;
        return this;
    }

    /** Runs when the mouse comes onto this node (or a child of it) and when it leaves. */
    public Node onHover(Runnable enter, Runnable leave) {
        this.onEnter = enter;
        this.onLeave = leave;
        return this;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    public int width() {
        return w;
    }

    public int height() {
        return h;
    }

    public boolean hovered() {
        return hovered;
    }

    public boolean contains(double px, double py) {
        return px >= x && px < x + w && py >= y && py < y + h;
    }

    /** Marks the tree for a new layout before it is next drawn or clicked. */
    public void invalidate() {
        for (Node n = this; n != null; n = n.parent)
            n.dirty = true;
    }

    boolean dirty() {
        return dirty;
    }

    // ---- layout ----

    /** The width this node wants when offered {@code available} pixels, margins already taken off. */
    int measureWidth(int available) {
        return Math.max(0, switch (horizontal.kind()) {
            case FIXED -> horizontal.value();
            case FILL -> available * horizontal.value() / 100;
            case EXPAND -> available;
            case CONTENT -> contentWidth(Math.max(0, available - padding.width())) + padding.width();
        });
    }

    /** The height this node wants at width {@code width}, when offered {@code available} pixels. */
    int measureHeight(int width, int available) {
        return Math.max(0, switch (vertical.kind()) {
            case FIXED -> vertical.value();
            case FILL -> available * vertical.value() / 100;
            case EXPAND -> available;
            case CONTENT -> contentHeight(Math.max(0, width - padding.width()), Math.max(0, available - padding.height()))
                    + padding.height();
        });
    }

    /** Gives this node its rectangle and places its children in it. */
    public final void arrange(int x, int y, int width, int height) {
        this.x = x;
        this.y = y;
        this.w = width;
        this.h = height;
        dirty = false;
        arrangeContent(x + padding.left(), y + padding.top(), Math.max(0, width - padding.width()),
                Math.max(0, height - padding.height()));
    }

    /** Natural width of the content, without padding. */
    protected int contentWidth(int available) {
        return 0;
    }

    /** Natural height of the content at that width, without padding. */
    protected int contentHeight(int width, int available) {
        return 0;
    }

    /** Places what is inside, within the padding. */
    protected void arrangeContent(int x, int y, int width, int height) {
    }

    // ---- drawing and input ----

    public List<Node> children() {
        return List.of();
    }

    /** Draws the surface, then this node's own content, then its children. */
    public void render(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (surface != null)
            surface.draw(gg, x, y, w, h);
        draw(gg, mouseX, mouseY, partialTick);
        for (Node child : children()) {
            // Rows scrolled out of sight are not drawn: a long list costs what is on screen
            if (child.h > 0 && (child.y + child.h <= Scroll.viewTop || child.y >= Scroll.viewBottom))
                continue;
            child.render(gg, mouseX, mouseY, partialTick);
        }
    }

    protected void draw(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
    }

    /** A point outside this area cannot reach the children (a scrolled list). */
    boolean clips(double px, double py) {
        return false;
    }

    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        return click != null && click.click(mouseX, mouseY, button);
    }

    /** Sent to the node that used up the press. */
    public void mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
    }

    public void mouseReleased(double mouseX, double mouseY, int button) {
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return wheel != null && scrollY != 0 && wheel.turn(scrollY);
    }

    final void setHovered(boolean hovered) {
        if (this.hovered == hovered)
            return;
        this.hovered = hovered;
        Runnable run = hovered ? onEnter : onLeave;
        if (run != null)
            run.run();
    }
}
