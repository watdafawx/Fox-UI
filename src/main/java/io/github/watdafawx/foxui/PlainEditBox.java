package io.github.watdafawx.foxui;

import java.util.function.BiFunction;

import org.jetbrains.annotations.Nullable;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

/**
 * A vanilla {@link EditBox} that can draw its text, hint, suggestion and append cursor without drop shadow. Vanilla draws them
 * with one, which on a light panel puts a dark smear behind dark text. Use this instead of {@code new EditBox(...)} for any
 * field a screen paints its own background for; use {@link KitEditBox} when the field should also draw the AE2 field
 * background. A bordered field still draws vanilla's text field sprite; call {@code setBordered(false)} to draw your own.
 *
 * <p>By default it draws exactly as vanilla's, so mixins into {@code EditBox.renderWidget} still apply. After
 * {@link #setShadowless setShadowless(true)} it draws itself: it looks and behaves as vanilla's without the shadow, including
 * the formatter and text colours, but those mixins no longer run for it and NeoForge's {@code setTextShadow} is ignored.
 */
public class PlainEditBox extends EditBox {
    private static final WidgetSprites SPRITES = new WidgetSprites(ResourceLocation.withDefaultNamespace("widget/text_field"),
            ResourceLocation.withDefaultNamespace("widget/text_field_highlighted"));

    private final Font fontRef;
    // EditBox keeps these write-only, so they are tracked here, starting from its defaults.
    private int textColor = 0xFFE0E0E0;
    private int textColorUneditable = 0xFF707070;
    private int maxLength = 32;
    private boolean editable = true;
    private boolean shadowless;
    private long focusStartMs = Util.getMillis();
    private BiFunction<String, Integer, FormattedCharSequence> formatter =
            (text, start) -> FormattedCharSequence.forward(text, Style.EMPTY);
    private @Nullable Component hint;
    private @Nullable String suggestion;

    public PlainEditBox(Font font, int x, int y, int w, int h, Component narration) {
        super(font, x, y, w, h, narration);
        this.fontRef = font;
    }

    /** Draws this field's text itself, without drop shadow (see the class notes). Off by default. Since 1.3.0. */
    public PlainEditBox setShadowless(boolean shadowless) {
        this.shadowless = shadowless;
        return this;
    }

    @Override
    public void setTextColor(int color) {
        this.textColor = color;
        super.setTextColor(color);
    }

    @Override
    public void setTextColorUneditable(int color) {
        this.textColorUneditable = color;
        super.setTextColorUneditable(color);
    }

    @Override
    public void setMaxLength(int length) {
        this.maxLength = length;
        super.setMaxLength(length);
    }

    @Override
    public void setEditable(boolean editable) {
        this.editable = editable;
        super.setEditable(editable);
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (focused)
            focusStartMs = Util.getMillis();
    }

    @Override
    public void setFormatter(BiFunction<String, Integer, FormattedCharSequence> formatter) {
        this.formatter = formatter;
        super.setFormatter(formatter);
    }

    @Override
    public void setHint(Component hint) {
        this.hint = hint;
        super.setHint(hint);
    }

    @Override
    public void setSuggestion(@Nullable String suggestion) {
        this.suggestion = suggestion;
        super.setSuggestion(suggestion);
    }

    /** Vanilla's drawing, or when shadowless a copy of it with every shadow off. */
    @Override
    public void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        if (!shadowless) {
            super.renderWidget(gg, mouseX, mouseY, partialTick);
            return;
        }
        if (!isVisible())
            return;
        boolean bordered = isBordered();
        if (bordered)
            gg.blitSprite(SPRITES.get(isActive(), isFocused()), getX(), getY(), getWidth(), getHeight());

        KitEditBox.View view = KitEditBox.view(this, fontRef, getInnerWidth());
        String shown = view.shown();
        int displayPos = view.displayPos();
        int cursor = view.cursor() - displayPos;
        boolean cursorShown = cursor >= 0 && cursor <= shown.length();
        // A cursor inside the text (or in a full field) is a bar, one after it an underscore.
        boolean insert = view.cursor() < getValue().length() || getValue().length() >= maxLength;
        int color = editable ? textColor : textColorUneditable;
        int x = bordered ? getX() + 4 : getX();
        int y = bordered ? getY() + (height - 8) / 2 : getY();

        int end = x;
        if (!shown.isEmpty()) {
            String head = cursorShown ? shown.substring(0, cursor) : shown;
            end = gg.drawString(fontRef, formatter.apply(head, displayPos), x, y, color, false);
        }
        int cursorX = end;
        if (!cursorShown)
            cursorX = cursor > 0 ? x + width : x;
        else if (!insert && !shown.isEmpty())
            cursorX = end + 1; // where vanilla puts it, past its shadow
        if (!shown.isEmpty() && cursorShown && cursor < shown.length())
            gg.drawString(fontRef, formatter.apply(shown.substring(cursor), view.cursor()), end, y, color, false);

        if (hint != null && shown.isEmpty() && !isFocused())
            gg.drawString(fontRef, hint, end, y, color, false);
        if (!insert && suggestion != null)
            gg.drawString(fontRef, suggestion, cursorX - 1, y, 0xFF808080, false);
        if (isFocused() && cursorShown && (Util.getMillis() - focusStartMs) / 300L % 2L == 0L) {
            if (insert)
                gg.fill(RenderType.guiOverlay(), cursorX, y - 1, cursorX + 1, y + 10, 0xFFD0D0D0);
            else
                gg.drawString(fontRef, "_", cursorX, y, color, false);
        }

        int selection = Mth.clamp(view.highlight() - displayPos, 0, shown.length());
        if (selection != cursor) {
            int other = x + fontRef.width(shown.substring(0, selection));
            int right = getX() + width;
            gg.fill(RenderType.guiTextHighlight(), Math.min(Math.min(cursorX, other - 1), right), y - 1,
                    Math.min(Math.max(cursorX, other - 1), right), y + 10, 0xFF0000FF);
        }
    }
}
