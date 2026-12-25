package android.os;

// The Android JVM stub throws, which prevents Google Play services tasks from loading.
public final class Looper {

    private static final Looper MAIN = new Looper();

    public static Looper getMainLooper() {
        return MAIN;
    }
}
