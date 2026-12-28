# Keep line numbers so release stack traces can be de-obfuscated with mapping.txt.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# The pairing library looks these up by name.
-keep class org.conscrypt.OpenSSLProvider { <init>(); }
-keep class org.conscrypt.Conscrypt { public static byte[] exportKeyingMaterial(...); }
# Conscrypt mentions these for Android versions older than this app supports.
-dontwarn com.android.org.conscrypt.SSLParametersImpl
-dontwarn org.apache.harmony.xnet.provider.jsse.SSLParametersImpl
