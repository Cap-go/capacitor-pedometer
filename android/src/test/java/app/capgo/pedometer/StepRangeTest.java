package app.capgo.pedometer;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import com.getcapacitor.JSObject;
import com.getcapacitor.PluginCall;
import com.google.android.gms.fitness.data.LocalDataPoint;
import com.google.android.gms.fitness.data.LocalDataSet;
import com.google.android.gms.fitness.data.LocalDataType;
import com.google.android.gms.fitness.data.LocalField;
import com.google.android.gms.fitness.data.LocalValue;
import com.google.android.gms.fitness.result.LocalDataReadResponse;
import java.util.List;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

public class StepRangeTest {

    @Test
    public void missingBoundUsesLiveCounter() {
        assertNull(StepRange.parse(null, null));
        assertNull(StepRange.parse(1, null));
        assertNull(StepRange.parse(null, 1));
    }

    @Test
    public void emptyOptionsStillUseSensorAvailability() {
        var call = mock(PluginCall.class);
        var options = mock(JSObject.class);
        when(call.getData()).thenReturn(options);
        new CapacitorPedometerPlugin().getMeasurement(call);
        verify(call).reject("Step counter sensor not available on this device.");
    }

    @Test
    public void rejectsInvalidTimestamps() {
        for (Object invalid : new Object[] { "2", true, 0, -1, 1.5, Double.NaN, Double.POSITIVE_INFINITY, Long.MAX_VALUE }) {
            assertThrows(IllegalArgumentException.class, () -> StepRange.parse(invalid, 3));
            assertThrows(IllegalArgumentException.class, () -> StepRange.parse(1, invalid));
        }
        assertThrows(IllegalArgumentException.class, () -> StepRange.parse(2, 2));
        assertThrows(IllegalArgumentException.class, () -> StepRange.parse(3, 2));
    }

    @Test
    public void requestsOnlyStepDeltasWithMillisecondPrecision() {
        var request = StepRange.parse(1700000000123L, 1700000010456.0).request();
        assertEquals(1700000000123L, request.getStartTime(TimeUnit.MILLISECONDS));
        assertEquals(1700000010456L, request.getEndTime(TimeUnit.MILLISECONDS));
        assertEquals(List.of(LocalDataType.TYPE_STEP_COUNT_DELTA), request.getDataTypes());
    }

    @Test
    public void sumsEveryPointAcrossDataSets() {
        var response = mock(LocalDataReadResponse.class);
        var range = StepRange.parse(1, 5);
        assertEquals(0, CapacitorPedometerPlugin.sumSteps(response, range));
        var first = mock(LocalDataSet.class);
        var second = mock(LocalDataSet.class);
        var points = List.of(point(12), point(3));
        var more = List.of(point(Integer.MAX_VALUE));
        when(first.getDataPoints()).thenReturn(points);
        when(second.getDataPoints()).thenReturn(more);
        when(response.getDataSets()).thenReturn(List.of(first, second));
        assertEquals(2147483662L, CapacitorPedometerPlugin.sumSteps(response, range));
    }

    private LocalDataPoint point(int count) {
        var point = mock(LocalDataPoint.class);
        var value = mock(LocalValue.class);
        when(value.asInt()).thenReturn(count);
        when(point.getStartTime(TimeUnit.MILLISECONDS)).thenReturn(2L);
        when(point.getEndTime(TimeUnit.MILLISECONDS)).thenReturn(4L);
        when(point.getValue(LocalField.FIELD_STEPS)).thenReturn(value);
        return point;
    }
}
