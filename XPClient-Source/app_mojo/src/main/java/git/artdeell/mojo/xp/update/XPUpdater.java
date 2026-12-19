package git.artdeell.mojo.xp.update;

import android.annotation.SuppressLint;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.net.ssl.HttpsURLConnection;

/**
 * The XP Client APK update workflow: check, download, verify, stage, install.
 *
 * Everything here is real work on a real file. Nothing reports success it did not perform:
 * a download that fails its SHA-256, its package identity or its signing certificate check is
 * deleted and reported as a failure, and the installation itself is always handed to Android's
 * {@link PackageInstaller}, which asks the user for confirmation. There is no silent install
 * path and no unverified APK is ever handed to the installer.
 */
public final class XPUpdater {
    private static final String TAG = "XPUpdater";
    private static final int TIMEOUT_MS = 20000;
    private static final String PARTFILE = "xp-client-update.apk.part";
    private static final String APKFILE = "xp-client-update.apk";

    public static final String ACTION_INSTALL_STATUS = "git.artdeell.mojo.xp.UPDATE_INSTALL_STATUS";

    /** Result of a check against the manifest. */
    public static final class CheckResult {
        public final boolean available;
        public final UpdateManifest release;
        public final String error;

        private CheckResult(boolean available, UpdateManifest release, String error) {
            this.available = available;
            this.release = release;
            this.error = error;
        }

        static CheckResult upToDate() { return new CheckResult(false, null, null); }
        static CheckResult found(UpdateManifest release) { return new CheckResult(true, release, null); }
        static CheckResult failed(String error) { return new CheckResult(false, null, error); }

        public boolean isError() { return error != null; }
    }

    public interface CheckListener {
        void onCheckFinished(@NonNull CheckResult result);
    }

    public interface DownloadListener {
        /** @param bytesPerSecond measured over the whole transfer, -1 before the first second */
        void onProgress(long downloaded, long total, long bytesPerSecond);
        void onVerifying();
        /** The APK passed every check and is ready to be handed to the system installer. */
        void onVerified(@NonNull File apk);
        void onFailed(@NonNull String message);
    }

    private XPUpdater() {}

    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    // ─── Checking ────────────────────────────────────────────────────────────

    /**
     * Fetches the manifest and compares it to this build. Runs on its own thread and calls back
     * on the main thread.
     */
    public static void checkAsync(@NonNull Context context, @NonNull String manifestUrl,
                                  @NonNull String channel, @NonNull CheckListener listener) {
        final Context app = context.getApplicationContext();
        new Thread(() -> {
            CheckResult result = check(app, manifestUrl, channel);
            MAIN.post(() -> listener.onCheckFinished(result));
        }, "XPUpdateCheck").start();
    }

