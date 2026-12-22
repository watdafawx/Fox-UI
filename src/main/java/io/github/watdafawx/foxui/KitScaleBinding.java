package io.github.watdafawx.foxui;

import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/**
 * Where one screen keeps its own GUI scale, so {@link KitDisplayMenu} and {@link KitScale} can use it without knowing the mod's
 * config. Saved values: {@link KitScale#GAME} (0) follows the game, {@link KitScale#AUTO} (-1) fits the screen, {@code n >= 1} is fixed.
 */
public interface KitScaleBinding {
    int DEFAULT_MAX = 6;

    int get();

    void set(int saved);

    /** The scale Auto picks for a window of this framebuffer size (the largest that still fits the screen comfortably). */
    int autoScale(int framebufferW, int framebufferH);

    /** The largest fixed scale the slider offers. */
    default int maxScale() {
        return DEFAULT_MAX;
    }

    @FunctionalInterface
    interface AutoFit {
        int apply(int framebufferW, int framebufferH);
    }

    static KitScaleBinding of(IntSupplier get, IntConsumer set, AutoFit auto, int max) {
        return new KitScaleBinding() {
            @Override
            public int get() {
                return get.getAsInt();
            }

            @Override
            public void set(int saved) {
                set.accept(saved);
            }

            @Override
            public int autoScale(int fbW, int fbH) {
                return auto.apply(fbW, fbH);
            }

            @Override
            public int maxScale() {
                return max;
            }
        };
    }

    /** A scale kept in {@code prefs} under {@code key}; Auto fits a {@code fitW x fitH} GUI-pixel screen. Starts at Game. */
    static KitScaleBinding forScreen(KitPreferences prefs, String key, int fitW, int fitH) {
        return of(() -> prefs.scale(key), v -> prefs.saveScale(key, v), (w, h) -> KitScale.autoScale(w, h, fitW, fitH), DEFAULT_MAX);
    }
}
