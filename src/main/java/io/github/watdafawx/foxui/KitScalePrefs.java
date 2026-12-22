package io.github.watdafawx.foxui;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

/**
 * A mod's own properties file with one GUI scale per screen, and any other small GUI choice as text. Create one instance per file
 * and keep it: each instance holds the file's contents once read. A missing or unreadable scale is {@link KitScale#GAME}.
 */
public final class KitScalePrefs {
    private static final Logger LOG = LogUtils.getLogger();
    private static final int MAX = 8;

    private final Path file;
    private final String comment;
    private final Properties props = new Properties();
    private boolean loaded;

    /** @param comment the first line of the file, telling a player what it is */
    public KitScalePrefs(Path file, String comment) {
        this.file = file;
        this.comment = comment;
    }

    private void load() {
        if (loaded)
            return;

        loaded = true;
        if (!Files.isRegularFile(file))
            return;

        try (Reader r = Files.newBufferedReader(file)) {
            props.load(r);
        } catch (IOException | IllegalArgumentException ex) {
            LOG.warn("Could not read {}", file, ex);
        }
    }

    public int get(String key) {
        load();
        try {
            return Math.max(KitScale.AUTO, Math.min(MAX, Integer.parseInt(props.getProperty(key, "0").trim())));
        } catch (NumberFormatException ex) {
            return KitScale.GAME;
        }
    }

    public void set(String key, int value) {
        setString(key, Integer.toString(value));
    }

    public String getString(String key, String fallback) {
        load();
        return props.getProperty(key, fallback).trim();
    }

    public void setString(String key, String value) {
        load();
        props.setProperty(key, value);
        try {
            Path dir = file.getParent();
            if (dir != null)
                Files.createDirectories(dir);
            try (Writer w = Files.newBufferedWriter(file)) {
                props.store(w, comment);
            }
        } catch (IOException ex) {
            LOG.warn("Could not write {}", file, ex);
        }
    }
}
