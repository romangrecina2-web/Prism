package org.prism.launcher.android.ui;

import androidx.fragment.app.Fragment;

/** Marker/base class for every first-party Prism screen hosted by LauncherActivity. */
public abstract class PrismUiFragment extends Fragment {
    /** Returns the bottom-navigation section represented by this screen. */
    public abstract String getNavigationSection();

    protected final int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
