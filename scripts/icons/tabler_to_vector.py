#!/usr/bin/env python3

import sys
from pathlib import Path
from xml.etree import ElementTree

STROKE_WIDTH = "2.5"
DRAWABLES = Path(__file__).resolve().parents[2] / "app/src/main/res/drawable"

ICONS = {
    "ic_filter_rating": "star",
    "ic_filter_year": "calendar",
    "ic_filter_votes": "users",
    "ic_filter_movies": "movie",
    "ic_filter_shows": "device-tv",
    "ic_filter_any_genre": "category",
    "ic_genre_action": "bolt",
    "ic_genre_adventure": "compass",
    "ic_genre_animation": "palette",
    "ic_genre_biography": "user-circle",
    "ic_genre_comedy": "mood-happy",
    "ic_genre_crime": "fingerprint",
    "ic_genre_documentary": "camera",
    "ic_genre_drama": "masks-theater",
    "ic_genre_family": "home-heart",
    "ic_genre_fantasy": "wand",
    "ic_genre_film_noir": "spy",
    "ic_genre_game_show": "trophy",
    "ic_genre_history": "hourglass",
    "ic_genre_horror": "ghost",
    "ic_genre_music": "music",
    "ic_genre_musical": "microphone-2",
    "ic_genre_mystery": "zoom-question",
    "ic_genre_news": "news",
    "ic_genre_reality_tv": "eye",
    "ic_genre_romance": "heart",
    "ic_genre_sci_fi": "rocket",
    "ic_genre_short": "stopwatch",
    "ic_genre_sport": "ball-football",
    "ic_genre_talk_show": "messages",
    "ic_genre_thriller": "heartbeat",
    "ic_genre_war": "swords",
    "ic_genre_western": "cactus",
    "ic_roll_die": "dice-5",
}

SVG = "{http://www.w3.org/2000/svg}"
BOX = "M0 0h24v24H0z"


def path_data(svg_file: Path) -> list[str]:
    paths = []
    for element in ElementTree.parse(svg_file).getroot():
        assert element.tag == SVG + "path", f"{svg_file.name}: unexpected <{element.tag}>"
        if element.get("d") != BOX:
            paths.append(element.get("d"))
    return paths


def vector(paths: list[str]) -> str:
    body = "".join(
        f"""    <path
        android:pathData="{d}"
        android:strokeColor="#FF000000"
        android:strokeWidth="{STROKE_WIDTH}"
        android:strokeLineCap="round"
        android:strokeLineJoin="round" />
"""
        for d in paths
    )
    return f"""<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24">
{body}</vector>
"""


def main(outline: Path) -> None:
    assert len(set(ICONS.values())) == len(ICONS), "two names share a Tabler icon"
    for name, tabler in ICONS.items():
        (DRAWABLES / f"{name}.xml").write_text(vector(path_data(outline / f"{tabler}.svg")))
    stale = {p.name for p in DRAWABLES.glob("ic_*.xml")} - {f"{n}.xml" for n in ICONS}
    assert not stale, f"drawables not in ICONS: {sorted(stale)}"


if __name__ == "__main__":
    main(Path(sys.argv[1]))
