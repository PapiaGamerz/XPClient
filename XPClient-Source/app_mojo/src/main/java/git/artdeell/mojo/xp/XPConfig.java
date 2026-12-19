package git.artdeell.mojo.xp;

import git.artdeell.mojo.BuildConfig;

/**
 * XP Client build-time configuration.
 *
 * Every externally owned endpoint is injected at build time (environment variable or Gradle
 * property) and is empty by default. Nothing here is invented: when a value is empty the feature
 * that needs it reports itself as not configured instead of pretending to work.
 *
 * See {@code .env.example} and {@code documentation/XP_RELEASE_CONFIG.md}.
 */
public final class XPConfig {
    private XPConfig() {}

    /** Base URL of the XP Client backend, optional. */
    public static final String BACKEND_URL = BuildConfig.XP_BACKEND_URL;
    /** Absolute HTTPS URL of the update manifest JSON. */
    public static final String UPDATE_MANIFEST_URL = BuildConfig.XP_UPDATE_MANIFEST_URL;
    /** Official XP Client Discord invite, supplied by the owner. */
    public static final String DISCORD_INVITE_URL = BuildConfig.XP_DISCORD_INVITE_URL;
    /** Discord application id used for Rich Presence. */
    public static final String DISCORD_APPLICATION_ID = BuildConfig.XP_DISCORD_APPLICATION_ID;
    /** Release channel this build belongs to (alpha / beta / stable). */
    public static final String RELEASE_CHANNEL = BuildConfig.XP_RELEASE_CHANNEL;

    public static boolean hasUpdateEndpoint() {
        return isHttps(UPDATE_MANIFEST_URL);
    }

    public static boolean hasDiscordInvite() {
        return isHttps(DISCORD_INVITE_URL);
    }

    public static boolean hasDiscordApplicationId() {
        return DISCORD_APPLICATION_ID != null && !DISCORD_APPLICATION_ID.trim().isEmpty();
    }

    /** Update and invite URLs must be plain HTTPS, nothing else is accepted. */
    public static boolean isHttps(String url) {
        return url != null && url.startsWith("https://") && url.length() > "https://".length();
    }
}
