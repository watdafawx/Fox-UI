package io.github.watdafawx.foxui;

import com.mojang.blaze3d.systems.RenderSystem;

import org.jetbrains.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.PostChain;

/**
 * What lies behind a Frosted Glass screen: the world, blurred at most once per frame however many screens, backgrounds and popovers
 * are drawn, and a light dim over it.
 *
 * <p>Fox UI has no mixins, so the consuming mod calls {@link #beginFrame} when {@code GameRenderer#render} starts and {@link #blur}
 * before it draws the screen, with the game's own menu blur ({@code GameRenderer#blurEffect}). Render thread only. Since 1.2.0.
 */
public final class KitBackdrop {
    /** Blur radius in pixels on a 1080 px high window; it grows with the window, so the frost looks the same on every display. */
    private static final float RADIUS = 8.0F;
    private static final float MIN_RADIUS = 3.0F;
    private static final float MAX_RADIUS = 24.0F;

    private static boolean blurred;

    private KitBackdrop() {
    }

    /** Call once at the start of every frame. */
    public static void beginFrame() {
        blurred = false;
    }

    /** Whether the world has been blurred in this frame. */
    public static boolean isBlurred() {
        return blurred;
    }

    /** True for the first caller in a frame, who then has to blur. */
    public static boolean claim() {
        if (blurred)
            return false;
        blurred = true;
        return true;
    }

    /**
     * The radius for a window of this height. Frosted Glass has its own switch, so it blurs even with the game's menu blur set to 0;
     * a stronger setting there is respected.
     */
    public static float radius(int windowHeight, float menuBlurriness) {
        float scaled = Math.round(RADIUS * windowHeight / 1080.0F);
        return Math.min(MAX_RADIUS, Math.max(Math.max(MIN_RADIUS, scaled), menuBlurriness));
    }

    /**
     * Blurs everything drawn so far (the world), unless this frame already did. Call before the screen draws anything.
     *
     * @param effect the game's menu blur; null when its shader failed to load, then nothing is blurred
     */
    public static void blur(GuiGraphics gg, @Nullable PostChain effect, float partialTick) {
        if (effect == null || !claim())
            return;
        Minecraft mc = Minecraft.getInstance();
        gg.flush();
        // With the depth test on, the passes write depth, which hides what the screen draws next (NeoForge issue 1504).
        RenderSystem.disableDepthTest();
        effect.setUniform("Radius", radius(mc.getWindow().getHeight(), mc.options.getMenuBackgroundBlurriness()));
        effect.process(partialTick);
        mc.getMainRenderTarget().bindWrite(true);
    }

    /** Dims the world behind a screen, as much as the theme asks for. */
    public static void dim(GuiGraphics gg, GuiKitTheme theme, int x, int y, int w, int h) {
        gg.fill(x, y, x + w, y + h, theme.backdropFill);
    }
}
