package org.prism.launcher.android.core;

import android.content.Context;
import android.util.Log;

import java.io.File;
import java.io.IOException;

import git.artdeell.mojo.Tools;

/** Process-local bridge between Prism's platform core and the Mojo Android runtime. */
public final class PrismCore {
    private static final String TAG = "PrismCore";
    private static final Object LOCK = new Object();
    private static volatile PrismCore instance;

    private final PrismStorageLayout storage;
    private final PrismRuntimeCapabilities capabilities;

    private PrismCore(PrismStorageLayout storage, PrismRuntimeCapabilities capabilities) {
        this.storage = storage;
        this.capabilities = capabilities;
    }

    public static PrismCore initialize(Context context) throws IOException {
        if (context == null) throw new IOException("Application context is unavailable");
        PrismCore current = instance;
        if (current != null) return current;
        synchronized (LOCK) {
            current = instance;
            if (current != null) return current;
            Context app = context.getApplicationContext();
            if (app == null) app = context;

            // MojoApplication initializes LauncherPreferences and Tools paths before this call.
            if (!Tools.checkStorageRoot(app)) {
                throw new IOException("Mojo Android storage is unavailable");
            }
            // Normally initialized by MojoApplication; keep this safe if donor startup
            // only initialized its early (private) paths in this Android process.
            if (Tools.DIR_HOME_VERSION == null || Tools.DIR_GAME_HOME == null
                    || Tools.DIR_GAME_HOME.trim().isEmpty()) {
                Tools.initStorageConstants(app);
            }
            if (Tools.DIR_GAME_HOME == null || Tools.DIR_GAME_HOME.trim().isEmpty()) {
                throw new IOException("Mojo did not initialize its game storage path");
            }
            File privateRoot = Tools.DIR_DATA != null
                    ? new File(Tools.DIR_DATA) : app.getFilesDir().getParentFile();
            PrismStorageLayout layout = PrismStorageLayout.initialize(
                    new File(Tools.DIR_GAME_HOME), privateRoot, app.getCacheDir());
            PrismRuntimeCapabilities device = PrismRuntimeCapabilities.detect(app);
            current = new PrismCore(layout, device);
            instance = current;
            Log.i(TAG, "Core ready; Android API=" + device.getSdkInt()
                    + ", process64Bit=" + device.isProcess64Bit());
            return current;
        }
    }

    public static PrismCore get() {
        PrismCore current = instance;
        if (current == null) throw new IllegalStateException("PrismCore is not initialized");
        return current;
    }

    public PrismStorageLayout getStorage() { return storage; }
    public PrismRuntimeCapabilities getCapabilities() { return capabilities; }
}
