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
import com.google.android.gms.tasks.OnCanceledListener;
import com.google.android.gms.tasks.OnFailureListener;
import com.google.android.gms.tasks.OnSuccessListener;
import com.google.android.gms.tasks.Task;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.Answers;
import org.mockito.ArgumentCaptor;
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

    private void stopWithoutPermission() {
        when(client.unsubscribe(LocalDataType.TYPE_STEP_COUNT_DELTA)).thenReturn(task);

        plugin.stopRecording(call);

        verify(client).unsubscribe(LocalDataType.TYPE_STEP_COUNT_DELTA);
        verifyNoInteractions(call);
    }

    @Test
    public void stopRecordingUnsubscribesWithoutPermission() {
        stopWithoutPermission();
        ArgumentCaptor<OnSuccessListener<Void>> success = ArgumentCaptor.captor();
        verify(task).addOnSuccessListener(success.capture());
        success.getValue().onSuccess(null);

        verify(call).resolve();
        verify(call, never()).reject(anyString());
        verifyNoMoreInteractions(call);
    }

    @Test
    public void stopRecordingRejectsOnFailure() {
        stopWithoutPermission();
        ArgumentCaptor<OnFailureListener> failure = ArgumentCaptor.captor();
        verify(task).addOnFailureListener(failure.capture());
        var error = new Exception("Unsubscribe failed");
        failure.getValue().onFailure(error);

        verify(call).reject("Failed to stop step recording: Unsubscribe failed", error);
        verifyNoMoreInteractions(call);
    }

    @Test
    public void stopRecordingRejectsOnCancellation() {
        stopWithoutPermission();
        ArgumentCaptor<OnCanceledListener> canceled = ArgumentCaptor.captor();
        verify(task).addOnCanceledListener(canceled.capture());
        canceled.getValue().onCanceled();

        verify(call).reject("Step recording request cancelled.");
        verifyNoMoreInteractions(call);
    }

    @Test
    public void startRecordingRejectsWithoutPermission() {
        plugin.startRecording(call);

        verify(plugin).getPermissionState("activityRecognition");
        verify(call).reject("Activity recognition permission not granted.");
        verifyNoInteractions(client);
    }
}
