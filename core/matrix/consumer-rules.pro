# Matrix Rust SDK UniFFI JNA bindings & Android rustls-platform-verifier JNI bridge
-keep class com.sun.jna.** { *; }
-keep class * implements com.sun.jna.** { *; }
-keep class uniffi.** { *; }
-keep class org.matrix.rustcomponents.** { *; }
-keep,includedescriptorclasses class org.matrix.rustsdk.** { *; }
-keep,includedescriptorclasses class org.rustls.platformverifier.** { *; }
