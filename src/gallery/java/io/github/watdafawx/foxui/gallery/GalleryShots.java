package io.github.watdafawx.foxui.gallery;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.BooleanSupplier;

import io.github.watdafawx.foxui.GuiKitTheme;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Dev-only, {@code -PgalleryShots}: makes a world, photographs every gallery page in Frosted Glass (dark and light, by day and in a
 * dark cave, with and without blur) into {@code run/gallery/screenshots}, then closes the game. With AE2's assets as
 * {@code ae2.zip} and the Darkmode pack as {@code ae2-dark.zip} in {@code run/gallery/resourcepacks}, it also shoots the glass that
 * follows each of them.
 */
final class GalleryShots {
    private record Step(int ticks, BooleanSupplier ready, Runnable run) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static final String[] PAGES = {"buttons", "inputs", "rails", "terminal"};
    private static int waited;
    private static BlockPos spawn;

    private GalleryShots() {
    }

    static void start(Minecraft mc) {
        mc.options.getSoundSourceOptionInstance(SoundSource.MASTER).set(0.0);
        mc.options.pauseOnLostFocus = false;
        mc.options.hideGui = true;
        mc.options.showAutosaveIndicator().set(false);
        mc.getTutorial().stop();

        step(1, () -> mc.createWorldOpenFlows().createFreshLevel("gallery-" + System.currentTimeMillis(),
                new LevelSettings("gallery", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(),
                        WorldDataConfiguration.DEFAULT),
                new WorldOptions(20260101L, true, false), WorldPresets::createNormalWorldDimensions, mc.screen));
        STEPS.add(new Step(160, () -> mc.player != null && mc.screen == null, () -> {
            spawn = mc.player.blockPosition();
            commands(mc, "time set 5000", "weather clear", "gamerule doDaylightCycle false", "gamemode spectator @a", "tp @a ~ ~35 ~ 30 4");
        }));
        scene(mc, "day", 80);
        for (String pack : new String[]{"ae2", "ae2-dark"}) {
            step(1, () -> packs(mc, pack));
            step(40, () -> {
            });
            for (int page = 0; page < 4; page++)
                shot(mc, GuiKitTheme.Mode.AUTO, page, pack + "-" + PAGES[page], null, false, () -> selected(mc, pack));
        }
        step(1, () -> packs(mc, null));
        step(40, () -> {
            int x = spawn.getX(), z = spawn.getZ();
            mc.setScreen(null);
            commands(mc, box(x, z, 9, 20, 30, "cobblestone hollow"), box(x, z, 9, 20, 20, "stone"),
                    "setblock " + (x + 3) + " 21 " + (z + 6) + " torch", "setblock " + (x - 7) + " 21 " + (z + 8) + " torch",
                    "tp @a " + x + " 22 " + (z - 5) + " 0 5");
        });
        scene(mc, "cave", 80);
        step(5, mc::stop);
    }

    private static String box(int x, int z, int r, int y0, int y1, String block) {
        return "fill " + (x - r) + " " + y0 + " " + (z - r) + " " + (x + r) + " " + y1 + " " + (z + r) + " " + block;
    }

    private static void scene(Minecraft mc, String scene, int settle) {
        step(settle, () -> {
        });
        for (GuiKitTheme.Mode mode : new GuiKitTheme.Mode[]{GuiKitTheme.Mode.DARK, GuiKitTheme.Mode.LIGHT}) {
            String name = (mode == GuiKitTheme.Mode.DARK ? "dark-" : "light-") + scene + "-";
            for (int page = 0; page < 4; page++)
                shot(mc, mode, page, name + PAGES[page], null, false, null);
            shot(mc, mode, 2, name + "popover", GalleryScreen::openPopover, false, null);
            shot(mc, mode, 0, name + "display-menu", GalleryScreen::openPopover, false, null);
            shot(mc, mode, 0, name + "hover-button", s -> GalleryScreen.fixedMouse = s.at(30, 40), false, null);
            shot(mc, mode, 1, name + "hover-segment", s -> GalleryScreen.fixedMouse = s.at(260, 40), false, null);
            shot(mc, mode, 3, name + "terminal-noblur", null, true, null);
            shot(mc, mode, 1, name + "inputs-noblur", null, true, null);
        }
    }

    private static void shot(Minecraft mc, GuiKitTheme.Mode mode, int page, String name,
                             java.util.function.Consumer<GalleryScreen> then, boolean sharp, BooleanSupplier only) {
        step(2, () -> {
            if (only != null && !only.getAsBoolean())
                return;
            Gallery.PREFS.saveThemeMode(mode);
            Gallery.PREFS.saveGlass(true);
            System.setProperty("fox_ui.gallery.page", String.valueOf(page));
            GalleryScreen.sharpWorld = sharp;
            GalleryScreen.fixedMouse = new int[]{-50, -50};
            GalleryScreen screen = new GalleryScreen();
            mc.setScreen(screen);
            if (then != null)
                then.accept(screen);
        });
        step(6, () -> {
            if (only == null || only.getAsBoolean())
                Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), msg -> {
                });
        });
    }

    private static boolean selected(Minecraft mc, String pack) {
        return mc.getResourcePackRepository().getSelectedIds().contains("file/" + pack + ".zip");
    }

    /** Selects AE2's assets, with the Darkmode pack above them for {@code ae2-dark}; null for neither. */
    private static void packs(Minecraft mc, String pack) {
        var repo = mc.getResourcePackRepository();
        repo.reload();
        List<String> ids = new ArrayList<>(repo.getSelectedIds());
        ids.removeIf(id -> id.startsWith("file/ae2"));
        if (pack != null)
            ids.add("file/ae2.zip");
        if ("ae2-dark".equals(pack))
            ids.add("file/ae2-dark.zip");
        repo.setSelected(ids);
        mc.reloadResourcePacks();
    }

    private static void commands(Minecraft mc, String... lines) {
        var server = mc.getSingleplayerServer();
        server.execute(() -> {
            var source = server.createCommandSourceStack();
            for (String line : lines)
                server.getCommands().performPrefixedCommand(line.contains("~")
                        ? server.getPlayerList().getPlayers().get(0).createCommandSourceStack().withPermission(4) : source, line);
        });
    }

    private static void step(int wait, Runnable run) {
        STEPS.add(new Step(wait, () -> true, run));
    }

    static void tick(Minecraft mc) {
        Step next = STEPS.peek();
        if (next == null || mc.getOverlay() != null || !next.ready.getAsBoolean() || ++waited < next.ticks)
            return;
        waited = 0;
        STEPS.poll();
        next.run.run();
    }
}
