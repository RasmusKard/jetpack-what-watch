import assert from 'node:assert/strict';
import { test } from 'node:test';
import { freePort, listTargets, parseDevices } from './start.ts';

await test('parseDevices keeps ready devices with their model', () => {
  const output = `List of devices attached
emulator-5554          device product:sdk_google_atv64_arm64 model:sdk_google_atv64_arm64 device:emu64a transport_id:1
192.168.1.20:5555      device product:sabrina model:Chromecast device:sabrina transport_id:2
emulator-5556          offline transport_id:3

`;
  assert.deepEqual(parseDevices(output), [
    { serial: 'emulator-5554', model: 'sdk_google_atv64_arm64' },
    { serial: '192.168.1.20:5555', model: 'Chromecast' },
  ]);
});

await test('listTargets puts running devices first and leaves out AVDs already running', () => {
  const targets = listTargets(
    [
      { serial: 'emulator-5554', name: 'tv-api36' },
      { serial: '192.168.1.20:5555', name: 'Chromecast' },
    ],
    ['mrw-api37', 'tv-api36'],
  );
  assert.deepEqual(targets, [
    { label: 'tv-api36 (emulator-5554, running)', serial: 'emulator-5554' },
    { label: 'Chromecast (192.168.1.20:5555, running)', serial: '192.168.1.20:5555' },
    { label: 'mrw-api37 (boot emulator)', avd: 'mrw-api37' },
  ]);
});

await test('freePort skips ports in use and stops below the pool', () => {
  assert.equal(freePort([]), 5554);
  assert.equal(freePort(['emulator-5554', 'emulator-5558']), 5556);
  const all = Array.from({ length: 13 }, (_, index) => `emulator-${5554 + 2 * index}`);
  assert.throws(() => freePort(all), /No free emulator port/);
});
