# Debug specimens

Debug builds include screens that show one part of the UI in every state, reachable with the remote. They read the theme at run time, so a changed token shows after the next install. What each theme token is for is in the [theme reference](theme.md).

After `./gradlew installDebug`, open one with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.<Activity>
```

| Activity | Shows |
|---|---|
| `ThemeSpecimenActivity` | Every colour, colour role, text style, shape and spacing step by name, and the TV safe area edge |
| `ComponentSpecimenActivity` | Each button kind, enabled and disabled, the chips and the genre chips. Focus starts on Roll. |
| `TitleTextSpecimenActivity` | A rolled title's name, facts, genres and plot, for a short, usual and long name and a title with no runtime, plot or genres |
| `PosterSpecimenActivity` | A loaded poster, one with no URL and one whose image fails. The sample is bundled, so it needs no network. |
| `GenrePickerSpecimenActivity` | The genre filter with all 27 genres off. Centre opens the dialog. |
| `VotesSliderSpecimenActivity` | A 0 to 200 000 votes slider in steps of 5 000. Holding left or right keeps stepping. |
| `RangeControlSpecimenActivity` | The rating and year ranges. Centre opens the wheels. |
| `IconSpecimenActivity` | The six filter icons and each genre's icon beside its name |
| `PresetNameSpecimenActivity` | Each reference preset's name in a button as wide as the filters panel |
| `TrailerSpecimenActivity` | The trailer player for the URL in the `url` string extra (`--es url <url>`) |
