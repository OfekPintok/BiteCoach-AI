# Keep public SDK API classes and methods
-keep public class com.bitecoach.sdk.BiteCoachSdkClient** { *; }
-keep public class com.bitecoach.sdk.BiteCoachSdkConfig** { *; }
-keep public class com.bitecoach.sdk.api.** { *; }
-keep public class com.bitecoach.sdk.models.** { *; }
-keep public class com.bitecoach.sdk.BiteCoachException** { *; }

# Repackage internal implementation and dependencies into shaded internal package
-repackageclasses com.bitecoach.sdk.internal.shaded
-allowaccessmodification
