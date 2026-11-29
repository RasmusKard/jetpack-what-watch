#!/usr/bin/env python3
"""Lend tv-api36 emulators to one holder at a time.

The pool has a fixed number of slots, each a read-only tv-api36 emulator on its
own port. A lease gives one holder a slot until it expires, unless the holder
renews it first. The pool boots a slot's emulator on first use and leaves it
running after release, so the next holder starts at once. Leases are kept in
the git common directory, so every worktree of this repository shares them.

Exit status: 0 on success, 3 when a lease is lost (it expired and may belong to
someone else now), 1 on any other failure. run exits with its command's status.
"""
import argparse
import contextlib
import dataclasses
import fcntl
import json
import os
import pathlib
import secrets
import signal
import subprocess
import sys
import threading
import time

AVD = "tv-api36"
PACKAGE = "com.rasmuskard.whatwatch"
SIZE = 2
BASE_PORT = 5580
BOOT_TIMEOUT = 300
POLL = 2
LEASE_LOST = 3


@dataclasses.dataclass(frozen=True)
class Slot:
    index: int

    @property
    def port(self):
        return BASE_PORT + 2 * self.index

    @property
    def serial(self):
        return f"emulator-{self.port}"


SLOTS = [Slot(index) for index in range(SIZE)]


@dataclasses.dataclass(frozen=True)
class Lease:
    token: str
    holder: str
    expires: float


class PoolError(Exception):
    pass


def adb_devices():
    """Map each serial that `adb devices` lists to its state, such as device or offline."""
    lines = subprocess.run(["adb", "devices"], check=True, stdout=subprocess.PIPE, text=True).stdout.splitlines()[1:]
    return dict(line.split("\t")[:2] for line in lines if "\t" in line)


def start_emulator(slot, log):
    command = ["emulator", "-avd", AVD, "-port", str(slot.port), "-read-only", "-no-window", "-no-snapshot-save", "-no-audio", "-no-boot-anim"]
    with open(log, "w") as output:
        return subprocess.Popen(command, stdin=subprocess.DEVNULL, stdout=output, stderr=subprocess.STDOUT, start_new_session=True)


def boot_completed(serial):
    getprop = subprocess.run(["adb", "-s", serial, "shell", "getprop", "sys.boot_completed"], stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, text=True)
    return getprop.stdout.strip() == "1"


