package com.playerhighlighter.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;

public class HighlightConfig {

    public enum HighlightType {
        NONE, ENEMY, TEAMMATE, NEUTRAL, CUSTOM
    }

    public static class PlayerEntry {
        public String name;
        public HighlightType type;
        public int color; // ARGB
        public String note;

        public PlayerEntry(String name, HighlightType type, int color, String note) {
            this.name = name;
            this.type = type;
            this.color = color;
            this.note = note;
        }
    }

    // Preset colors for each type
    public static int getPresetColor(HighlightType type) {
        return switch (type) {
            case ENEMY    -> 0xFFFF3333; // Red
            case TEAMMATE -> 0xFF33FF66; // Green
            case NEUTRAL  -> 0xFFFFAA00; // Orange
            case CUSTOM   -> 0xFF9933FF; // Purple
            default       -> 0x00000000;
        };
    }

    public static class ConfigData {
        public Map<String, PlayerEntry> players = new HashMap<>();
        public float glowOpacity = 0.6f;
        public boolean showNameTags = true;
        public boolean showThroughWalls = true;
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static ConfigData data = new ConfigData();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve("player-highlighter.json");

    public static void load() {
        try {
            File f = CONFIG_PATH.toFile();
            if (f.exists()) {
                try (Reader r = new FileReader(f)) {
                    ConfigData loaded = GSON.fromJson(r, ConfigData.class);
                    if (loaded != null) data = loaded;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static void save() {
        try {
            try (Writer w = new FileWriter(CONFIG_PATH.toFile())) {
                GSON.toJson(data, w);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static Map<String, PlayerEntry> getPlayers() {
        return data.players;
    }

    public static PlayerEntry getEntry(String name) {
        return data.players.get(name.toLowerCase());
    }

    public static void setEntry(String name, HighlightType type, int color, String note) {
        if (type == HighlightType.NONE) {
            data.players.remove(name.toLowerCase());
        } else {
            data.players.put(name.toLowerCase(), new PlayerEntry(name, type, color, note));
        }
        save();
    }

    public static void removeEntry(String name) {
        data.players.remove(name.toLowerCase());
        save();
    }

    public static float getGlowOpacity() { return data.glowOpacity; }
    public static void setGlowOpacity(float v) { data.glowOpacity = v; save(); }

    public static boolean isShowNameTags() { return data.showNameTags; }
    public static void setShowNameTags(boolean v) { data.showNameTags = v; save(); }

    public static boolean isShowThroughWalls() { return data.showThroughWalls; }
    public static void setShowThroughWalls(boolean v) { data.showThroughWalls = v; save(); }
}
