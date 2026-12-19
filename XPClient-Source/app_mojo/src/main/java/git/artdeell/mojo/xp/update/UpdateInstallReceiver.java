package git.artdeell.mojo.xp.update;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.util.Log;
import android.widget.Toast;

import git.artdeell.mojo.R;

/**
 * Receives what Android's package installer reports about an XP Client update session.
 *
 * The important case is {@link PackageInstaller#STATUS_PENDING_USER_ACTION}: the system asks the
 * user to confirm the install and hands back the intent that shows that prompt. XP Client simply
 * starts it. The install itself is always Android's, never the launcher's.
 */
public class UpdateInstallReceiver extends BroadcastReceiver {
    private static final String TAG = "XPUpdateInstall";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (intent == null || !XPUpdater.ACTION_INSTALL_STATUS.equals(intent.getAction())) return;
        int status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS,
                PackageInstaller.STATUS_FAILURE);
        switch (status) {
            case PackageInstaller.STATUS_PENDING_USER_ACTION: {
                Intent confirm = intent.getParcelableExtra(Intent.EXTRA_INTENT);
                if (confirm == null) return;
                confirm.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                try {
                    context.startActivity(confirm);
                } catch (RuntimeException e) {
                    Log.w(TAG, "Could not show the install confirmation", e);
                }
                break;
            }
            case PackageInstaller.STATUS_SUCCESS:
                // The new version is in place, the staged file is not needed any more
                XPUpdater.clearDownloads(context);
                toast(context, context.getString(R.string.xp_update_installed));
                break;
            default: {
                String message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE);
                Log.w(TAG, "Install failed, status " + status + ": " + message);
                toast(context, context.getString(R.string.xp_update_install_failed,
                        message == null ? String.valueOf(status) : message));
                break;
            }
        }
    }

    private static void toast(Context context, String message) {
        Toast.makeText(context.getApplicationContext(), message, Toast.LENGTH_LONG).show();
    }
}
