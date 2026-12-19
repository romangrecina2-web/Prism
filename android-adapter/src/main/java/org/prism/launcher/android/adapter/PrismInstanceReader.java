package org.prism.launcher.android.adapter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/** Reads Prism's on-disk instance format without changing any instance files. */
public final class PrismInstanceReader {
    private static final int SUPPORTED_COMPONENT_FORMAT = 1;
    private static final Pattern SAFE_UID = Pattern.compile("[A-Za-z0-9_.-]{1,180}");

    public PrismInstanceDescriptor read(File instanceDirectory) throws IOException {
        if (instanceDirectory == null) throw new IOException("Instance directory is null");
        if (!instanceDirectory.isDirectory()) {
            throw new IOException("Instance directory does not exist or is not a directory: " + instanceDirectory);
        }

        File root = instanceDirectory.getCanonicalFile();
        File settingsFile = new File(root, "instance.cfg");
        File componentsFile = new File(root, "mmc-pack.json");
        if (!settingsFile.isFile() || !settingsFile.canRead()) {
            throw new IOException("Prism instance.cfg is missing or unreadable: " + settingsFile);
        }
        if (!componentsFile.isFile() || !componentsFile.canRead()) {
            throw new IOException("Prism mmc-pack.json is missing or unreadable: " + componentsFile);
        }

        Map<String, String> settings = readIni(settingsFile);
        List<PrismComponent> components = readComponents(root, componentsFile);

        String name = setting(settings, "name");
        if (name == null || name.trim().isEmpty()) name = root.getName();
        String iconKey = setting(settings, "iconKey");
        if (iconKey == null || iconKey.trim().isEmpty()) iconKey = "default";
        String instanceType = setting(settings, "InstanceType");
        if (instanceType == null) instanceType = "";

        File minecraft = new File(root, "minecraft");
        File dotMinecraft = new File(root, ".minecraft");
        File gameDirectory = dotMinecraft.isDirectory() && !minecraft.exists() ? dotMinecraft : minecraft;

        return new PrismInstanceDescriptor(root, gameDirectory.getCanonicalFile(), name.trim(),
                iconKey.trim(), instanceType.trim(), settings, components);
    }

