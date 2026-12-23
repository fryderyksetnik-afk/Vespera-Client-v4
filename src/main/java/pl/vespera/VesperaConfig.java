package pl.vespera;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class VesperaConfig {
    public static final int UNSET = Integer.MIN_VALUE;

    public static boolean showHud = true;      // FPS + PING
    public static boolean boostFps = false;    // x2 licznika (wizualnie)
    public static boolean targetHud = true;    // panel gracza na celowniku
    public static boolean lowHpWarn = true;    // serce ostrzegawcze < 3 serc
    public static boolean galacticSky = false; // galaktyczne niebo
    public static int swing = 0;               // -5..5

    // pozycje: [stats x,y][target x,y][lowhp x,y]
    public static final int[] pos = {UNSET, UNSET, UNSET, UNSET, UNSET, UNSET};

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("vespera.properties");
    }

    private static int num(Properties p, String key, int def) {
        try {
            return Integer.parseInt(p.getProperty(key, String.valueOf(def)));
        } catch (Exception e) {
            return def;
        }
    }

    public static void load() {
        try {
            Path f = file();
            if (!Files.exists(f)) return;
            Properties p = new Properties();
            try (InputStream in = Files.newInputStream(f)) {
                p.load(in);
            }
            showHud = Boolean.parseBoolean(p.getProperty("showHud", "true"));
            boostFps = Boolean.parseBoolean(p.getProperty("boostFps", "false"));
            targetHud = Boolean.parseBoolean(p.getProperty("targetHud", "true"));
            lowHpWarn = Boolean.parseBoolean(p.getProperty("lowHpWarn", "true"));
            galacticSky = Boolean.parseBoolean(p.getProperty("galacticSky", "false"));
            swing = Math.max(-5, Math.min(5, num(p, "swing", 0)));
            for (int i = 0; i < pos.length; i++) pos[i] = num(p, "pos" + i, UNSET);
        } catch (Exception ignored) {
        }
    }

    public static void save() {
        try {
            Properties p = new Properties();
            p.setProperty("showHud", String.valueOf(showHud));
            p.setProperty("boostFps", String.valueOf(boostFps));
            p.setProperty("targetHud", String.valueOf(targetHud));
            p.setProperty("lowHpWarn", String.valueOf(lowHpWarn));
            p.setProperty("galacticSky", String.valueOf(galacticSky));
            p.setProperty("swing", String.valueOf(swing));
            for (int i = 0; i < pos.length; i++) p.setProperty("pos" + i, String.valueOf(pos[i]));
            try (OutputStream out = Files.newOutputStream(file())) {
                p.store(out, "Vespera Client");
            }
        } catch (Exception ignored) {
        }
    }

    private VesperaConfig() {}
}
