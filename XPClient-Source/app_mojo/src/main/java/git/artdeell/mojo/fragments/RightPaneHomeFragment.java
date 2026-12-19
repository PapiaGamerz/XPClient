package git.artdeell.mojo.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.kdt.mcgui.LauncherWallpaperView;

import git.artdeell.mojo.CustomControlsActivity;
import git.artdeell.mojo.JVersionList;
import git.artdeell.mojo.R;
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import git.artdeell.mojo.prefs.screens.LauncherPreferenceVideoFragment;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.xp.update.XPUpdateDialog;

/**
 * The XP Client home screen, shown in the content pane of the landscape main menu.
 *
 * Everything on it is real: the account line comes from the signed-in account, the release card
 * from Mojang's version manifest as the launcher already fetched it, and every quick-feature
 * control opens a screen that exists.
 */
public class RightPaneHomeFragment extends Fragment {
    public static final String TAG = "RightPaneHomeFragment";

    /** Official Minecraft: Java Edition release notes. */
    private static final String MINECRAFT_NEWS_URL =
            "https://www.minecraft.net/en-us/article/minecraft-java-edition";

    public RightPaneHomeFragment() {
        super(R.layout.fragment_right_pane_home);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        LauncherWallpaperView wallpaper = view.findViewById(R.id.pane_wallpaper);
        if (wallpaper != null) wallpaper.setPane(true);

        bindHero(view);
        bindRelease(view);

        view.findViewById(R.id.xp_news_read_more).setOnClickListener(
                v -> Tools.openURL(requireActivity(), MINECRAFT_NEWS_URL));

        view.findViewById(R.id.xp_quick_controls).setOnClickListener(
                v -> startActivity(new Intent(requireContext(), CustomControlsActivity.class)));
        view.findViewById(R.id.xp_quick_video).setOnClickListener(
                v -> Tools.swapFragment(requireActivity(), LauncherPreferenceVideoFragment.class,
                        "XP_VIDEO_SETTINGS", null));
        view.findViewById(R.id.xp_quick_mods).setOnClickListener(v -> withMenu(menu -> menu.showContentPicker(false)));
        view.findViewById(R.id.xp_quick_manage).setOnClickListener(v -> withMenu(menu -> menu.showContentPicker(true)));
        view.findViewById(R.id.xp_quick_folder).setOnClickListener(
                v -> withMenu(menu -> menu.openGameDirectory(requireContext())));
        view.findViewById(R.id.xp_quick_jar).setOnClickListener(
                v -> withMenu(MainMenuFragment::runInstallerWithConfirmation));
        view.findViewById(R.id.xp_quick_logs).setOnClickListener(
                v -> Tools.shareLog(requireContext()));
        view.findViewById(R.id.xp_quick_update).setOnClickListener(v -> {
            if (getActivity() != null) XPUpdateDialog.checkNow(getActivity());
        });
    }

    private interface MenuAction { void run(MainMenuFragment menu); }

    private void withMenu(MenuAction action) {
        Fragment parent = getParentFragment();
        if (parent instanceof MainMenuFragment) action.run((MainMenuFragment) parent);
    }

    /** The hero line says who is signed in, or that nobody is. It never invents a username. */
    private void bindHero(@NonNull View view) {
        TextView subtitle = view.findViewById(R.id.xp_hero_subtitle);
        if (subtitle == null) return;
        String channel = git.artdeell.mojo.xp.XPConfig.RELEASE_CHANNEL;
        String versionLine = getString(R.string.xp_about_label_version) + " "
                + git.artdeell.mojo.BuildConfig.VERSION_NAME
                + (channel.isEmpty() ? "" : " · " + channel);
        String username = currentUsername();
        subtitle.setText(username == null
                ? getString(R.string.xp_hero_subtitle_no_account, versionLine)
                : getString(R.string.xp_hero_subtitle_account, username, versionLine));
    }

    @Nullable
    private String currentUsername() {
        try {
            Account account = Accounts.getCurrent();
            if (account != null && account.username != null && !account.username.isEmpty()) {
                return account.username;
            }
        } catch (RuntimeException ignored) {
            // No account saved yet: the no-account line is the honest answer
        }
        return null;
    }

    /**
     * The release card reads the version manifest the launcher already loaded. When it is not
     * loaded yet the card says so rather than showing a made-up headline.
     */
    private void bindRelease(@NonNull View view) {
        TextView headline = view.findViewById(R.id.xp_news_headline);
        TextView body = view.findViewById(R.id.xp_news_body);
        if (headline == null || body == null) return;

        Object value = ExtraCore.getValue(ExtraConstants.RELEASE_TABLE);
        if (!(value instanceof JVersionList)) {
            headline.setText(R.string.xp_home_news_unavailable);
            body.setText(R.string.xp_home_news_unavailable_body);
            return;
        }
        JVersionList list = (JVersionList) value;
        if (list.latest == null) {
            headline.setText(R.string.xp_home_news_unavailable);
            body.setText(R.string.xp_home_news_unavailable_body);
            return;
        }
        String release = list.latest.get("release");
        String snapshot = list.latest.get("snapshot");
        if (release == null) {
            headline.setText(R.string.xp_home_news_unavailable);
            body.setText(R.string.xp_home_news_unavailable_body);
            return;
        }
        headline.setText(getString(R.string.xp_home_news_release, release));
        body.setText(getString(R.string.xp_home_news_release_body,
                releaseDate(list, release), snapshot == null ? "—" : snapshot));
    }

    private String releaseDate(JVersionList list, String id) {
        if (list.versions == null) return "—";
        for (JVersionList.Version version : list.versions) {
            if (version != null && id.equals(version.id) && version.releaseTime != null) {
                // The manifest dates are ISO-8601; the day alone is what the card has room for
                int t = version.releaseTime.indexOf('T');
                return t > 0 ? version.releaseTime.substring(0, t) : version.releaseTime;
            }
        }
        return "—";
    }
}
