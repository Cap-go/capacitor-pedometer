package app.capgo.pedometer;

import com.google.android.gms.fitness.data.LocalDataType;
import com.google.android.gms.fitness.request.LocalDataReadRequest;
import java.util.concurrent.TimeUnit;

final class StepRange {

    final long start;
    final long end;

    private StepRange(long start, long end) {
        this.start = start;
        this.end = end;
    }

    static StepRange parse(Object start, Object end) {
        if (start == null && end == null) {
            return null;
        }
        long from = timestamp(start);
        long to = timestamp(end);
        if (from >= to) {
            throw new IllegalArgumentException("start must be earlier than end.");
        }
        return new StepRange(from, to);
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
}
