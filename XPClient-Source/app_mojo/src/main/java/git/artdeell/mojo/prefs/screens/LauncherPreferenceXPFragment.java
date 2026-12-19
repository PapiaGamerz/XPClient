package git.artdeell.mojo.prefs.screens;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.preference.Preference;

import git.artdeell.mojo.R;
import git.artdeell.mojo.xp.XPConfig;
import git.artdeell.mojo.xp.discord.XPDiscord;
import git.artdeell.mojo.xp.discord.XPRichPresence;
import git.artdeell.mojo.xp.update.XPUpdateDialog;

/**
 * XP Client settings: automatic updates, the manual update check, Discord Rich Presence and the
 * official Discord invite.
 *
 * The two read-only rows say what this build is actually configured with and whether presence is
 * connected. Neither is ever filled in with a value this build does not have.
 */
public class LauncherPreferenceXPFragment extends LauncherPreferenceFragment {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        addPreferencesFromResource(R.xml.pref_xp);

        Preference endpoint = findPreference("xp_update_endpoint");
        if (endpoint != null) {
            endpoint.setSummary(XPConfig.hasUpdateEndpoint()
                    ? XPConfig.UPDATE_MANIFEST_URL : getString(R.string.xp_about_not_configured));
        }

        Preference checkNow = findPreference("xp_update_check_now");
        if (checkNow != null) {
            checkNow.setOnPreferenceClickListener(preference -> {
                if (getActivity() != null) XPUpdateDialog.checkNow(getActivity());
                return true;
            });
        }

        Preference status = findPreference("xp_discord_status");
        if (status != null) status.setSummary(XPRichPresence.statusText(requireContext()));

        Preference invite = findPreference("xp_discord_invite");
        if (invite != null) {
            invite.setSummary(XPConfig.hasDiscordInvite()
                    ? XPConfig.DISCORD_INVITE_URL : getString(R.string.xp_about_not_configured));
            invite.setOnPreferenceClickListener(preference -> {
                if (getActivity() instanceof AppCompatActivity) {
                    XPDiscord.openInvite((AppCompatActivity) getActivity());
                }
                return true;
            });
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        Preference status = findPreference("xp_discord_status");
        if (status != null) status.setSummary(XPRichPresence.statusText(requireContext()));
    }
}
