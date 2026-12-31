# JNA loads its classes and native glue by reflection.
-keep class com.sun.jna.** { *; }
# JNA finds the generated UniFFI classes, methods and fields by name.
-keep class io.github.alexandrucostea.sheltty.core.** { *; }
# JNA refers to desktop classes that do not exist on Android.
-dontwarn java.awt.**
