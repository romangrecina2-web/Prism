package org.prism.launcher.android.core;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;
import android.os.Process;

/** Immutable device/runtime facts used by the engine before selecting native components. */
public final class PrismRuntimeCapabilities {
    private final String[] supportedAbis;
    private final int sdkInt;
    private final boolean process64Bit;
    private final long maxHeapBytes;
    private final long totalMemoryBytes;
    private final int memoryClassMb;

    private PrismRuntimeCapabilities(String[] supportedAbis, int sdkInt, boolean process64Bit,
                                     long maxHeapBytes, long totalMemoryBytes, int memoryClassMb) {
        this.supportedAbis = supportedAbis.clone();
        this.sdkInt = sdkInt;
        this.process64Bit = process64Bit;
        this.maxHeapBytes = maxHeapBytes;
        this.totalMemoryBytes = totalMemoryBytes;
        this.memoryClassMb = memoryClassMb;
    }

    public static PrismRuntimeCapabilities detect(Context context) {
        if (context == null) throw new IllegalArgumentException("Context must not be null");
        String[] abis = Build.SUPPORTED_ABIS == null ? new String[0] : Build.SUPPORTED_ABIS;
        ActivityManager manager = (ActivityManager) context.getSystemService(Context.ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo memoryInfo = new ActivityManager.MemoryInfo();
        if (manager != null) manager.getMemoryInfo(memoryInfo);
        long totalMemory = memoryInfo.totalMem > 0 ? memoryInfo.totalMem : -1L;
        int memoryClass = manager != null ? manager.getMemoryClass() : -1;
        boolean is64Bit = Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
                ? Process.is64Bit() : has64BitAbi(abis);
        return new PrismRuntimeCapabilities(abis, Build.VERSION.SDK_INT, is64Bit,
                java.lang.Runtime.getRuntime().maxMemory(), totalMemory, memoryClass);
    }

    private static boolean has64BitAbi(String[] abis) {
        for (String abi : abis) {
            if (abi != null && (abi.contains("64") || abi.equals("aarch64"))) return true;
        }
        return false;
    }

    public String[] getSupportedAbis() { return supportedAbis.clone(); }
    public int getSdkInt() { return sdkInt; }
    public boolean isProcess64Bit() { return process64Bit; }
    public long getMaxHeapBytes() { return maxHeapBytes; }
    public long getTotalMemoryBytes() { return totalMemoryBytes; }
    public int getMemoryClassMb() { return memoryClassMb; }
    public boolean supportsAbi(String abi) {
        if (abi == null) return false;
        for (String candidate : supportedAbis) if (abi.equals(candidate)) return true;
        return false;
    }
}
