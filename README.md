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

- **Capacitor step counter**: live step counts on iOS and Android via `startMeasurementUpdates()` and the `measurement` event; call `stopMeasurementUpdates()` to end streaming.
- **History on iOS**: `getMeasurement()` returns steps for a time range.
- **Rich data on iOS**: distance, pace, cadence and floors ascended or descended from Core Motion.
- **Availability**: `isAvailable()` tells you which metrics the device supports.
- **Permissions**: motion permission on iOS and `ACTIVITY_RECOGNITION` on Android.
- **Platforms**: iOS and Android. Android counts steps with the step sensor. Not available on web.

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

<!-- capgo-related-plugins:start -->
## Related Capgo Plugins

### Need more features? Full-suite Capgo plugins

This plugin is a focused, lightweight package. If you need a broader native feature set in one plugin:

- [`@capgo/capacitor-health`](https://github.com/Cap-go/capacitor-health) ([docs](https://capgo.app/docs/plugins/health/)) - Need more than Reading step count, distance walked, and floors climbed? `@capgo/capacitor-health` includes this plus 20+ HealthKit & Health Connect data types (heart rate, sleep, workouts, calories, vitals), historical aggregations, and writing samples back to health stores.
<!-- capgo-related-plugins:end -->

## Usage

```typescript
import { Capacitor } from '@capacitor/core';
import { CapacitorPedometer } from '@capgo/capacitor-pedometer';

// Check availability
const availability = await CapacitorPedometer.isAvailable();
console.log('Features available:', availability);

// Check and request permissions
const permission = await CapacitorPedometer.checkPermissions();
if (permission.activityRecognition !== 'granted') {
  await CapacitorPedometer.requestPermissions();
}

// Start real-time updates
await CapacitorPedometer.addListener('measurement', (data) => {
  console.log('Steps:', data.numberOfSteps);
  console.log('Distance:', data.distance);
});

await CapacitorPedometer.startMeasurementUpdates();

// Query historical data (iOS only: requires start and end timestamps)
if (Capacitor.getPlatform() === 'ios') {
  const now = Date.now();
  const yesterday = now - (24 * 60 * 60 * 1000);
  const measurement = await CapacitorPedometer.getMeasurement({
    start: yesterday,
    end: now
  });
  console.log('Steps in range:', measurement.numberOfSteps);
}

// Stop updates
await CapacitorPedometer.stopMeasurementUpdates();
await CapacitorPedometer.removeAllListeners();
```

## Capacitor Pedometer plugin API

<docgen-index>

* [`getMeasurement(...)`](#getmeasurement)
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

Get pedometer measurements for a specified time range.

| Param         | Type                                                                    |
| ------------- | ----------------------------------------------------------------------- |
| **`options`** | <code><a href="#getmeasurementoptions">GetMeasurementOptions</a></code> |

**Returns:** <code>Promise&lt;<a href="#measurement">Measurement</a>&gt;</code>

**Since:** 0.0.1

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

| Prop        | Type                | Description                                                                               | Since |
| ----------- | ------------------- | ----------------------------------------------------------------------------------------- | ----- |
| **`start`** | <code>number</code> | The start time for the measurement query (milliseconds since epoch). Required on **iOS**. | 0.0.1 |
| **`end`**   | <code>number</code> | The end time for the measurement query (milliseconds since epoch). Required on **iOS**.   | 0.0.1 |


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
| Historical Queries | ❌ | ✅ |

## Notes

- On **Android**, only step counting is available. The plugin uses the `TYPE_STEP_COUNTER` sensor.
- On **iOS**, all features are available on supported devices using `CMPedometer`.
- Historical data queries require explicit `start` and `end` timestamps on iOS.
- Android's step counter gives cumulative steps since last device reboot; the plugin tracks the delta.
- Measurements are paused when the app is in the background.

## License

MIT
