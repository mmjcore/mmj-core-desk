// Reference hardened Capacitor configuration (for optional web/Capacitor builds).
// Pin @capacitor/core and @capacitor/android to the latest patched 6.x/7.x release
// to mitigate origin-validation issues (CVE-2026-103922).
// Note: This project builds directly as a native Kotlin/Compose Android APK.

const config = {
  appId: "com.mmjcore.desk27",
  appName: "MMJ Core Desk 27",
  webDir: "dist",
  // Production hardened: NO hardcoded dev server.url and NO cleartext: true.
  server: {
    androidScheme: "https",
    cleartext: false,
    allowNavigation: [],
  },
  android: {
    allowMixedContent: false,
    webContentsDebuggingEnabled: false,
  },
};

export default config;
