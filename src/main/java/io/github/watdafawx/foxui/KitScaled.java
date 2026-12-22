package io.github.watdafawx.foxui;

/**
 * A screen with its own GUI scale, independent of the game's. {@link KitScale} swaps the window's scale while such a screen is open
 * and puts the game's back on the way out, using this binding.
 */
public interface KitScaled {
    KitScaleBinding scaleBinding();

    /**
     * Whether Frosted Glass should blur the world behind this screen. False for a screen the player works in the world through: its
     * panels are glass, but the world stays sharp. Fox UI only carries the answer; the mod that calls {@link KitBackdrop#blur} asks.
     */
    default boolean blursWorld() {
        return true;
    }
}
