package org.prism.launcher.android.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import git.artdeell.mojo.R;
import git.artdeell.mojo.authenticator.accounts.Account;
import git.artdeell.mojo.authenticator.accounts.Accounts;
import git.artdeell.mojo.extra.ExtraConstants;
import git.artdeell.mojo.extra.ExtraCore;
import org.prism.launcher.android.core.PrismCore;
import org.prism.launcher.android.core.PrismRuntimeCapabilities;
import org.prism.launcher.android.core.PrismStorageLayout;

/** First-party Prism pages for mods, accounts and settings. */
public final class PrismSectionFragment extends PrismUiFragment {
    private static final String ARG_SECTION = "section";
    private static final int BG = Color.rgb(17, 17, 25);
    private static final int SURFACE = Color.rgb(29, 29, 42);
    private static final int SURFACE_ALT = Color.rgb(38, 37, 54);
    private static final int ACCENT = Color.rgb(157, 124, 255);
    private static final int TEXT = Color.rgb(244, 242, 250);
    private static final int MUTED = Color.rgb(166, 164, 183);

    public static PrismSectionFragment newInstance(String section) {
        PrismSectionFragment fragment = new PrismSectionFragment();
        Bundle args = new Bundle();
        args.putString(ARG_SECTION, section);
        fragment.setArguments(args);
        return fragment;
    }

    public String getSection() {
        Bundle args = getArguments();
        String section = args == null ? "mods" : args.getString(ARG_SECTION, "mods");
        if ("mods".equals(section) || "accounts".equals(section) || "settings".equals(section)) {
            return section;
        }
        return "mods";
    }

    @Override
    public String getNavigationSection() {
        return getSection();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        ScrollView scroll = new ScrollView(requireContext());
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(BG);

        LinearLayout page = new LinearLayout(requireContext());
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(20), dp(18), dp(22));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        String section = getSection();
        if ("accounts".equals(section)) {
            addHeader(page, R.string.prism_accounts_title, R.string.prism_accounts_subtitle);
            addAccounts(page);
        } else if ("settings".equals(section)) {
            addHeader(page, R.string.prism_settings_title, R.string.prism_settings_subtitle);
            addSettings(page);
        } else {
            addHeader(page, R.string.prism_mods_title, R.string.prism_mods_subtitle);
            addMods(page);
        }
        return scroll;
    }

    private void addAccounts(LinearLayout page) {
        Account current = Accounts.getCurrent();
        if (current == null) {
            addCard(page, getString(R.string.prism_no_account_title),
                    getString(R.string.prism_no_account_hint), getString(R.string.prism_account_status_missing));
        } else {
            addCard(page, current.username,
                    getString(R.string.prism_account_type, current.authType.name()),
                    getString(R.string.prism_account_status_connected));
        }

        TextView hint = text(getString(R.string.prism_account_switch_hint), 12, MUTED, false);
        LinearLayout.LayoutParams hintParams = fullWidth();
        hintParams.topMargin = dp(10);
        page.addView(hint, hintParams);

        Button add = button(getString(current == null
                ? R.string.prism_account_add : R.string.prism_account_add_another));
        LinearLayout.LayoutParams buttonParams = fullWidth();
        buttonParams.topMargin = dp(18);
        page.addView(add, buttonParams);
        add.setOnClickListener(v -> ExtraCore.setValue(ExtraConstants.SELECT_AUTH_METHOD, true));
    }

    private void addMods(LinearLayout page) {
        addCard(page, getString(R.string.prism_mods_category_mods),
                getString(R.string.prism_mods_category_mods_description),
                getString(R.string.prism_coming_soon));
        addCard(page, getString(R.string.prism_mods_category_resources),
                getString(R.string.prism_mods_category_resources_description),
                getString(R.string.prism_coming_soon));
        addCard(page, getString(R.string.prism_mods_category_shaders),
                getString(R.string.prism_mods_category_shaders_description),
                getString(R.string.prism_coming_soon));

        TextView note = text(getString(R.string.prism_mods_empty_hint), 12, MUTED, false);
        LinearLayout.LayoutParams noteParams = fullWidth();
        noteParams.topMargin = dp(8);
        page.addView(note, noteParams);
    }

    private void addSettings(LinearLayout page) {
        try {
            PrismCore core = PrismCore.get();
            PrismStorageLayout storage = core.getStorage();
            PrismRuntimeCapabilities device = core.getCapabilities();

            addCard(page, getString(R.string.prism_storage_title),
                    getString(R.string.prism_storage_path, storage.root.getAbsolutePath()), null);

            String processBits = device.isProcess64Bit() ? "64" : "32";
            addCard(page, getString(R.string.prism_device_title),
                    getString(R.string.prism_device_details, device.getSdkInt(), processBits)
                            + "\n" + getString(R.string.prism_device_abis,
                            TextUtils.join(", ", device.getSupportedAbis()))
                            + "\n" + getString(R.string.prism_memory_class, device.getMemoryClassMb()),
                    null);
        } catch (IllegalStateException error) {
            addCard(page, getString(R.string.prism_settings_unavailable_title),
                    getString(R.string.prism_settings_unavailable_message, error.getMessage()), null);
        }

        addCard(page, getString(R.string.prism_about_title),
                getString(R.string.prism_about_status), null);
    }

    private void addHeader(LinearLayout page, int titleId, int subtitleId) {
        page.addView(text(getString(R.string.prism_screen_eyebrow), 11, ACCENT, true),
                fullWidth());
        TextView title = text(getString(titleId), 27, TEXT, true);
        LinearLayout.LayoutParams titleParams = fullWidth();
        titleParams.topMargin = dp(5);
        page.addView(title, titleParams);
        TextView subtitle = text(getString(subtitleId), 13, MUTED, false);
        LinearLayout.LayoutParams subtitleParams = fullWidth();
        subtitleParams.topMargin = dp(5);
        page.addView(subtitle, subtitleParams);
    }

    private void addCard(LinearLayout parent, String title, String description, @Nullable String badge) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(15), dp(16), dp(15));
        card.setBackground(shape(SURFACE, 17));
        LinearLayout.LayoutParams params = fullWidth();
        params.topMargin = dp(14);
        parent.addView(card, params);

        LinearLayout heading = new LinearLayout(requireContext());
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setOrientation(LinearLayout.HORIZONTAL);
        card.addView(heading, fullWidth());
        heading.addView(text(title, 15, TEXT, true),
                new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
        if (badge != null) {
            TextView status = text(badge, 10, ACCENT, true);
            status.setPadding(dp(8), dp(4), dp(8), dp(4));
            status.setBackground(shape(SURFACE_ALT, 16));
            heading.addView(status);
        }
        TextView body = text(description, 12, MUTED, false);
        LinearLayout.LayoutParams bodyParams = fullWidth();
        bodyParams.topMargin = dp(8);
        card.addView(body, bodyParams);
    }

    private Button button(String value) {
        Button view = new Button(requireContext());
        view.setText(value);
        view.setTextColor(Color.WHITE);
        view.setTextSize(13);
        view.setAllCaps(false);
        view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        view.setBackground(shape(ACCENT, 14));
        return view;
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView view = new TextView(requireContext());
        view.setText(value);
        view.setTextSize(sizeSp);
        view.setTextColor(color);
        if (bold) view.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return view;
    }

    private GradientDrawable shape(int color, int radiusDp) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        return drawable;
    }

    private LinearLayout.LayoutParams fullWidth() {
        return new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT);
    }
}
