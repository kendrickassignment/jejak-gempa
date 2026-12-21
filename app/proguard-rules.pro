# The navigation graph resolves feature destinations by class name.
-keepnames class id.jejakgempa.** extends androidx.fragment.app.Fragment
-keepclassmembers class id.jejakgempa.** extends androidx.fragment.app.Fragment {
    public <init>();
}
# SQLCipher binds Java methods through JNI.
-keep class net.zetetic.database.** { *; }
# DTO members have explicit wire names. R8 may rename them, but may not remove them.
-keep,allowobfuscation class id.jejakgempa.core.data.remote.** {
    @com.google.gson.annotations.SerializedName <fields>;
}
