import contextlib
import io
import os
import pathlib
import signal
import subprocess
import sys
import tempfile
import threading
import time
import unittest
from unittest import mock

import pool

HERE = pathlib.Path(__file__).resolve().parent
SERIALS = ["emulator-5580", "emulator-5582"]
EMULATOR = "import signal, sys, time; signal.signal(signal.SIGTERM, lambda *_: (time.sleep(0.5), sys.exit())); time.sleep(60)"

STUBBED = f"""
import pathlib, subprocess, sys, time
sys.path.insert(0, sys.argv[1])
import pool
pool.adb_devices = lambda: {{}}
pool.start_emulator = lambda slot, log: subprocess.Popen([sys.executable, "-c", {EMULATOR!r}, "-port", str(slot.port)], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
pool.boot_completed = lambda serial: True
pool.uninstall_app = lambda serial: None
"""

CONTENDER = STUBBED + """
time.sleep(max(0, float(sys.argv[3]) - time.time()))
try:
    slot, lease = pool.Pool(sys.argv[2]).acquire(600, 0, "contender")
except pool.PoolError:
    sys.exit(1)
print(slot.serial)
"""

RUNNER = STUBBED + """
pool.state_directory = lambda: pathlib.Path(sys.argv[2])
sys.exit(pool.main(["run", "--wait", "0", "--", *sys.argv[3:]]))
"""


def gone(pid):
    state = subprocess.run(["ps", "-p", str(pid), "-o", "stat="], stdout=subprocess.PIPE, text=True).stdout.strip()
    return not state or state.startswith("Z")


def eventually(condition, seconds=10):
    deadline = time.monotonic() + seconds
    while not condition():
        if time.monotonic() >= deadline:
            return False
        time.sleep(0.05)
    return True


class PoolTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.directory = pathlib.Path(directory.name)
        self.pool = pool.Pool(self.directory)
        self.devices = {}
        self.installed = set(SERIALS)
        self.started = []
        self.addCleanup(self.kill_emulators)

        def start_emulator(slot, log):
            emulator = subprocess.Popen([sys.executable, "-c", EMULATOR, "-port", str(slot.port)], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, start_new_session=True)
            self.started.append(emulator)
            self.devices[slot.serial] = "device"
            return emulator

        for name, stub in {
            "adb_devices": lambda: dict(self.devices),
            "start_emulator": start_emulator,
            "boot_completed": lambda serial: self.devices.get(serial) == "device",
            "uninstall_app": self.installed.discard,
            "POLL": 0.05,
            "BOOT_TIMEOUT": 30,
        }.items():
            patcher = mock.patch.object(pool, name, stub)
            patcher.start()
            self.addCleanup(patcher.stop)

    def kill_emulators(self):
        for slot in pool.SLOTS:
            if (pid := self.pool.emulator(slot)) is not None:
                os.kill(pid, signal.SIGKILL)
        for emulator in self.started:
            emulator.kill()
            emulator.wait()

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
        _, token = self.acquire()
        self.pool.release(token)
        self.assertEqual(self.acquire()[0], "emulator-5580")
        self.assertEqual(len(self.started), 1)

    def test_each_lease_starts_without_the_app_and_a_renew_keeps_it(self):
        serial, token = self.acquire()
        self.assertNotIn(serial, self.installed)
        self.installed.add(serial)
        self.pool.renew(token, 600)
        self.assertIn(serial, self.installed)
        self.pool.release(token)
        self.assertEqual(self.acquire()[0], serial)
        self.assertNotIn(serial, self.installed)

    def interrupt_a_boot(self):
        with mock.patch.object(pool, "boot_completed", mock.Mock(side_effect=KeyboardInterrupt)), self.assertRaises(KeyboardInterrupt):
            self.acquire()
        self.devices.clear()

    def test_an_emulator_still_booting_that_adb_does_not_list_yet_is_not_started_again(self):
        self.interrupt_a_boot()
        with mock.patch.object(pool, "boot_completed", lambda serial: True):
            self.assertEqual(self.acquire()[0], "emulator-5580")
        self.assertEqual(len(self.started), 1)

    def test_acquire_fails_with_the_log_when_the_running_emulator_it_waits_on_exits(self):
        self.interrupt_a_boot()

        def crash(serial):
            (self.directory / "slot-0.log").write_text("emulator crashed\n")
            self.started[0].kill()
            self.started[0].wait()
            return False

        began = time.monotonic()
        with mock.patch.object(pool, "boot_completed", crash), self.assertRaises(pool.PoolError) as error:
            self.acquire()
        self.assertLess(time.monotonic() - began, 10)
        self.assertIn("emulator crashed", str(error.exception))
        self.assertEqual(len(self.started), 1)
        self.assertTrue(all(line.endswith("free") for line in self.pool.status()))

    def test_a_failed_boot_frees_the_emulator_and_shows_the_log(self):
        def start_emulator(slot, log):
            log.write_text("Another emulator instance is running. Please close it or run all emulators with -read-only flag.\n")
            exited = subprocess.Popen([sys.executable, "-c", "pass", "-port", str(slot.port)], stdout=subprocess.DEVNULL)
            exited.wait()
            return exited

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
        started = self.directory / "started"

        def take_the_lease_away():
            while not started.exists():
                time.sleep(0.01)
            self.pool.release(self.pool.lease(pool.SLOTS[0]).token)

        threading.Thread(target=take_the_lease_away).start()
        began = time.monotonic()
        command = f"import pathlib, time; pathlib.Path({str(started)!r}).touch(); time.sleep(30)"
        with contextlib.redirect_stderr(io.StringIO()) as stderr:
            status = self.pool.run([sys.executable, "-c", command], 0.3, 0, "test")
        self.assertEqual(status, pool.LEASE_LOST)
        self.assertLess(time.monotonic() - began, 10)
        self.assertIn("Lease lost", stderr.getvalue())

    def test_run_stopped_by_a_signal_frees_the_emulator_and_stops_its_command_and_its_children(self):
        for interruption in [signal.SIGTERM, signal.SIGHUP, signal.SIGINT]:
            with self.subTest(interruption.name):
                pids = self.directory / "pids"
                pids.unlink(missing_ok=True)
                command = ["sh", "-c", f'sleep 60 & echo "$$ $!" > {pids}.tmp; mv {pids}.tmp {pids}; wait']
                runner = subprocess.Popen([sys.executable, "-I", "-c", RUNNER, str(HERE), str(self.directory), *command])
                self.assertTrue(eventually(pids.exists))
                runner.send_signal(interruption)
                self.assertEqual(runner.wait(timeout=10), 128 + interruption)
                self.assertTrue(all(line.endswith("free") for line in self.pool.status()))
                for pid in pids.read_text().split():
                    self.assertTrue(eventually(lambda: gone(pid)), f"process {pid} is still running")

    def test_stop_stops_only_emulators_that_nobody_holds_and_reports_each_once_it_has_exited(self):
        self.acquire()
        _, token = self.acquire()
        self.pool.release(token)
        held, free = self.started
        stopped = [(serial, free.poll() is not None) for serial in self.pool.stop()]
        self.assertEqual(stopped, [("emulator-5582", True)])
        self.assertIsNone(held.poll())

    def test_stop_leaves_running_a_helper_the_emulator_started_for_every_emulator(self):
        helper_pid = self.directory / "helper.pid"
        with_helper = (
            "import pathlib, subprocess, sys; "
            f"pathlib.Path({str(helper_pid)!r}).write_text(str(subprocess.Popen([sys.executable, '-c', 'import time; time.sleep(60)']).pid)); "
            + EMULATOR
        )

        def start_emulator(slot, log):
            emulator = subprocess.Popen([sys.executable, "-c", with_helper, "-port", str(slot.port)], start_new_session=True)
            self.started.append(emulator)
            self.devices[slot.serial] = "device"
            return emulator

        with mock.patch.object(pool, "start_emulator", start_emulator):
            _, token = self.acquire()
        self.assertTrue(eventually(lambda: helper_pid.exists() and helper_pid.read_text()))
        helper = int(helper_pid.read_text())

        def kill_helper():
            with contextlib.suppress(ProcessLookupError):
                os.kill(helper, signal.SIGKILL)

        self.addCleanup(kill_helper)
        self.pool.release(token)
        self.assertEqual(list(self.pool.stop()), ["emulator-5580"])
        self.assertFalse(gone(helper), "stop also stopped the emulator's helper")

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
