import { CapacitorPedometer } from '../src';
import type { CapacitorPedometerPlugin, Measurement } from '../src';

const live: Promise<Measurement> = CapacitorPedometer.getMeasurement();
const history: Promise<Measurement> = CapacitorPedometer.getMeasurement({ start: 1, end: Date.now() });
const start: Promise<void> = CapacitorPedometer.startRecording();
const stop: Promise<void> = CapacitorPedometer.stopRecording();

void [live, history, start, stop];

// @ts-expect-error Timestamps must be numbers.
CapacitorPedometer.getMeasurement({ start: 'yesterday', end: Date.now() });
// @ts-expect-error Recording always subscribes to steps.
CapacitorPedometer.startRecording('distance');

declare const legacy: Omit<CapacitorPedometerPlugin, 'startRecording' | 'stopRecording'>;
const compatible: CapacitorPedometerPlugin = legacy;
void compatible;