def uninstall_app(serial):
    subprocess.run(["adb", "-s", serial, "uninstall", PACKAGE], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    installed = subprocess.run(["adb", "-s", serial, "shell", "pm", "path", PACKAGE], stdout=subprocess.PIPE, text=True).stdout.strip()
    if installed:
        raise PoolError(f"could not uninstall {PACKAGE} from {serial}")


def stop_group(child):
    if child.poll() is None:
        os.killpg(child.pid, signal.SIGTERM)


def tail(path, lines=20):
    try:
        return "\n".join(path.read_text(errors="replace").splitlines()[-lines:])
    except FileNotFoundError:
        return "(no log)"


class Pool:
    def __init__(self, directory):
        self.directory = pathlib.Path(directory)
        self.directory.mkdir(parents=True, exist_ok=True)

    def path(self, slot, suffix):
        return self.directory / f"slot-{slot.index}.{suffix}"

    @contextlib.contextmanager
    def locked(self, slot):
        with open(self.path(slot, "lock"), "a") as lock:
            fcntl.flock(lock, fcntl.LOCK_EX)
            yield

    def stored(self, slot):
        try:
            fields = json.loads(self.path(slot, "json").read_text())
        except FileNotFoundError:
            return None
        return Lease(token=str(fields["token"]), holder=str(fields["holder"]), expires=float(fields["expires"]))

    def lease(self, slot):
        """Return the slot's lease, or None if it has none or it has expired."""
        lease = self.stored(slot)
        return lease if lease is not None and lease.expires > time.time() else None

    def write(self, slot, lease):
        temporary = self.path(slot, "json.tmp")
        temporary.write_text(json.dumps(dataclasses.asdict(lease)))
        os.replace(temporary, self.path(slot, "json"))

    def claim(self, seconds, holder):
        for slot in SLOTS:
            with self.locked(slot):
                if self.lease(slot) is None:
                    lease = Lease(secrets.token_hex(16), holder, time.time() + seconds)
                    self.write(slot, lease)
                    return slot, lease
        return None

    def acquire(self, ttl, wait, holder):
        """Lease the first free slot, boot its emulator if it is not running, and uninstall the app from it.

        Waits up to `wait` seconds for a slot to come free. Raises PoolError when
        none does or the emulator fails to boot; the lease is then released.
        """
        deadline = time.time() + wait
        announced = False
        while (claimed := self.claim(max(ttl, BOOT_TIMEOUT + 60), holder)) is None:
            if time.time() >= deadline:
                raise PoolError(f"all {SIZE} emulators are leased; pool.py status shows who holds them")
            if not announced:
                print(f"Waiting for one of {SIZE} emulators to come free", file=sys.stderr, flush=True)
                announced = True
            time.sleep(POLL)
        slot, lease = claimed
        try:
            self.boot(slot)
            uninstall_app(slot.serial)
        except BaseException:
            self.release(lease.token)
            raise
        renewed = self.renew(lease.token, ttl)
        if renewed is None:
            raise PoolError(f"the lease on {slot.serial} expired while it booted")
        return slot, renewed

    def emulator(self, slot):
        """Return the pid of the emulator the pool started for this slot, or None if it is not running."""
        try:
            pid = int(self.path(slot, "pid").read_text())
        except FileNotFoundError:
            return None
        command = subprocess.run(["ps", "-p", str(pid), "-o", "command="], stdout=subprocess.PIPE, text=True).stdout.strip()
        return pid if f" -port {slot.port} " in f" {command} " else None

    def boot(self, slot):
        log = self.path(slot, "log")
        process = None
        if self.emulator(slot) is None:
            process = start_emulator(slot, log)
            self.path(slot, "pid").write_text(str(process.pid))
        deadline = time.time() + BOOT_TIMEOUT
        while not boot_completed(slot.serial):
            if process is not None:
                process.poll()
            if self.emulator(slot) is None:
                raise PoolError(f"the emulator for {slot.serial} exited. The end of {log}:\n{tail(log)}")
            if time.time() >= deadline:
                raise PoolError(f"{slot.serial} did not finish booting in {BOOT_TIMEOUT} s. The end of {log}:\n{tail(log)}")
            time.sleep(POLL)

    def renew(self, token, ttl):
        """Extend the live lease that has this token by ttl seconds from now, or return None if none has it."""
        for slot in SLOTS:
            with self.locked(slot):
                lease = self.lease(slot)
                if lease is not None and lease.token == token:
                    renewed = dataclasses.replace(lease, expires=time.time() + ttl)
                    self.write(slot, renewed)
                    return renewed
        return None

    def release(self, token):
        """Delete the lease that has this token and return whether there was one."""
        for slot in SLOTS:
            with self.locked(slot):
                lease = self.stored(slot)
                if lease is not None and lease.token == token:
                    self.path(slot, "json").unlink()
                    return True
        return False

    def run(self, command, ttl, wait, holder):
        """Run command on a leased emulator named by ANDROID_SERIAL, renewing the lease until it exits.

        Returns the command's exit status, or LEASE_LOST after stopping the command
        when a renewal fails. Releases the lease in every case.
        """
        slot, lease = self.acquire(ttl, wait, holder)
        finished = threading.Event()
        lost = threading.Event()
        try:
            child = subprocess.Popen(command, env={**os.environ, "ANDROID_SERIAL": slot.serial}, start_new_session=True)

            def keep_lease():
                while not finished.wait(ttl / 3):
                    if self.renew(lease.token, ttl) is None:
                        lost.set()
                        stop_group(child)
                        return

            threading.Thread(target=keep_lease, daemon=True).start()
            try:
                code = child.wait()
            finally:
                if child.poll() is None:
                    stop_group(child)
                    child.wait()
        finally:
            finished.set()
            self.release(lease.token)
        if lost.is_set():
            print(f"Lease lost on {slot.serial}; stopped {command[0]}", file=sys.stderr)
            return LEASE_LOST
        return code if code >= 0 else 128 - code

    def status(self):
        devices = adb_devices()
        for slot in SLOTS:
            lease = self.lease(slot)
            held = f"held by {lease.holder}, {int(lease.expires - time.time())} s left" if lease else "free"
            yield f"{slot.serial}  {devices.get(slot.serial, 'not running')}  {held}"

    def stop(self):
        """Stop each emulator that nobody holds, yielding its serial once its process has exited."""
        for slot in SLOTS:
            with self.locked(slot):
                if self.lease(slot) is None and (pid := self.emulator(slot)) is not None:
                    with contextlib.suppress(ProcessLookupError):
                        os.killpg(pid, signal.SIGTERM)
                    while self.emulator(slot) is not None:
                        time.sleep(POLL)
                    yield slot.serial


def state_directory():
    git = ["git", "rev-parse", "--path-format=absolute", "--git-common-dir"]
    common = subprocess.run(git, check=True, stdout=subprocess.PIPE, text=True, cwd=pathlib.Path(__file__).parent).stdout.strip()
    return pathlib.Path(common) / "device-pool"


def positive(text):
    value = float(text)
    if not value > 0:
        raise argparse.ArgumentTypeError(f"{text} is not a number of seconds above 0")
    return value


def not_negative(text):
    value = float(text)
    if not value >= 0:
        raise argparse.ArgumentTypeError(f"{text} is not a number of seconds of 0 or more")
    return value


def parse_args(argv):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="name", required=True, metavar="command")

    def lease_options(command):
        command.add_argument("--ttl", type=positive, default=600, help="seconds the lease lasts unless renewed (default: 600)")
        command.add_argument("--wait", type=not_negative, default=600, help="seconds to wait for a free emulator (default: 600)")
        command.add_argument("--holder", default=os.getcwd(), help="who holds the lease, shown by status (default: the current folder)")

    lease_options(commands.add_parser("acquire", help='lease an emulator and print {"serial", "token", "expires"} as one JSON line'))
    renew = commands.add_parser("renew", help="extend a lease from now")
    renew.add_argument("token")
    renew.add_argument("--ttl", type=positive, default=600, help="seconds the lease lasts from now (default: 600)")
    commands.add_parser("release", help="hand a lease back; the emulator keeps running").add_argument("token")
    run = commands.add_parser("run", usage="%(prog)s [options] -- command ...", help="lease an emulator, run a command with ANDROID_SERIAL set to it while renewing the lease every ttl/3 seconds, then release it")
    lease_options(run)
    run.add_argument("command", nargs="+", help="the command and its arguments")
    commands.add_parser("status", help="show each emulator, whether adb lists it, and who holds it")
    commands.add_parser("stop", help="stop every running emulator that nobody holds")
    return parser.parse_args(argv)


