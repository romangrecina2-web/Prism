package org.prism.launcher.android.adapter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** JVM self-test for safe Prism instance repository operations. */
public final class PrismInstanceRepositorySelfTest {
    public static void main(String[] args) throws Exception {
        createsAndScansVanillaInstance();
        reportsInvalidInstanceFolders();
        rejectsInvalidNamesAndVersions();
        System.out.println("PrismInstanceRepositorySelfTest: all checks passed");
    }

    private static void createsAndScansVanillaInstance() throws Exception {
        Path root = Files.createTempDirectory("prism-instance-repository-");
        try {
            PrismInstanceRepository repository =
                    new PrismInstanceRepository(root.toFile());
            PrismInstanceDescriptor first =
                    repository.createVanillaInstance("My # Test", "1.21.4");
            PrismInstanceDescriptor second =
                    repository.createVanillaInstance("My # Test", "1.20.1");

            check("My # Test".equals(first.getName()), "escaped instance name");
            check("1.21.4".equals(first.getMinecraftVersion()), "Minecraft version");
            check(first.getRootDirectory().isDirectory(), "instance directory exists");
            check(!first.getRootDirectory().equals(second.getRootDirectory()),
                    "duplicate names get unique directories");

            PrismInstanceRepository.ScanResult scan = repository.scan();
            check(scan.getInstances().size() == 2, "both instances are listed");
            check(scan.getProblems().isEmpty(), "valid instances have no warnings");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void reportsInvalidInstanceFolders() throws Exception {
        Path root = Files.createTempDirectory("prism-instance-invalid-folder-");
        try {
            Files.createDirectories(root.resolve("broken"));
            Files.write(root.resolve("broken/instance.cfg"),
                    "[General]\nname=Broken\n".getBytes(StandardCharsets.UTF_8));
            PrismInstanceRepository.ScanResult scan =
                    new PrismInstanceRepository(root.toFile()).scan();
            check(scan.getInstances().isEmpty(), "invalid folder is not a valid instance");
            check(scan.getProblems().size() == 1, "invalid folder is reported");
            check("broken".equals(scan.getProblems().get(0).getDirectoryName()),
                    "problem identifies the folder");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void rejectsInvalidNamesAndVersions() throws Exception {
        Path root = Files.createTempDirectory("prism-instance-validation-");
        try {
            PrismInstanceRepository repository =
                    new PrismInstanceRepository(root.toFile());
            expectIOException(() -> repository.createVanillaInstance("  ", "1.20.1"),
                    "empty name");
            expectIOException(() -> repository.createVanillaInstance("Bad\nName", "1.20.1"),
                    "control character in name");
            expectIOException(() -> repository.createVanillaInstance("Valid", "../escape"),
                    "unsafe version");
            check(root.toFile().list().length == 0, "invalid requests create no folders");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void expectIOException(CheckedRunnable action, String label)
            throws Exception {
        try {
            action.run();
            throw new AssertionError("Expected IOException: " + label);
        } catch (IOException expected) {
            // Expected validation failure.
        }
    }

    private static void check(boolean condition, String label) {
        if (!condition) throw new AssertionError("Failed check: " + label);
    }

    private static void deleteRecursively(File file) throws IOException {
        if (!file.exists()) return;
        File[] children = file.listFiles();
        if (children != null) {
            for (File child : children) deleteRecursively(child);
        }
        if (!file.delete()) throw new IOException("Could not delete test path: " + file);
    }

    private interface CheckedRunnable {
        void run() throws Exception;
    }
}
