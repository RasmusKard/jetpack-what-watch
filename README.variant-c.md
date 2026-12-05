# what.watch

A TV app for when nobody can pick what to watch. Set filters, press Roll, and get one random movie or show from IMDb that matches.

- Filter by movie or show, IMDb rating, year, number of votes and genres.
- Save filters you use often as presets.
- Each result has the poster and plot, plus Watch trailer and Open in Plex when they're available. Up and Down step back through earlier rolls.
- A title your TV has been shown doesn't come up again. The app's server keeps that list for each TV.
- English or Estonian, from the button at the top right.

## Install on your TV

- **Runs on** Google TV and Android TV, such as the Chromecast with Google TV, Google TV Streamer and Nvidia Shield, and on Fire TV with Fire OS.
- **Doesn't run on** the Fire TV Stick 4K Select or newer Fire TV Sticks, nor on Samsung, LG, Roku or Apple TV.

The app isn't in an app store. You install it once with the free Downloader app, and after that it updates itself.

> [!TIP]
> Downloader code: <kbd>6378868</kbd>

1. <img src="docs/images/downloader-qr.png" alt="QR code that opens Downloader on Google Play" width="120" align="right"> **Install Downloader.** Get Downloader by AFTVnews from the TV's app store, Google Play or the Amazon Appstore. On Google TV you can also scan the QR code on the right with your phone, or [open it on your phone](https://play.google.com/store/apps/details?id=com.esaba.downloader), and install it to your TV from there, if both use the same Google account.
2. **Turn on developer mode.** Downloader can only install apps with it on.
   - **Google TV and Android TV**: <kbd>Settings</kbd> › <kbd>System</kbd> › <kbd>About</kbd>, then select <kbd>Android TV OS build</kbd> 7 times, until the TV says you are now a developer.
   - **Fire TV**: <kbd>Settings</kbd> › <kbd>My Fire TV</kbd> › <kbd>About</kbd>, then select the device's name repeatedly, until the TV says you are now a developer. Then go to <kbd>Settings</kbd> › <kbd>My Fire TV</kbd> › <kbd>Developer options</kbd> › <kbd>Install unknown apps</kbd> and turn it on for Downloader.
3. **Enter the code.** Open Downloader and enter the code.
4. **Allow Downloader.** On Google TV and Android TV, the TV now says Downloader isn't allowed to install apps. Choose <kbd>Settings</kbd>, turn it on for Downloader, then press <kbd>Back</kbd>.
5. **Install.** Choose <kbd>Install</kbd>, then <kbd>Open</kbd>.

### Updates

When a new version is out, the top of the filters screen shows <kbd>Update to X.Y.Z</kbd>. It lists what's new, and <kbd>Install update</kbd> downloads it.

- **First update only.** The TV says it isn't allowed to install apps from this source. Choose <kbd>Settings</kbd> and turn it on for what.watch. The update then continues.
- **Confirm.** When the TV asks "Do you want to update this app?", Cancel is selected. Press <kbd>Left</kbd>, then <kbd>Center</kbd> for Update.
- **Reopen.** The app closes after the update. Open it again. After the first update the TV stays on the settings page: press <kbd>Home</kbd> first.

To build the app yourself, see [CONTRIBUTING.md](CONTRIBUTING.md).
