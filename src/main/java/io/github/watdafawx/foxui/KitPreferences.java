package io.github.watdafawx.foxui;

import java.util.Locale;

/**
 * Where one mod keeps its GUI choices: the theme mode, Frosted Glass and a GUI scale per screen. The mod implements it over its own
 * config, or uses {@link #inFile}. Fox UI stores nothing itself, so mods sharing one copy of it keep separate choices.
 *
 * <p>New methods added here will be {@code default} ones: a mod may run with a newer Fox UI than it was built against.
 */
public interface KitPreferences {
    GuiKitTheme.Mode themeMode();

    void saveThemeMode(GuiKitTheme.Mode mode);

    /** Frosted Glass (translucent surfaces), on top of Light or Dark. */
    boolean glass();

    void saveGlass(boolean glass);

    /**
     * How strongly the world behind glass is blurred, 0 (sharp) to 100 percent; -1 when the mod does not blur, then
     * {@link KitDisplayMenu} has no slider for it. The mod passes it to {@link KitBackdrop#blur}. Since 1.7.0.
     */
    default int glassBlur() {
        return -1;
    }

    default void saveGlassBlur(int percent) {
    }

    /** The saved scale of the screen {@code key}: {@link KitScale#GAME}, {@link KitScale#AUTO} or a fixed scale from 1. */
    int scale(String key);

    void saveScale(String key, int saved);

    /** Builds the theme for the saved choices. This samples the AE2 textures, so keep the result while a screen is open. */
    default GuiKitTheme loadTheme() {
        return GuiKitTheme.load(themeMode(), glass());
    }

    /** Everything in one properties file: {@code theme}, {@code glass}, and each screen's scale under its own key. */
    static KitPreferences inFile(KitScalePrefs file) {
        return new KitPreferences() {
            @Override
            public GuiKitTheme.Mode themeMode() {
                try {
                    return GuiKitTheme.Mode.valueOf(file.getString("theme", "AUTO").toUpperCase(Locale.ROOT));
                } catch (IllegalArgumentException ex) {
                    return GuiKitTheme.Mode.AUTO;
                }
            }

            @Override
            public void saveThemeMode(GuiKitTheme.Mode mode) {
                file.setString("theme", mode.name());
            }

            @Override
            public boolean glass() {
                return Boolean.parseBoolean(file.getString("glass", "false"));
            }

            @Override
            public void saveGlass(boolean glass) {
                file.setString("glass", Boolean.toString(glass));
            }

            @Override
            public int scale(String key) {
                return file.get(key);
            }

            @Override
            public void saveScale(String key, int saved) {
                file.set(key, saved);
            }
        };
    }
}
