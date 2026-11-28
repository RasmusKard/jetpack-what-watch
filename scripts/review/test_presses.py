import contextlib
import io
import unittest

import presses


def node(state=(), children=(), **fields):
    return {**fields, "state": list(state), "children": list(children)}


def window(*content, focused=True):
    return {"window-title": "Settings", "focused": focused, "content": list(content)}


class ParseArgsTest(unittest.TestCase):
    def test_presses_in_order(self):
        self.assertEqual(presses.parse_args(["right", "right", "center", "down"]).presses, ["right", "right", "center", "down"])

    def test_zero_presses_and_specimen_by_default(self):
        args = presses.parse_args([])
        self.assertEqual(args.presses, [])
        self.assertEqual(args.activity, "com.rasmuskard.whatwatch/.ui.specimen.ThemeSpecimenActivity")
        self.assertIsNone(args.out)

    def test_activity_and_out(self):
        args = presses.parse_args(["up", "--activity", "com.android.tv.settings/.MainSettings", "--out", "shots"])
        self.assertEqual(args.activity, "com.android.tv.settings/.MainSettings")
        self.assertEqual(str(args.out), "shots")

    def test_unknown_press_is_an_error(self):
        with contextlib.redirect_stderr(io.StringIO()) as stderr, self.assertRaises(SystemExit) as exit:
            presses.parse_args(["right", "dpad_down"])
        self.assertEqual(exit.exception.code, 2)
        self.assertIn("dpad_down", stderr.getvalue())


    def test_a_hold_keeps_its_time(self):
        self.assertEqual(presses.parse_args(["center", "up:2000"]).presses, ["center", "up:2000"])

    def test_a_hold_time_that_is_not_a_positive_whole_number_is_an_error(self):
        for bad in ["up:", "up:0", "up:1.5", "up:-200", "up:fast"]:
            with self.subTest(bad), contextlib.redirect_stderr(io.StringIO()) as stderr, self.assertRaises(SystemExit) as exit:
                presses.parse_args([bad])
            self.assertEqual(exit.exception.code, 2)
            self.assertIn(bad, stderr.getvalue())


class KeyCommandTest(unittest.TestCase):
    def test_a_press_goes_through_the_android_cli(self):
        self.assertEqual(presses.key_command("emulator-5554", "down"), ["android", "input", "key", "--device=emulator-5554", "20"])

    def test_a_hold_keeps_the_key_down_for_its_time(self):
        self.assertEqual(
            presses.key_command("emulator-5554", "up:2000"),
            ["adb", "-s", "emulator-5554", "shell", "input", "keyevent", "--duration", "2000", "19"],
        )


class StepNamesTest(unittest.TestCase):
    def test_step_zero_is_before_the_first_press(self):
        self.assertEqual(presses.step_names(["right", "down", "back"]), ["00-start", "01-right", "02-down", "03-back"])

    def test_a_hold_is_named_with_its_time(self):
        self.assertEqual(presses.step_names(["center", "up:2000"]), ["00-start", "01-center", "02-up-2000ms"])

    def test_no_presses_is_one_step(self):
        self.assertEqual(presses.step_names([]), ["00-start"])

    def test_numbers_sort_past_nine(self):
        names = presses.step_names(["up"] * 10)
        self.assertEqual(names[-1], "10-up")
        self.assertEqual(sorted(names), names)


class FocusedElementTest(unittest.TestCase):
    def test_focused_node_with_label_from_its_first_text(self):
        row = node(
            ["FOCUSED"],
            [node(text="Network & Internet", **{"resource-id": "android:id/title"}), node(text="Ethernet connected")],
            **{"class": "android.widget.LinearLayout", "bounds": "[1200,501][1920,630]"},
        )
        layout = [window(node(children=[node(text="General Settings"), row]))]
        self.assertEqual(
            presses.focused_element(layout),
            {"class": "android.widget.LinearLayout", "resource-id": "", "bounds": "[1200,501][1920,630]", "label": "Network & Internet"},
        )

    def test_deepest_marked_node_wins(self):
        inner = node(["FOCUSED"], text="Play", **{"class": "Button", "resource-id": "app:id/play"})
        layout = [window(node(["FOCUSED"], [node(children=[inner])], text="Row"))]
        self.assertEqual(presses.focused_element(layout)["resource-id"], "app:id/play")

    def test_own_content_description_is_the_label(self):
        layout = [window(node(["FOCUSED"], [node(text="child")], **{"content-desc": "Dismiss"}))]
        self.assertEqual(presses.focused_element(layout)["label"], "Dismiss")

    def test_only_the_focused_window_counts(self):
        layout = [window(node(["FOCUSED"], text="Behind"), focused=False), window(node(["FOCUSED"], text="Front"))]
        self.assertEqual(presses.focused_element(layout)["label"], "Front")

    def test_on_screen_keyboard_holds_the_remote_focus(self):
        field = node(["FOCUSED"], **{"class": "android.widget.EditText"})
        key = node(["FOCUSED"], **{"content-desc": "w"})
        layout = [{"type": "INPUT_METHOD", "content": [node(children=[key])]}, window(field)]
        self.assertEqual(presses.focused_element(layout)["label"], "w")

    def test_keyboard_without_focus_leaves_the_focused_window(self):
        layout = [{"type": "INPUT_METHOD", "content": [node(text="q")]}, window(node(["FOCUSED"], text="Field"))]
        self.assertEqual(presses.focused_element(layout)["label"], "Field")

    def test_nothing_focused(self):
        self.assertIsNone(presses.focused_element([window(node(text="what.watch"))]))
        self.assertIsNone(presses.focused_element([window(node(["FOCUSED"], text="Behind"), focused=False)]))
        self.assertIsNone(presses.focused_element([]))


class DescribeTest(unittest.TestCase):
    def test_names_the_focused_element(self):
        element = {"class": "android.widget.Button", "resource-id": "app:id/play", "bounds": "[0,0][10,10]", "label": "Play"}
        self.assertEqual(presses.describe("01-right", element), '01-right: android.widget.Button "Play" app:id/play [0,0][10,10]')

    def test_leaves_out_an_empty_label(self):
        element = {"class": "android.widget.EditText", "resource-id": "identifierId", "bounds": "[0,0][10,10]", "label": ""}
        self.assertEqual(presses.describe("04-center", element), "04-center: android.widget.EditText identifierId [0,0][10,10]")

    def test_says_when_nothing_has_focus(self):
        self.assertEqual(presses.describe("00-start", None), "00-start: nothing has focus")


if __name__ == "__main__":
    unittest.main()
