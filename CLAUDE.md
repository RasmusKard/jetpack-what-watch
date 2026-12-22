# CLAUDE.md

## Screenshots on PRs

A PR that changes UI gets a before → after comment. Commit and push, then run `pnpm run screenshots`: it renders the screenshot tests in `app/src/test/java/com/rasmuskard/whatwatch/ui/screenshot/` at the PR's merge base and at its head, on this machine, and posts one comment with each changed shot (before and after, side by side), each added shot and the names of removed ones. A rerun replaces the comment. It needs `gh` signed in, and refuses to run with uncommitted or unpushed changes. Nothing in CI checks that it ran.

A new screen or state gets a test there that calls `saveScreenshot("<screen>/<state>")`. Keep the names stable: a renamed shot shows as one removed and one added.

`./gradlew :app:recordRoborazziDebug` records every shot into `app/build/outputs/roborazzi/<screen>/<state>.png`.
