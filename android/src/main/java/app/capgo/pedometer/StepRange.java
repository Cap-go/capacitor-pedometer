package app.capgo.pedometer;

import com.google.android.gms.fitness.data.LocalDataType;
import com.google.android.gms.fitness.request.LocalDataReadRequest;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;

final class StepRange {

    final long start;
    final long end;

    private StepRange(long start, long end) {
        this.start = start;
        this.end = end;
    }

    /** Returns null for a live read. A lone timestamp is ignored, as it was before history queries existed. */
    static StepRange parse(Object start, Object end) {
        if (isMissing(start) || isMissing(end)) {
            return null;
        }
        long from = timestamp(start);
        long to = timestamp(end);
        if (from >= to) {
            throw new IllegalArgumentException("start must be earlier than end.");
        }
        return new StepRange(from, to);
    }

    private static boolean isMissing(Object value) {
        return value == null || value == JSONObject.NULL;
    }

    private static long timestamp(Object value) {
        if (value instanceof Number number) {
            double millis = number.doubleValue();
            if (millis > 0 && millis <= 9007199254740991L && millis == Math.rint(millis)) {
                return number.longValue();
            }
        }
        throw new IllegalArgumentException("Provide both start and end as positive safe integer timestamps in milliseconds.");
    }

    LocalDataReadRequest request() {
        return new LocalDataReadRequest.Builder()
            .read(LocalDataType.TYPE_STEP_COUNT_DELTA)
            .setTimeRange(start, end, TimeUnit.MILLISECONDS)
            .build();
    }

    /**
     * Play services does not document whether it trims deltas that cross the range. Count such a delta in
     * proportion to its overlap, assuming an even pace. Deltas inside the range always count in full.
     * The share can be fractional, so round only the total.
     */
    double stepsInside(long from, long to, int steps) {
        // A point without a start time or duration has no interval to divide.
        if (from <= 0 || from >= to || (from >= start && to <= end)) {
            return steps;
        }
        long overlap = Math.max(0, Math.min(to, end) - Math.max(from, start));
        return ((double) steps * overlap) / (to - from);
    }
}
