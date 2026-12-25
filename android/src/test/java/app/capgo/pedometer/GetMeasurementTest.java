package app.capgo.pedometer;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorManager;
import com.getcapacitor.JSObject;
import com.getcapacitor.PermissionState;
import com.getcapacitor.PluginCall;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.fitness.FitnessLocal;
import com.google.android.gms.fitness.LocalRecordingClient;
import com.google.android.gms.fitness.data.LocalDataPoint;
import com.google.android.gms.fitness.data.LocalDataSet;
import com.google.android.gms.fitness.data.LocalField;
import com.google.android.gms.fitness.data.LocalValue;
import com.google.android.gms.fitness.result.LocalDataReadResponse;
import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.Task;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

public class GetMeasurementTest {

    private static final long MINUTE = 60_000L;
    private static final long NOON = 1_700_000_000_000L;

    private final CapacitorPedometerPlugin plugin = spy(new CapacitorPedometerPlugin());
    private final PluginCall call = mock(PluginCall.class);
    private final JSObject options = mock(JSObject.class);

    @Before
    public void grantActivityRecognition() {
        var context = mock(Context.class);
        var sensors = mock(SensorManager.class);
        when(context.getSystemService(Context.SENSOR_SERVICE)).thenReturn(sensors);
        when(sensors.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)).thenReturn(mock(Sensor.class));
        doReturn(context).when(plugin).getContext();
        doReturn(PermissionState.GRANTED).when(plugin).getPermissionState("activityRecognition");
        when(call.getData()).thenReturn(options);
        plugin.load();
    }

    @Test
    public void startAloneReadsLiveSession() {
        when(options.opt("start")).thenReturn(NOON);
        assertReadsLiveSession();
    }

    @Test
    public void endAloneReadsLiveSession() {
        when(options.opt("end")).thenReturn(NOON);
        assertReadsLiveSession();
    }

    private void assertReadsLiveSession() {
        try (var playServices = mockStatic(GoogleApiAvailability.class); var results = mockConstruction(JSObject.class)) {
            plugin.getMeasurement(call);

            verify(call, never()).reject(any());
            assertEquals(1, results.constructed().size());
            var result = results.constructed().get(0);
            verify(result).put("numberOfSteps", 0);
            verify(call).resolve(result);
            playServices.verifyNoInteractions();
        }
    }

    @Test
    public void countsWholeDeltasInsideRange() throws Exception {
        assertEquals(15, readSteps(0, 5, point(0, 2, 12), point(2, 5, 3)));
    }

    @Test
    public void countsOnlyOverlapOfDeltaSpanningRange() throws Exception {
        assertEquals(20, readSteps(2, 3, point(0, 5, 100)));
    }

    @Test
    public void countsOnlyOverlapAtEachEdge() throws Exception {
        assertEquals(40 + 7 + 80, readSteps(3, 9, point(0, 5, 100), point(5, 8, 7), point(8, 10, 160)));
    }

    @Test
    public void ignoresDeltasOutsideRange() throws Exception {
        assertEquals(7, readSteps(3, 6, point(0, 3, 100), point(4, 5, 7), point(6, 9, 100)));
    }

    @Test
    public void countsWholeDeltaWithoutUsableInterval() throws Exception {
        var noStart = point(0, 5, 4);
        when(noStart.getStartTime(TimeUnit.MILLISECONDS)).thenReturn(0L);
        assertEquals(9, readSteps(2, 6, noStart, point(4, 4, 5)));
    }

    /** Runs a history query and returns the total computed from the Play services response. Times are minutes past noon. */
    @SuppressWarnings("unchecked")
    private long readSteps(long start, long end, LocalDataPoint... points) throws Exception {
        when(options.opt("start")).thenReturn(NOON + start * MINUTE);
        when(options.opt("end")).thenReturn(NOON + end * MINUTE);

        var dataSet = mock(LocalDataSet.class);
        when(dataSet.getDataPoints()).thenReturn(List.of(points));
        var response = mock(LocalDataReadResponse.class);
        when(response.getDataSets()).thenReturn(List.of(dataSet));
        Task<LocalDataReadResponse> read = mock(Task.class);
        when(read.getResult()).thenReturn(response);
        Task<Object> total = mock(Task.class, RETURNS_SELF);
        ArgumentCaptor<Continuation<LocalDataReadResponse, Object>> sum = ArgumentCaptor.captor();
        when(read.continueWith(any(Executor.class), sum.capture())).thenReturn(total);

        var client = mock(LocalRecordingClient.class);
        when(client.readData(any())).thenReturn(read);
        var availability = mock(GoogleApiAvailability.class);
        when(availability.isGooglePlayServicesAvailable(any(), anyInt())).thenReturn(ConnectionResult.SUCCESS);
        try (var playServices = mockStatic(GoogleApiAvailability.class); var fitness = mockStatic(FitnessLocal.class)) {
            playServices.when(GoogleApiAvailability::getInstance).thenReturn(availability);
            fitness.when(() -> FitnessLocal.getLocalRecordingClient(any(Context.class))).thenReturn(client);
            plugin.getMeasurement(call);
        }
        return ((Number) sum.getValue().then(read)).longValue();
    }

    private static LocalDataPoint point(long start, long end, int steps) {
        var value = mock(LocalValue.class);
        when(value.asInt()).thenReturn(steps);
        var point = mock(LocalDataPoint.class);
        when(point.getStartTime(TimeUnit.MILLISECONDS)).thenReturn(NOON + start * MINUTE);
        when(point.getEndTime(TimeUnit.MILLISECONDS)).thenReturn(NOON + end * MINUTE);
        when(point.getValue(LocalField.FIELD_STEPS)).thenReturn(value);
        return point;
    }
}
