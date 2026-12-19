package org.prism.launcher.android.core;

import java.io.File;
import java.io.IOException;

/**
 * Owns the on-device directory layout used by the Prism Android runtime.
 * The game root is app-scoped shared storage; runtime binaries stay in private app storage.
 */
public final class PrismStorageLayout {
    public final File root;
    public final File instances;
    public final File sharedGame;
    public final File minecraft;
    public final File versions;
    public final File libraries;
    public final File assets;
    public final File crashReports;
    public final File logs;
    public final File temporary;
    public final File runtimes;
    public final File cache;

    private PrismStorageLayout(File root, File privateRoot, File cacheRoot) throws IOException {
        this.root = ensureDirectory(root);
        this.instances = childDirectory(this.root, "instances");
        this.sharedGame = childDirectory(this.root, "shared_dir");
        this.minecraft = childDirectory(this.root, ".minecraft");
        this.versions = childDirectory(this.minecraft, "versions");
        this.libraries = childDirectory(this.minecraft, "libraries");
        this.assets = childDirectory(this.minecraft, "assets");
        this.crashReports = childDirectory(this.minecraft, "crash-reports");
        this.logs = childDirectory(this.root, "logs");
        this.temporary = childDirectory(this.root, "tmp");
        this.runtimes = childDirectory(ensureDirectory(privateRoot), "runtimes");
        this.cache = ensureDirectory(cacheRoot);
    }

    public static PrismStorageLayout initialize(File gameRoot, File privateRoot, File cacheRoot)
            throws IOException {
        if (gameRoot == null) throw new IOException("Prism game storage root is unavailable");
        if (privateRoot == null) throw new IOException("Prism private storage root is unavailable");
        if (cacheRoot == null) throw new IOException("Prism cache directory is unavailable");
        return new PrismStorageLayout(gameRoot, privateRoot, cacheRoot);
    }

    /** Resolves a child path and rejects existing symlinks that escape the supplied directory. */
    public static File resolveWithin(File parent, String childPath) throws IOException {
        if (parent == null) throw new IOException("Parent directory is null");
        if (childPath == null || childPath.trim().isEmpty()) throw new IOException("Child path is empty");
        File canonicalParent = parent.getCanonicalFile();
        File candidate = new File(canonicalParent, childPath).getCanonicalFile();
        String prefix = canonicalParent.getPath() + File.separator;
        if (!candidate.getPath().startsWith(prefix)) {
            throw new IOException("Path escapes its parent directory: " + childPath);
        }
        return candidate;
    }

    private static File childDirectory(File parent, String name) throws IOException {
        File child = resolveWithin(parent, name);
        return ensureDirectory(child);
    }

    private static File ensureDirectory(File directory) throws IOException {
        if (directory == null) throw new IOException("Directory is null");
        if (directory.exists() && !directory.isDirectory()) {
            throw new IOException("A non-directory file blocks storage initialization: " + directory);
        }
        if (!directory.exists() && !directory.mkdirs() && !directory.isDirectory()) {
            throw new IOException("Failed to create storage directory: " + directory);
        }
        File canonical = directory.getCanonicalFile();
        if (!canonical.isDirectory() || !canonical.canWrite()) {
            throw new IOException("Storage directory is not writable: " + canonical);
        }
        return canonical;
    }
}
