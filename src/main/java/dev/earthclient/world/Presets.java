package dev.earthclient.world;

import dev.earthclient.config.Config;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Path;

public final class Presets {
    private static Path slot(int n) { return FabricLoader.getInstance().getConfigDir().resolve("earthclient-preset" + n + ".json"); }

    public static void save(int n) { Config.write(slot(n)); }

    /** An empty slot changes nothing. */
    public static void load(int n) {
        Config.read(slot(n));
        Config.save();
    }

    public static void maxFps() { Optimizer.maxFps(); }

    public static void defaults() {
        Config.resetAll();
        Config.save();
    }
}
