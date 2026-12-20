# Keep JavascriptInterface bridge methods used by Spotify WebView injection
-keepattributes JavascriptInterface,*Annotation*
-keepclassmembers class * {
    @android.webkit.JavascriptInterface <methods>;
}
-keep class com.example.blockify.ui.screens.BlockifyJsBridge { *; }

# Keep Android AppWidgets, BroadcastReceivers, and Media Service
-keep class com.example.blockify.widgets.** { *; }
-keep class com.example.blockify.media.BlockifyMediaService { *; }

# Keep Kotlin coroutines and DataStore metadata safely
-dontwarn java.lang.instrument.ClassFileTransformer
-dontwarn sun.misc.Signal
