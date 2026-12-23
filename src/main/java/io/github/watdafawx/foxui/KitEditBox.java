package io.github.watdafawx.foxui;

import java.lang.reflect.Field;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * AE2-styled text field backed by {@link GuiKitTheme#drawFieldBg}, with shadowless contrast-checked text,
 * blinking cursor, selection highlight, and optional placeholder text.
 */
public class KitEditBox extends EditBox {
    private static final @Nullable Field DISPLAY_POS_FIELD = findEditBoxIntField("displayPos", "field_2103");
    private static final @Nullable Field HIGHLIGHT_POS_FIELD = findEditBoxIntField("highlightPos", "field_2101");
    private static final Map<EditBox, ScrollMirror> FALLBACK_SCROLL = new WeakHashMap<>();

    private final Font fontRef;
    private final Supplier<GuiKitTheme> themeSupplier;
    private long focusStartMs = Util.getMillis();
    private boolean editableFlag = true;
    private int trackedDisplayPos;
    private int trackedHighlightPos;
    @Nullable
    private Component placeholder;
    private boolean invalid;
    private boolean clearOnRightClick;

    public KitEditBox(Supplier<GuiKitTheme> themeSupplier, Font font, int x, int y, int w, int h) {
        this(themeSupplier, font, x, y, w, h, Component.empty());
    }

    public KitEditBox(Supplier<GuiKitTheme> themeSupplier, Font font, int x, int y, int w, int h, Component narration) {
        super(font, x, y, w, h, narration);
        this.fontRef = font;
        this.themeSupplier = themeSupplier;
        applyTheme(themeSupplier.get());
    }

    /** Vanilla hints (setHint) show as the placeholder, so screens can swap an EditBox for this without touching their hint calls. */
    @Override
    public void setHint(Component hint) {
        super.setHint(hint);
        this.placeholder = hint;
    }

    public KitEditBox setPlaceholder(@Nullable Component placeholder) {
        this.placeholder = placeholder;
        return this;
    }

    /** A red frame while what is typed is wrong. */
    public void setInvalid(boolean invalid) {
        this.invalid = invalid;
    }

    public boolean isInvalid() {
        return invalid;
    }

    /** A right click empties the field. */
    public KitEditBox clearOnRightClick() {
        this.clearOnRightClick = true;
        return this;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (clearOnRightClick && button == 1 && isMouseOver(mouseX, mouseY)) {
            setValue("");
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    public void applyTheme(GuiKitTheme t) {
        setTextColor(t.fieldText);
        setTextColorUneditable(t.fieldDisabledText);
    }

    @Override
    public void setEditable(boolean editable) {
        this.editableFlag = editable;
        super.setEditable(editable);
    }

    @Override
    public void setFocused(boolean focused) {
        if (focused && !isFocused())
            focusStartMs = Util.getMillis();
        super.setFocused(focused);
    }

    @Override
    public void setCursorPosition(int pos) {
        super.setCursorPosition(pos);
        trackedDisplayPos = stepDisplayPos(fontRef, getValue(), getInnerWidth(), trackedDisplayPos, getCursorPosition());
    }

    @Override
    public void setHighlightPos(int pos) {
        super.setHighlightPos(pos);
        int clamped = Mth.clamp(pos, 0, getValue().length());
        trackedHighlightPos = clamped;
        trackedDisplayPos = stepDisplayPos(fontRef, getValue(), getInnerWidth(), trackedDisplayPos, clamped);
    }

    @Override
    public void renderWidget(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        applyTheme(themeSupplier.get());
        paint(this, gg, fontRef, themeSupplier.get(), editableFlag && this.active, placeholder, focusStartMs);
        if (invalid)
            gg.renderOutline(getX(), getY(), getWidth(), getHeight(), themeSupplier.get().error);
    }

    /** Draws any {@link EditBox} as a kit field, so the owo text boxes match the plain ones. */
    public static void paint(EditBox box, GuiGraphics gg, Font fontRef, GuiKitTheme theme, boolean editable,
                             @Nullable Component placeholder, long focusStartMs) {
        if (!box.isVisible())
            return;
        int x = box.getX(), y = box.getY(), width = box.getWidth(), height = box.getHeight();
        boolean focused = box.isFocused();
        theme.drawFieldBg(gg, x, y, width, height, editable, focused);

        int textColor = editable ? theme.fieldText : theme.fieldDisabledText;
        int padX = 4;
        int innerW = box.isBordered() ? Math.max(0, box.getInnerWidth()) : Math.max(4, width - padX * 2);
        int textX = x + padX;
        int textY = y + (height - 8) / 2;

        String full = box.getValue();
        GuiShapes.enablePoseScissor(gg, x + 2, y + 1, x + width - 2, y + height - 1);

        if (full.isEmpty() && !focused && placeholder != null) {
            String ph = fontRef.plainSubstrByWidth(placeholder.getString(), innerW);
            gg.drawString(fontRef, ph, textX, textY, theme.fieldHint, false);
            gg.disableScissor();
            return;
        }

        View view = view(box, fontRef, innerW);
        String shown = view.shown();
        int cursor = view.cursor(), displayPos = view.displayPos();

        if (editable && focused) {
            int highlightPos = view.highlight();
            if (highlightPos != cursor) {
                int a = Mth.clamp(Math.min(cursor, highlightPos) - displayPos, 0, shown.length());
                int b = Mth.clamp(Math.max(cursor, highlightPos) - displayPos, 0, shown.length());
                if (b > a) {
                    int sx0 = textX + fontRef.width(shown.substring(0, a));
                    int sx1 = textX + fontRef.width(shown.substring(0, b));
                    gg.fill(sx0, textY - 1, sx1, textY + 9, theme.dark ? 0x883A86CC : 0x885CA8F0);
                }
            }
        }
        gg.drawString(fontRef, shown, textX, textY, textColor, false);

        if (editable && focused) {
            boolean blink = ((Util.getMillis() - focusStartMs) / 400L) % 2L == 0L;
            int relCursor = cursor - displayPos;
            if (blink && relCursor >= 0 && relCursor <= shown.length()) {
                int cx = textX + fontRef.width(shown.substring(0, relCursor));
                gg.fill(cx, textY - 1, cx + 1, textY + 9, textColor);
            }
        }
        gg.disableScissor();
    }

    /** What a field shows: its scroll offset, cursor, other end of the selection (all indices in the value) and visible run. */
    record View(int displayPos, int cursor, int highlight, String shown) {}

    static View view(EditBox box, Font font, int innerW) {
        String full = box.getValue();
        int cursor = Mth.clamp(box.getCursorPosition(), 0, full.length());
        int displayPos = resolveDisplayPos(box, font, full, cursor, innerW);
        return new View(displayPos, cursor, resolveHighlightPos(box, full, cursor),
                font.plainSubstrByWidth(full.substring(displayPos), innerW));
    }

    /** Mirrors vanilla {@code EditBox.scrollTo(int)} so drawing and {@code EditBox.onClick} share the same offset. */
    private static int stepDisplayPos(@Nullable Font font, String value, int innerW, int displayPos, int pos) {
        if (font == null)
            return displayPos;
        int len = value.length();
        displayPos = Mth.clamp(displayPos, 0, len);
        String visible = font.plainSubstrByWidth(value.substring(displayPos), innerW);
        int end = visible.length() + displayPos;
        if (pos == displayPos) {
            displayPos -= font.plainSubstrByWidth(value, innerW, true).length();
        }
        if (pos > end) {
            displayPos += pos - end;
        } else if (pos <= displayPos) {
            displayPos -= displayPos - pos;
        }
        return Mth.clamp(displayPos, 0, len);
    }

    private static int resolveDisplayPos(EditBox box, Font font, String full, int cursor, int innerW) {
        if (box instanceof KitEditBox kb) {
            return Mth.clamp(kb.trackedDisplayPos, 0, full.length());
        }
        if (DISPLAY_POS_FIELD != null) {
            try {
                return Mth.clamp(DISPLAY_POS_FIELD.getInt(box), 0, full.length());
            } catch (IllegalAccessException ignored) {
            }
        }
        ScrollMirror mirror = FALLBACK_SCROLL.computeIfAbsent(box, k -> new ScrollMirror());
        if (!full.equals(mirror.lastValue) || cursor != mirror.lastCursor || innerW != mirror.lastInnerW) {
            mirror.displayPos = stepDisplayPos(font, full, innerW, mirror.displayPos, cursor);
            mirror.lastValue = full;
            mirror.lastCursor = cursor;
            mirror.lastInnerW = innerW;
        }
        return Mth.clamp(mirror.displayPos, 0, full.length());
    }

    private static int resolveHighlightPos(EditBox box, String full, int cursor) {
        if (box instanceof KitEditBox kb) {
            return Mth.clamp(kb.trackedHighlightPos, 0, full.length());
        }
        if (HIGHLIGHT_POS_FIELD != null) {
            try {
                return Mth.clamp(HIGHLIGHT_POS_FIELD.getInt(box), 0, full.length());
            } catch (IllegalAccessException ignored) {
            }
        }
        String highlighted = box.getHighlighted();
        if (highlighted.isEmpty())
            return cursor;
        int selStart = full.indexOf(highlighted, Math.max(0, cursor - highlighted.length()));
        if (selStart < 0)
            return cursor;
        return selStart == cursor ? selStart + highlighted.length() : selStart;
    }

    private static @Nullable Field findEditBoxIntField(String... names) {
        for (String name : names) {
            try {
                Field f = EditBox.class.getDeclaredField(name);
                if (f.getType() == int.class) {
                    f.setAccessible(true);
                    return f;
                }
            } catch (ReflectiveOperationException | SecurityException ignored) {
            }
        }
        return null;
    }

    private static final class ScrollMirror {
        int displayPos;
        String lastValue = "";
        int lastCursor = -1;
        int lastInnerW = -1;
    }
}
