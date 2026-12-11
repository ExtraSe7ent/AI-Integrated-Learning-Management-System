import type { CapacitorConfig } from "@capacitor/cli";

const config: CapacitorConfig = {
  appId: "vn.edu.vju.learning",
  appName: "VJU Learning",
  webDir: "dist",
  backgroundColor: "#f6f1ea",
  server: { androidScheme: "http" },
  android: { allowMixedContent: true },
  plugins: {
    SplashScreen: { launchShowDuration: 800, backgroundColor: "#a4262c", showSpinner: false },
    StatusBar: { style: "DARK", backgroundColor: "#a4262c", overlaysWebView: false },
  },
};

export default config;
