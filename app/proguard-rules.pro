# Rogue Checkers — Standalone Offline R8 / ProGuard Keep Rules

# Preserve line numbers and source file info for clean crash stack traces
-keepattributes SourceFile,LineNumberTable
-keepattributes *Annotation*,Signature,InnerClasses,EnclosingMethod

# Keep explicitly @Keep-annotated classes and members
-keep @androidx.annotation.Keep class * { *; }

