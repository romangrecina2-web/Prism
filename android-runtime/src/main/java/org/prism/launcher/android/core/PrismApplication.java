package org.prism.launcher.android.core;

import android.util.Log;

import java.io.IOException;

import git.artdeell.mojo.MojoApplication;

/** Boots the existing Android/JVM donor first, then initializes Prism's platform core. */
public final class PrismApplication extends MojoApplication {
    private static final String TAG = "PrismApplication";

    @Override
    public void onCreate() {
        super.onCreate();
        try {
            PrismCore.initialize(this);
        } catch (IOException | RuntimeException error) {
            Log.e(TAG, "Prism Android core initialization failed", error);
            throw new IllegalStateException("Unable to initialize Prism Android core", error);
        }
    }
}
