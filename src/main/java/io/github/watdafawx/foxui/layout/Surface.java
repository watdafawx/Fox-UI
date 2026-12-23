package io.github.watdafawx.foxui.layout;

import net.minecraft.client.gui.GuiGraphics;

/** Draws the background of a {@link Node} in its rectangle. */
@FunctionalInterface
public interface Surface {
    void draw(GuiGraphics gg, int x, int y, int w, int h);
}
