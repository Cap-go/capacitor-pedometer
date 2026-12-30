package android.os;

// The Android JVM stub throws. Run posted work immediately so task listeners are delivered on the test thread.
public class Handler {

    public Handler(Looper looper) {}

    public final boolean post(Runnable work) {
        work.run();
        return true;
    }
}
