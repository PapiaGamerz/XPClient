package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceVideoFragment;
import git.artdeell.mojo.xp.gfx.DeviceProfile;
import git.artdeell.mojo.xp.gfx.GfxPreset;

/**
 * The XP GFX engine screen: what this device is, which preset is recommended for it, and the
 * four presets.
 *
 * Applying a preset writes real settings and the screen reports exactly what was written,
 * including when the game-side options could not be written yet. It does not display or promise
 * a frame rate: XP Client cannot measure the game's FPS from the launcher, so it does not claim to.
 */
public class XPGfxFragment extends Fragment {
    public static final String TAG = "XPGfxFragment";

    private TextView mResult;

    public XPGfxFragment() {
        super(R.layout.fragment_xp_gfx);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        DeviceProfile profile = DeviceProfile.of(context);
        mResult = view.findViewById(R.id.xp_gfx_result);

        TextView recommendation = view.findViewById(R.id.xp_gfx_recommendation);
        recommendation.setText(getString(R.string.xp_gfx_recommended,
                displayName(profile.recommendedPreset())));

        LinearLayout rows = view.findViewById(R.id.xp_gfx_rows);
        addRow(rows, getString(R.string.xp_about_label_android),
                profile.androidVersion + " (API " + profile.sdkInt + ")");
        addRow(rows, getString(R.string.xp_about_label_abi),
                profile.abi + " · " + profile.cpuCores + " cores");
        addRow(rows, getString(R.string.xp_about_label_ram), profile.totalRamMb > 0
                ? Formatter.formatShortFileSize(context, profile.totalRamMb * 1024L * 1024L)
                  + " total, " + Formatter.formatShortFileSize(context,
                        Math.max(0, profile.availableRamMb) * 1024L * 1024L) + " free"
                : getString(R.string.xp_about_unknown));
        addRow(rows, getString(R.string.xp_about_label_gpu), profile.hasGpuInfo()
                ? profile.gpuVendor + " " + profile.gpuRenderer
                : getString(R.string.xp_about_unknown));
        addRow(rows, "OpenGL ES", profile.glesMajorVersion > 0
                ? String.valueOf(profile.glesMajorVersion) : getString(R.string.xp_about_unknown));
        addRow(rows, "Vulkan", profile.vulkanSupported ? "Supported" : "Not reported by this device");
        addRow(rows, "Display", profile.screenWidth > 0
                ? profile.screenWidth + " × " + profile.screenHeight
                  + " @ " + Math.round(profile.refreshRate) + " Hz"
                : getString(R.string.xp_about_unknown));
        addRow(rows, "Free storage", profile.freeStorageBytes > 0
                ? Formatter.formatShortFileSize(context, profile.freeStorageBytes)
                : getString(R.string.xp_about_unknown));
        addRow(rows, "Active preset", displayName(GfxPreset.current(context)));

        view.findViewById(R.id.xp_gfx_power_saver).setOnClickListener(v -> apply(GfxPreset.POWER_SAVER));
        view.findViewById(R.id.xp_gfx_balanced).setOnClickListener(v -> apply(GfxPreset.BALANCED));
        view.findViewById(R.id.xp_gfx_performance).setOnClickListener(v -> apply(GfxPreset.PERFORMANCE));
        view.findViewById(R.id.xp_gfx_custom).setOnClickListener(v -> apply(GfxPreset.CUSTOM));
        view.findViewById(R.id.xp_gfx_open_video).setOnClickListener(v ->
                Tools.swapFragment(requireActivity(), LauncherPreferenceVideoFragment.class,
                        "XP_VIDEO_SETTINGS", null));
    }

    private void apply(GfxPreset preset) {
        GfxPreset.Result result = preset.apply(requireContext());
        if (mResult == null) return;
        if (preset == GfxPreset.CUSTOM) {
            mResult.setText(R.string.xp_gfx_applied);
        } else if (result.gameOptionsWritten) {
            mResult.setText(R.string.xp_gfx_applied_with_game);
        } else {
            mResult.setText(getString(R.string.xp_gfx_game_not_written,
                    result.gameOptionsProblem == null ? "" : result.gameOptionsProblem));
        }
    }

    private String displayName(GfxPreset preset) {
        switch (preset) {
            case POWER_SAVER: return getString(R.string.xp_gfx_preset_power_saver);
            case BALANCED: return getString(R.string.xp_gfx_preset_balanced);
            case PERFORMANCE: return getString(R.string.xp_gfx_preset_performance);
            default: return getString(R.string.xp_gfx_preset_custom);
        }
    }

    private void addRow(@NonNull LinearLayout parent, @NonNull String label, @NonNull String value) {
        Context context = parent.getContext();
        LinearLayout row = new LinearLayout(context);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.TOP);
        int padding = Math.round(4 * getResources().getDisplayMetrics().density);
        row.setPadding(0, padding, 0, padding);

        TextView labelView = new TextView(context, null, 0, R.style.XPAboutLabel);
        labelView.setLayoutParams(new LinearLayout.LayoutParams(
                getResources().getDimensionPixelSize(R.dimen._90sdp),
                LinearLayout.LayoutParams.WRAP_CONTENT));
        labelView.setText(label);

        TextView valueView = new TextView(context, null, 0, R.style.XPAboutValue);
        valueView.setLayoutParams(new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        valueView.setText(value);

        row.addView(labelView);
        row.addView(valueView);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        mResult = null;
    }
}
