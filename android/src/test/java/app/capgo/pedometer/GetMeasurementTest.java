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
import com.google.android.gms.tasks.OnCanceledListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import java.util.List;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.json.JSONObject;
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

    @Test
    public void nullStartReadsLiveSession() {
        when(options.opt("start")).thenReturn(JSONObject.NULL);
        when(options.opt("end")).thenReturn(NOON);
        assertReadsLiveSession();
    }

    @Test
    public void nullEndReadsLiveSession() {
        when(options.opt("start")).thenReturn(NOON);
        when(options.opt("end")).thenReturn(JSONObject.NULL);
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
    public void roundsTotalOnceAcrossEdges() throws Exception {
        assertEquals(1, readSteps(1, 5, point(0, 2, 1), point(4, 6, 1)));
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

    @Test
    public void rejectsWhenHistoryReadFails() throws Exception {
        var error = new Exception("Read failed");
        queryHistory(0, 5, (total) ->
            when(total.addOnFailureListener(any())).thenAnswer((listener) -> {
                listener.<OnFailureListener>getArgument(0).onFailure(error);
                return total;
            })
        );

        verify(call).reject("Failed to read step history: Read failed", error);
        verify(call, never()).resolve(any());
    }

    @Test
    public void rejectsWhenHistoryReadIsCancelled() throws Exception {
        queryHistory(0, 5, (total) ->
            when(total.addOnCanceledListener(any())).thenAnswer((listener) -> {
                listener.<OnCanceledListener>getArgument(0).onCanceled();
                return total;
            })
        );

        verify(call).reject("Step history request cancelled.");
        verify(call, never()).resolve(any());
    }

    /** Runs a successful history query, checks the resolved range and returns the resolved total. Times are minutes past noon. */
    private long readSteps(long start, long end, LocalDataPoint... points) throws Exception {
        queryHistory(
            start,
            end,
            (total) ->
                when(total.addOnSuccessListener(any())).thenAnswer((listener) -> {
                    listener.<OnSuccessListener<Object>>getArgument(0).onSuccess(total.getResult());
                    return total;
                }),
            points
        );

        ArgumentCaptor<JSObject> result = ArgumentCaptor.captor();
        verify(call).resolve(result.capture());
        verify(call, never()).reject(any());
        verify(call, never()).reject(any(), any(Exception.class));
        assertEquals(NOON + start * MINUTE, result.getValue().getLong("startDate"));
        assertEquals(NOON + end * MINUTE, result.getValue().getLong("endDate"));
        return result.getValue().getLong("numberOfSteps");
    }

    /** Runs a history query whose summed task delivers the callback set up by outcome. */
    @SuppressWarnings("unchecked")
    private void queryHistory(long start, long end, Consumer<Task<Object>> outcome, LocalDataPoint... points) throws Exception {
        when(options.opt("start")).thenReturn(NOON + start * MINUTE);
        when(options.opt("end")).thenReturn(NOON + end * MINUTE);

        var dataSet = mock(LocalDataSet.class);
        when(dataSet.getDataPoints()).thenReturn(List.of(points));
        var response = mock(LocalDataReadResponse.class);
        when(response.getDataSets()).thenReturn(List.of(dataSet));
        Task<LocalDataReadResponse> read = mock(Task.class);
        when(read.getResult()).thenReturn(response);
        Task<Object> total = mock(Task.class, RETURNS_SELF);
        outcome.accept(total);
        when(read.continueWith(any(Executor.class), any())).thenAnswer((sum) -> {
            var steps = sum.<Continuation<LocalDataReadResponse, Object>>getArgument(1).then(read);
            doReturn(steps).when(total).getResult();
            return total;
        });

        var client = mock(LocalRecordingClient.class);
        when(client.readData(any())).thenReturn(read);
        var availability = mock(GoogleApiAvailability.class);
        when(availability.isGooglePlayServicesAvailable(any(), anyInt())).thenReturn(ConnectionResult.SUCCESS);
        try (var playServices = mockStatic(GoogleApiAvailability.class); var fitness = mockStatic(FitnessLocal.class)) {
            playServices.when(GoogleApiAvailability::getInstance).thenReturn(availability);
            fitness.when(() -> FitnessLocal.getLocalRecordingClient(any(Context.class))).thenReturn(client);
            plugin.getMeasurement(call);
        }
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
