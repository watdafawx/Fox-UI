package io.github.watdafawx.foxui;

import java.util.Objects;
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
import net.minecraft.locale.Language;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;

/**
 * Integer slider with a real draggable handle (a themed button, so it is AE2's own button sprite on AE2), in the layout
 * {@code [label] [-----o-----] [value]}. {@link KitSlider} is the compact progress-bar flavour; this one is for a row where
 * the handle position matters. Drag, click the track, wheel (Shift = 5) or Left/Right keys move it.
 */
public final class KitTrackSlider extends AbstractWidget {
    private static final int HANDLE_W = 8;

    private final Supplier<GuiKitTheme> themeSupplier;
    private final Component label;
    private final int labelW;
    private final int min;
    private final int max;
    private final String suffix;
    private final IntConsumer onChange;
    private int current;
    private boolean dragging;
    private boolean dirty;
    private IntFunction<String> formatter;
    private IntConsumer onCommit;
    private int cachedValueW = -1;
    private Font cachedFont;
    private Language cachedLanguage;
    private boolean cachedUnicode;
    private int cachedSampleValue;
    private String cachedSampleText;

    /** {@code labelW} reserves that many pixels for the label (0 = no label). */
    public KitTrackSlider(Supplier<GuiKitTheme> themeSupplier, int x, int y, int w, int h, Component label, int labelW,
                          int min, int max, int cur, String suffix, IntConsumer onChange) {
        super(x, y, w, h, label);
        this.themeSupplier = themeSupplier;
        this.label = label;
        this.labelW = labelW;
        this.min = min;
        this.max = max;
        this.suffix = suffix;
        this.onChange = onChange;
        this.current = Mth.clamp(cur, min, max);
    }

    /** Shows {@code f(value)} instead of {@code value + suffix} (named steps such as "Game" / "Auto" / "3x"). */
    public KitTrackSlider formatter(IntFunction<String> f) {
        this.formatter = f;
        this.cachedValueW = -1;
        return this;
    }

    /**
     * Fires once a change is settled: on mouse release after a drag or click, at once for wheel and keys. {@code onChange}
     * still fires on every step, so use this for anything costly or disruptive (re-laying out the screen).
     */
    public KitTrackSlider onCommit(IntConsumer c) {
        this.onCommit = c;
        return this;
    }

    private String text(int v) {
        return formatter != null ? formatter.apply(v) : v + suffix;
    }

    public int value() {
        return current;
    }

    public void setValue(int v) {
        current = Mth.clamp(v, min, max);
    }

    private int valueW(Font font) {
        Language lang = Language.getInstance();
        boolean unicode = Minecraft.getInstance().isEnforceUnicode();
        if (cachedValueW < 0 || cachedFont != font || cachedLanguage != lang || cachedUnicode != unicode) {
            cachedValueW = computeValueW(font);
            cachedFont = font;
            cachedLanguage = lang;
            cachedUnicode = unicode;
            cachedSampleValue = current;
            cachedSampleText = text(current);
        }
        return cachedValueW;
    }

    private int computeValueW(Font font) {
        if (formatter == null)
            return Math.max(font.width(max + suffix), font.width(min + suffix)) + 4;

        int widest = 0;
        for (int v = min; v <= max; v++)
            widest = Math.max(widest, font.width(formatter.apply(v)));
        return widest + 4;
    }

    private int trackX0() {
        return getX() + (labelW > 0 ? labelW + 4 : 0) + HANDLE_W / 2;
    }

    private int trackX1() {
        return getX() + width - valueW(Minecraft.getInstance().font) - 4 - HANDLE_W / 2;
    }

    @Override
    protected void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        GuiKitTheme t = themeSupplier.get();
        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        int textY = t.centredTextY(y, height);
        int textCol = active ? t.text : t.muted;

        String val = text(current);
        int valW = font.width(val);
        if (formatter != null && cachedValueW >= 0
                && ((current == cachedSampleValue && !Objects.equals(val, cachedSampleText)) || valW + 4 > cachedValueW)) {
            cachedValueW = -1;
        }

        if (labelW > 0)
            GuiKitTheme.drawClippedText(gg, font, label, x, x + labelW, textY, textCol, false);

        int x0 = trackX0();
        int x1 = trackX1();
        int trackY = y + height / 2 - 2;
        t.drawInsetFrame(gg, x0 - HANDLE_W / 2, trackY, x1 - x0 + HANDLE_W, 4, t.glass ? t.wellBg : t.fieldDisabledBg);

        float frac = (float) (current - min) / Math.max(1, max - min);
        int hx = x0 + Math.round((x1 - x0) * frac);
        if (active && hx > x0)
            // Filled up to the handle in AE2's selection blue (the colour of an ON switch's track).
            gg.fill(x0 - HANDLE_W / 2, trackY + 1, hx, trackY + 4, 0xFF000000 | t.rowSelFill);

        boolean hot = active && (isHovered() || dragging);
        // Keyboard focus lights the handle like a hovered button (vanilla's hover-or-focus rule), not with a frame.
        boolean focused = active && isFocused() && Minecraft.getInstance().getLastInputType().isKeyboard();
        t.drawHandle(gg, hx - HANDLE_W / 2, y, HANDLE_W, height, active, hot || focused, false);

        gg.drawString(font, val, x + width - valW, textY, textCol, false);
    }

    private void setFromMouse(double mouseX) {
        int x0 = trackX0();
        int x1 = trackX1();
        double frac = Mth.clamp((mouseX - x0) / Math.max(1.0, x1 - x0), 0.0, 1.0);
        apply((int) Math.round(min + frac * (max - min)));
    }

    private void apply(int next) {
        next = Mth.clamp(next, min, max);
        if (next != current) {
            current = next;
            onChange.accept(current);
            if (dragging)
                dirty = true;
            else if (onCommit != null)
                onCommit.accept(current);
        }
    }

    @Override
    public void onClick(double mouseX, double mouseY) {
        if (!active)
            return;
        dragging = true;
        setFromMouse(mouseX);
    }

    @Override
    protected void onDrag(double mouseX, double mouseY, double dragX, double dragY) {
        if (active && dragging)
            setFromMouse(mouseX);
    }

    @Override
    public void onRelease(double mouseX, double mouseY) {
        dragging = false;
        if (dirty && onCommit != null)
            onCommit.accept(current);
        dirty = false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!active || !isMouseOver(mouseX, mouseY) || scrollY == 0)
            return false;
        apply(current + (int) Math.signum(scrollY) * (Screen.hasShiftDown() ? 5 : 1));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (!active || !visible || !isFocused())
            return false;
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            apply(current - (Screen.hasShiftDown() ? 5 : 1));
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            apply(current + (Screen.hasShiftDown() ? 5 : 1));
            return true;
        }
        return false;
    }

    @Override
    protected MutableComponent createNarrationMessage() {
        Component val = Component.literal(text(current));
        Component msg = label.getString().isEmpty() ? val : CommonComponents.optionNameValue(label, val);
        return Component.translatable("gui.narrate.slider", msg);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, createNarrationMessage());
        if (active) {
            output.add(NarratedElementType.USAGE, Component.translatable(
                    isFocused() ? "narration.slider.usage.focused" : "narration.slider.usage.hovered"));
        }
    }
}
