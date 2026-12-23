package io.github.watdafawx.foxui.layout;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;

/** A vanilla-looking tooltip of text and pictures, which vanilla itself only offers for item tooltips. */
public final class TooltipDraw {
    private static final int Z = 400;

    private TooltipDraw() {
    }

    public static void draw(GuiGraphics gg, Font font, List<ClientTooltipComponent> lines, int mouseX, int mouseY) {
        if (lines.isEmpty())
            return;
        int width = 0;
        int height = lines.size() == 1 ? -2 : 0;
        for (ClientTooltipComponent line : lines) {
            width = Math.max(width, line.getWidth(font));
            height += line.getHeight();
        }
        var at = DefaultTooltipPositioner.INSTANCE.positionTooltip(gg.guiWidth(), gg.guiHeight(), mouseX, mouseY, width, height);
        int x = at.x(), y = at.y(), w = width, h = height;
        gg.pose().pushPose();
        gg.drawManaged(() -> TooltipRenderUtil.renderTooltipBackground(gg, x, y, w, h, Z));
        gg.pose().translate(0, 0, Z);
        int lineY = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).renderText(font, x, lineY, gg.pose().last().pose(), gg.bufferSource());
            lineY += lines.get(i).getHeight() + (i == 0 ? 2 : 0);
        }
        gg.flush();
        lineY = y;
        for (int i = 0; i < lines.size(); i++) {
            lines.get(i).renderImage(font, x, lineY, gg);
            lineY += lines.get(i).getHeight() + (i == 0 ? 2 : 0);
        }
        gg.pose().popPose();
    }
}
