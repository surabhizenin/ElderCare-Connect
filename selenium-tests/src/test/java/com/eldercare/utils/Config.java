package com.eldercare.utils;

/** Reads run-time settings passed with -D on the Maven command line. */
public final class Config {
    private Config() {}

    /** Where the app is running, e.g. http://localhost:5000 or http://192.168.56.10:5000 */
    public static String baseUrl() {
        String url = System.getProperty("baseUrl", "http://localhost:5000");
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    public static String apiUrl() {
        return baseUrl() + "/api";
    }

    /** -Dheadless=true runs Chrome without a window (useful in the pipeline script). */
    public static boolean headless() {
        return Boolean.parseBoolean(System.getProperty("headless", "false"));
    }

    public static int timeoutSeconds() {
        return Integer.parseInt(System.getProperty("timeout", "10"));
    }

    /** Slows each test step down slightly so the faculty can watch the browser (-DdemoDelayMs=800). */
    public static long demoDelayMs() {
        return Long.parseLong(System.getProperty("demoDelayMs", "0"));
    }
}
