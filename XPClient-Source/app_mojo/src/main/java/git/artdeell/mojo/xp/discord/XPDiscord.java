package git.artdeell.mojo.xp.discord;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import git.artdeell.mojo.R;
import git.artdeell.mojo.xp.XPConfig;

/**
 * The official XP Client Discord button and the user's Rich Presence preferences.
 *
 * The invite URL is a build-time value ({@code XP_DISCORD_INVITE_URL}) owned by XP KING BD. When
 * it is not set this build says so rather than sending the user somewhere else.
 */
public final class XPDiscord {
    private static final String DISCORD_PACKAGE = "com.discord";
    /** Stored in the launcher's own preferences, so the settings screen edits them directly. */
    public static final String KEY_PRESENCE_ENABLED = "xp_presence_enabled";
    public static final String KEY_SHOW_VERSION = "xp_presence_show_version";
    public static final String KEY_SHOW_SESSION = "xp_presence_show_session";
    public static final String KEY_SHOW_MULTIPLAYER = "xp_presence_show_multiplayer";

    private XPDiscord() {}

    public static SharedPreferences prefs(@NonNull Context context) {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean isPresenceEnabled(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_PRESENCE_ENABLED, true);
    }

    public static void setPresenceEnabled(@NonNull Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_PRESENCE_ENABLED, enabled).apply();
    }

    public static boolean flag(@NonNull Context context, @NonNull String key) {
        return prefs(context).getBoolean(key, true);
    }

    public static void setFlag(@NonNull Context context, @NonNull String key, boolean value) {
        prefs(context).edit().putBoolean(key, value).apply();
    }

    /** Whether the Discord app is installed on this device. */
    public static boolean isDiscordInstalled(@NonNull Context context) {
        PackageManager pm = context.getPackageManager();
        try {
            pm.getPackageInfo(DISCORD_PACKAGE, 0);
            return true;
        } catch (PackageManager.NameNotFoundException e) {
            return false;
        }
    }

    /**
     * Opens the official XP Client invite: in the Discord app when it is installed, otherwise in
     * the browser. An unconfigured build explains that instead of opening anything.
     */
    public static void openInvite(@NonNull AppCompatActivity activity) {
        if (!XPConfig.hasDiscordInvite()) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.xp_discord_title)
                    .setMessage(R.string.xp_discord_invite_missing)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        Uri invite = Uri.parse(XPConfig.DISCORD_INVITE_URL);
        Intent intent = new Intent(Intent.ACTION_VIEW, invite);
        if (isDiscordInstalled(activity)) intent.setPackage(DISCORD_PACKAGE);
        try {
            activity.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            try {
                activity.startActivity(new Intent(Intent.ACTION_VIEW, invite));
            } catch (ActivityNotFoundException ignored) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.xp_discord_title)
                        .setMessage(R.string.xp_discord_no_browser)
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
            }
        }
    }
}
