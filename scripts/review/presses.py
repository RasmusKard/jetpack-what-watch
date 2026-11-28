#!/usr/bin/env python3
"""Press remote keys on the tv-api36 emulator and capture what the viewer sees.

Installs and starts the debug build, then saves a screenshot and the layout tree
before the first press and after each press, and prints the focused element at
each step. The output folder holds NN-<press>.png, NN-<press>.json and steps.txt,
where step 00 is before the first press.

A press followed by a colon and a number holds the key for that many milliseconds:
up:2000 holds up for two seconds, and its step is named NN-up-2000ms.
"""
import argparse
import json
import os
import pathlib
import subprocess
import sys
import tempfile

AVD = "tv-api36"
SPECIMEN = "com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity"
KEYCODES = {"up": 19, "down": 20, "left": 21, "right": 22, "center": 23, "back": 4}
REPO = pathlib.Path(__file__).resolve().parents[2]


def press(text):
    name, colon, held = text.partition(":")
    if name not in KEYCODES:
        raise argparse.ArgumentTypeError(f"unknown press {name!r}, use one of: {' '.join(KEYCODES)}")
    if colon and not (held.isascii() and held.isdigit() and int(held) > 0):
        raise argparse.ArgumentTypeError(f"hold time {held!r} in {text!r} is not a whole number of milliseconds above 0")
    return text


def step_name(press):
    name, colon, held = press.partition(":")
    return f"{name}-{held}ms" if colon else name


def key_command(serial, press):
    name, colon, held = press.partition(":")
    code = str(KEYCODES[name])
    if colon:
        return ["adb", "-s", serial, "shell", "input", "keyevent", "--duration", held, code]
    return ["android", "input", "key", f"--device={serial}", code]


def parse_args(argv):
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("presses", nargs="*", type=press, help=f"remote presses in order: {' '.join(KEYCODES)}; add :<ms> to hold one, as in up:2000")
    parser.add_argument("--activity", default=SPECIMEN, help="component to start, as package/activity (default: the theme specimen)")
    parser.add_argument("--out", type=pathlib.Path, help="empty or new output folder (default: a new temporary folder)")
    return parser.parse_args(argv)


def step_names(presses):
    return [f"{index:02d}-{name}" for index, name in enumerate(["start", *map(step_name, presses)])]


def focused_element(windows):
    keyboards = [w for w in windows if w.get("type") == "INPUT_METHOD"]
    node = next(filter(None, map(deepest_focused, keyboards + [w for w in windows if w.get("focused")])), None)
    if node is None:
        return None
    return {
        "class": node.get("class", ""),
        "resource-id": node.get("resource-id", ""),
        "bounds": node.get("bounds", ""),
        "label": label(node),
    }


def deepest_focused(window):
    marked = []

    def walk(nodes, depth):
        for node in nodes:
            if "FOCUSED" in node.get("state", []):
                marked.append((depth, node))
            walk(node.get("children", []), depth + 1)

    walk(window.get("content", []), 0)
    return max(marked, key=lambda pair: pair[0])[1] if marked else None


def label(node):
    own = node.get("text") or node.get("content-desc")
    if own:
        return own
    return next(filter(None, (label(child) for child in node.get("children", []))), "")


def describe(step, element):
    if element is None:
        return f"{step}: nothing has focus"
    quoted = json.dumps(element["label"], ensure_ascii=False) if element["label"] else ""
    parts = [element["class"], quoted, element["resource-id"], element["bounds"]]
    return f"{step}: " + " ".join(part for part in parts if part)


def run(*command, **kwargs):
    return subprocess.run(command, check=True, stdout=subprocess.PIPE, text=True, **kwargs).stdout


def emulator_serial():
    devices = run("adb", "devices").splitlines()[1:]
    for serial in (line.split("\t")[0] for line in devices if line.endswith("\tdevice")):
        if serial.startswith("emulator-") and run("adb", "-s", serial, "emu", "avd", "name").splitlines()[0].strip() == AVD:
            return serial
    return None


def main(argv):
    args = parse_args(argv)
    out = args.out or pathlib.Path(tempfile.mkdtemp(prefix="presses-"))
    out.mkdir(parents=True, exist_ok=True)
    if any(out.iterdir()):
        sys.exit(f"{out} is not empty")

    serial = emulator_serial()
    if serial is None:
        run("android", "emulator", "start", "--headless", AVD)
        serial = emulator_serial()
    if serial is None:
        sys.exit(f"no running emulator reports the AVD name {AVD}")
    subprocess.run(["./gradlew", "--quiet", "installDebug"], check=True, cwd=REPO, env={**os.environ, "ANDROID_SERIAL": serial})
    run("adb", "-s", serial, "shell", "am", "start", "-W", "-n", args.activity)

    lines = []
    for index, step in enumerate(step_names(args.presses)):
        if index:
            run(*key_command(serial, args.presses[index - 1]))
        layout = out / f"{step}.json"
        run("android", "layout", f"--device={serial}", "-p", "-o", str(layout))
        run("android", "screen", "capture", f"--device={serial}", "-o", str(out / f"{step}.png"))
        lines.append(describe(step, focused_element(json.loads(layout.read_text()))))
        print(lines[-1], flush=True)
    (out / "steps.txt").write_text("\n".join(lines) + "\n")
    print(f"Saved to {out}")


if __name__ == "__main__":
    try:
        main(sys.argv[1:])
    except subprocess.CalledProcessError as error:
        sys.exit(f"{' '.join(error.cmd)} failed with exit status {error.returncode}\n{error.stdout or ''}".rstrip())
