package io.github.watdafawx.foxui;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * A small floating panel anchored to a widget, with a caret pointing at it: the kit's popover (settings flyout, "more" menu,
 * a quick picker). Themed with {@link GuiKitTheme#drawPopover} (nearly solid under Frosted Glass), drawn above everything the
 * screen draws.
 *
 * <p><b>Using it in a screen</b>: call {@link #attach} in {@code init()} with the mod's own {@link KitPopovers}, which then draws it
 * after the screen and offers it mouse and key events while it is open (Esc closes it first).
 * <pre>{@code
 * pop = new KitPopover(this::currentTheme, 140, 0).title(Component.literal("Options")).attach(MyKit.POPOVERS, this);
 * pop.addMenuItem(Component.literal("Rename"), () -> ...);          // or pop.add(widget, relX, relY) / pop.content(renderer)
 * // wherever the trigger is pressed:
 * pop.toggle(triggerButton, KitPopover.Side.BELOW, width, height);
 * }</pre>
 *
 * <p>While open it takes all mouse input: a click outside closes it and goes no further (a click on the trigger therefore just
 * closes it, which is what {@link #toggle} relies on). Keys go to the focused child; one it does not use still reaches the screen,
 * unless that child is a text field. The popover flips to the opposite side when the preferred one does not fit, and slides along
 * the edge to stay on screen; the caret keeps pointing at the anchor either way. Opened on a widget, it follows that widget when a
 * layout moves it.
 */
public class KitPopover extends AbstractWidget {
    /** Which side of the anchor the popover prefers. */
    public enum Side {
        BELOW, ABOVE, RIGHT, LEFT;

        Side opposite() {
            return switch (this) {
                case BELOW -> ABOVE;
                case ABOVE -> BELOW;
                case RIGHT -> LEFT;
                case LEFT -> RIGHT;
            };
        }

        boolean vertical() {
            return this == BELOW || this == ABOVE;
        }
    }

    /** Draws free-form content; {@code (x, y)} is the content origin and {@code w}/{@code h} its size. */
    @FunctionalInterface
    public interface Content {
        void render(GuiGraphics gg, GuiKitTheme theme, Font font, int x, int y, int w, int h, int mouseX, int mouseY);
    }

    public static final int PAD = 6;
    public static final int CARET = 5;
    private static final int GAP = CARET + 1;
    private static final int MARGIN = 4;
    private static final int TITLE_H = 14;
    private static final int ITEM_H = 18;
    private static final int ITEM_GAP = 2;

    private record Child(AbstractWidget widget, int rx, int ry) {
    }

    private final Supplier<GuiKitTheme> themeSupplier;
    private final List<Child> children = new ArrayList<>();
    private @Nullable Component title;
    private @Nullable Content content;
    private @Nullable Runnable onClosed;
    private int contentW;
    private int contentH;
    private int menuY;
    private int maxContentH = Integer.MAX_VALUE;
    private int scroll;
    private boolean draggingBar;

    private boolean open;
    private Side preferred = Side.BELOW;
    private Side side = Side.BELOW;
    /** The widget it was opened on; null when it was opened on a bare rectangle. */
    private @Nullable AbstractWidget anchor;
    private int screenW, screenH;
    private int anchorX, anchorY, anchorW, anchorH;
    private int caret;
    private @Nullable AbstractWidget focus;

    /** @param contentW width of the content area; @param contentH its height (menu items grow it as they are added). */
    public KitPopover(Supplier<GuiKitTheme> themeSupplier, int contentW, int contentH) {
        super(0, 0, 0, 0, Component.empty());
        this.themeSupplier = themeSupplier;
        this.contentW = contentW;
        this.contentH = contentH;
        this.visible = false;
        this.active = false;
    }

    // ---- building ----

    /** Registers this popover for {@code screen}, so {@code popovers} draws it and feeds it input. Call from {@code init()}. */
    public KitPopover attach(KitPopovers popovers, Screen screen) {
        popovers.register(screen, this);
        return this;
    }

    public KitPopover title(@Nullable Component title) {
        this.title = title;
        return this;
    }

    public KitPopover content(Content renderer) {
        this.content = renderer;
        return this;
    }

    /** Runs whenever the popover closes, however it closed. */
    public KitPopover onClosed(Runnable onClosed) {
        this.onClosed = onClosed;
        return this;
    }

    /**
     * Content taller than this scrolls, by the wheel or the scrollbar. Content taller than the screen scrolls whether or not
     * this was set.
     */
    public KitPopover maxContentHeight(int pixels) {
        this.maxContentH = Math.max(ITEM_H, pixels);
        return this;
    }

    /** Scrolls just far enough to show that child; call after opening. */
    public void reveal(AbstractWidget widget) {
        for (Child c : children)
            if (c.widget() == widget) {
                int h = widget.getHeight();
                scrollTo(Mth.clamp(scroll, c.ry() + h - viewH(), c.ry()));
            }
    }

    /** How far the content is scrolled, and how far it can be. */
    public int scrollOffset() {
        return scroll;
    }

    public int maxScrollOffset() {
        return contentH - viewH();
    }

    private void scrollTo(int pixels) {
        scroll = Mth.clamp(pixels, 0, Math.max(0, maxScrollOffset()));
        layoutChildren();
    }

    /** The height of the part of the content that shows. */
    private int viewH() {
        int room = screenH > 0 ? screenH - MARGIN * 2 - PAD * 2 - headerH() : Integer.MAX_VALUE;
        return Math.min(contentH, Math.max(ITEM_H, Math.min(maxContentH, room)));
    }

    private boolean scrolls() {
        return viewH() < contentH;
    }

    private int viewTop() {
        return getY() + PAD + headerH();
    }

    private int barX() {
        return getX() + PAD + contentW + 1;
    }

    private boolean inView(double my) {
        return !scrolls() || my >= viewTop() && my < viewTop() + viewH();
    }

    /** A child widget at {@code (rx, ry)} from the content origin. The popover renders it and forwards input to it. */
    public <T extends AbstractWidget> T add(T widget, int rx, int ry) {
        children.add(new Child(widget, rx, ry));
        contentH = Math.max(contentH, ry + widget.getHeight());
        return widget;
    }

    /** Stacks a full-width button under the previous menu item; pressing it runs {@code action} and closes the popover. */
    public KitButton addMenuItem(Component label, Runnable action) {
        KitButton button = new KitButton(themeSupplier, 0, 0, contentW, ITEM_H, label, b -> {
            close();
            action.run();
        });
        add(button, 0, menuY);
        menuY += ITEM_H + ITEM_GAP;
        return button;
    }

    public List<AbstractWidget> childWidgets() {
        return children.stream().map(Child::widget).toList();
    }

    // ---- size and placement ----

    private int headerH() {
        return title == null ? 0 : TITLE_H;
    }

    public int panelW() {
        return contentW + PAD * 2 + (scrolls() ? KitScrollbar.SMALL_W + 1 : 0);
    }

    public int panelH() {
        return viewH() + PAD * 2 + headerH();
    }

    public boolean isOpen() {
        return open;
    }

    public Side side() {
        return side;
    }

    /** Opens next to {@code anchor}, closing instead if already open (the trigger button's press handler). */
    public void toggle(AbstractWidget anchor, Side preferred, int screenW, int screenH) {
        if (open)
            close();
        else
            open(anchor, preferred, screenW, screenH);
    }

    public void open(AbstractWidget anchor, Side preferred, int screenW, int screenH) {
        open(anchor.getX(), anchor.getY(), anchor.getWidth(), anchor.getHeight(), preferred, screenW, screenH);
        this.anchor = anchor;
    }

    public void open(int ax, int ay, int aw, int ah, Side preferred, int screenW, int screenH) {
        this.anchor = null;
        this.preferred = preferred;
        this.screenW = screenW;
        this.screenH = screenH;
        place(ax, ay, aw, ah);
        focus = null;
        draggingBar = false;
        open = true;
        visible = true;
        active = true;
    }

    /** Lays the panel out next to that rectangle. */
    private void place(int ax, int ay, int aw, int ah) {
        anchorX = ax;
        anchorY = ay;
        anchorW = aw;
        anchorH = ah;

        int pw = panelW();
        int ph = panelH();
        side = fits(preferred, pw, ph, screenW, screenH) || !fits(preferred.opposite(), pw, ph, screenW, screenH)
                ? preferred : preferred.opposite();

        int x;
        int y;
        if (side.vertical()) {
            x = Mth.clamp(ax + aw / 2 - pw / 2, MARGIN, Math.max(MARGIN, screenW - pw - MARGIN));
            y = side == Side.BELOW ? ay + ah + GAP : ay - GAP - ph;
            y = Mth.clamp(y, 0, Math.max(0, screenH - ph));
            caret = Mth.clamp(ax + aw / 2 - x, CARET + 3, pw - CARET - 3);
        } else {
            y = Mth.clamp(ay + ah / 2 - ph / 2, MARGIN, Math.max(MARGIN, screenH - ph - MARGIN));
            x = side == Side.RIGHT ? ax + aw + GAP : ax - GAP - pw;
            x = Mth.clamp(x, 0, Math.max(0, screenW - pw));
            caret = Mth.clamp(ay + ah / 2 - y, CARET + 3, ph - CARET - 3);
        }

        setX(x);
        setY(y);
        setSize(pw, ph);
        scroll = Mth.clamp(scroll, 0, Math.max(0, maxScrollOffset()));
        layoutChildren();
    }

    /** A layout engine (owo) places the anchor after the popover was reopened on it; a scrolled one moves later. */
    private void followAnchor() {
        if (anchor != null && (anchor.getX() != anchorX || anchor.getY() != anchorY
                || anchor.getWidth() != anchorW || anchor.getHeight() != anchorH))
            place(anchor.getX(), anchor.getY(), anchor.getWidth(), anchor.getHeight());
    }

    /** Whether the panel fits on that side of the anchor; the cross axis is clamped instead of flipped. */
    private boolean fits(Side s, int pw, int ph, int sw, int sh) {
        return switch (s) {
            case BELOW -> anchorY + anchorH + GAP + ph <= sh;
            case ABOVE -> anchorY - GAP - ph >= 0;
            case RIGHT -> anchorX + anchorW + GAP + pw <= sw;
            case LEFT -> anchorX - GAP - pw >= 0;
        };
    }

    private void layoutChildren() {
        int ox = getX() + PAD;
        int oy = getY() + PAD + headerH() - scroll;
        for (Child c : children) {
            c.widget().setX(ox + c.rx());
            c.widget().setY(oy + c.ry());
        }
    }

    public void close() {
        if (!open)
            return;

        open = false;
        visible = false;
        active = false;
        anchor = null;
        if (focus != null) {
            focus.setFocused(false);
            focus = null;
        }
        if (onClosed != null)
            onClosed.run();
    }

    // ---- drawing ----

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (!open)
            return;

        followAnchor();
        GuiKitTheme theme = themeSupplier.get();
        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        int w = width;
        int h = height;

        gg.pose().pushPose();
        gg.pose().translate(0.0F, 0.0F, 400.0F);

        // No drop shadow (AE2 draws none): the panel's own outline separates it from the panel beneath.
        theme.drawPopover(gg, x, y, w, h);
        drawCaret(gg, theme, x, y, w, h);

        int cx = x + PAD;
        int cy = y + PAD + headerH();
        if (title != null) {
            gg.drawString(font, font.plainSubstrByWidth(title.getString(), contentW), cx, y + PAD, theme.text, false);
            theme.drawDivider(gg, cx, y + PAD + 10, contentW);
        }

        if (content != null)
            content.render(gg, theme, font, cx, cy, contentW, contentH, mouseX, mouseY);

        boolean scrolls = scrolls();
        if (scrolls)
            GuiShapes.enablePoseScissor(gg, x + 1, viewTop(), x + w - 1, viewTop() + viewH());
        int childY = inView(mouseY) ? mouseY : -1;
        for (Child c : children)
            c.widget().render(gg, mouseX, childY, partialTick);
        if (scrolls) {
            gg.disableScissor();
            int thumbY = viewTop() + (viewH() - KitScrollbar.THUMB_H) * scroll / maxScrollOffset();
            KitScrollbar.paint(gg, theme, barX(), viewTop(), KitScrollbar.SMALL_W, viewH(), thumbY, true,
                    draggingBar || mouseX >= barX() && inPanel(mouseX, mouseY));
        }

        drawTooltip(gg, font, mouseX, mouseY);
        gg.pose().popPose();
    }

    /**
     * The hovered child's tooltip, above the panel. Vanilla would queue it for the screen's next frame and draw it underneath. The
     * empty tooltip queued instead also keeps widgets below the popover from showing theirs.
     */
    private void drawTooltip(GuiGraphics gg, Font font, int mouseX, int mouseY) {
        Minecraft mc = Minecraft.getInstance();
        for (Child c : children) {
            Tooltip tip = c.widget().getTooltip();
            if (tip != null && c.widget().visible && c.widget().isHovered()) {
                gg.renderTooltip(font, tip.toCharSequence(mc), mouseX, mouseY);
                break;
            }
        }
        if (mc.screen != null)
            mc.screen.setTooltipForNextRenderPass(List.<FormattedCharSequence>of());
    }

    /** A pixel triangle on the edge facing the anchor: outlined in the panel's dark line, filled with the panel colour. */
    private void drawCaret(GuiGraphics gg, GuiKitTheme theme, int x, int y, int w, int h) {
        int line = theme.popoverOutline();
        int fill = theme.popoverFill;

        // d = 0 is the apex, CARET - 1 the row touching the panel; lateral runs -d..d. Rows d >= CARET are inside the panel,
        // where the fill covers the panel's own border so the caret opens into the body instead of sitting on a line.
        for (int d = 0; d < CARET + 2; d++) {
            int reach = Math.min(d, CARET - 1);
            if (d >= CARET)
                reach = CARET - 1;
            for (int l = -reach; l <= reach; l++) {
                boolean edge = d < CARET && (Math.abs(l) == reach);
                plot(gg, x, y, w, h, d, l, edge ? line : fill);
            }
        }
    }

    private void plot(GuiGraphics gg, int x, int y, int w, int h, int d, int l, int color) {
        int px;
        int py;
        switch (side) {
            case BELOW -> {
                px = x + caret + l;
                py = y - CARET + d;
            }
            case ABOVE -> {
                px = x + caret + l;
                py = y + h + CARET - 1 - d;
            }
            case RIGHT -> {
                px = x - CARET + d;
                py = y + caret + l;
            }
            default -> {
                px = x + w + CARET - 1 - d;
                py = y + caret + l;
            }
        }
        gg.fill(px, py, px + 1, py + 1, color);
    }

    // ---- input ----

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return open;
    }

    private boolean inPanel(double mx, double my) {
        return mx >= getX() && mx < getX() + width && my >= getY() && my < getY() + height;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!open)
            return false;

        if (!inPanel(mouseX, mouseY)) {
            close();
            return true;
        }

        if (scrolls() && button == 0 && mouseX >= barX() && inView(mouseY)) {
            draggingBar = true;
            dragBar(mouseY);
            return true;
        }

        AbstractWidget hit = null;
        for (int i = children.size() - 1; i >= 0 && hit == null && inView(mouseY); i--) {
            AbstractWidget w = children.get(i).widget();
            if (w.visible && w.isMouseOver(mouseX, mouseY))
                hit = w;
        }

        if (focus != null && focus != hit)
            focus.setFocused(false);
        focus = hit;

        if (hit != null) {
            hit.setFocused(true);
            hit.mouseClicked(mouseX, mouseY, button);
        }
        return true; // inside the panel: never reaches the screen below
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (!open)
            return false;

        draggingBar = false;
        for (Child c : children)
            c.widget().mouseReleased(mouseX, mouseY, button);
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (!open)
            return false;

        if (draggingBar)
            dragBar(mouseY);
        else if (focus != null)
            focus.mouseDragged(mouseX, mouseY, button, dragX, dragY);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!open)
            return false;

        for (Child c : children)
            if (inView(mouseY) && c.widget().visible && c.widget().isMouseOver(mouseX, mouseY)
                    && c.widget().mouseScrolled(mouseX, mouseY, scrollX, scrollY))
                return true;
        if (scrolls() && scrollY != 0)
            scrollTo(scroll - (int) Math.signum(scrollY) * (ITEM_H + ITEM_GAP));
        return true;
    }

    private void dragBar(double mouseY) {
        double span = Math.max(1, viewH() - KitScrollbar.THUMB_H);
        scrollTo((int) Math.round((mouseY - viewTop() - KitScrollbar.THUMB_H / 2.0) / span * maxScrollOffset()));
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!open)
            return false;

        if (keyCode == 256) { // Esc
            close();
            return true;
        }

        if (focus == null)
            return false;
        // A text field reports letters as unused here (they arrive as typed characters), so the screen would act on them: E closes a container.
        return focus.keyPressed(keyCode, scanCode, modifiers) || focus instanceof EditBox box && box.canConsumeInput();
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        return open && focus != null && focus.charTyped(codePoint, modifiers);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
