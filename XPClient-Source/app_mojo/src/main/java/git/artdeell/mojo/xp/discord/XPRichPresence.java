package git.artdeell.mojo.xp.discord;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import git.artdeell.mojo.R;
import git.artdeell.mojo.xp.XPConfig;

/**
 * Rich Presence for XP Client: the session state the launcher would publish, and the transport
 * that would publish it.
 *
 * Android has no public local Discord RPC socket; publishing presence from an Android app needs
 * Discord's own Social SDK, which is not bundled in this build. So this class keeps the real
 * session state and reports its connection state honestly through {@link #status}. It never
 * claims to be connected, and {@link #describeActivity} is only ever a preview of what would be
 * sent once a transport is linked in.
 */
public final class XPRichPresence {
    public enum Status {
        /** The user turned presence off. */
        DISABLED,
        /** No Discord application id was configured at build time. */
        NOT_CONFIGURED,
        /** Discord is not installed on this device. */
        DISCORD_MISSING,
        /** Everything on this side is ready, but no presence transport is bundled in this build. */
        NO_TRANSPORT
    }

    /** What the launcher is doing right now. Set by the game session, read by the transport. */
    public static final class Session {
        public final String minecraftVersion;
        public final boolean multiplayer;
        public final long startedAtMillis;

        public Session(String minecraftVersion, boolean multiplayer, long startedAtMillis) {
            this.minecraftVersion = minecraftVersion;
            this.multiplayer = multiplayer;
            this.startedAtMillis = startedAtMillis;
        }
    }

    @Nullable
    private static volatile Session sSession;

    private XPRichPresence() {}

    /** Called when a Minecraft session starts, with the version actually being launched. */
    public static void onGameStarted(@NonNull String minecraftVersion, boolean multiplayer) {
        sSession = new Session(minecraftVersion, multiplayer, System.currentTimeMillis());
    }

    public static void onGameStopped() {
        sSession = null;
    }

    @Nullable
    public static Session session() {
        return sSession;
    }

    /** The real connection state. Never reports a connection that does not exist. */
    public static Status status(@NonNull Context context) {
        if (!XPDiscord.isPresenceEnabled(context)) return Status.DISABLED;
        if (!XPConfig.hasDiscordApplicationId()) return Status.NOT_CONFIGURED;
        if (!XPDiscord.isDiscordInstalled(context)) return Status.DISCORD_MISSING;
        return Status.NO_TRANSPORT;
    }

    public static String statusText(@NonNull Context context) {
        switch (status(context)) {
            case DISABLED: return context.getString(R.string.xp_discord_status_disabled);
            case NOT_CONFIGURED: return context.getString(R.string.xp_discord_status_no_app_id);
            case DISCORD_MISSING: return context.getString(R.string.xp_discord_status_not_installed);
            default: return context.getString(R.string.xp_discord_status_no_transport);
        }
    }

    /**
     * A preview of the activity this launcher would publish, built from the actual session, or
     * null when nothing is running. Shown in settings so the user can see exactly what would be
     * shared before enabling it.
     */
    @Nullable
    public static String describeActivity(@NonNull Context context) {
        Session session = sSession;
        if (session == null) return null;
        StringBuilder text = new StringBuilder(context.getString(R.string.xp_discord_activity_playing));
        if (XPDiscord.flag(context, XPDiscord.KEY_SHOW_VERSION) && session.minecraftVersion != null) {
            text.append('\n').append(context.getString(R.string.xp_discord_activity_version,
                    session.minecraftVersion));
        }
        if (XPDiscord.flag(context, XPDiscord.KEY_SHOW_MULTIPLAYER)) {
            text.append('\n').append(context.getString(session.multiplayer
                    ? R.string.xp_discord_activity_multiplayer : R.string.xp_discord_activity_singleplayer));
        }
        if (XPDiscord.flag(context, XPDiscord.KEY_SHOW_SESSION)) {
            long seconds = Math.max(0L, (System.currentTimeMillis() - session.startedAtMillis) / 1000L);
            text.append('\n').append(context.getString(R.string.xp_discord_activity_session,
                    String.format(java.util.Locale.ROOT, "%02d:%02d:%02d",
                            seconds / 3600, (seconds % 3600) / 60, seconds % 60)));
        }
        return text.toString();
    }
}
