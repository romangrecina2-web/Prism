package org.prism.launcher.android.adapter;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Lightweight self-test runnable with the donor's bundled Gson jar. */
public final class PrismInstanceReaderSelfTest {
    public static void main(String[] args) throws Exception {
        readsOrderedComponentsAndInstanceSettings();
        rejectsDuplicateComponentIds();
        rejectsPathTraversalIds();
        rejectsUnsupportedComponentFormat();
        System.out.println("PrismInstanceReaderSelfTest: all checks passed");
    }

    private static void readsOrderedComponentsAndInstanceSettings() throws Exception {
        Path root = Files.createTempDirectory("prism-instance-reader-");
        try {
            Files.createDirectories(root.resolve("minecraft"));
            Files.createDirectories(root.resolve("patches"));
            write(root.resolve("instance.cfg"), "# Prism instance settings\n[General]\nname=Vanilla\\#Test # comment\niconKey=grass\nInstanceType=OneSix\n");
            write(root.resolve("mmc-pack.json"), "{\"formatVersion\":1,\"components\":["
                    + "{\\"uid\\":\\"net.minecraft\\",\\"version\\":\\"1.20.1\\",\\"important\\":true,\\"cachedVersion\\":\\"1.20.1\\",\\"cachedName\\":\\"Minecraft\\",\\"cachedVolatile\\":true},"
                    + "{\"uid\":\"net.fabricmc.fabric-loader\",\"version\":\"0.15.0\",\"disabled\":true}]} ");
            write(root.resolve("patches/net.minecraft.json"), "{\"uid\":\"net.minecraft\",\"version\":\"1.20.1\",\"mainClass\":\"net.minecraft.client.main.Main\"}");

            PrismInstanceDescriptor instance = new PrismInstanceReader().read(root.toFile());
            check("Vanilla#Test".equals(instance.getName()), "instance name and escaped comment marker");
            check("grass".equals(instance.getIconKey()), "instance icon");
            check("OneSix".equals(instance.getInstanceType()), "instance type");
            check("1.20.1".equals(instance.getMinecraftVersion()), "base Minecraft version");
            check("1.20.1".equals(instance.getComponents().get(0).getCachedVersion()), "cached component version");
            check("Minecraft".equals(instance.getComponents().get(0).getCachedName()), "cached component name");
            check(instance.getComponents().get(0).isCachedVolatile(), "cached volatile flag");
            check(instance.getGameDirectory().getCanonicalFile().equals(root.resolve("minecraft").toFile().getCanonicalFile()), "minecraft directory");
            check(instance.getComponents().size() == 2, "component count");
            check("net.minecraft".equals(instance.getComponents().get(0).getUid()), "component order");
            check(instance.getComponents().get(0).getPatch() != null, "component patch loaded");
            check(instance.getEnabledComponents().size() == 1, "disabled component filtered");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void rejectsDuplicateComponentIds() throws Exception {
        Path root = makeMinimalInstance("{\"formatVersion\":1,\"components\":[{\"uid\":\"net.minecraft\"},{\"uid\":\"net.minecraft\"}]}");
        try {
            expectIOException(() -> new PrismInstanceReader().read(root.toFile()), "duplicate component");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void rejectsPathTraversalIds() throws Exception {
        Path root = makeMinimalInstance("{\"formatVersion\":1,\"components\":[{\"uid\":\"../outside\"}]}");
        try {
            expectIOException(() -> new PrismInstanceReader().read(root.toFile()), "unsafe component uid");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static void rejectsUnsupportedComponentFormat() throws Exception {
        Path root = makeMinimalInstance("{\"formatVersion\":2,\"components\":[]}");
        try {
            expectIOException(() -> new PrismInstanceReader().read(root.toFile()), "unsupported format");
        } finally {
            deleteRecursively(root.toFile());
        }
    }

    private static Path makeMinimalInstance(String packJson) throws IOException {
        Path root = Files.createTempDirectory("prism-instance-invalid-");
        write(root.resolve("instance.cfg"), "[General]\nname=Invalid\n");
        write(root.resolve("mmc-pack.json"), packJson);
        Files.createDirectories(root.resolve("patches"));
        return root;
    }

    private static void write(Path file, String contents) throws IOException {
        Files.write(file, contents.getBytes(StandardCharsets.UTF_8));
    }

    private static void expectIOException(CheckedRunnable runnable, String label) throws Exception {
        try {
            runnable.run();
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
