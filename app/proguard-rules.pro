# Keep kotlinx-serialization generated serializers.
-keepattributes *Annotation*, InnerClasses
-dontnote kotlinx.serialization.AnnotationsKt
-keep,includedescriptorclasses class com.tke.lifttracker.**$$serializer { *; }
-keepclassmembers class com.tke.lifttracker.** {
    *** Companion;
}
-keepclasseswithmembers class com.tke.lifttracker.** {
    kotlinx.serialization.KSerializer serializer(...);
}

# Apache POI / XMLBeans emit many reflective lookups; keep them.
-dontwarn org.apache.poi.**
-dontwarn org.apache.xmlbeans.**
-dontwarn org.openxmlformats.**
-dontwarn org.etsi.uri.**
-dontwarn org.w3.x2000.**
-dontwarn schemasMicrosoftComOfficeOffice.**
-dontwarn schemasMicrosoftComOfficeExcel.**
-dontwarn schemasMicrosoftComVml.**
-keep class org.apache.poi.** { *; }
-keep class org.openxmlformats.** { *; }
-keep class schemaorg_apache_xmlbeans.** { *; }

# Apache POI transitively references optional compile-time-only libs that
# aren't on the Android classpath (OSGi, FindBugs, bnd, AWT, log4j extras).
# They're never exercised at runtime for our .xlsx use case.
-dontwarn aQute.bnd.annotation.**
-dontwarn edu.umd.cs.findbugs.annotations.**
-dontwarn java.awt.**
-dontwarn org.osgi.framework.**
-dontwarn org.apache.logging.log4j.**
-dontwarn com.graphbuilder.**

# Room
-keep class androidx.room.** { *; }
-keep @androidx.room.Entity class * { *; }
-keep @androidx.room.Dao class * { *; }
