import contextlib
import io
import pathlib
import subprocess
import sys
import tempfile
import threading
import time
import types
import unittest
from unittest import mock

import pool

HERE = pathlib.Path(__file__).resolve().parent
SERIALS = ["emulator-5580", "emulator-5582"]
RUNNING = types.SimpleNamespace(poll=lambda: None)

CONTENDER = """
import sys, time, types
sys.path.insert(0, sys.argv[1])
import pool
pool.adb_devices = lambda: {}
pool.start_emulator = lambda slot, log: types.SimpleNamespace(poll=lambda: None)
pool.boot_completed = lambda serial: True
time.sleep(max(0, float(sys.argv[3]) - time.time()))
try:
    slot, lease = pool.Pool(sys.argv[2]).acquire(600, 0, "contender")
except pool.PoolError:
    sys.exit(1)
print(slot.serial)
"""


class PoolTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.directory = pathlib.Path(directory.name)
        self.pool = pool.Pool(self.directory)
        self.devices = {}
        self.started = []
        self.killed = []

        def start_emulator(slot, log):
            self.started.append(slot.serial)
            self.devices[slot.serial] = "device"
            return RUNNING

        for name, stub in {
            "adb_devices": lambda: dict(self.devices),
            "start_emulator": start_emulator,
            "boot_completed": lambda serial: self.devices.get(serial) == "device",
            "kill_emulator": self.killed.append,
        }.items():
            patcher = mock.patch.object(pool, name, stub)
            patcher.start()
            self.addCleanup(patcher.stop)

    def acquire(self, ttl=600, wait=0):
        slot, lease = self.pool.acquire(ttl, wait, "test")
        return slot.serial, lease.token

    def test_two_acquires_get_different_emulators_and_a_third_finds_none_free(self):
        first, _ = self.acquire()
        second, _ = self.acquire()
        self.assertEqual(sorted([first, second]), SERIALS)
        with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(pool.PoolError):
            self.acquire()

    def test_an_expired_lease_is_taken_over_and_its_old_token_cannot_renew(self):
        serial, old = self.acquire(ttl=0.05)
        time.sleep(0.1)
        taken, new = self.acquire()
        self.assertEqual(taken, serial)
        self.assertIsNone(self.pool.renew(old, 600))
        self.assertIsNotNone(self.pool.renew(new, 600))

    def test_release_frees_the_emulator_only_with_its_token(self):
        serial, token = self.acquire()
        self.acquire()
        self.assertFalse(self.pool.release("not-the-token"))
        with contextlib.redirect_stderr(io.StringIO()), self.assertRaises(pool.PoolError):
            self.acquire()
        self.assertTrue(self.pool.release(token))
        self.assertEqual(self.acquire()[0], serial)

    def test_a_running_emulator_is_not_booted_again(self):
        self.devices["emulator-5580"] = "device"
        self.assertEqual(self.acquire()[0], "emulator-5580")
        self.assertEqual(self.acquire()[0], "emulator-5582")
        self.assertEqual(self.started, ["emulator-5582"])

    def test_a_failed_boot_frees_the_emulator_and_shows_the_log(self):
        def start_emulator(slot, log):
            log.write_text("Another emulator instance is running. Please close it or run all emulators with -read-only flag.\n")
            return types.SimpleNamespace(poll=lambda: 1)

        with mock.patch.object(pool, "start_emulator", start_emulator), self.assertRaises(pool.PoolError) as error:
            self.acquire()
        self.assertIn("Another emulator instance is running", str(error.exception))
        self.assertTrue(all(line.endswith("free") for line in self.pool.status()))

    def test_run_gives_the_command_the_serial_and_its_exit_status_and_then_frees_the_emulator(self):
        seen = self.directory / "serial.txt"
        for status in [0, 7]:
            with self.subTest(status):
                script = f"import os, sys; open({str(seen)!r}, 'w').write(os.environ['ANDROID_SERIAL']); sys.exit({status})"
                self.assertEqual(self.pool.run([sys.executable, "-c", script], 600, 0, "test"), status)
                self.assertEqual(seen.read_text(), "emulator-5580")
                self.assertTrue(all(line.endswith("free") for line in self.pool.status()))

    def test_run_stops_the_command_when_its_lease_is_lost(self):
        def take_the_lease_away():
            while (lease := self.pool.lease(pool.SLOTS[0])) is None:
                time.sleep(0.01)
            self.pool.release(lease.token)

        threading.Thread(target=take_the_lease_away).start()
        began = time.monotonic()
        with contextlib.redirect_stderr(io.StringIO()) as stderr:
            status = self.pool.run([sys.executable, "-c", "import time; time.sleep(30)"], 0.3, 0, "test")
        self.assertEqual(status, pool.LEASE_LOST)
        self.assertLess(time.monotonic() - began, 10)
        self.assertIn("Lease lost", stderr.getvalue())

    def test_stop_kills_only_running_emulators_that_nobody_holds(self):
        self.devices.update({serial: "device" for serial in SERIALS})
        self.acquire()
        self.assertEqual(list(self.pool.stop()), ["emulator-5582"])
        self.assertEqual(self.killed, ["emulator-5582"])

    def test_processes_acquiring_at_once_get_distinct_emulators_or_fail(self):
        start = str(time.time() + 1)
        contenders = [
            subprocess.Popen([sys.executable, "-I", "-c", CONTENDER, str(HERE), str(self.directory), start], stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True)
            for _ in range(6)
        ]
        serials = [out.strip() for out, _ in (contender.communicate(timeout=30) for contender in contenders) if out.strip()]
        self.assertEqual(sorted(serials), SERIALS)


if __name__ == "__main__":
    unittest.main()