def main(argv):
    for interruption in (signal.SIGINT, signal.SIGTERM, signal.SIGHUP):
        signal.signal(interruption, lambda number, frame: sys.exit(128 + number))
    args = parse_args(argv)
    pool = Pool(state_directory())
    if args.name == "acquire":
        slot, lease = pool.acquire(args.ttl, args.wait, args.holder)
        print(json.dumps({"serial": slot.serial, "token": lease.token, "expires": lease.expires}))
    elif args.name == "renew":
        lease = pool.renew(args.token, args.ttl)
        if lease is None:
            print("Lease lost: no live lease has that token", file=sys.stderr)
            return LEASE_LOST
        print(json.dumps({"expires": lease.expires}))
    elif args.name == "release":
        if not pool.release(args.token):
            print("No lease has that token", file=sys.stderr)
            return LEASE_LOST
    elif args.name == "run":
        return pool.run(args.command, args.ttl, args.wait, args.holder)
    elif args.name == "status":
        print("\n".join(pool.status()))
    elif args.name == "stop":
        for serial in pool.stop():
            print(f"Stopped {serial}")
    return 0


if __name__ == "__main__":
    try:
        sys.exit(main(sys.argv[1:]))
    except PoolError as error:
        sys.exit(f"pool.py: {error}")
    except subprocess.CalledProcessError as error:
        sys.exit(f"pool.py: {' '.join(error.cmd)} failed with exit status {error.returncode}")