    private static Map<String, String> readIni(File file) throws IOException {
        Map<String, String> values = new LinkedHashMap<>();
        String section = "";
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = stripHashComment(line).trim();
                if (trimmed.isEmpty() || trimmed.startsWith(";")) continue;
                if (trimmed.startsWith("[") && trimmed.endsWith("]") && trimmed.length() > 2) {
                    section = trimmed.substring(1, trimmed.length() - 1).trim();
                    continue;
                }
                int separator = trimmed.indexOf('=');
                if (separator <= 0) continue;
                String key = trimmed.substring(0, separator).trim();
                String value = unquote(unescape(trimmed.substring(separator + 1).trim()));
                if (key.isEmpty()) continue;
                values.put(key, value);
                if (!section.isEmpty()) values.put(section + "." + key, value);
            }
        }
        return values;
    }

    private static String stripHashComment(String line) {
        for (int i = 1; i < line.length(); i++) {
            if (line.charAt(i) == '#' && line.charAt(i - 1) != '\\') {
                return line.substring(0, i);
            }
        }
        return line;
    }

    private static String unescape(String value) {
        StringBuilder result = new StringBuilder(value.length());
        boolean escaped = false;
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (escaped) {
                if (current == 'n') result.append('\n');
                else if (current == 't') result.append('\t');
                else result.append(current);
                escaped = false;
            } else if (current == '\\') {
                escaped = true;
            } else {
                result.append(current);
            }
        }
        return result.toString();
    }

    private static String unquote(String value) {
        boolean containsSpecial = value.indexOf(';') >= 0 || value.indexOf('=') >= 0 || value.indexOf(',') >= 0;
        if (containsSpecial && value.length() >= 2 && value.charAt(0) == '"' && value.charAt(value.length() - 1) == '"') {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static String setting(Map<String, String> settings, String key) {
        String general = settings.get("General." + key);
        return general != null ? general : settings.get(key);
    }

    private static List<PrismComponent> readComponents(File root, File componentsFile) throws IOException {
        JsonObject document = readJsonObject(componentsFile);
        JsonElement formatElement = document.get("formatVersion");
        if (formatElement == null || !formatElement.isJsonPrimitive() || !formatElement.getAsJsonPrimitive().isNumber()) {
            throw new IOException("mmc-pack.json has no numeric formatVersion");
        }
        final int formatVersion;
        try {
            formatVersion = formatElement.getAsInt();
        } catch (RuntimeException e) {
            throw new IOException("mmc-pack.json has an invalid formatVersion", e);
        }
        if (formatVersion != SUPPORTED_COMPONENT_FORMAT) {
            throw new IOException("Unsupported Prism component format version: " + formatVersion);
        }

        JsonElement componentsElement = document.get("components");
        if (componentsElement == null || !componentsElement.isJsonArray()) {
            throw new IOException("mmc-pack.json has no components array");
        }

        File patchesDirectory = new File(root, "patches").getCanonicalFile();
        String patchesPath = patchesDirectory.getCanonicalPath();
        JsonArray array = componentsElement.getAsJsonArray();
        List<PrismComponent> components = new ArrayList<>(array.size());
        Set<String> seen = new HashSet<>();

        for (int i = 0; i < array.size(); i++) {
            JsonElement element = array.get(i);
            if (element == null || !element.isJsonObject()) {
                throw new IOException("Component entry " + i + " is not a JSON object");
            }
            JsonObject item = element.getAsJsonObject();
            String uid = requiredString(item, "uid", i);
            if (!SAFE_UID.matcher(uid).matches()) throw new IOException("Unsafe component uid: " + uid);
            if (!seen.add(uid)) throw new IOException("Duplicate component uid: " + uid);

            String version = optionalString(item, "version");
            boolean disabled = optionalBoolean(item, "disabled");
            boolean dependencyOnly = optionalBoolean(item, "dependencyOnly");
            boolean important = optionalBoolean(item, "important");

            File patchFile = new File(patchesDirectory, uid + ".json").getCanonicalFile();
            String patchPath = patchFile.getCanonicalPath();
            if (!patchPath.startsWith(patchesPath + File.separator)) {
                throw new IOException("Component patch path escapes the patches directory: " + uid);
            }
            JsonObject patch = null;
            if (patchFile.exists()) {
                if (!patchFile.isFile() || !patchFile.canRead()) {
                    throw new IOException("Component patch is not a readable regular file: " + patchFile);
                }
                patch = readJsonObject(patchFile);
            }
            components.add(new PrismComponent(uid, version, disabled, dependencyOnly, important,
                    patch == null ? null : patchFile, patch));
        }
        return components;
    }

    private static JsonObject readJsonObject(File file) throws IOException {
        try (InputStreamReader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            JsonElement element = JsonParser.parseReader(reader);
            if (element == null || !element.isJsonObject()) {
                throw new IOException("Expected a JSON object in " + file);
            }
            return element.getAsJsonObject();
        } catch (IllegalStateException | com.google.gson.JsonParseException e) {
            throw new IOException("Invalid JSON in " + file, e);
        }
    }

    private static String requiredString(JsonObject object, String key, int index) throws IOException {
        String value = optionalString(object, key);
        if (value == null || value.trim().isEmpty()) {
            throw new IOException("Component entry " + index + " has no valid '" + key + "'");
        }
        return value.trim();
    }

    private static String optionalString(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return null;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new IOException("Expected string for component field '" + key + "'");
        }
        return value.getAsString();
    }

    private static boolean optionalBoolean(JsonObject object, String key) throws IOException {
        JsonElement value = object.get(key);
        if (value == null || value.isJsonNull()) return false;
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isBoolean()) {
            throw new IOException("Expected boolean for component field '" + key + "'");
        }
        return value.getAsBoolean();
    }
}
