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
import com.google.android.gms.common.api.ApiException;
import com.google.android.gms.common.api.Status;
import com.google.android.gms.fitness.FitnessLocal;
import com.google.android.gms.fitness.LocalRecordingClient;
import com.google.android.gms.fitness.data.LocalDataPoint;
import com.google.android.gms.fitness.data.LocalDataSet;
import com.google.android.gms.fitness.data.LocalField;
import com.google.android.gms.fitness.data.LocalValue;
import com.google.android.gms.fitness.result.LocalDataReadResponse;
import com.google.android.gms.tasks.Continuation;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import java.util.List;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.TimeUnit;
import org.json.JSONObject;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

public class GetMeasurementTest {

    private static final long MINUTE = 60_000L;
    private static final long NOON = 1_700_000_000_000L;
    private static final Status NO_SUBSCRIPTION = new Status(
        5011,
        "No current subscription found for data type: com.google.step_count.delta"
    );
    private static final String NOT_RECORDING =
        "Step recording is not active. Call startRecording() first. " +
        "5011: No current subscription found for data type: com.google.step_count.delta";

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
    public void resolvesZeroWhenRecordingHasNoSteps() throws Exception {
        assertEquals(0, readSteps(0, 5));
    }

    @Test
    public void rejectsWhenRecordingIsNotActive() {
        assertStatusRejected(NO_SUBSCRIPTION, NOT_RECORDING);
    }

    @Test
    public void rejectsWhenReadFailsBecauseRecordingIsNotActive() {
        var error = new ApiException(NO_SUBSCRIPTION);
        queryHistory(0, 5, Tasks.forException(error));
        assertOnlyRejected(NOT_RECORDING, error);
    }

    @Test
    public void rejectsWhenResponseHasAnotherErrorStatus() {
        assertStatusRejected(new Status(5008, "Try again"), "Failed to read step history: 5008: Try again");
    }

    /** Runs a read task that succeeds with an error status in its response, as Google Play services does on devices. */
    private void assertStatusRejected(Status status, String message) {
        var response = mock(LocalDataReadResponse.class);
        when(response.getStatus()).thenReturn(status);
        queryHistory(0, 5, Tasks.forResult(response));

        ArgumentCaptor<Exception> error = ArgumentCaptor.captor();
        verify(call).reject(eq(message), error.capture());
        assertSame(status, ((ApiException) error.getValue()).getStatus());
        assertOnlyRejected(message, error.getValue());
        verify(response, never()).getDataSets();
    }

    @Test
    public void rejectsWhenHistoryReadFails() {
        var error = new Exception("Read failed");
        queryHistory(0, 5, Tasks.forException(error));
        assertOnlyRejected("Failed to read step history: Read failed", error);
    }

    @Test
    public void rejectsWhenHistoryReadIsCancelled() {
        queryHistory(0, 5, Tasks.forCanceled());
        verify(call).reject("Step history request cancelled.");
        verify(call, atLeastOnce()).getData();
        verifyNoMoreInteractions(call);
    }

    @Test
    public void rejectsOnceWhenSummingStepsThrows() {
        var error = new IllegalStateException("Broken response");
        var response = mock(LocalDataReadResponse.class);
        when(response.getStatus()).thenReturn(Status.RESULT_SUCCESS);
        when(response.getDataSets()).thenThrow(error);
        queryHistory(0, 5, Tasks.forResult(response));
        verify(response).getDataSets();
        assertOnlyRejected("Failed to read step history: Broken response", error);
    }

    private void assertOnlyRejected(String message, Exception error) {
        verify(call).reject(message, error);
        verify(call, atLeastOnce()).getData();
        verifyNoMoreInteractions(call);
    }

    /** Runs a successful history query, checks the resolved range and returns the resolved total. Times are minutes past noon. */
    private long readSteps(long start, long end, LocalDataPoint... points) throws Exception {
        var dataSet = mock(LocalDataSet.class);
        when(dataSet.getDataPoints()).thenReturn(List.of(points));
        var response = mock(LocalDataReadResponse.class);
        when(response.getStatus()).thenReturn(Status.RESULT_SUCCESS);
        when(response.getDataSets()).thenReturn(List.of(dataSet));
        queryHistory(start, end, Tasks.forResult(response));

        ArgumentCaptor<JSObject> result = ArgumentCaptor.captor();
        verify(call).resolve(result.capture());
        verify(call, never()).reject(any());
        verify(call, never()).reject(any(), any(Exception.class));
        assertEquals(NOON + start * MINUTE, result.getValue().getLong("startDate"));
        assertEquals(NOON + end * MINUTE, result.getValue().getLong("endDate"));
        return result.getValue().getLong("numberOfSteps");
    }

    /** Runs a history query on a real source task. Only the executor is replaced, so the real chain finishes before this returns. */
    @SuppressWarnings("unchecked")
    private void queryHistory(long start, long end, Task<LocalDataReadResponse> source) {
        when(options.opt("start")).thenReturn(NOON + start * MINUTE);
        when(options.opt("end")).thenReturn(NOON + end * MINUTE);

        Task<LocalDataReadResponse> read = mock(Task.class);
        when(read.continueWith(eq(ForkJoinPool.commonPool()), any())).thenAnswer((chain) ->
            source.continueWith(Runnable::run, chain.<Continuation<LocalDataReadResponse, Object>>getArgument(1))
        );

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
