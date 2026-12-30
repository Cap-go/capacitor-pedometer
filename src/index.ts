import { registerPlugin } from '@capacitor/core';

import type { CapacitorPedometerPlugin } from './definitions';

// Legacy implementations may omit recording, but the registered proxy always exposes these calls.
type RegisteredPedometer = CapacitorPedometerPlugin &
  Required<Pick<CapacitorPedometerPlugin, 'startRecording' | 'stopRecording'>>;

const CapacitorPedometer = registerPlugin<RegisteredPedometer>('CapacitorPedometer', {
  web: () => import('./web').then((m) => new m.CapacitorPedometerWeb()),
});

export * from './definitions';
export { CapacitorPedometer };
