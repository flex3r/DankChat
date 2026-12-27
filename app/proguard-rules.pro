# logback-android
-keep class ch.qos.logback.** { *; }
-keep class org.slf4j.** { *; }
-dontwarn ch.qos.logback.core.net.*

-keepnames class * extends android.os.Parcelable
-keepnames class * extends java.io.Serializable
