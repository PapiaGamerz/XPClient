package git.artdeell.mojo.xp.update;

import android.os.Build;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * One release entry of the XP Client update manifest.
 *
 * The manifest is a JSON document served over HTTPS. It is either a single release object or
 * {@code {"releases":[ ... ]}}; the newest entry whose channel, SDK level and ABI match this
 * device is the candidate. The structure is documented in
 * {@code documentation/XP_RELEASE_CONFIG.md}.
 */
public final class UpdateManifest {
    public final String versionName;
    public final long versionCode;
    public final String releaseTitle;
    public final String releaseNotes;
    public final int minSdkVersion;
    public final List<String> supportedABIs;
    public final String apkUrl;
    public final long apkSize;
    /** Lowercase hex SHA-256 of the APK. Required: a release without it is never installed. */
    public final String sha256;
    /** Lowercase hex SHA-256 of the signing certificate, optional but checked when present. */
    public final String signingCertificateFingerprint;
    public final String releaseChannel;
    public final boolean mandatoryUpdate;
    public final String publishedAt;

    private UpdateManifest(JSONObject json) throws JSONException {
        versionName = json.optString("versionName", "");
        versionCode = json.optLong("versionCode", -1L);
        releaseTitle = json.optString("releaseTitle", "");
        releaseNotes = json.optString("releaseNotes", "");
        minSdkVersion = json.optInt("minSdkVersion", 0);
        supportedABIs = stringList(json.optJSONArray("supportedABIs"));
        apkUrl = json.optString("apkUrl", "");
        apkSize = json.optLong("apkSize", -1L);
        sha256 = json.optString("sha256", "").trim().toLowerCase(Locale.ROOT);
        signingCertificateFingerprint =
                json.optString("signingCertificateFingerprint", "").trim().toLowerCase(Locale.ROOT);
        releaseChannel = json.optString("releaseChannel", "");
        mandatoryUpdate = json.optBoolean("mandatoryUpdate", false);
        publishedAt = json.optString("publishedAt", "");
    }

    private static List<String> stringList(JSONArray array) {
        List<String> out = new ArrayList<>();
        if (array == null) return out;
        for (int i = 0; i < array.length(); i++) {
            String value = array.optString(i, null);
            if (value != null && !value.isEmpty()) out.add(value);
        }
        return out;
    }

    /** @return every release in the document, in the order the manifest lists them */
    public static List<UpdateManifest> parseAll(String body) throws JSONException {
        List<UpdateManifest> releases = new ArrayList<>();
        String trimmed = body.trim();
        if (trimmed.startsWith("[")) {
            JSONArray array = new JSONArray(trimmed);
            for (int i = 0; i < array.length(); i++) releases.add(new UpdateManifest(array.getJSONObject(i)));
            return releases;
        }
        JSONObject root = new JSONObject(trimmed);
        JSONArray array = root.optJSONArray("releases");
        if (array == null) {
            releases.add(new UpdateManifest(root));
            return releases;
        }
        for (int i = 0; i < array.length(); i++) releases.add(new UpdateManifest(array.getJSONObject(i)));
        return releases;
    }

    /** A release is only offered when it is complete, HTTPS, and actually installable here. */
    public boolean isInstallableHere(String channel) {
        if (versionCode <= 0) return false;
        if (sha256.length() != 64) return false;
        if (!apkUrl.startsWith("https://")) return false;
        if (minSdkVersion > Build.VERSION.SDK_INT) return false;
        if (!releaseChannel.isEmpty() && channel != null && !channel.isEmpty()
                && !releaseChannel.equalsIgnoreCase(channel)) return false;
        return supportedABIs.isEmpty() || matchesAbi();
    }

    private boolean matchesAbi() {
        String[] deviceAbis = Build.SUPPORTED_ABIS;
        if (deviceAbis == null) return false;
        for (String deviceAbi : deviceAbis) {
            for (String supported : supportedABIs) {
                if (supported.equalsIgnoreCase(deviceAbi)) return true;
            }
        }
        return false;
    }

    public String displayTitle() {
        if (!releaseTitle.isEmpty()) return releaseTitle;
        return versionName.isEmpty() ? String.valueOf(versionCode) : versionName;
    }
}
