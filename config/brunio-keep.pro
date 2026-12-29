# Keep wire-format and persisted JSON models stable across app upgrades.
-keep class com.miflix.native2.model.** { *; }
-keep class com.miflix.native2.data.HomeCatalogCacheRP290$Snapshot { *; }
-keepattributes Signature,*Annotation*,InnerClasses,EnclosingMethod
# Cast framework obtains this implementation by manifest class name.
-keep class com.miflix.native2.ui.CastOptionsRP267 { *; }
# Android components reached through XML and dependency consumer rules are kept by AGP.
# Do not disable optimization or suppress whole-package missing-class warnings.