    private static CheckResult check(Context context, String manifestUrl, String channel) {
        if (!manifestUrl.startsWith("https://")) {
            return CheckResult.failed("The update endpoint is not configured for this build.");
        }
        HttpURLConnection connection = null;
        try {
            connection = open(manifestUrl);
            int code = connection.getResponseCode();
            if (code != 200) return CheckResult.failed("Update server returned HTTP " + code + ".");
            String body = readAll(connection.getInputStream());
            List<UpdateManifest> releases = UpdateManifest.parseAll(body);
            long currentCode = currentVersionCode(context);
            UpdateManifest best = null;
            for (UpdateManifest release : releases) {
                if (!release.isInstallableHere(channel)) continue;
                if (release.versionCode <= currentCode) continue;
                if (best == null || release.versionCode > best.versionCode) best = release;
            }
            return best == null ? CheckResult.upToDate() : CheckResult.found(best);
        } catch (Exception e) {
            Log.w(TAG, "Update check failed", e);
            return CheckResult.failed(describe(e));
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    // ─── Downloading and verifying ───────────────────────────────────────────

    /**
     * Downloads the release APK, resuming a partial file when one is there, then verifies its
     * SHA-256, its package name, its version code and its signing certificate before reporting
     * success.
     *
     * @return a flag that cancels the transfer when set
     */
    public static AtomicBoolean downloadAsync(@NonNull Context context, @NonNull UpdateManifest release,
                                              @NonNull DownloadListener listener) {
        final Context app = context.getApplicationContext();
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        new Thread(() -> download(app, release, listener, cancelled), "XPUpdateDownload").start();
        return cancelled;
    }

    private static void download(Context context, UpdateManifest release,
                                 DownloadListener listener, AtomicBoolean cancelled) {
        File directory = updateDirectory(context);
        File partial = new File(directory, PARTFILE);
        File target = new File(directory, APKFILE);
        if (target.exists() && !target.delete()) {
            fail(listener, "Could not clear the previous update file.");
            return;
        }
        HttpURLConnection connection = null;
        try {
            long alreadyHave = partial.isFile() ? partial.length() : 0L;
            connection = open(release.apkUrl);
            if (alreadyHave > 0) connection.setRequestProperty("Range", "bytes=" + alreadyHave + "-");
            int code = connection.getResponseCode();
            boolean resuming = code == 206;
            if (code != 200 && code != 206) {
                fail(listener, "Download failed with HTTP " + code + ".");
                return;
            }
            if (!resuming && alreadyHave > 0) {
                // The server ignored the range: start over rather than splice two halves
                alreadyHave = 0L;
                //noinspection ResultOfMethodCallIgnored
                partial.delete();
            }
            long contentLength = connection.getContentLength();
            long total = release.apkSize > 0 ? release.apkSize
                    : (contentLength > 0 ? contentLength + alreadyHave : -1L);

            long startTime = System.currentTimeMillis();
            long downloaded = alreadyHave;
            try (InputStream in = connection.getInputStream();
                 RandomAccessFile out = new RandomAccessFile(partial, "rw")) {
                out.seek(alreadyHave);
                byte[] buffer = new byte[64 * 1024];
                int read;
                long lastReport = 0;
                while ((read = in.read(buffer)) != -1) {
                    if (cancelled.get()) {
                        fail(listener, "Download cancelled.");
                        return;
                    }
                    out.write(buffer, 0, read);
                    downloaded += read;
                    long now = System.currentTimeMillis();
                    if (now - lastReport >= 200) {
                        lastReport = now;
                        long elapsed = Math.max(1L, now - startTime);
                        long speed = elapsed >= 1000 ? ((downloaded - alreadyHave) * 1000L) / elapsed : -1L;
                        final long shownDownloaded = downloaded, shownTotal = total, shownSpeed = speed;
                        MAIN.post(() -> listener.onProgress(shownDownloaded, shownTotal, shownSpeed));
                    }
                }
            }
            if (release.apkSize > 0 && partial.length() != release.apkSize) {
                //noinspection ResultOfMethodCallIgnored
                partial.delete();
                fail(listener, "Downloaded size does not match the manifest.");
                return;
            }

            MAIN.post(listener::onVerifying);

            String digest = sha256(partial);
            if (!release.sha256.equals(digest)) {
                //noinspection ResultOfMethodCallIgnored
                partial.delete();
                fail(listener, "SHA-256 of the download does not match the manifest. The file was deleted.");
                return;
            }
            String identityProblem = verifyIdentity(context, partial, release);
            if (identityProblem != null) {
                //noinspection ResultOfMethodCallIgnored
                partial.delete();
                fail(listener, identityProblem);
                return;
            }
            if (!partial.renameTo(target)) {
                fail(listener, "Could not move the verified update into place.");
                return;
            }
            MAIN.post(() -> listener.onVerified(target));
        } catch (Exception e) {
            Log.w(TAG, "Update download failed", e);
            fail(listener, describe(e));
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    /**
     * Checks that the downloaded APK really is a newer XP Client signed by the same certificate
     * as the running app. Anything else would break the upgrade or replace the app with a
     * different one, so it is refused.
     *
     * @return null when the APK is good, otherwise the reason it was refused
     */
    @SuppressLint("PackageManagerGetSignatures")
    private static String verifyIdentity(Context context, File apk, UpdateManifest release) {
        PackageManager pm = context.getPackageManager();
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        PackageInfo downloaded = pm.getPackageArchiveInfo(apk.getAbsolutePath(), flags);
        if (downloaded == null) return "The downloaded file is not a readable Android package.";
        if (!context.getPackageName().equals(downloaded.packageName)) {
            return "The update is for " + downloaded.packageName + ", not for this app.";
        }
        long downloadedCode = versionCodeOf(downloaded);
        if (downloadedCode != release.versionCode) {
            return "The APK version code does not match the manifest.";
        }
        if (downloadedCode <= currentVersionCode(context)) {
            return "The downloaded build is not newer than the installed one.";
        }
        String installedFingerprint = signingFingerprint(signaturesOf(installedInfo(context, flags)));
        String downloadedFingerprint = signingFingerprint(signaturesOf(downloaded));
        if (installedFingerprint == null || downloadedFingerprint == null) {
            return "The signing certificate could not be read.";
        }
        if (!installedFingerprint.equals(downloadedFingerprint)) {
            return "The update is signed with a different certificate and cannot replace this install.";
        }
        if (!release.signingCertificateFingerprint.isEmpty()
                && !release.signingCertificateFingerprint.equals(downloadedFingerprint)) {
            return "The signing certificate does not match the fingerprint in the manifest.";
        }
        return null;
    }

    private static PackageInfo installedInfo(Context context, int flags) {
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), flags);
        } catch (PackageManager.NameNotFoundException e) {
            return null;
        }
    }

    @SuppressWarnings("deprecation")
    private static Signature[] signaturesOf(@Nullable PackageInfo info) {
        if (info == null) return null;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            SigningInfo signingInfo = info.signingInfo;
            if (signingInfo == null) return null;
            return signingInfo.hasMultipleSigners()
                    ? signingInfo.getApkContentsSigners() : signingInfo.getSigningCertificateHistory();
        }
        return info.signatures;
    }

