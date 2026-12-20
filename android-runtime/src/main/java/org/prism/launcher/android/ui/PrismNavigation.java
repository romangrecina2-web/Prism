package org.prism.launcher.android.ui;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.widget.TextView;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.fragment.app.FragmentManager;

import git.artdeell.mojo.R;

/** Navigation for the first-party Prism shell. Tab changes do not accumulate back-stack entries. */
public final class PrismNavigation {
    private static final int ACTIVE_TEXT = Color.rgb(250, 247, 255);
    private static final int IDLE_TEXT = Color.rgb(166, 164, 183);
    private static final int ACTIVE_BG = Color.rgb(58, 45, 82);

    private PrismNavigation() {}

    public static void navigate(FragmentActivity activity, String section) {
        if (activity == null || activity.isFinishing()) return;
        FragmentManager manager = activity.getSupportFragmentManager();
        if (manager.isStateSaved()) return;

        Fragment current = manager.findFragmentById(R.id.container_fragment);
        if (current instanceof PrismUiFragment
                && section.equals(((PrismUiFragment) current).getNavigationSection())
                && manager.getBackStackEntryCount() == 0) {
            updateNavigation(activity, section);
            return;
        }

        manager.popBackStackImmediate(null, FragmentManager.POP_BACK_STACK_INCLUSIVE);
        Fragment target;
        if ("instances".equals(section)) {
            target = new PrismHomeFragment();
        } else {
            target = PrismSectionFragment.newInstance(section);
        }
        manager.beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.container_fragment, target, "PRISM_" + section)
                .commit();
        updateNavigation(activity, section);
    }

    public static void updateNavigation(Activity activity, String section) {
        if (activity == null) return;
        setTab(activity, R.id.prism_nav_instances, "instances".equals(section));
        setTab(activity, R.id.prism_nav_mods, "mods".equals(section));
        setTab(activity, R.id.prism_nav_accounts, "accounts".equals(section));
        setTab(activity, R.id.prism_nav_settings, "settings".equals(section));
    }

    private static void setTab(Activity activity, int viewId, boolean active) {
        TextView tab = activity.findViewById(viewId);
        if (tab == null) return;
        tab.setTextColor(active ? ACTIVE_TEXT : IDLE_TEXT);
        GradientDrawable background = new GradientDrawable();
        background.setColor(active ? ACTIVE_BG : Color.TRANSPARENT);
        background.setCornerRadius(activity.getResources().getDisplayMetrics().density * 12);
        tab.setBackground(background);
    }
}
