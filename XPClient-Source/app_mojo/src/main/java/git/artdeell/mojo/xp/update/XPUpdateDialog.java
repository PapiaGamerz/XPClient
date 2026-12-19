package git.artdeell.mojo.xp.update;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.os.Build;
import android.provider.Settings;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import git.artdeell.mojo.R;
import git.artdeell.mojo.xp.XPConfig;

import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The XP Client update screen: current and latest version, what's new, download size, live
 * progress and speed, the verification step and the hand-off to Android's installer.
 *
 * It also owns the automatic check. {@link #maybeCheckOnStart} is called when the launcher comes
 * up; it respects the user's update preference and a minimum interval so the manifest is not
 * fetched on every single resume.
 */
public final class XPUpdateDialog {
    private static final String KEY_LAST_CHECK = "xp_update_last_check";
    private static final String KEY_SKIPPED_CODE = "xp_update_skipped_code";
    /** Edited by the XP Client settings screen, so it lives in the launcher's own preferences. */
    public static final String KEY_AUTO_CHECK = "xp_update_auto_check";
    public static final String KEY_INTERVAL_HOURS = "xp_update_interval_hours";

    private XPUpdateDialog() {}

    private static SharedPreferences prefs(Context context) {
        return androidx.preference.PreferenceManager.getDefaultSharedPreferences(context);
    }

    public static boolean isAutoCheckEnabled(@NonNull Context context) {
        return prefs(context).getBoolean(KEY_AUTO_CHECK, true);
    }

    public static void setAutoCheckEnabled(@NonNull Context context, boolean enabled) {
        prefs(context).edit().putBoolean(KEY_AUTO_CHECK, enabled).apply();
    }

    /** How many hours the automatic check waits between two manifest fetches. */
    public static int intervalHours(@NonNull Context context) {
        return prefs(context).getInt(KEY_INTERVAL_HOURS, 6);
    }

    public static void setIntervalHours(@NonNull Context context, int hours) {
        prefs(context).edit().putInt(KEY_INTERVAL_HOURS, Math.max(1, hours)).apply();
    }

    /**
     * Automatic check, run when the launcher opens. Silent: nothing is shown when the app is up
     * to date, when the endpoint is not configured, or when the network is down.
     */
    public static void maybeCheckOnStart(@NonNull Activity activity) {
        if (!XPConfig.hasUpdateEndpoint()) return;
        if (!isAutoCheckEnabled(activity)) return;
        SharedPreferences preferences = prefs(activity);
        long last = preferences.getLong(KEY_LAST_CHECK, 0L);
        long waitMs = intervalHours(activity) * 60L * 60L * 1000L;
        if (System.currentTimeMillis() - last < waitMs) return;
        preferences.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
        XPUpdater.checkAsync(activity, XPConfig.UPDATE_MANIFEST_URL, XPConfig.RELEASE_CHANNEL, result -> {
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (!result.available || result.release == null) return;
            long skipped = preferences.getLong(KEY_SKIPPED_CODE, 0L);
            if (!result.release.mandatoryUpdate && skipped == result.release.versionCode) return;
            show(activity, result.release);
        });
    }

    /** Manual "Check for updates": always reports what it found, including "you are up to date". */
    public static void checkNow(@NonNull Activity activity) {
        if (!XPConfig.hasUpdateEndpoint()) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.xp_update_title)
                    .setMessage(R.string.xp_update_not_configured)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
            return;
        }
        AlertDialog progress = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.xp_update_title)
                .setMessage(R.string.xp_update_checking)
                .setCancelable(false)
                .show();
        prefs(activity).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply();
        XPUpdater.checkAsync(activity, XPConfig.UPDATE_MANIFEST_URL, XPConfig.RELEASE_CHANNEL, result -> {
            progress.dismiss();
            if (activity.isFinishing() || activity.isDestroyed()) return;
            if (result.isError()) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.xp_update_title)
                        .setMessage(activity.getString(R.string.xp_update_check_failed, result.error))
                        .setPositiveButton(android.R.string.ok, null)
                        .setNeutralButton(R.string.xp_update_retry, (d, w) -> checkNow(activity))
                        .show();
                return;
            }
            if (!result.available || result.release == null) {
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.xp_update_title)
                        .setMessage(activity.getString(R.string.xp_update_up_to_date,
                                XPUpdater.currentVersionName(activity)))
                        .setPositiveButton(android.R.string.ok, null)
                        .show();
                return;
            }
            show(activity, result.release);
        });
    }

    /** The update sheet for one release. */
    public static void show(@NonNull Activity activity, @NonNull UpdateManifest release) {
        View content = LayoutInflater.from(activity).inflate(R.layout.dialog_xp_update, null);
        TextView current = content.findViewById(R.id.xp_update_current);
        TextView latest = content.findViewById(R.id.xp_update_latest);
        TextView notes = content.findViewById(R.id.xp_update_notes);
        TextView status = content.findViewById(R.id.xp_update_status);
        ProgressBar bar = content.findViewById(R.id.xp_update_progress);
        Button primary = content.findViewById(R.id.xp_update_primary);
        Button secondary = content.findViewById(R.id.xp_update_secondary);

        current.setText(activity.getString(R.string.xp_update_current_version,
                XPUpdater.currentVersionName(activity), XPUpdater.currentVersionCode(activity)));
        latest.setText(activity.getString(R.string.xp_update_latest_version,
                release.displayTitle(), release.versionName, release.versionCode));
        notes.setText(release.releaseNotes.isEmpty()
                ? activity.getString(R.string.xp_update_no_notes) : release.releaseNotes);
        status.setText(release.apkSize > 0
                ? activity.getString(R.string.xp_update_size,
                        Formatter.formatShortFileSize(activity, release.apkSize))
                : activity.getString(R.string.xp_update_size_unknown));
        bar.setVisibility(View.GONE);

        AlertDialog dialog = new MaterialAlertDialogBuilder(activity)
                .setTitle(R.string.xp_update_available)
                .setView(content)
                .setCancelable(!release.mandatoryUpdate)
                .create();

        final AtomicBoolean[] cancel = new AtomicBoolean[1];
        secondary.setText(release.mandatoryUpdate ? R.string.xp_update_exit : R.string.xp_update_later);
        secondary.setOnClickListener(v -> {
            if (cancel[0] != null) cancel[0].set(true);
            if (!release.mandatoryUpdate) {
                prefs(activity).edit().putLong(KEY_SKIPPED_CODE, release.versionCode).apply();
            }
            dialog.dismiss();
            if (release.mandatoryUpdate) activity.finish();
        });

        primary.setText(R.string.xp_update_now);
        primary.setOnClickListener(v -> {
            File staged = XPUpdater.stagedApk(activity);
            if (staged != null) {
                startInstall(activity, staged, status);
                return;
            }
            primary.setEnabled(false);
            bar.setVisibility(View.VISIBLE);
            bar.setIndeterminate(true);
            status.setText(R.string.xp_update_starting);
            cancel[0] = XPUpdater.downloadAsync(activity, release, new XPUpdater.DownloadListener() {
                @Override
                public void onProgress(long downloaded, long total, long bytesPerSecond) {
                    if (total > 0) {
                        bar.setIndeterminate(false);
                        bar.setMax(1000);
                        bar.setProgress((int) (downloaded * 1000L / total));
                    }
                    String speed = bytesPerSecond < 0 ? "—"
                            : Formatter.formatShortFileSize(activity, bytesPerSecond) + "/s";
                    status.setText(activity.getString(R.string.xp_update_downloading,
                            Formatter.formatShortFileSize(activity, downloaded),
                            total > 0 ? Formatter.formatShortFileSize(activity, total) : "?",
                            speed));
                }

                @Override
                public void onVerifying() {
                    bar.setIndeterminate(true);
                    status.setText(R.string.xp_update_verifying);
                }

                @Override
                public void onVerified(@NonNull File apk) {
                    bar.setVisibility(View.GONE);
                    status.setText(R.string.xp_update_verified);
                    primary.setEnabled(true);
                    primary.setText(R.string.xp_update_install);
                    primary.setOnClickListener(b -> startInstall(activity, apk, status));
                }

                @Override
                public void onFailed(@NonNull String message) {
                    bar.setVisibility(View.GONE);
                    status.setText(activity.getString(R.string.xp_update_failed, message));
                    primary.setEnabled(true);
                    primary.setText(R.string.xp_update_retry);
                }
            });
        });

        dialog.show();
    }

    /**
     * Asks for the install permission when Android needs it, then hands the verified APK to the
     * system installer, which shows its own confirmation.
     */
    private static void startInstall(@NonNull Activity activity, @NonNull File apk,
                                     @Nullable TextView status) {
        if (!XPUpdater.canRequestInstalls(activity)) {
            new MaterialAlertDialogBuilder(activity)
                    .setTitle(R.string.xp_update_permission_title)
                    .setMessage(R.string.xp_update_permission_message)
                    .setPositiveButton(R.string.xp_update_permission_open, (d, w) -> {
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return;
                        activity.startActivity(new Intent(
                                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                                Uri.parse("package:" + activity.getPackageName())));
                    })
                    .setNegativeButton(android.R.string.cancel, null)
                    .show();
            return;
        }
        String problem = XPUpdater.install(activity, apk);
        if (problem == null) {
            if (status != null) status.setText(R.string.xp_update_staged);
            return;
        }
        if (status != null) status.setText(activity.getString(R.string.xp_update_failed, problem));
        Toast.makeText(activity, activity.getString(R.string.xp_update_failed, problem),
                Toast.LENGTH_LONG).show();
    }
}
