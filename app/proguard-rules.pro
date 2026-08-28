# libxposed resolves this entry from META-INF/xposed/java_init.list.
-keep,allowoptimization class com.kevcore.wetyper.ModernModuleEntry {
    public <init>();
}

# These components are also addressed through explicit class-name strings.
# The manifest keeps them reachable; only their binary names must stay stable.
-keepnames class com.kevcore.wetyper.StatusReceiver
-keepnames class com.kevcore.wetyper.SettingsActivity

-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep class com.kevcore.wetyper.ShizukuImeRestartUserService { public <init>(...); *; }
-keep class com.kevcore.wetyper.IShizukuImeRestartService$Stub { *; }

# Vector API 102 IPC is passed across NPatch/Core binder boundaries by stable AIDL names.
-keep class org.matrix.vector.ipc.** { *; }
-dontwarn org.matrix.vector.ipc.**
