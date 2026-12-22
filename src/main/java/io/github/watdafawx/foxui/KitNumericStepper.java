package io.github.watdafawx.foxui;

import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.Supplier;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/**
 * A {@code - [value] +} stepper: square minus and plus buttons around a sunken readout. Click a button, scroll anywhere over it, or
 * press Up/Down (Right/Left) while focused; Shift uses the larger step. The value is clamped to {@code [min, max]} and the listener
 * hears every change. {@link #setValue} syncs from the model without calling back.
 *
 * <p>{@link #paint}, {@link #partAt} and {@link #stepFor} are public so other UI toolkits (owo) can draw and drive the same stepper.
 */
public class KitNumericStepper extends AbstractWidget {
    /** {@link #partAt} results. */
    public static final int NONE = -1, MINUS = 0, VALUE = 1, PLUS = 2;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final int min, max, step, shiftStep;
    private final IntConsumer onChange;
    private IntFunction<Component> formatter = v -> Component.literal(Integer.toString(v));
    private int value;

    public KitNumericStepper(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, int value, int min, int max,
                             int step, int shiftStep, IntConsumer onChange) {
        super(x, y, w, h, Component.literal(Integer.toString(value)));
        this.themeSupplier = themeSupplier;
        this.min = Math.min(min, max);
        this.max = Math.max(min, max);
        this.step = Math.max(1, step);
        this.shiftStep = Math.max(1, shiftStep);
        this.onChange = onChange;
        this.value = clamp(value);
        setMessage(formatter.apply(this.value));
    }

    /** How the value reads (units, a name per value, ...). */
    public KitNumericStepper formatter(IntFunction<Component> formatter) {
        this.formatter = formatter;
        setMessage(formatter.apply(this.value));
        return this;
    }

    public int value() {
        return value;
    }

    /** Sets the value (clamped) without calling the listener. */
    public void setValue(int value) {
        this.value = clamp(value);
        setMessage(formatter.apply(this.value));
    }

    private int clamp(int v) {
        return Math.max(min, Math.min(max, v));
    }

    /** Steps by {@code dir} (+1 / -1) times the normal or the Shift step. */
    public void nudge(int dir) {
        int next = clamp(value + dir * stepFor(step, shiftStep));
        if (next == value)
            return;
        setValue(next);
        onChange.accept(next);
    }

    /** The step to use now: {@code shiftStep} while Shift is held. */
    public static int stepFor(int step, int shiftStep) {
        return Screen.hasShiftDown() ? shiftStep : step;
    }

    /** Which part is under {@code mouseX}: {@link #MINUS}, {@link #VALUE}, {@link #PLUS} or {@link #NONE}. */
    public static int partAt(int x, int w, int h, double mouseX) {
        if (mouseX < x || mouseX >= x + w)
            return NONE;
        int bw = buttonWidth(w, h);
        if (mouseX < x + bw)
            return MINUS;
        if (mouseX >= x + w - bw)
            return PLUS;
        return VALUE;
    }

    private static int buttonWidth(int w, int h) {
        return Math.min(h, Math.max(8, w / 3));
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        int hover = active && isHovered() ? partAt(getX(), width, height, mouseX) : NONE;
        GuiKitTheme t = themeSupplier.get();
        paint(gg, t, getX(), getY(), width, height, formatter.apply(value), value > min, value < max, hover, active);
        if (active && isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard())
            gg.renderOutline(getX(), getY(), width, height, t.focusRing);
    }

    /** Draws a stepper. {@code hover} is a {@link #partAt} result. */
    public static void paint(GuiGraphics gg, GuiKitTheme t, int x, int y, int w, int h, Component value,
                             boolean canDecrease, boolean canIncrease, int hover, boolean active) {
        int bw = buttonWidth(w, h);
        boolean decOn = active && canDecrease;
        boolean incOn = active && canIncrease;
        button(gg, t, x, y, bw, h, decOn, hover == MINUS, false);
        button(gg, t, x + w - bw, y, bw, h, incOn, hover == PLUS, true);

        int fx = x + bw + 1;
        int fw = w - 2 * bw - 2;
        if (fw <= 2)
            return;
        t.drawFieldBg(gg, fx, y, fw, h, active, false);
        Font font = Minecraft.getInstance().font;
        int color = active ? t.fieldText : t.fieldDisabledText;
        int tw = font.width(value);
        GuiKitTheme.drawClippedText(gg, font, value, fx + Math.max(2, (fw - tw) / 2), fx + fw - 2, y + (h - 7) / 2 + 1, color, false);
    }

    private static void button(GuiGraphics gg, GuiKitTheme t, int x, int y, int w, int h, boolean active, boolean hovered, boolean plus) {
        boolean hot = active && hovered;
        t.drawButtonBg(gg, x, y, w, h, active, hot);
        int color = !active ? t.btnDisabledText : hot ? t.btnHoverText : t.btnText;
        int cx = x + w / 2;
        int cy = y + h / 2 + t.buttonTextYOffset(active, hot);
        // A crisp minus / plus: 2 px strokes, 8 px long, on an even button of 14 px and up; else 1 px strokes, 7 px long, on the
        // centre pixel. Either way it sits symmetric in the face.
        if (w % 2 == 0 && h >= 14) {
            gg.fill(cx - 4, cy - 1, cx + 4, cy + 1, color);
            if (plus)
                gg.fill(cx - 1, cy - 4, cx + 1, cy + 4, color);
        } else {
            gg.fill(cx - 3, cy, cx + 4, cy + 1, color);
            if (plus)
                gg.fill(cx, cy - 3, cx + 1, cy + 4, color);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        int part = partAt(getX(), width, height, mouseX);
        if (part == MINUS)
            nudge(-1);
        else if (part == PLUS)
            nudge(1);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!active || !visible || !isMouseOver(mouseX, mouseY) || scrollY == 0)
            return false;
        nudge(scrollY > 0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active || !visible || !isFocused())
            return false;
        if (keyCode == GLFW.GLFW_KEY_UP || keyCode == GLFW.GLFW_KEY_RIGHT) {
            nudge(1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN || keyCode == GLFW.GLFW_KEY_LEFT) {
            nudge(-1);
            return true;
        }
        return false;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        return wrapDefaultNarrationMessage(formatter.apply(value));
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, createNarrationMessage());
        if (active) {
            output.add(NarratedElementType.USAGE, Component.translatable(
                    isFocused() ? "narration.slider.usage.focused" : "narration.button.usage.hovered"));
        }
    }
}