    @Nullable
    private static String signingFingerprint(@Nullable Signature[] signatures) {
        if (signatures == null || signatures.length == 0) return null;
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            // The newest certificate of the history is the one the package is signed with now
            return hex(digest.digest(signatures[signatures.length - 1].toByteArray()));
        } catch (NoSuchAlgorithmException e) {
            return null;
        }
    }

    /** @return the SHA-256 fingerprint of the certificate this build is signed with, or null */
    @SuppressLint("PackageManagerGetSignatures")
    @Nullable
    public static String ownSigningFingerprint(@NonNull Context context) {
        int flags = Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? PackageManager.GET_SIGNING_CERTIFICATES : PackageManager.GET_SIGNATURES;
        return signingFingerprint(signaturesOf(installedInfo(context, flags)));
    }

    // ─── Installing ──────────────────────────────────────────────────────────

    /**
     * Hands the verified APK to Android's package installer. The system shows its own
     * confirmation; this never installs anything behind the user's back.
     *
     * @return null when the session was committed, otherwise the reason it was not
     */
    @Nullable
    public static String install(@NonNull Context context, @NonNull File apk) {
        if (!apk.isFile() || apk.length() == 0) return "The update file is missing.";
        PackageInstaller installer = context.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams params =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            params.setInstallLocation(PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY);
        }
        params.setSize(apk.length());
        PackageInstaller.Session session = null;
        try {
            int sessionId = installer.createSession(params);
            session = installer.openSession(sessionId);
            try (InputStream in = new FileInputStream(apk);
                 OutputStream out = session.openWrite("xp-client", 0, apk.length())) {
                byte[] buffer = new byte[64 * 1024];
                int read;
                while ((read = in.read(buffer)) != -1) out.write(buffer, 0, read);
                session.fsync(out);
            }
            Intent intent = new Intent(ACTION_INSTALL_STATUS).setPackage(context.getPackageName());
            int flags = PendingIntent.FLAG_UPDATE_CURRENT;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) flags |= PendingIntent.FLAG_MUTABLE;
            PendingIntent pending = PendingIntent.getBroadcast(context, sessionId, intent, flags);
            session.commit(pending.getIntentSender());
            return null;
        } catch (IOException | RuntimeException e) {
            Log.w(TAG, "Staging the update failed", e);
            if (session != null) session.abandon();
            return describe(e);
        } finally {
            if (session != null) session.close();
        }
    }

    /** True when the user has allowed this app to request package installs (API 26+). */
    public static boolean canRequestInstalls(@NonNull Context context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true;
        return context.getPackageManager().canRequestPackageInstalls();
    }

    // ─── Helpers ─────────────────────────────────────────────────────────────

    public static File updateDirectory(@NonNull Context context) {
        File directory = new File(context.getFilesDir(), "xp_updates");
        //noinspection ResultOfMethodCallIgnored
        directory.mkdirs();
        return directory;
    }

    /** The verified APK of a finished download, or null when there is none. */
    @Nullable
    public static File stagedApk(@NonNull Context context) {
        File apk = new File(updateDirectory(context), APKFILE);
        return apk.isFile() && apk.length() > 0 ? apk : null;
    }

    public static void clearDownloads(@NonNull Context context) {
        File directory = updateDirectory(context);
        File[] files = directory.listFiles();
        if (files == null) return;
        for (File file : files) //noinspection ResultOfMethodCallIgnored
            file.delete();
    }

    @SuppressWarnings("deprecation")
    public static long versionCodeOf(@NonNull PackageInfo info) {
        return Build.VERSION.SDK_INT >= Build.VERSION_CODES.P
                ? info.getLongVersionCode() : info.versionCode;
    }

    public static long currentVersionCode(@NonNull Context context) {
        PackageInfo info = installedInfo(context, 0);
        return info == null ? 0L : versionCodeOf(info);
    }

    public static String currentVersionName(@NonNull Context context) {
        PackageInfo info = installedInfo(context, 0);
        return info == null || info.versionName == null ? "" : info.versionName;
    }

    private static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(url).openConnection();
        if (!(connection instanceof HttpsURLConnection)) {
            connection.disconnect();
            throw new IOException("Only HTTPS update sources are accepted.");
        }
        connection.setConnectTimeout(TIMEOUT_MS);
        connection.setReadTimeout(TIMEOUT_MS);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("Accept", "application/json, application/octet-stream");
        return connection;
    }

    private static String readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        byte[] chunk = new byte[8192];
        int read;
        int limit = 4 * 1024 * 1024;
        while ((read = in.read(chunk)) != -1) {
            buffer.write(chunk, 0, read);
            if (buffer.size() > limit) throw new IOException("The update manifest is too large.");
        }
        in.close();
        return buffer.toString("UTF-8");
    }

    private static String sha256(File file) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        try (InputStream in = new FileInputStream(file)) {
            byte[] buffer = new byte[64 * 1024];
            int read;
            while ((read = in.read(buffer)) != -1) digest.update(buffer, 0, read);
        }
        return hex(digest.digest());
    }

    private static String hex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) builder.append(String.format(Locale.ROOT, "%02x", b));
        return builder.toString();
    }

    private static void fail(DownloadListener listener, String message) {
        MAIN.post(() -> listener.onFailed(message));
    }

    private static String describe(Exception e) {
        String message = e.getMessage();
        return message == null || message.isEmpty() ? e.getClass().getSimpleName() : message;
    }
}
