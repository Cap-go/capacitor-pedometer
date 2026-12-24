package app.capgo.pedometer;

import static org.mockito.Mockito.*;

import android.content.Context;
import com.getcapacitor.PermissionState;
import com.getcapacitor.PluginCall;
import com.google.android.gms.common.ConnectionResult;
import com.google.android.gms.common.GoogleApiAvailability;
import com.google.android.gms.fitness.FitnessLocal;
import com.google.android.gms.fitness.LocalRecordingClient;
import com.google.android.gms.fitness.data.LocalDataType;
import com.google.android.gms.tasks.Task;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Answers;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.MockitoJUnitRunner;

@RunWith(MockitoJUnitRunner.class)
public class RecordingPermissionTest {

    @Mock
    private MockedStatic<GoogleApiAvailability> playServices;

    @Mock
    private MockedStatic<FitnessLocal> fitness;

    @Mock(answer = Answers.RETURNS_SELF)
    private Task<Void> task;

    private final CapacitorPedometerPlugin plugin = spy(new CapacitorPedometerPlugin());
    private final PluginCall call = mock(PluginCall.class);
    private final LocalRecordingClient client = mock(LocalRecordingClient.class);

    @Before
    public void denyActivityRecognition() {
        var context = mock(Context.class);
        doReturn(context).when(plugin).getContext();
        doReturn(PermissionState.DENIED).when(plugin).getPermissionState("activityRecognition");

        var availability = mock(GoogleApiAvailability.class);
        playServices.when(GoogleApiAvailability::getInstance).thenReturn(availability);
        when(
            availability.isGooglePlayServicesAvailable(context, LocalRecordingClient.LOCAL_RECORDING_CLIENT_STEPS_MIN_VERSION_CODE)
        ).thenReturn(ConnectionResult.SUCCESS);
        fitness.when(() -> FitnessLocal.getLocalRecordingClient(context)).thenReturn(client);
    }

    @Test
    public void stopRecordingUnsubscribesWithoutPermission() {
        when(client.unsubscribe(LocalDataType.TYPE_STEP_COUNT_DELTA)).thenReturn(task);

        plugin.stopRecording(call);

        verify(client).unsubscribe(LocalDataType.TYPE_STEP_COUNT_DELTA);
        verify(call, never()).reject(anyString());
    }

    @Test
    public void startRecordingRejectsWithoutPermission() {
        plugin.startRecording(call);

        verify(plugin).getPermissionState("activityRecognition");
        verify(call).reject("Activity recognition permission not granted.");
        verifyNoInteractions(client);
    }
}
