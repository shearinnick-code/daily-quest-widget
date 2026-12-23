# Daily Quest

An Android home screen widget that turns everyday habits into three small quests.
Finish a quest with one tap and your character moves along the map.
Missing a day never sends you backwards.

**Status:** early prototype with three editable goals a day, an adjustable summit, weekly levels, six skills and a sky that follows the clock.

## Documents

- [Product brief](docs/brief.md): the problem, the first version and open decisions
- [Resources](docs/resources.md): widget guidelines, sample code and habit research

## Installing a test build

Every push builds an APK and taps the widget on an emulator. Download the APK from the run's Artifacts section.
Test builds share the key in `signing/`, so a new one installs over the old one and keeps its data.
That key is public by design. A store release needs its own private key, kept out of this repository.

## Stack

- Kotlin and Jetpack Glance
- Data stored on the phone, with no account
- GitHub Actions to build an installable APK
