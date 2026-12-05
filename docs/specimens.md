# Debug specimens

Debug builds include screens that show one part of the UI in every state, reachable with the remote. They read the theme at run time, so a changed token shows after the next install. What each theme token is for is in the [theme reference](theme.md).

After `./gradlew installDebug`, open one with:

```bash
adb shell am start -n com.rasmuskard.whatwatch/.ui.specimen.<Activity>
```

| Activity | Shows |
|---|---|
| `ThemeSpecimenActivity` | Every colour, colour role, text style, shape and spacing step by name, and the TV safe area edge |
| `ComponentSpecimenActivity` | Each button kind, enabled and disabled, the Roll window and the genre chips in each choice. Focus starts on Roll. |
| `TitleTextSpecimenActivity` | The result screen for a short, usual and long name and a TV show with no runtime, plot or genres. Up and down step between them. |
| `PosterSpecimenActivity` | A loaded poster, one with no URL and one whose image fails. The sample is bundled, so it needs no network. |
| `GenrePickerSpecimenActivity` | The Genres reel with all 27 genres off, between two buttons. Centre opens the dialog. |
| `VotesWheelSpecimenActivity` | A button that opens the Votes wheel, 0 to 200 000 in steps of 5 000. Holding up or down keeps stepping. |
| `RangeControlSpecimenActivity` | The Rating and Year reels side by side. Centre opens the wheels. |
| `IconSpecimenActivity` | The six filter icons and each genre's icon beside its name |
| `PresetNameSpecimenActivity` | Each reference preset's name at a 336 dp text width, the most the filters screen gives one |
| `TrailerSpecimenActivity` | The trailer player for the URL in the `url` string extra (`--es url <url>`), titled by the `name` and `year` extras (`--es name <name> --ei year <year>`; The Shawshank Redemption, 1994, when left out) |
| `WhatsNewSpecimenActivity` | The filters screen with an update to 0.4.0 from 0.3.0 and the update boards' notes. Up from Roll reaches the update button, centre opens What's new. Nothing downloads: the first Install update fails at once, and Try again then stays downloading. |
| `LongWhatsNewSpecimenActivity` | The same with three releases' notes since 0.1.0, too long for the window, so they scroll |
