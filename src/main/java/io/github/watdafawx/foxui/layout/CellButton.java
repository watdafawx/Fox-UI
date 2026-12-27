package io.github.watdafawx.foxui.layout;

import java.util.function.Supplier;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import io.github.watdafawx.foxui.GuiKitTheme;

/**
 * A cell of a list row that is, frame by frame, a button, a plain note or nothing. For long lists whose rows change with what
 * the game reports: no widgets to add, remove or keep in step.
 */
public class CellButton extends Node {
    /** What the cell shows now; a {@code button} is drawn with a face and pressed, otherwise the label is a note in {@code color}. */
    public record Face(String label, boolean button, boolean selected, int color, @Nullable Component tooltip) {
        public static Face button(String label, boolean selected, @Nullable Component tooltip) {
            return new Face(label, true, selected, 0, tooltip);
        }

        public static Face note(String label, int color, @Nullable Component tooltip) {
            return new Face(label, false, false, color, tooltip);
        }
    }

    private final Supplier<GuiKitTheme> theme;
    private final Supplier<@Nullable Face> face;
    private final Runnable action;

    public CellButton(Supplier<GuiKitTheme> theme, int width, int height, Supplier<@Nullable Face> face, Runnable action) {
        super(Size.fixed(width), Size.fixed(height));
        this.theme = theme;
        this.face = face;
        this.action = action;
    }

    @Override
    protected void draw(GuiGraphics gg, int mouseX, int mouseY, float partialTick) {
        Face now = face.get();
        tooltip(now == null ? null : now.tooltip());
        if (now == null)
            return;
        var font = Minecraft.getInstance().font;
        String label = font.plainSubstrByWidth(now.label(), width() - 4);
        int textY = y() + (height() - 7) / 2;
        if (!now.button()) {
            gg.drawString(font, label, x(), textY, now.color(), false);
            return;
        }
        GuiKitTheme t = theme.get();
        boolean over = contains(mouseX, mouseY);
        t.drawButtonBg(gg, x(), y(), width(), height(), true, over, now.selected());
        gg.drawString(font, label, x() + Math.max(2, (width() - font.width(label)) / 2), t.buttonTextY(y(), height(), true, over),
                now.selected() ? t.btnSelectedText : over ? t.btnHoverText : t.btnText, false);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Face now = face.get();
        if (button != 0 || now == null || !now.button())
            return false;
        LayoutKit.click();
        action.run();
        return true;
    }
}
