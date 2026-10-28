# Keep public SDK API classes intact when consumed by host applications
-keep public class com.bitecoach.sdk.BiteCoachSdkClient** { *; }
-keep public class com.bitecoach.sdk.BiteCoachSdkConfig** { *; }
-keep public class com.bitecoach.sdk.api.** { *; }
-keep public class com.bitecoach.sdk.models.** { *; }
-keep public class com.bitecoach.sdk.BiteCoachException** { *; }
