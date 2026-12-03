package fr.chrometv.raccourci;

final class GuardPolicy {
    static String target(String pkg) {
        if ("com.android.chrome".equals(pkg)) return "chrome";
        if ("com.android.tv.settings".equals(pkg) || "com.google.android.tv.settings".equals(pkg) || "com.android.settings".equals(pkg)) return "settings";
        return "";
    }
    static boolean transientWindow(String pkg) {
        return "com.android.systemui".equals(pkg) || "com.google.android.inputmethod.latin".equals(pkg)
            || "com.android.inputmethod.latin".equals(pkg) || "com.google.android.tv.inputmethod".equals(pkg);
    }
    static boolean requiresPin(String target, String authorized, boolean chrome, boolean settings, boolean hasPin) {
        return hasPin && !target.equals(authorized) && (("chrome".equals(target) && chrome) || ("settings".equals(target) && settings));
    }
}
