-keep class com.kevcore.wetyper.ModernModuleEntry { public <init>(); }
-keep class com.xposed.wetypehook.xposed.ModernXposedBackend { public <init>(...); *; }
-keep class com.kevcore.wetyper.StatusReceiver { *; }
-keep class com.kevcore.wetyper.SettingsActivity { *; }
-keep class com.xposed.wetypehook.MainHook { *; }
-keep class com.xposed.wetypehook.wetype.settings.WeTypeSettings { *; }
-dontwarn io.github.libxposed.annotation.**
-adaptresourcefilecontents META-INF/xposed/java_init.list
-keep,allowoptimization,allowobfuscation public class * extends io.github.libxposed.api.XposedModule {
    public <init>();
}
-keep class com.kevcore.wetyper.ShizukuImeRestartUserService { public <init>(...); *; }
-keep class com.kevcore.wetyper.IShizukuImeRestartService$Stub { *; }

# Vector API 102 IPC is passed across NPatch/Core binder boundaries by stable AIDL names.
-keep class org.matrix.vector.ipc.** { *; }
-dontwarn org.matrix.vector.ipc.**
