package io.github.watdafawx.foxui.gallery;

import io.github.watdafawx.foxui.KitPopovers;
import io.github.watdafawx.foxui.KitPreferences;
import io.github.watdafawx.foxui.KitScale;
import io.github.watdafawx.foxui.KitScalePrefs;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.sounds.SoundSource;

/** Dev-only entry point: opens {@link GalleryScreen} from the title screen when {@code -Dfox_ui.gallery=true}. */
public final class Gallery implements ClientModInitializer {
    static final KitPopovers POPOVERS = new KitPopovers();
    static final KitPreferences PREFS = KitPreferences.inFile(new KitScalePrefs(
            FabricLoader.getInstance().getConfigDir().resolve("fox-ui-gallery.properties"), "Fox UI gallery: GUI choices"));

    private boolean opened;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (screen instanceof GalleryScreen)
                // After the screen and its tooltips, where a mod draws its popovers.
                ScreenEvents.afterRender(screen).register((s, gg, mouseX, mouseY, delta) -> POPOVERS.render(s, gg, mouseX, mouseY, delta));
        });
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        KitScale.onTick();
        GalleryShots.tick(mc);
        if (opened || !Boolean.getBoolean("fox_ui.gallery") || mc.getOverlay() != null
                || !(mc.screen instanceof TitleScreen || mc.screen instanceof AccessibilityOnboardingScreen))
            return;

        opened = true;
        if (Boolean.getBoolean("fox_ui.gallery.shots")) {
            GalleryShots.start(mc);
            return;
        }
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        mc.options.pauseOnLostFocus = false;
        GalleryScreen screen = new GalleryScreen();
        KitScale.onOpening(screen);
        mc.setScreen(screen);
    }
}
