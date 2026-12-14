# Primary Haoke Edition R8 / ProGuard rules

# Preserve SettingsFragment instantiated by AndroidX FragmentManager
-keep class com.quaap.primary.SettingsActivity$SettingsFragment { *; }

# Preserve custom Views instantiated from XML or programmatically
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Preserve Subject / Level enum values used with valueOf/values
-keepclassmembers enum com.quaap.primary.** {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
