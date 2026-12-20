package org.prism.launcher.android.ui;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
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
import git.artdeell.mojo.Tools;
import git.artdeell.mojo.fragments.ElyByLoginFragment;
import git.artdeell.mojo.fragments.LocalLoginFragment;
import git.artdeell.mojo.fragments.MicrosoftLoginFragment;

/** Prism-styled provider picker that delegates the actual authentication flow to the runtime. */
public final class PrismAuthFragment extends PrismUiFragment {
    private static final int BG = Color.rgb(17, 17, 25);
    private static final int SURFACE = Color.rgb(29, 29, 42);
    private static final int ACCENT = Color.rgb(157, 124, 255);
    private static final int TEXT = Color.rgb(244, 242, 250);
    private static final int MUTED = Color.rgb(166, 164, 183);

    @Override
    public String getNavigationSection() {
        return "accounts";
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
        page.setPadding(dp(20), dp(22), dp(20), dp(24));
        scroll.addView(page, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        page.addView(text(getString(R.string.prism_screen_eyebrow), 11, ACCENT, true));
        TextView title = text(getString(R.string.prism_auth_title), 27, TEXT, true);
        LinearLayout.LayoutParams titleParams = fullWidth();
        titleParams.topMargin = dp(6);
        page.addView(title, titleParams);
        TextView subtitle = text(getString(R.string.prism_auth_subtitle), 13, MUTED, false);
        LinearLayout.LayoutParams subtitleParams = fullWidth();
        subtitleParams.topMargin = dp(5);
        page.addView(subtitle, subtitleParams);

        addProvider(page, R.string.prism_auth_microsoft, R.string.prism_auth_microsoft_description,
                v -> Tools.swapFragment(requireActivity(), MicrosoftLoginFragment.class,
                        MicrosoftLoginFragment.TAG, null));
        addProvider(page, R.string.prism_auth_local, R.string.prism_auth_local_description,
                v -> Tools.swapFragment(requireActivity(), LocalLoginFragment.class,
                        LocalLoginFragment.TAG, null));
        addProvider(page, R.string.prism_auth_elyby, R.string.prism_auth_elyby_description,
                v -> Tools.swapFragment(requireActivity(), ElyByLoginFragment.class,
                        ElyByLoginFragment.TAG, null));

        TextView note = text(getString(R.string.prism_auth_note), 11, MUTED, false);
        LinearLayout.LayoutParams noteParams = fullWidth();
        noteParams.topMargin = dp(16);
        page.addView(note, noteParams);
        return scroll;
    }

    private void addProvider(LinearLayout page, int titleId, int descriptionId,
                             View.OnClickListener listener) {
        LinearLayout card = new LinearLayout(requireContext());
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16), dp(14), dp(16), dp(14));
        card.setBackground(shape(SURFACE, 16));
        LinearLayout.LayoutParams cardParams = fullWidth();
        cardParams.topMargin = dp(14);
        page.addView(card, cardParams);

        Button choose = new Button(requireContext());
        choose.setText(getString(titleId));
        choose.setTextColor(TEXT);
        choose.setTextSize(15);
        choose.setAllCaps(false);
        choose.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        choose.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        choose.setBackgroundColor(Color.TRANSPARENT);
        card.addView(choose, fullWidth());
        choose.setOnClickListener(listener);

        TextView description = text(getString(descriptionId), 12, MUTED, false);
        LinearLayout.LayoutParams descriptionParams = fullWidth();
        descriptionParams.topMargin = dp(4);
        card.addView(description, descriptionParams);
        card.setOnClickListener(listener);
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
