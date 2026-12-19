package org.prism.launcher.android.adapter;

import com.google.gson.JsonObject;

import java.io.File;

/** A component entry from a Prism mmc-pack.json file. */
public final class PrismComponent {
    private final String uid;
    private final String version;
    private final boolean disabled;
    private final boolean dependencyOnly;
    private final boolean important;
    private final File patchFile;
    private final JsonObject patch;

    PrismComponent(String uid, String version, boolean disabled, boolean dependencyOnly,
                   boolean important, File patchFile, JsonObject patch) {
        this.uid = uid;
        this.version = version;
        this.disabled = disabled;
        this.dependencyOnly = dependencyOnly;
        this.important = important;
        this.patchFile = patchFile;
        this.patch = patch == null ? null : patch.deepCopy();
    }

    public String getUid() { return uid; }
    public String getVersion() { return version; }
    public boolean isDisabled() { return disabled; }
    public boolean isDependencyOnly() { return dependencyOnly; }
    public boolean isImportant() { return important; }
    public File getPatchFile() { return patchFile; }
    public JsonObject getPatch() { return patch == null ? null : patch.deepCopy(); }
}
