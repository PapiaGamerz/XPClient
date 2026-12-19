package git.artdeell.mojo.xp.gfx;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import git.artdeell.mojo.instances.Instance;
import git.artdeell.mojo.instances.Instances;
import git.artdeell.mojo.prefs.LauncherPreferences;
import git.artdeell.mojo.utils.MCOptionUtils;

import java.io.File;

/**
 * The XP GFX engine: four presets that write real settings.
 *
 * Two kinds of setting are written. Launcher settings (resolution scale, JVM heap, vsync,
 * sustained performance, big-core affinity) go into the launcher's own preferences, which the
 * runtime reads when the game starts. Game settings (render distance, simulation distance, fps
 * limit, graphics quality, particles, clouds, entity shadows, mipmap, smooth lighting) go into
 * the selected instance's {@code options.txt}, which is Minecraft's own configuration file.
 *
 * Nothing here promises a frame rate. A preset changes configuration; what the device then does
 * with it is the device's business.
 */
public enum GfxPreset {
    POWER_SAVER("power_saver", 60, 40, 5, 4, 30, "fast", false, false, false, 0, 0),
    BALANCED("balanced", 80, 55, 8, 6, 60, "fancy", true, true, false, 2, 1),
    PERFORMANCE("performance", 100, 70, 12, 10, 120, "fancy", true, true, true, 4, 1),
    /** Keeps whatever the user set by hand: applying it writes nothing. */
    CUSTOM("custom", -1, -1, -1, -1, -1, null, false, false, false, -1, -1);

    private static final String PREFS = "xp_gfx";
    private static final String KEY_PRESET = "preset";

    public final String id;
    /** Percentage of the native resolution the game is rendered at. */
    public final int resolutionPercent;
    /** Share of the device's usable RAM to hand the JVM, as a percentage of the launcher default. */
    public final int heapPercentOfDefault;
    public final int renderDistance;
    public final int simulationDistance;
    public final int fpsLimit;
    @Nullable public final String graphicsMode;
    public final boolean smoothLighting;
    public final boolean clouds;
    public final boolean entityShadows;
    /** Mipmap levels, 0 to 4. */
    public final int mipmapLevels;
    /** 0 minimal, 1 decreased, 2 all. */
    public final int particles;

    GfxPreset(String id, int resolutionPercent, int heapPercentOfDefault, int renderDistance,
              int simulationDistance, int fpsLimit, @Nullable String graphicsMode,
              boolean smoothLighting, boolean clouds, boolean entityShadows,
              int mipmapLevels, int particles) {
        this.id = id;
        this.resolutionPercent = resolutionPercent;
        this.heapPercentOfDefault = heapPercentOfDefault;
        this.renderDistance = renderDistance;
        this.simulationDistance = simulationDistance;
        this.fpsLimit = fpsLimit;
        this.graphicsMode = graphicsMode;
        this.smoothLighting = smoothLighting;
        this.clouds = clouds;
        this.entityShadows = entityShadows;
        this.mipmapLevels = mipmapLevels;
        this.particles = particles;
    }

    public static GfxPreset byId(@Nullable String id) {
        if (id != null) {
            for (GfxPreset preset : values()) if (preset.id.equals(id)) return preset;
        }
        return CUSTOM;
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** The preset the user last applied, CUSTOM when they have changed things by hand since. */
    public static GfxPreset current(@NonNull Context context) {
        return byId(prefs(context).getString(KEY_PRESET, CUSTOM.id));
    }

    /**
     * Applies the preset. Launcher settings are always written; the game settings are only
     * written when the selected instance already has a game directory, and the result says
     * whether they were.
     */
    public Result apply(@NonNull Context context) {
        if (this == CUSTOM) {
            prefs(context).edit().putString(KEY_PRESET, id).apply();
            return new Result(true, false, null);
        }
        DeviceProfile profile = DeviceProfile.of(context);
        SharedPreferences launcherPrefs = LauncherPreferences.DEFAULT_PREF;
        SharedPreferences.Editor editor = launcherPrefs.edit();

        editor.putInt("resolutionRatio", resolutionPercent);
        // Never over-allocate: the heap stays a share of what the launcher itself considers safe
        int safeDefault = LauncherPreferences.findBestRAMAllocation(context);
        int heap = Math.max(256, (safeDefault * heapPercentOfDefault) / 100);
        if (profile.totalRamMb > 0) heap = Math.min(heap, profile.totalRamMb / 2);
        editor.putInt("allocation", heap);
        editor.putBoolean("force_vsync", this != PERFORMANCE);
        editor.putBoolean("sustainedPerformance", this == PERFORMANCE);
        editor.putBoolean("bigCoreAffinity", this == PERFORMANCE);
        editor.putString(KEY_PRESET, id);
        editor.apply();
        prefs(context).edit().putString(KEY_PRESET, id).apply();
        LauncherPreferences.loadPreferences(context);

        String gameProblem = applyGameOptions();
        return new Result(true, gameProblem == null, gameProblem);
    }

    /**
     * Writes the game-side options into the selected instance's options.txt.
     * @return null when they were written, otherwise why they were not
     */
    @Nullable
    private String applyGameOptions() {
        Instance instance = Instances.loadSelectedInstance();
        if (instance == null) return "No instance is selected yet.";
        File gameDirectory = instance.getGameDirectory();
        if (gameDirectory == null || !gameDirectory.isDirectory()) {
            return "The instance has no game folder yet; game options are written after the first launch.";
        }
        try {
            MCOptionUtils.load(gameDirectory.getAbsolutePath());
            MCOptionUtils.set("renderDistance", String.valueOf(renderDistance));
            MCOptionUtils.set("simulationDistance", String.valueOf(simulationDistance));
            MCOptionUtils.set("maxFps", String.valueOf(fpsLimit));
            if (graphicsMode != null) MCOptionUtils.set("graphicsMode", graphicsMode);
            MCOptionUtils.set("ao", smoothLighting ? "true" : "false");
            MCOptionUtils.set("renderClouds", clouds ? "\"true\"" : "\"false\"");
            MCOptionUtils.set("entityShadows", entityShadows ? "true" : "false");
            MCOptionUtils.set("mipmapLevels", String.valueOf(mipmapLevels));
            MCOptionUtils.set("particles", String.valueOf(particles));
            MCOptionUtils.save();
            return null;
        } catch (RuntimeException e) {
            String message = e.getMessage();
            return message == null ? e.getClass().getSimpleName() : message;
        }
    }

    /** What applying a preset actually did. */
    public static final class Result {
        public final boolean launcherSettingsWritten;
        public final boolean gameOptionsWritten;
        @Nullable public final String gameOptionsProblem;

        Result(boolean launcherSettingsWritten, boolean gameOptionsWritten,
               @Nullable String gameOptionsProblem) {
            this.launcherSettingsWritten = launcherSettingsWritten;
            this.gameOptionsWritten = gameOptionsWritten;
            this.gameOptionsProblem = gameOptionsProblem;
        }
    }
}
