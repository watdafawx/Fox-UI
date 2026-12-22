package io.github.watdafawx.foxui;

import java.util.function.IntConsumer;
import java.util.function.Supplier;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

/**
 * Draggable vertical scrollbar with AE2's fixed-size scroller thumb (12 px "big" or 7 px "small", 15 px tall).
 * Click the track to jump, drag the thumb, or forward the wheel through {@link #scroll}. The value runs from
 * {@code min} to {@code max}; {@link #setRange} keeps it in bounds when the list changes.
 */
public final class KitScrollbar extends AbstractWidget {
    public static final int BIG_W = 12;
    public static final int SMALL_W = 7;
    public static final int THUMB_H = 15;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final IntConsumer onScroll;
    private final boolean small;
    private int min;
    private int max;
    private int step = 1;
    private int value;
    private boolean dragging;
    private double grab;

    public KitScrollbar(Supplier<GuiKitTheme> themeSupplier, int x, int y, int h, boolean small, IntConsumer onScroll) {
        super(x, y, small ? SMALL_W : BIG_W, h, Component.empty());
        this.themeSupplier = themeSupplier;
        this.small = small;
        this.onScroll = onScroll;
    }

    /** Sets the scrollable range and how far one wheel notch moves. A range with {@code max <= min} disables the bar. */
    public void setRange(int min, int max, int wheelStep) {
        this.min = min;
        this.max = Math.max(min, max);
        this.step = Math.max(1, wheelStep);
        this.value = Mth.clamp(value, this.min, this.max);
    }

    public int value() {
        return value;
    }

    /** Moves the thumb without calling the listener (for syncing from a list that scrolled some other way). */
    public void setValue(int value) {
        this.value = Mth.clamp(value, min, max);
    }

    public boolean scrollable() {
        return max > min;
    }

    /** Applies a wheel delta (positive = up). Returns whether the value changed. */
    public boolean scroll(double wheel) {
        if (!scrollable() || wheel == 0)
            return false;
        return moveTo(value - (int) Math.signum(wheel) * step);
    }

    private boolean moveTo(int next) {
        next = Mth.clamp(next, min, max);
        if (next == value)
            return false;
        value = next;
        onScroll.accept(value);
        return true;
    }

    private int thumbY() {
        if (!scrollable())
            return getY();
        return getY() + Math.round((height - THUMB_H) * (float) (value - min) / (max - min));
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme t = themeSupplier.get();
        boolean live = scrollable();
        paint(gg, t, getX(), getY(), width, height, thumbY(), live,
                live && (dragging || (isHovered() && mouseOverThumb(mouseY))));
        if (active && isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard())
            gg.renderOutline(getX(), getY(), width, height, t.focusRing);
    }

    /**
     * Draws a track and its {@link #THUMB_H} px thumb. Shared by the widget, the list scrollbars drawn in immediate mode
     * ({@code ScrollBar}) and the owo scroll containers, so every scrollbar in the mod is the AE2 one.
     */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, int width, int height, int thumbY, boolean live, boolean hot) {
        t.drawInsetFrame(gg, x + 1, y, width - 2, height, t.scrollTrack);
        if (t.skin == GuiKitTheme.Skin.AE2_TEXTURES) {
            boolean small = width <= SMALL_W;
            gg.blitSprite(small ? (live ? KitSprites.SMALL_SCROLLER : KitSprites.SMALL_SCROLLER_OFF)
                    : (live ? KitSprites.BIG_SCROLLER : KitSprites.BIG_SCROLLER_OFF), x, thumbY, width, THUMB_H);
        } else {
            t.drawScroller(gg, x, thumbY, width, THUMB_H, live);
        }
    }

    private boolean mouseOverThumb(double mouseY) {
        int ty = thumbY();
        return mouseY >= ty && mouseY < ty + THUMB_H;
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (!scrollable())
            return;
        dragging = true;
        grab = mouseOverThumb(mouseY) ? mouseY - thumbY() : THUMB_H / 2.0;
        dragTo(mouseY);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (dragging)
            dragTo(mouseY);
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        dragging = false;
    }

    private void dragTo(double mouseY) {
        double span = Math.max(1, height - THUMB_H);
        double frac = Mth.clamp((mouseY - grab - getY()) / span, 0.0, 1.0);
        moveTo(min + (int) Math.round(frac * (max - min)));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        return isMouseOver(mouseX, mouseY) && scroll(scrollY);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active || !visible || !isFocused() || !scrollable())
            return false;
        int bigStep = (int) Math.min(Integer.MAX_VALUE, (long) step * 5);
        int delta = Screen.hasShiftDown() ? bigStep : step;
        if (keyCode == GLFW.GLFW_KEY_UP) {
            moveTo(value - delta);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            moveTo(value + delta);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            moveTo(value - bigStep);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            moveTo(value + bigStep);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_HOME) {
            moveTo(min);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_END) {
            moveTo(max);
            return true;
        }
        return false;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        Component label = getMessage().getString().isEmpty() ? Component.literal("Scrollbar") : getMessage();
        if (!scrollable())
            return label.copy();
        int pct = Math.round(100F * (value - min) / (max - min));
        return CommonComponents.optionNameValue(label, Component.literal(pct + "%"));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, createNarrationMessage());
        if (active && scrollable()) {
            output.add(NarratedElementType.USAGE, Component.translatable(
                    isFocused() ? "narration.selection.usage" : "narration.slider.usage.hovered"));
        }
    }
}
