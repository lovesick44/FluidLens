# Fluid Lens R8 rules for the release build.
#
# The app itself uses no reflection. AndroidX, Compose, Coil (coil-compose, coil-video),
# Media3 (exoplayer, common, ui), Palette and kotlinx-coroutines all ship their own consumer
# rules inside their AARs, which R8 applies automatically.
#
# Keep the AGSL shader source strings intact (they are plain string constants, but never let a
# future optimisation fold or strip them) and nothing else needs special treatment.

# libVLC: the Java API is called from the native library through JNI (method and field names
# are looked up at runtime), so the whole org.videolan package must survive R8 untouched.
-keep class org.videolan.** { *; }
-keep interface org.videolan.** { *; }
-dontwarn org.videolan.**
