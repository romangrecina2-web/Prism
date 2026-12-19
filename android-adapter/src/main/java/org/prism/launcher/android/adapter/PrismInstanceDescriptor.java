package org.prism.launcher.android.adapter;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Immutable view of the Prism instance metadata needed by the Android adapter. */
public final class PrismInstanceDescriptor {
    private final File rootDirectory;
    private final File gameDirectory;
    private final String name;
    private final String iconKey;
    private final String instanceType;
    private final Map<String, String> settings;
    private final List<PrismComponent> components;

    PrismInstanceDescriptor(File rootDirectory, File gameDirectory, String name, String iconKey,
                            String instanceType, Map<String, String> settings,
                            List<PrismComponent> components) {
        this.rootDirectory = rootDirectory;
        this.gameDirectory = gameDirectory;
        this.name = name;
        this.iconKey = iconKey;
        this.instanceType = instanceType;
        this.settings = Collections.unmodifiableMap(new LinkedHashMap<>(settings));
        this.components = Collections.unmodifiableList(new ArrayList<>(components));
    }

    public File getRootDirectory() { return rootDirectory; }
    public File getGameDirectory() { return gameDirectory; }
    public String getName() { return name; }
    public String getIconKey() { return iconKey; }
    public String getInstanceType() { return instanceType; }
    public Map<String, String> getSettings() { return settings; }
    public String getSetting(String key) { return settings.get(key); }
    public List<PrismComponent> getComponents() { return components; }

    /** Returns the enabled net.minecraft component version, or null if it is absent/disabled. */
    public String getMinecraftVersion() {
        for (PrismComponent component : components) {
            if ("net.minecraft".equals(component.getUid())) {
                return component.isDisabled() ? null : component.getVersion();
            }
        }
        return null;
    }

    public List<PrismComponent> getEnabledComponents() {
        List<PrismComponent> enabled = new ArrayList<>();
        for (PrismComponent component : components) {
            if (!component.isDisabled()) enabled.add(component);
        }
        return Collections.unmodifiableList(enabled);
    }
}
