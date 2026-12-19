package org.prism.launcher.android.core;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;

/** Small JVM-only regression test; deliberately does not require an Android runtime. */
public final class PrismStorageLayoutSelfTest {
    public static void main(String[] args) throws Exception {
        File temporaryRoot = new File(System.getProperty("java.io.tmpdir"),
                "prism-storage-test-" + System.nanoTime());
        File gameRoot = new File(temporaryRoot, "game");
        File privateRoot = new File(temporaryRoot, "private");
        File cacheRoot = new File(temporaryRoot, "cache");
        try {
            PrismStorageLayout layout = PrismStorageLayout.initialize(gameRoot, privateRoot, cacheRoot);
            assertDirectory(layout.root);
            assertDirectory(layout.instances);
            assertDirectory(layout.sharedGame);
            assertDirectory(layout.minecraft);
            assertDirectory(layout.versions);
            assertDirectory(layout.libraries);
            assertDirectory(layout.assets);
            assertDirectory(layout.crashReports);
            assertDirectory(layout.logs);
            assertDirectory(layout.temporary);
            assertDirectory(layout.runtimes);
            assertDirectory(layout.cache);

            File safe = PrismStorageLayout.resolveWithin(layout.instances, "profile-a");
            if (!safe.getPath().startsWith(layout.instances.getPath() + File.separator)) {
                throw new AssertionError("Safe child was resolved outside instances");
            }
            expectIOException(() -> PrismStorageLayout.resolveWithin(layout.instances, "../outside"));

            File blockedRoot = new File(temporaryRoot, "blocked-root");
            if (!blockedRoot.getParentFile().exists() && !blockedRoot.getParentFile().mkdirs()) {
                throw new IOException("Could not create test parent");
            }
            try (FileWriter writer = new FileWriter(blockedRoot)) {
                writer.write("not a directory");
            }
            expectIOException(() -> PrismStorageLayout.initialize(blockedRoot,
                    new File(temporaryRoot, "private-2"), new File(temporaryRoot, "cache-2")));

            System.out.println("PrismStorageLayoutSelfTest: all checks passed");
        } finally {
            deleteRecursively(temporaryRoot);
        }
    }

    private static void assertDirectory(File file) {
        if (file == null || !file.isDirectory() || !file.canWrite()) {
            throw new AssertionError("Expected writable directory: " + file);
        }
    }

    private static void expectIOException(IoAction action) throws Exception {
        try {
            action.run();
            throw new AssertionError("Expected IOException");
        } catch (IOException expected) {
            // Expected.
        }
    }

    private static void deleteRecursively(File file) {
        if (file == null || !file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        if (!file.delete() && file.exists()) {
            throw new IllegalStateException("Could not delete test file: " + file);
        }
    }

    private interface IoAction {
        void run() throws Exception;
    }
}
