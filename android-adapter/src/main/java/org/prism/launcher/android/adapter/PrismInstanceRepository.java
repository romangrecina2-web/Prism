package org.prism.launcher.android.adapter;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Reads and creates Prism instances in the configured instances directory.
 *
 * This class manages instance metadata only. It deliberately does not claim
 * that a newly created instance is launchable until component resolution and
 * the Mojo launch adapter are connected.
 */
public final class PrismInstanceRepository {
    private static final Pattern SAFE_VERSION =
            Pattern.compile("[A-Za-z0-9][A-Za-z0-9._+-]{0,63}");
    private static final int MAX_NAME_LENGTH = 64;

    private final File root;
    private final PrismInstanceReader reader;

    public PrismInstanceRepository(File instancesDirectory) throws IOException {
        this(instancesDirectory, new PrismInstanceReader());
    }

    PrismInstanceRepository(File instancesDirectory, PrismInstanceReader reader)
            throws IOException {
        if (instancesDirectory == null) {
            throw new IOException("Prism instances directory is unavailable");
        }
        if (reader == null) {
            throw new IOException("Prism instance reader is unavailable");
        }
        if (!instancesDirectory.exists()
                && !instancesDirectory.mkdirs()
                && !instancesDirectory.isDirectory()) {
            throw new IOException("Could not create instances directory: " + instancesDirectory);
        }
        if (!instancesDirectory.isDirectory() || !instancesDirectory.canRead()
                || !instancesDirectory.canWrite()) {
            throw new IOException("Instances directory is not readable and writable: "
                    + instancesDirectory);
        }
        this.root = instancesDirectory.getCanonicalFile();
        this.reader = reader;
    }

    /** Returns valid instances and reports invalid folders without hiding them. */
    public ScanResult scan() throws IOException {
        File[] children = root.listFiles();
        if (children == null) {
            throw new IOException("Could not read instances directory: " + root);
        }

        List<File> directories = new ArrayList<>();
        for (File child : children) {
            if (child.isDirectory() && !Files.isSymbolicLink(child.toPath())) {
                directories.add(child);
            }
        }
        Collections.sort(directories, Comparator.comparing(File::getName,
                String.CASE_INSENSITIVE_ORDER));

        List<PrismInstanceDescriptor> instances = new ArrayList<>();
        List<ScanProblem> problems = new ArrayList<>();
        for (File directory : directories) {
            try {
                instances.add(reader.read(directory));
            } catch (IOException | RuntimeException error) {
                problems.add(new ScanProblem(directory.getName(), error.getMessage()));
            }
        }
        return new ScanResult(instances, problems);
    }

    /**
     * Creates a vanilla instance metadata folder. Game files are downloaded
     * separately by the future Prism component/launch integration.
     */
    public PrismInstanceDescriptor createVanillaInstance(String displayName,
                                                          String minecraftVersion)
            throws IOException {
        String name = validateName(displayName);
        if (minecraftVersion == null || !SAFE_VERSION.matcher(minecraftVersion).matches()) {
            throw new IOException("Minecraft version contains unsupported characters");
        }

        File directory = new File(root, createUniqueDirectoryName(name)).getCanonicalFile();
        ensureDirectChild(directory);
        if (!directory.mkdir()) {
            throw new IOException("Could not create Prism instance directory: " + directory);
        }

        try {
            writeAtomically(new File(directory, "instance.cfg"),
                    "[General]\nname=" + escapeIni(name)
                            + "\niconKey=default\nInstanceType=OneSix\n");
            writeAtomically(new File(directory, "mmc-pack.json"),
                    "{\n  \"formatVersion\": 1,\n  \"components\": [\n"
                            + "    {\n      \"uid\": \"net.minecraft\",\n"
                            + "      \"version\": \"" + minecraftVersion + "\"\n"
                            + "    }\n  ]\n}\n");
            return reader.read(directory);
        } catch (IOException | RuntimeException error) {
            deleteCreatedDirectory(directory);
            if (error instanceof IOException) {
                throw (IOException) error;
            }
            throw new IOException("Could not create Prism instance metadata", error);
        }
    }

    private String createUniqueDirectoryName(String name) throws IOException {
        StringBuilder slug = new StringBuilder();
        boolean separator = false;
        for (int i = 0; i < name.length(); i++) {
            char c = Character.toLowerCase(name.charAt(i));
            if ((c >= 'a' && c <= 'z') || (c >= '0' && c <= '9')) {
                if (separator && slug.length() > 0) slug.append('-');
                slug.append(c);
                separator = false;
            } else {
                separator = true;
            }
            if (slug.length() >= 40) break;
        }
        String base = slug.length() == 0 ? "instance" : slug.toString();
        for (int suffix = 1; suffix < 10000; suffix++) {
            String candidate = suffix == 1 ? base : base + "-" + suffix;
            File directory = new File(root, candidate).getCanonicalFile();
            ensureDirectChild(directory);
            if (!directory.exists()) return candidate;
        }
        throw new IOException("Could not allocate a unique instance directory name");
    }

    private void ensureDirectChild(File candidate) throws IOException {
        File canonical = candidate.getCanonicalFile();
        if (!root.equals(canonical.getParentFile())) {
            throw new IOException("Instance path escapes the instances directory");
        }
    }

    private static String validateName(String value) throws IOException {
        if (value == null) throw new IOException("Instance name is required");
        String name = value.trim();
        if (name.isEmpty() || name.length() > MAX_NAME_LENGTH) {
            throw new IOException("Instance name must contain 1 to "
                    + MAX_NAME_LENGTH + " characters");
        }
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isISOControl(c)) {
                throw new IOException("Instance name contains a control character");
            }
        }
        return name;
    }

    private static String escapeIni(String value) {
        return value.replace("\\", "\\\\").replace("#", "\\#");
    }

    private static void writeAtomically(File target, String content) throws IOException {
        File parent = target.getParentFile();
        File temporary = File.createTempFile(".prism-", ".tmp", parent);
        boolean moved = false;
        try {
            try (FileOutputStream stream = new FileOutputStream(temporary);
                 OutputStreamWriter writer = new OutputStreamWriter(stream, StandardCharsets.UTF_8)) {
                writer.write(content);
                writer.flush();
                stream.getFD().sync();
            }
            try {
                Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(temporary.toPath(), target.toPath());
            }
            moved = true;
        } finally {
            if (!moved && temporary.exists() && !temporary.delete()) {
                temporary.deleteOnExit();
            }
        }
    }

    private static void deleteCreatedDirectory(File directory) {
        File[] children = directory.listFiles();
        if (children != null) {
            for (File child : children) {
                if (child.isFile() && !Files.isSymbolicLink(child.toPath())) {
                    child.delete();
                }
            }
        }
        directory.delete();
    }

    public static final class ScanResult {
        private final List<PrismInstanceDescriptor> instances;
        private final List<ScanProblem> problems;

        private ScanResult(List<PrismInstanceDescriptor> instances,
                           List<ScanProblem> problems) {
            this.instances = Collections.unmodifiableList(
                    new ArrayList<>(instances));
            this.problems = Collections.unmodifiableList(
                    new ArrayList<>(problems));
        }

        public List<PrismInstanceDescriptor> getInstances() { return instances; }
        public List<ScanProblem> getProblems() { return problems; }
    }

    public static final class ScanProblem {
        private final String directoryName;
        private final String message;

        private ScanProblem(String directoryName, String message) {
            this.directoryName = directoryName;
            this.message = message == null ? "Invalid instance metadata" : message;
        }

        public String getDirectoryName() { return directoryName; }
        public String getMessage() { return message; }
    }
}
