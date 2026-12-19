package git.artdeell.mojo.xp.gfx;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;
import android.os.StatFs;
import android.view.Display;
import android.view.WindowManager;

import androidx.annotation.NonNull;

import git.artdeell.mojo.utils.GpuUtils;

/**
 * What XP Client could actually detect about this device. Every field is read from the system;
 * nothing is guessed, and a value the platform does not expose is reported as unknown rather
 * than filled in.
 */
public final class DeviceProfile {
    public final String model;
    public final String androidVersion;
    public final int sdkInt;
    public final String abi;
    public final int cpuCores;
    /** Total physical RAM in MB, or -1 when the system did not report it. */
    public final int totalRamMb;
    public final int availableRamMb;
    public final long freeStorageBytes;
    public final boolean vulkanSupported;
    public final int glesMajorVersion;
    public final String gpuVendor;
    public final String gpuRenderer;
    public final int screenWidth;
    public final int screenHeight;
    public final float refreshRate;

    private DeviceProfile(Context context) {
        model = Build.MANUFACTURER + " " + Build.MODEL;
        androidVersion = Build.VERSION.RELEASE;
        sdkInt = Build.VERSION.SDK_INT;
        String[] abis = Build.SUPPORTED_ABIS;
        abi = abis != null && abis.length > 0 ? abis[0] : "unknown";
        cpuCores = Runtime.getRuntime().availableProcessors();

        ActivityManager activityManager =
                (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        if (activityManager != null) {
            activityManager.getMemoryInfo(memoryInfo);
            totalRamMb = (int) (memoryInfo.totalMem / (1024L * 1024L));
            availableRamMb = (int) (memoryInfo.availMem / (1024L * 1024L));
        } else {
            totalRamMb = -1;
            availableRamMb = -1;
        }

        long free;
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            free = stat.getAvailableBytes();
        } catch (RuntimeException e) {
            free = -1L;
        }
        freeStorageBytes = free;

        vulkanSupported = GpuUtils.checkVulkanSupport(context.getPackageManager());

        GpuUtils.GLInfo glInfo = null;
        try {
            glInfo = GpuUtils.getGlInfo();
        } catch (Throwable ignored) {
            // The GL probe can fail on an unusual driver: report it as unknown instead of crashing
        }
        glesMajorVersion = glInfo == null ? -1 : glInfo.glesMajorVersion;
        gpuVendor = glInfo == null ? "" : glInfo.vendor;
        gpuRenderer = glInfo == null ? "" : glInfo.renderer;

        int width = 0, height = 0;
        float rate = 0f;
        WindowManager windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
        if (windowManager != null) {
            Display display = windowManager.getDefaultDisplay();
            android.graphics.Point size = new android.graphics.Point();
            display.getRealSize(size);
            width = size.x;
            height = size.y;
            rate = display.getRefreshRate();
        }
        screenWidth = width;
        screenHeight = height;
        refreshRate = rate;
    }

    public static DeviceProfile of(@NonNull Context context) {
        return new DeviceProfile(context.getApplicationContext());
    }

    /**
     * The preset this device profile suggests. Deliberately conservative: a recommendation, not a
     * promise about frame rates.
     */
    public GfxPreset recommendedPreset() {
        if (totalRamMb < 0) return GfxPreset.BALANCED;
        if (totalRamMb < 3072 || cpuCores <= 4) return GfxPreset.POWER_SAVER;
        if (totalRamMb >= 7168 && cpuCores >= 8) return GfxPreset.PERFORMANCE;
        return GfxPreset.BALANCED;
    }

    public boolean hasGpuInfo() {
        return gpuRenderer != null && !gpuRenderer.isEmpty();
    }
}
