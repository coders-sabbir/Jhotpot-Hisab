# Release R8 / ProGuard Hardening for Jhotpot Hisab (com.cavelen.jhotpothisab)

# Flatten package hierarchy in obfuscated release builds
-repackageclasses 'o'
-allowaccessmodification

# Preserve source line numbers for Play Console deobfuscation via mapping.txt without leaking file paths
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile

# Strip verbose/debug/info logs from release bytecode
-assumenosideeffects class android.util.Log {
    public static boolean isLoggable(java.lang.String, int);
    public static int v(...);
    public static int d(...);
    public static int i(...);
}

# Preserve Room entities, DAOs, database implementation, and type converters
-keep class com.cavelen.jhotpothisab.data.local.** { *; }
-keepclassmembers class * extends androidx.room.RoomDatabase { *; }

# Preserve domain enums persisted by name via Room TypeConverters or DataStore
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.UnitType { *; }
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.PaymentStatus { *; }
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.CalculatorMode { *; }
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.AppLanguage { *; }
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.BillCurrency { *; }
-keepclassmembers class com.cavelen.jhotpothisab.domain.model.ThemeMode { *; }

# Preserve AndroidManifest entry points explicitly referenced by the system / FCM
-keep class com.cavelen.jhotpothisab.JhotpotHisabApp { *; }
-keep class com.cavelen.jhotpothisab.MainActivity { *; }
-keep class com.cavelen.jhotpothisab.notifications.JhotpotFirebaseMessagingService { *; }

# Keep Kotlin Coroutines Main dispatcher & volatile field updaters safe under R8
-keepnames class kotlinx.coroutines.android.AndroidDispatcherFactory
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler
-keepclassmembers class kotlinx.coroutines.** {
    volatile <fields>;
}
