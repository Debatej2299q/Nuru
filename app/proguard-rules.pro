# Nuru ProGuard rules (release hardening begins in Milestone 8).

# Keep JNI entry points on the native bridge.
-keep class com.nuru.app.nativebridge.NativeBridge { *; }
