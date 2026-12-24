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
    public void noBoundsUsesLiveCounter() {
        assertNull(StepRange.parse(null, null));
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
    public void rejectsPartialOrInvalidTimestamps() {
        for (Object invalid : new Object[] { null, "2", true, 0, -1, 1.5, Double.NaN, Double.POSITIVE_INFINITY, Long.MAX_VALUE }) {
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
        assertEquals(0, CapacitorPedometerPlugin.sumSteps(response));
        var first = mock(LocalDataSet.class);
        var second = mock(LocalDataSet.class);
        var points = List.of(point(12), point(3));
        var more = List.of(point(Integer.MAX_VALUE));
        when(first.getDataPoints()).thenReturn(points);
        when(second.getDataPoints()).thenReturn(more);
        when(response.getDataSets()).thenReturn(List.of(first, second));
        assertEquals(2147483662L, CapacitorPedometerPlugin.sumSteps(response));
    }

    private LocalDataPoint point(int count) {
        var point = mock(LocalDataPoint.class);
        var value = mock(LocalValue.class);
        when(value.asInt()).thenReturn(count);
        when(point.getValue(LocalField.FIELD_STEPS)).thenReturn(value);
        return point;
    }
}
