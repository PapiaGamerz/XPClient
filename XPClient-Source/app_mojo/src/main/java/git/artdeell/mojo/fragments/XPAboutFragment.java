package git.artdeell.mojo.fragments;

import android.content.Context;
import android.os.Build;
import android.os.Bundle;
import android.text.format.Formatter;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import git.artdeell.mojo.BuildConfig;
import git.artdeell.mojo.R;
import git.artdeell.mojo.xp.XPConfig;
import git.artdeell.mojo.xp.discord.XPDiscord;
import git.artdeell.mojo.xp.discord.XPRichPresence;
import git.artdeell.mojo.xp.gfx.DeviceProfile;
import git.artdeell.mojo.xp.update.XPUpdateDialog;
import git.artdeell.mojo.xp.update.XPUpdater;

/**
 * About XP Client: exactly what this build is and what it is configured with.
 *
 * Every row is read from the installed package or from the device. A value that is not set in
 * this build is shown as not configured, never filled in with a plausible-looking default.
 */
public class XPAboutFragment extends Fragment {
    public static final String TAG = "XPAboutFragment";

    public XPAboutFragment() {
        super(R.layout.fragment_xp_about);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Context context = requireContext();
        LinearLayout rows = view.findViewById(R.id.xp_about_rows);
        DeviceProfile profile = DeviceProfile.of(context);

        addRow(rows, getString(R.string.xp_about_label_version), BuildConfig.VERSION_NAME);
        addRow(rows, getString(R.string.xp_about_label_build),
                String.valueOf(XPUpdater.currentVersionCode(context)));
        addRow(rows, getString(R.string.xp_about_label_package), context.getPackageName());
        addRow(rows, getString(R.string.xp_about_label_channel),
                XPConfig.RELEASE_CHANNEL.isEmpty()
                        ? getString(R.string.xp_about_not_configured) : XPConfig.RELEASE_CHANNEL);

        String fingerprint = XPUpdater.ownSigningFingerprint(context);
        addRow(rows, getString(R.string.xp_about_label_signature),
                fingerprint == null ? getString(R.string.xp_about_unknown) : fingerprint);

        addRow(rows, getString(R.string.xp_about_label_abi), profile.abi);
        addRow(rows, getString(R.string.xp_about_label_android),
                profile.androidVersion + " (API " + profile.sdkInt + ")");
        addRow(rows, getString(R.string.xp_about_label_ram), profile.totalRamMb > 0
                ? Formatter.formatShortFileSize(context, profile.totalRamMb * 1024L * 1024L)
                : getString(R.string.xp_about_unknown));
        addRow(rows, getString(R.string.xp_about_label_gpu), profile.hasGpuInfo()
                ? profile.gpuRenderer + " · Vulkan " + (profile.vulkanSupported ? "yes" : "no")
                : getString(R.string.xp_about_unknown));
        addRow(rows, getString(R.string.xp_about_label_update), XPConfig.hasUpdateEndpoint()
                ? XPConfig.UPDATE_MANIFEST_URL : getString(R.string.xp_about_not_configured));
        addRow(rows, getString(R.string.xp_about_label_discord), XPConfig.hasDiscordInvite()
                ? XPConfig.DISCORD_INVITE_URL : getString(R.string.xp_about_not_configured));

        TextView discordStatus = view.findViewById(R.id.xp_about_discord_status);
        discordStatus.setText(XPRichPresence.statusText(context));

        view.findViewById(R.id.xp_about_update_button).setOnClickListener(v -> {
            if (getActivity() != null) XPUpdateDialog.checkNow(getActivity());
        });
        view.findViewById(R.id.xp_about_discord_button).setOnClickListener(v -> {
            if (getActivity() instanceof AppCompatActivity) {
                XPDiscord.openInvite((AppCompatActivity) getActivity());
            }
        });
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
        LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        valueView.setLayoutParams(valueParams);
        valueView.setText(value);

        row.addView(labelView);
        row.addView(valueView);
        parent.addView(row, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }
}
