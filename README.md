<a id="capgocapacitor-pedometer"></a>

# Capacitor Pedometer Plugin

Count steps in your Capacitor app with the device motion sensors: live step updates and history queries for fitness, health and challenge apps. `@capgo/capacitor-pedometer` is a Capacitor plugin for iOS and Android, usable in Ionic and plain Capacitor apps.

<a href="https://capgo.app/?ref=plugin_pedometer"><img src="https://capgo.app/readme-banner.svg?repo=Cap-go/capacitor-pedometer" alt="Capgo - Build Capacitor apps with AI, ship updates instantly" /></a>

<div align="center">
  <p><b>Capgo</b>: push fixes to your Capacitor users in minutes, build signed iOS and Android apps without a Mac, and roll back in one click.</p>
  <h2><a href="https://capgo.app/register/?ref=plugin_pedometer">➡️ Get started for free</a></h2>
  <p>14-day free trial</p>
</div>

> 🤖 **Building with an AI coding agent?** Install [Capgo skills](https://capgo.app/skills/?ref=plugin_pedometer) so Claude Code, Codex, Cursor, Copilot, or Gemini CLI know how to install and use `@capgo/capacitor-pedometer` in your Capacitor app: `npx skills add Cap-go/capgo-skills`. Then ask your agent: *"Add @capgo/capacitor-pedometer to my Capacitor app and wire it up."* [Agent setup guides](https://capgo.app/agents/?ref=plugin_pedometer) · [Hosted MCP](https://capgo.app/docs/ai/mcp/?ref=plugin_pedometer)

<p align="center">
  <img src="https://raw.githubusercontent.com/Cap-go/capacitor-pedometer/main/assets/github-social-preview.png" alt="Capacitor and Ionic pedometer plugin for live step counting on iOS and Android" width="300" />
</p>

## Built and maintained with AI

We build, improve and fix our plugins with heavy use of AI, so issues usually get fixed in under a day and pull requests get feedback the same day. A human still reviews, tests and merges 50+ pull requests daily.

- Most plugin issues get a fix pull request the same day, often within a couple of hours, and are usually resolved in one to two days.
- Every pull request goes through our AI review system, usually within minutes.
- Our AI pre-checks tests, code review, conventions and security, then a human reviews, tests and merges.
- A human, Martin, reviews, tests and merges 50+ pull requests every day.
- In the last 90 days, 95% of plugin issues were resolved.

[Learn more about how we build with AI](https://capgo.app/docs/plugins/ai-engineering/)

## Key features

- **Capacitor step counter**: Call `startMeasurementUpdates()` to receive live step counts on iOS and Android through the `measurement` event. Call `stopMeasurementUpdates()` to stop the stream.
- **Step history**: `getMeasurement({ start, end })` queries Core Motion on iOS or recorded steps on Android. On Android, call `startRecording()` in advance and keep recording active.
- **Rich data on iOS**: distance, pace, cadence and floors ascended or descended from Core Motion.
- **Availability**: `isAvailable()` tells you which metrics the device supports.
- **Permissions**: motion permission on iOS and `ACTIVITY_RECOGNITION` on Android.
- **Platforms**: iOS and Android. Android counts steps with the step sensor. Not available on web.

<a id="compatibility"></a>

## Capacitor version compatibility

| Plugin version | Capacitor compatibility | Maintained |
| -------------- | ----------------------- | ---------- |
| v9.\*.\* | v9.\*.\* | ✅ |
| v8.\*.\* | v8.\*.\* | On demand |
| v7.\*.\*       | v7.\*.\*                | On demand   |
| v6.\*.\*       | v6.\*.\*                | ❌          |
| v5.\*.\*       | v5.\*.\*                | ❌          |

> **Note:** The major version of this plugin follows the major version of Capacitor. Use the version that matches your Capacitor installation (e.g., plugin v9 for Capacitor 9). Only the latest major version is actively maintained.

## Migrating from v8 to v9

v9 of `@capgo/capacitor-pedometer` targets Capacitor 9. Update Capacitor and this plugin together, then sync the native projects:

```bash
npm install @capacitor/core@^9.0.0 @capacitor/cli@^9.0.0 @capacitor/ios@^9.0.0 @capacitor/android@^9.0.0 @capgo/capacitor-pedometer@^9.0.0
npx cap sync
```

Capacitor 9 needs Node.js 24+, iOS 16+ (Xcode 27) and Android minSdk 26 / compileSdk 37. Follow the official [Capacitor 9 update guide](https://capacitorjs.com/docs/updating/9-0) for the app side changes.

No plugin API was removed: the JavaScript API of v9 is the same as v8.

<a id="install"></a>

## Install the Capacitor Pedometer plugin

You can use our AI-Assisted Setup to install the plugin. Add the Capgo skills to your AI tool using the following command:

```bash
npx skills add https://github.com/cap-go/capacitor-skills --skill capacitor-plugins
```

Then use the following prompt:

```text
Use the `capacitor-plugins` skill from `cap-go/capacitor-skills` to install the `@capgo/capacitor-pedometer` plugin in my project.
```

If you prefer Manual Setup, install the plugin by running the following commands and follow the platform-specific instructions below:

```bash
npm install @capgo/capacitor-pedometer
npx cap sync
```

## Configuration

### iOS

Add the following to your `Info.plist`:

```xml
<key>NSMotionUsageDescription</key>
<string>We need access to your motion data to track steps and activity</string>
```

### Android

The plugin will automatically add the `ACTIVITY_RECOGNITION` permission to your `AndroidManifest.xml`.

For Android 10 (API 29) and above, you need to request the `ACTIVITY_RECOGNITION` permission at runtime.

#### Enable Android step history

After the user opts in, start recording on Android:

```typescript
import { CapacitorPedometer } from '@capgo/capacitor-pedometer';

const { activityRecognition } = await CapacitorPedometer.requestPermissions();
if (activityRecognition === 'granted') {
  await CapacitorPedometer.startRecording();
}
```

The [Recording API on mobile](https://developer.android.com/health-and-fitness/recording-api) stores up to 10 days of steps on the device. It cannot backfill steps from before subscription. A query spanning that boundary can return a partial total. While recording is active, a query with no recorded steps returns zero.

If recording is not active, `getMeasurement({ start, end })` rejects instead of returning zero. This happens before the first `startRecording()` and after `stopRecording()`. The error says that step recording is not active and includes the Google Play services status code:

```text
Step recording is not active. Call startRecording() first. 5011: No current subscription found for data type: com.google.step_count.delta
```

Thanks to [caglarenes](https://github.com/caglarenes) for finding this behavior on a device.

Recording persists across app restarts. If the user revokes `ACTIVITY_RECOGNITION`, Google Play services removes the subscription. Restoring permission alone does not resume recording. Call `startRecording()` again after the user grants permission and opts back in.

Save any history you need before calling `stopRecording()`. Unsubscribing makes prior data inaccessible, even if you subscribe again.

Call `stopRecording()` before downgrading to a plugin version without step recording. Otherwise, Google Play services may keep the subscription active after your app loses the ability to stop it.

Recording and range queries require Google Play services version 241500000 or later and reject if unavailable. The `isAvailable().stepCounting` flag describes the live sensor only. Calling `getMeasurement()` without both timestamps reads the live Android session without Google Play services. A timestamp passed on its own is ignored.

Android history is recorded in intervals. If a recorded interval crosses the start or end of the query, its steps are counted in proportion to the overlap, so totals for short ranges are estimates.

<!-- capgo-related-plugins:start -->
## Related Capgo Plugins

### Need more features? Full-suite Capgo plugins

This plugin is a focused, lightweight package. If you need a broader native feature set in one plugin:

- [`@capgo/capacitor-health`](https://github.com/Cap-go/capacitor-health) ([docs](https://capgo.app/docs/plugins/health/)) - Need more than Reading step count, distance walked, and floors climbed? `@capgo/capacitor-health` includes this plus 20+ HealthKit & Health Connect data types (heart rate, sleep, workouts, calories, vitals), historical aggregations, and writing samples back to health stores.
<!-- capgo-related-plugins:end -->

## Usage

### Start live updates

```typescript
import { CapacitorPedometer } from '@capgo/capacitor-pedometer';

async function startCounting() {
  const available = await CapacitorPedometer.isAvailable();
  if (!available.stepCounting) return;

  let permission = await CapacitorPedometer.checkPermissions();
  if (permission.activityRecognition !== 'granted') {
    permission = await CapacitorPedometer.requestPermissions();
  }
  if (permission.activityRecognition !== 'granted') return;

  const listener = await CapacitorPedometer.addListener('measurement', (data) => {
    console.log('Steps:', data.numberOfSteps);
    if (available.distance && data.distance != null) {
      console.log('Distance (m):', data.distance);
    }
  });

  try {
    await CapacitorPedometer.startMeasurementUpdates();
    return listener;
  } catch (error) {
    await listener.remove();
    throw error;
  }
}

const listener = await startCounting();
```

### Stop live updates

Run this later, when the user stops tracking or leaves the screen. This removes only the listener created above and leaves Android history recording active.

```typescript
if (listener) {
  try {
    await CapacitorPedometer.stopMeasurementUpdates();
  } finally {
    await listener.remove();
  }
}
```

### Query step history

After permission is granted, pass both timestamps in milliseconds since the Unix epoch. On Android, [enable step recording](#enable-android-step-history) before the period you want to measure and keep it active through the query. Starting live updates alone does not record history.

```typescript
const end = Date.now();
const start = end - 24 * 60 * 60 * 1000;
const measurement = await CapacitorPedometer.getMeasurement({ start, end });
console.log('Steps recorded in the last 24 hours:', measurement.numberOfSteps);
```

<a id="api"></a>

## Capacitor Pedometer plugin API

<docgen-index>

* [`getMeasurement(...)`](#getmeasurement)
* [`startRecording()`](#startrecording)
* [`stopRecording()`](#stoprecording)
* [`isAvailable()`](#isavailable)
* [`startMeasurementUpdates()`](#startmeasurementupdates)
* [`stopMeasurementUpdates()`](#stopmeasurementupdates)
* [`checkPermissions()`](#checkpermissions)
* [`requestPermissions()`](#requestpermissions)
* [`addListener('measurement', ...)`](#addlistenermeasurement-)
* [`removeAllListeners()`](#removealllisteners)
* [`getPluginVersion()`](#getpluginversion)
* [Interfaces](#interfaces)
* [Type Aliases](#type-aliases)

</docgen-index>

<docgen-api>
<!--Update the source file JSDoc comments and rerun docgen to update the docs below-->

### getMeasurement(...)

```typescript
getMeasurement(options?: GetMeasurementOptions | undefined) => Promise<Measurement>
```

Query recorded steps with both timestamps. On **iOS**, both are required.
On **Android**, call startRecording() first to collect history with Google Play services.
Omit either timestamp on Android to read the current live sensor session without Google Play services.
A timestamp passed on its own is ignored.

On Android, a query with both timestamps rejects if step recording is not active. The error says so
and includes the Google Play services status code (5011). While recording is active, a query with no
recorded steps returns zero.

Android history is recorded in intervals. If a recorded interval crosses the start or end of the query,
its steps are counted in proportion to the overlap, so totals for short ranges are estimates.

| Param         | Type                                                                    |
| ------------- | ----------------------------------------------------------------------- |
| **`options`** | <code><a href="#getmeasurementoptions">GetMeasurementOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#measurement">Measurement</a>&gt;</code>

**Since:** 0.0.1

--------------------


### startRecording()

```typescript
startRecording() => Promise<void>
```

Opt in to background step recording on **Android** after granting activity recognition.
Requires Google Play services version 241500000 or later. Recording persists across restarts.
Revoking activity recognition removes the subscription. After permission is restored,
call startRecording() again to resume recording with the user's consent.
Up to 10 days of history are available, starting when recording begins.

--------------------


### stopRecording()

```typescript
stopRecording() => Promise<void>
```

Unsubscribe from background step recording on **Android**.
Read and save any needed history before stopping. Unsubscribing makes past steps
inaccessible, and subscribing again only provides data from the new subscription.
This is independent of live measurement updates.

Call `stopRecording()` before downgrading to a plugin version without step recording.
Otherwise, Google Play services may keep the subscription active after your app
loses the ability to stop it.

--------------------


### isAvailable()

```typescript
isAvailable() => Promise<IsAvailableResult>
```

Check which pedometer features are available on this device.

**Returns:** <code>Promise&lt;<a href="#isavailableresult">IsAvailableResult</a>&gt;</code>

**Since:** 0.0.1

--------------------


### startMeasurementUpdates()

```typescript
startMeasurementUpdates() => Promise<void>
```

Start receiving real-time pedometer measurement updates.

On **Android** and **iOS**, the `measurement` event is only fired after calling `startMeasurementUpdates()`.

**Since:** 0.0.1

--------------------


### stopMeasurementUpdates()

```typescript
stopMeasurementUpdates() => Promise<void>
```

Stop receiving real-time pedometer measurement updates.

**Since:** 0.0.1

--------------------


### checkPermissions()

```typescript
checkPermissions() => Promise<PermissionStatus>
```

Check permission to access pedometer data.

On **Android**, this checks the `ACTIVITY_RECOGNITION` permission.
On **iOS**, this checks the motion usage permission.

**Returns:** <code>Promise&lt;<a href="#permissionstatus">PermissionStatus</a>&gt;</code>

**Since:** 0.0.1

--------------------


### requestPermissions()

```typescript
requestPermissions() => Promise<PermissionStatus>
```

Request permission to access pedometer data.

On **Android**, this requests the `ACTIVITY_RECOGNITION` permission.
On **iOS**, this requests motion usage permission.

**Returns:** <code>Promise&lt;<a href="#permissionstatus">PermissionStatus</a>&gt;</code>

**Since:** 0.0.1

--------------------


### addListener('measurement', ...)

```typescript
addListener(eventName: 'measurement', listenerFunc: (event: MeasurementEvent) => void) => Promise<PluginListenerHandle>
```

Called when a new pedometer measurement is received.

| Param              | Type                                                                    |
| ------------------ | ----------------------------------------------------------------------- |
| **`eventName`**    | <code>'measurement'</code>                                              |
| **`listenerFunc`** | <code>(event: <a href="#measurement">Measurement</a>) =&gt; void</code> |

**Returns:** <code>Promise&lt;<a href="#pluginlistenerhandle">PluginListenerHandle</a>&gt;</code>

**Since:** 0.0.1

--------------------


### removeAllListeners()

```typescript
removeAllListeners() => Promise<void>
```

Remove all listeners for this plugin.

**Since:** 0.0.1

--------------------


### getPluginVersion()

```typescript
getPluginVersion() => Promise<{ version: string; }>
```

Get the native Capacitor plugin version.

**Returns:** <code>Promise&lt;{ version: string; }&gt;</code>

**Since:** 1.0.0

--------------------


### Interfaces


#### Measurement

| Prop                    | Type                | Description                                                                         | Since |
| ----------------------- | ------------------- | ----------------------------------------------------------------------------------- | ----- |
| **`numberOfSteps`**     | <code>number</code> | The number of steps taken by the user.                                              | 0.0.1 |
| **`distance`**          | <code>number</code> | The estimated distance (in meters) traveled by the user. Only available on **iOS**. | 0.0.1 |
| **`floorsAscended`**    | <code>number</code> | The approximate number of floors ascended. Only available on **iOS**.               | 0.0.1 |
| **`floorsDescended`**   | <code>number</code> | The approximate number of floors descended. Only available on **iOS**.              | 0.0.1 |
| **`currentPace`**       | <code>number</code> | The current pace (in seconds per meter). Only available on **iOS**.                 | 0.0.1 |
| **`currentCadence`**    | <code>number</code> | The current cadence (steps per second). Only available on **iOS**.                  | 0.0.1 |
| **`averageActivePace`** | <code>number</code> | The average active pace (in seconds per meter). Only available on **iOS**.          | 0.0.1 |
| **`startDate`**         | <code>number</code> | The start time of this measurement (milliseconds since epoch).                      | 0.0.1 |
| **`endDate`**           | <code>number</code> | The end time of this measurement (milliseconds since epoch).                        | 0.0.1 |


#### GetMeasurementOptions

| Prop        | Type                | Description                                                                                                                                                                                              | Since |
| ----------- | ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ----- |
| **`start`** | <code>number</code> | The start time for the measurement query (milliseconds since epoch). Required on **iOS** and for **Android** history. On Android supply both timestamps as positive safe integers with start before end. | 0.0.1 |
| **`end`**   | <code>number</code> | The end time for the measurement query (milliseconds since epoch). Required on **iOS** and for **Android** history. On Android supply both timestamps as positive safe integers with start before end.   | 0.0.1 |


#### IsAvailableResult

| Prop                | Type                 | Description                                                                                               | Since |
| ------------------- | -------------------- | --------------------------------------------------------------------------------------------------------- | ----- |
| **`stepCounting`**  | <code>boolean</code> | Whether step counting is available.                                                                       | 0.0.1 |
| **`distance`**      | <code>boolean</code> | Whether distance measurement is available. Only `true` on **iOS** devices that support distance tracking. | 0.0.1 |
| **`pace`**          | <code>boolean</code> | Whether pace measurement is available. Only `true` on **iOS** devices that support pace tracking.         | 0.0.1 |
| **`cadence`**       | <code>boolean</code> | Whether cadence measurement is available. Only `true` on **iOS** devices that support cadence tracking.   | 0.0.1 |
| **`floorCounting`** | <code>boolean</code> | Whether floor counting is available. Only `true` on **iOS** devices that support floor tracking.          | 0.0.1 |


#### PermissionStatus

| Prop                      | Type                                                                      | Description                                                                                                                                                | Since |
| ------------------------- | ------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------- | ----- |
| **`activityRecognition`** | <code>'prompt' \| 'prompt-with-rationale' \| 'granted' \| 'denied'</code> | Permission state for activity recognition. On **Android**, this is the `ACTIVITY_RECOGNITION` permission. On **iOS**, this is the motion usage permission. | 0.0.1 |


#### PluginListenerHandle

| Prop         | Type                                      |
| ------------ | ----------------------------------------- |
| **`remove`** | <code>() =&gt; Promise&lt;void&gt;</code> |


### Type Aliases


#### MeasurementEvent

<code><a href="#measurement">Measurement</a></code>

</docgen-api>

## Documentation

Read the full [Capacitor Pedometer plugin documentation](https://capgo.app/docs/plugins/pedometer/) on the Capgo docs.

## Platform Support

| Feature | Android | iOS |
|---------|---------|-----|
| Step Counting | ✅ | ✅ |
| Distance | ❌ | ✅ |
| Pace | ❌ | ✅ |
| Cadence | ❌ | ✅ |
| Floor Counting | ❌ | ✅ |
| Historical Queries | ✅ with recording | ✅ |

## Notes

- On **Android**, only step counting is available. Live updates use the `TYPE_STEP_COUNTER` sensor.
- On **iOS**, all features are available on supported devices using `CMPedometer`.
- Historical data queries require explicit `start` and `end` timestamps on both platforms.
- Android's step counter gives cumulative steps since last device reboot; the plugin tracks the delta.
- Live updates pause in the background. Stopping live updates leaves Android background recording active.

## License

MIT
