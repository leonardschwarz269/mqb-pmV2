-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Android Auto SDK & VAG ExLAP & Torque AIDL
-keep class com.google.android.apps.auto.sdk.** { *; }
-keep class android.support.car.** { *; }
-keep class com.github.martoreto.aauto.vex.** { *; }
-keep class org.prowl.torque.remote.** { *; }

-dontwarn com.google.android.apps.auto.sdk.**
-dontwarn android.support.car.**
-dontwarn com.github.martoreto.aauto.vex.**
-dontwarn com.google.android.gms.**
-dontwarn java.nio.file.Files
-dontwarn java.nio.file.Path
-dontwarn sun.misc.Unsafe
-dontwarn java.lang.ClassValue
-dontwarn javax.lang.model.element.Modifier

# Custom Preferences & Views inflated from XML
-keep class com.mqbcoding.stats.IconListPreference { *; }
-keep class com.mqbcoding.stats.TemperaturePreference { *; }
-keep class com.mqbcoding.stats.ui.** { *; }
-keep class com.mqbcoding.stats.telemetry.** { *; }
-keep class com.github.anastr.speedviewlib.** { *; }
-keep class com.jjoe64.graphview.** { *; }
-keep class com.github.christophesmet.android_maskable_layout.** { *; }

# Gson serialization
-keepattributes Signature,RuntimeVisibleAnnotations,AnnotationDefault
-keepclassmembers class com.mqbcoding.stats.telemetry.** { *; }
